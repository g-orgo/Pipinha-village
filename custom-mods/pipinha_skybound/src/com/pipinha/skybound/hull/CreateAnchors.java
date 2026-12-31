package com.pipinha.skybound.hull;

import com.mojang.logging.LogUtils;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import dev.ryanhcode.sable.sublevel.tracking_points.TrackingPoint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;
import org.slf4j.Logger;

/**
 * Homes (/sethome and the ones of the villagers) on Create contraptions. A home is a Sable tracking point, which Sable
 * moves only with its own contraptions. The points followed here are put, twice a second, where their place on the
 * Create contraption is, so who reads a point needs to know nothing else. When the contraption is taken apart, the
 * point stays with the block. Called by homeCommand.js and villagerHomeMechanics.js.
 */
public final class CreateAnchors extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FILE = "pipinha_skybound_create_anchors";
    private static final int INTERVAL_TICKS = 10;
    /** Kept in a contraption once seen, so one read from disk is not taken for one that was just assembled. */
    private static final String SEEN = "pipinhaSeen";
    private static final int JUST_ASSEMBLED = INTERVAL_TICKS * 2;
    /** How far a point may be from where the contraption that has just taken its block is by now. */
    private static final double MAX_START = 8.0;
    /** Checks in a row without the contraption, in a loaded place, before it counts as taken apart. */
    private static final int MISSED_CHECKS = 6;
    private static final int HOLD_TICKS = 160;
    private static final SavedData.Factory<CreateAnchors> FACTORY =
            new SavedData.Factory<>(CreateAnchors::new, CreateAnchors::read);
    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    /** Where a point is on a contraption. The train is null for the other contraptions. */
    private record Anchor(UUID contraption, Vec3 local, @Nullable UUID train, int car) {
    }

    private record Hold(UUID point, Vec3 place, double lift, int until) {
    }

    // Every followed point, with null for the ones that are on the ground now.
    private final Map<UUID, Anchor> anchors = new HashMap<>();
    private final Map<UUID, Integer> missed = new HashMap<>();

    private CreateAnchors() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CreateAnchors::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> HOLDS.clear());
    }

    private static CreateAnchors of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    /** Starts following a point, on the contraption the entity is aboard, if any. True when there is one. */
    public static boolean follow(ServerLevel level, UUID point, @Nullable Entity aboard) {
        CreateAnchors data = of(level);
        AbstractContraptionEntity contraption = aboard == null ? null : CreateDecks.aboard(aboard);
        if (contraption != null) {
            TrackingPoint place = SubLevelTrackingPointSavedData.getOrLoad(level).getTrackingPoint(point);
            Vec3 at = place == null || place.inSubLevel() ? aboard.position()
                    : new Vec3(place.point().x(), place.point().y(), place.point().z());
            data.anchors.put(point, anchorOn(contraption, CreateDecks.toLocal(contraption, at)));
            data.setDirty();
        } else if (!data.anchors.containsKey(point)) {
            data.anchors.put(point, null);
            data.setDirty();
        }
        return data.anchors.get(point) != null;
    }

    public static void forget(ServerLevel level, UUID point) {
        CreateAnchors data = of(level);
        if (data.anchors.containsKey(point)) {
            data.anchors.remove(point);
            data.setDirty();
        }
    }

    /** Keeps who has just arrived at a point in place until the contraption is loaded, and then puts them on it. */
    public static void hold(ServerPlayer player, UUID point, double lift) {
        if (of(player.serverLevel()).anchors.get(point) != null) {
            HOLDS.put(player.getUUID(), new Hold(point, player.position(), lift, player.server.getTickCount() + HOLD_TICKS));
        }
    }

    private static Anchor anchorOn(AbstractContraptionEntity contraption, Vec3 local) {
        return contraption instanceof CarriageContraptionEntity car
                ? new Anchor(contraption.getUUID(), local, car.trainId, car.carriageIndex)
                : new Anchor(contraption.getUUID(), local, null, 0);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (!HOLDS.isEmpty()) {
            int now = event.getServer().getTickCount();
            HOLDS.entrySet().removeIf(entry -> {
                ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
                return player == null || land(player, entry.getValue()) || now >= entry.getValue().until();
            });
        }
        if (event.getServer().getTickCount() % INTERVAL_TICKS == 0) {
            for (ServerLevel level : event.getServer().getAllLevels()) {
                List<AbstractContraptionEntity> assembled = justAssembled(level);
                CreateAnchors data = of(level);
                if (!data.anchors.isEmpty()) {
                    data.update(level, assembled);
                }
            }
        }
    }

    /** True when the player is aboard, or when there is nothing to wait for. */
    private static boolean land(ServerPlayer player, Hold hold) {
        Anchor anchor = of(player.serverLevel()).anchors.get(hold.point());
        if (anchor == null) {
            return true;
        }
        AbstractContraptionEntity contraption = find(player.serverLevel(), anchor);
        Vec3 spot = contraption == null ? hold.place() : CreateDecks.toWorld(contraption, anchor.local()).add(0.0, hold.lift(), 0.0);
        player.teleportTo(spot.x, spot.y, spot.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        if (contraption != null) {
            LOGGER.info("[home] {} put on Create contraption {} at {}", player.getScoreboardName(), contraption.getId(),
                    BlockPos.containing(spot).toShortString());
        }
        return contraption != null;
    }

    private static List<AbstractContraptionEntity> justAssembled(ServerLevel level) {
        List<AbstractContraptionEntity> assembled = new ArrayList<>();
        for (AbstractContraptionEntity contraption : CreateDecks.loaded(level)) {
            CompoundTag kept = contraption.getPersistentData();
            if (!kept.contains(SEEN)) {
                kept.putBoolean(SEEN, true);
                if (contraption.tickCount <= JUST_ASSEMBLED) {
                    assembled.add(contraption);
                }
            }
        }
        return assembled;
    }

    private void update(ServerLevel level, List<AbstractContraptionEntity> assembled) {
        SubLevelTrackingPointSavedData points = SubLevelTrackingPointSavedData.getOrLoad(level);
        Set<UUID> gone = new HashSet<>();
        for (Map.Entry<UUID, Anchor> entry : this.anchors.entrySet()) {
            UUID id = entry.getKey();
            Anchor anchor = entry.getValue();
            TrackingPoint place = points.getTrackingPoint(id);
            if (place == null) {
                gone.add(id);
                continue;
            }
            if (anchor == null) {
                AbstractContraptionEntity taker = place.inSubLevel() ? null : takerOf(assembled, place.point());
                if (taker == null) {
                    continue;
                }
                Vec3 at = new Vec3(place.point().x(), place.point().y(), place.point().z());
                anchor = anchorOn(taker, at.subtract(Vec3.atLowerCornerOf(taker.getContraption().anchor)));
                entry.setValue(anchor);
                this.setDirty();
                LOGGER.info("[home] point {} went with Create contraption {}", id, taker.getId());
            }
            AbstractContraptionEntity contraption = find(level, anchor);
            Vec3 at = contraption != null ? CreateDecks.toWorld(contraption, anchor.local()) : unloadedCar(level, anchor);
            if (at != null) {
                this.missed.remove(id);
                points.setTrackingPoint(id, new TrackingPoint(false, null, null, new Vector3d(at.x, at.y, at.z), null));
            } else if (isPlaceLoaded(level, place.point()) && this.missed.merge(id, 1, Integer::sum) >= MISSED_CHECKS) {
                // Its place is loaded and it is not there: taken apart, with the blocks back in the world.
                this.missed.remove(id);
                entry.setValue(null);
                this.setDirty();
                LOGGER.info("[home] point {} stays on the ground, its Create contraption is gone", id);
            }
        }
        if (!gone.isEmpty()) {
            this.anchors.keySet().removeAll(gone);
            this.setDirty();
        }
    }

    private static boolean isPlaceLoaded(ServerLevel level, org.joml.Vector3dc point) {
        BlockPos pos = BlockPos.containing(point.x(), point.y(), point.z());
        return level.isPositionEntityTicking(pos) && level.areEntitiesLoaded(ChunkPos.asLong(pos));
    }

    /** The contraption that has just been assembled out of the block this point of the world is in. */
    @Nullable
    private static AbstractContraptionEntity takerOf(List<AbstractContraptionEntity> assembled, org.joml.Vector3dc point) {
        BlockPos pos = BlockPos.containing(point.x(), point.y(), point.z());
        Vec3 at = new Vec3(point.x(), point.y(), point.z());
        for (AbstractContraptionEntity contraption : assembled) {
            BlockPos anchor = contraption.getContraption().anchor;
            if (anchor != null && CreateDecks.toWorld(contraption, at.subtract(Vec3.atLowerCornerOf(anchor))).closerThan(at, MAX_START)
                    && contraption.getContraption().getBlocks().containsKey(pos.subtract(anchor))) {
                return contraption;
            }
        }
        return null;
    }

    @Nullable
    private static AbstractContraptionEntity find(ServerLevel level, Anchor anchor) {
        for (AbstractContraptionEntity contraption : CreateDecks.loaded(level)) {
            if (contraption.getUUID().equals(anchor.contraption()) || anchor.train() != null
                    && contraption instanceof CarriageContraptionEntity car
                    && anchor.train().equals(car.trainId) && anchor.car() == car.carriageIndex) {
                return contraption;
            }
        }
        return null;
    }

    /** Trains go on without their entities. Only where the car is matters: the place on it is taken when it loads. */
    @Nullable
    private static Vec3 unloadedCar(ServerLevel level, Anchor anchor) {
        Train train = anchor.train() == null ? null : Create.RAILWAYS.trains.get(anchor.train());
        if (train == null || anchor.car() >= train.carriages.size()) {
            return null;
        }
        Carriage.DimensionalCarriageEntity car = train.carriages.get(anchor.car()).getDimensionalIfPresent(level.dimension());
        return car == null ? null : car.positionAnchor;
    }

    private static CreateAnchors read(CompoundTag tag, HolderLookup.Provider registries) {
        CreateAnchors data = new CreateAnchors();
        for (String id : tag.getAllKeys()) {
            CompoundTag saved = tag.getCompound(id);
            data.anchors.put(UUID.fromString(id), !saved.hasUUID("contraption") ? null : new Anchor(
                    saved.getUUID("contraption"), new Vec3(saved.getDouble("x"), saved.getDouble("y"), saved.getDouble("z")),
                    saved.hasUUID("train") ? saved.getUUID("train") : null, saved.getInt("car")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        this.anchors.forEach((id, anchor) -> {
            CompoundTag saved = new CompoundTag();
            if (anchor != null) {
                saved.putUUID("contraption", anchor.contraption());
                saved.putDouble("x", anchor.local().x);
                saved.putDouble("y", anchor.local().y);
                saved.putDouble("z", anchor.local().z);
                if (anchor.train() != null) {
                    saved.putUUID("train", anchor.train());
                    saved.putInt("car", anchor.car());
                }
            }
            tag.put(id.toString(), saved);
        });
        return tag;
    }
}
