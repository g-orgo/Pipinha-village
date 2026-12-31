package com.pipinha.skybound.shipmap;

import com.leclowndu93150.create_aeronautics_ftb_chunks.ContraptionForceLoadManager;
import com.leclowndu93150.create_aeronautics_ftb_chunks.block.ContraptionClaimBlockEntity;
import com.leclowndu93150.create_aeronautics_ftb_chunks.network.ShipMapDataPacket.ShipData;
import com.mojang.logging.LogUtils;
import com.pipinha.skybound.SkyboundConfig;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.CreateHull;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntBiFunction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Vector3d;
import org.slf4j.Logger;

/**
 * Map entries for the contraptions without a claim block. Create Aeronautics: FTB Chunks only sends the claimed
 * ones, to their team; the others belong to nobody, so every player sees them. The owner name is left blank.
 * The ones of Create cannot be claimed and are all here, except the trains, which Create itself draws on the map with
 * their tracks, and what is mounted on a ship, which is part of the drawing of that ship.
 */
public final class UnclaimedShips {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int NAME_LIMIT = 128;
    private static final String UNNAMED = "Contraption";
    /** The map is synced every 5 ticks, so blocks per sync over 0.25 s gives blocks per second. */
    private static final double SYNC_SECONDS = 0.25;

    private static Map<UUID, Vector3d> previousPositions = new HashMap<>();
    private static List<ShipData> ships = List.of();

    private UnclaimedShips() {
    }

    /** Rebuilds the list. Called once per map sync, before the players are served. */
    public static void collect(MinecraftServer server, ToIntBiFunction<ServerLevel, ServerSubLevel> forcedChunks) {
        ShipPictures.collect(server);
        List<ShipData> found = new ArrayList<>();
        Map<UUID, Vector3d> positions = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null) {
                continue;
            }
            for (ServerSubLevel ship : container.getAllSubLevels()) {
                if (!ship.isRemoved() && !isClaimed(ship)) {
                    found.add(describe(level, ship, positions, forcedChunks));
                }
            }
            for (AbstractContraptionEntity contraption : CreateDecks.loaded(level)) {
                if (!(contraption instanceof CarriageContraptionEntity) && new CreateHull(contraption).ship() == null) {
                    found.add(describe(level, contraption, positions));
                }
            }
        }
        // Not on every change: the pistons of a machine come and go all the time.
        if (!found.isEmpty() && ships.isEmpty()) {
            LOGGER.info("[shipMap] {} contraptions without a claim block sent to the map", found.size());
        }
        previousPositions = positions;
        ships = found;
    }

    /** The claimed ships the player may see, followed by every unclaimed one. Their drawings go to the player too. */
    public static List<ShipData> appendTo(List<ShipData> claimed, ServerPlayer player) {
        List<ShipData> all = new ArrayList<>(claimed);
        all.addAll(ships);
        ShipPictures.send(player, all.stream().map(ShipData::subLevelId).toList());
        return all;
    }

    public static void reset() {
        previousPositions = new HashMap<>();
        ships = List.of();
        ShipPictures.reset();
    }

    private static boolean isClaimed(ServerSubLevel ship) {
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            for (BlockEntity blockEntity : holder.getChunk().getBlockEntities().values()) {
                if (blockEntity instanceof ContraptionClaimBlockEntity claim && claim.getOwnerUUID() != null) {
                    return true;
                }
            }
        }
        return false;
    }

    private static ShipData describe(ServerLevel level, ServerSubLevel ship, Map<UUID, Vector3d> positions,
            ToIntBiFunction<ServerLevel, ServerSubLevel> forcedChunks) {
        UUID id = ship.getUniqueId();
        Vector3d position = new Vector3d(ship.logicalPose().position());
        double speed = speedOf(id, position, positions);
        float heading = headingOf(ship.logicalPose());
        return new ShipData(id, level.dimension().location(), nameOf(ship), "",
                position.x, position.y, position.z, heading, speed,
                ship.getPlot().getLoadedChunks().size(), forcedChunks.applyAsInt(level, ship),
                ContraptionForceLoadManager.isPhysicsForceLoaded(id),
                level.hasChunk(Mth.floor(position.x) >> 4, Mth.floor(position.z) >> 4));
    }

    private static ShipData describe(ServerLevel level, AbstractContraptionEntity contraption, Map<UUID, Vector3d> positions) {
        UUID id = contraption.getUUID();
        // Not the middle of the bounding box: Create makes it wide enough for a whole turn, so the middle is the bearing.
        Vector3d middle = ShipPictures.middleOf(id);
        Vector3d center = middle != null ? middle : JOMLConversion.toJOML(contraption.getBoundingBox().getCenter());
        boolean kept = SkyboundConfig.CONTRAPTION_CHUNK_LOADER_ENABLED.get();
        return new ShipData(id, level.dimension().location(), UNNAMED, "", center.x, center.y, center.z,
                headingOf(new CreateHull(contraption).pose()), speedOf(id, center, positions),
                1, kept ? 1 : 0, kept, true);
    }

    private static double speedOf(UUID id, Vector3d position, Map<UUID, Vector3d> positions) {
        positions.put(id, position);
        Vector3d previous = previousPositions.get(id);
        return previous == null ? 0.0 : previous.distance(position) / SYNC_SECONDS;
    }

    private static float headingOf(Pose3dc pose) {
        Vector3d forward = pose.orientation().transform(new Vector3d(0.0, 0.0, -1.0));
        return (float) Math.toDegrees(Math.atan2(forward.x, -forward.z));
    }

    private static String nameOf(ServerSubLevel ship) {
        String name = ship.getName();
        if (name == null || name.isBlank()) {
            return UNNAMED;
        }
        return name.length() > NAME_LIMIT ? name.substring(0, NAME_LIMIT) : name;
    }
}
