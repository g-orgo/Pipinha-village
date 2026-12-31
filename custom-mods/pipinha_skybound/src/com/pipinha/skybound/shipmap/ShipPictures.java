package com.pipinha.skybound.shipmap;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.CreateHull;
import com.pipinha.skybound.shipmap.ShipMapNetwork.Part;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import javax.annotation.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.slf4j.Logger;

/**
 * The drawings of the contraptions on the map, on the server, which has the blocks of the ones far from the player.
 * A picture is made once and made again only after a block changed; each player gets it once.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class ShipPictures {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long CHECK_MILLIS = 1000L;
    /** While somebody builds, the pictures take at most this part of the time: 1 in 100. */
    private static final long REST = 100L;

    private static final class Album {
        private final Map<Direction, ShipPicture> pictures = new EnumMap<>(Direction.class);
        /** The sides seen so far. One without a picture has nothing to show. */
        private final Set<Direction> sides = EnumSet.noneOf(Direction.class);
        private long version;
        private long nextCheck;
        private Direction side = Direction.UP;
    }

    private static Map<UUID, Album> albums = new HashMap<>();
    private static Map<UUID, List<Part>> partsByShip = new HashMap<>();
    /** By player, then by part. */
    private static final Map<UUID, Map<UUID, Map<Direction, ShipPicture>>> SENT = new HashMap<>();

    private ShipPictures() {
    }

    /** Called once per map sync, before the players are served. */
    static void collect(MinecraftServer server) {
        Map<UUID, Album> kept = new HashMap<>();
        Map<UUID, List<Part>> found = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null) {
                continue;
            }
            for (ServerSubLevel ship : container.getAllSubLevels()) {
                if (!ship.isRemoved()) {
                    UUID id = ship.getUniqueId();
                    Pose3dc pose = ship.logicalPose();
                    look(kept, id, pose, () -> versionOf(ship), visitor -> visit(level, ship, visitor));
                    add(found, new Part(id, id, ShipMapNetwork.NO_ENTITY, new Vector3d(pose.position()),
                            new Vector3d(pose.rotationPoint()), new Quaternionf(pose.orientation())));
                }
            }
            for (AbstractContraptionEntity contraption : CreateDecks.loaded(level)) {
                if (contraption instanceof CarriageContraptionEntity) {
                    continue;
                }
                CreateHull hull = new CreateHull(contraption);
                SubLevel ship = hull.ship();
                UUID id = contraption.getUUID();
                Pose3dc pose = hull.pose();
                BlockPos origin = hull.origin();
                look(kept, id, pose, () -> versionOf(contraption), visitor -> visit(contraption, visitor));
                add(found, new Part(ship == null ? id : ship.getUniqueId(), id, contraption.getId(),
                        new Vector3d(pose.position()),
                        new Vector3d(pose.rotationPoint()).sub(origin.getX(), origin.getY(), origin.getZ()),
                        new Quaternionf(pose.orientation())));
            }
        }
        albums = kept;
        partsByShip = found;
    }

    /** The middle of the blocks of a contraption, in the world, or null when it has no picture. */
    @Nullable
    static Vector3d middleOf(UUID ship) {
        Album album = albums.get(ship);
        ShipPicture picture = album == null ? null : album.pictures.get(album.side);
        if (picture == null) {
            return null;
        }
        for (Part part : partsByShip.getOrDefault(ship, List.of())) {
            if (part.id().equals(ship)) {
                return part.turn().transform(picture.at(picture.width() / 2.0, picture.height() / 2.0).sub(part.pivot()))
                        .add(part.position());
            }
        }
        return null;
    }

    /** Sends where everything is, and the pictures the player does not have yet. */
    static void send(ServerPlayer player, List<UUID> ships) {
        if (!player.connection.hasChannel(ShipMapNetwork.Places.TYPE)) {
            return;
        }
        List<Part> parts = new ArrayList<>();
        Set<UUID> ids = new HashSet<>();
        for (UUID ship : ships) {
            for (Part part : partsByShip.getOrDefault(ship, List.of())) {
                parts.add(part);
                ids.add(part.id());
            }
        }
        Map<UUID, Map<Direction, ShipPicture>> sent = SENT.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        if (parts.isEmpty() && sent.isEmpty()) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new ShipMapNetwork.Places(parts));
        // The client also forgets the pictures of what left the list.
        sent.keySet().retainAll(ids);
        for (Part part : parts) {
            Album album = albums.get(part.id());
            Map<Direction, ShipPicture> known = sent.computeIfAbsent(part.id(), id -> new EnumMap<>(Direction.class));
            for (ShipPicture picture : album.pictures.values()) {
                if (known.put(picture.side(), picture) != picture) {
                    PacketDistributor.sendToPlayer(player, new ShipMapNetwork.Picture(part.id(), picture));
                }
            }
        }
    }

    static void reset() {
        albums = new HashMap<>();
        partsByShip = new HashMap<>();
        SENT.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    private static void add(Map<UUID, List<Part>> parts, Part part) {
        parts.computeIfAbsent(part.ship(), id -> new ArrayList<>()).add(part);
    }

    /** Keeps the album of a contraption up to date with its blocks and with the side that is up. */
    private static void look(Map<UUID, Album> kept, UUID id, Pose3dc pose, LongSupplier version, ShipPainter.Blocks blocks) {
        Album album = albums.getOrDefault(id, new Album());
        kept.put(id, album);
        album.side = sideUp(pose);
        long now = System.currentTimeMillis();
        boolean isNew = album.sides.isEmpty();
        if (now >= album.nextCheck) {
            album.nextCheck = now + CHECK_MILLIS;
            long current = version.getAsLong();
            if (current != album.version) {
                album.version = current;
                album.sides.forEach(side -> paint(album, side, blocks));
            }
        }
        if (album.sides.add(album.side)) {
            paint(album, album.side, blocks);
            ShipPicture picture = album.pictures.get(album.side);
            if (isNew && picture != null) {
                LOGGER.info("[shipMap] drew {}: {}x{}, {} kinds of block, {} bytes, {} ms", id, picture.width(),
                        picture.height(), picture.palette().size(), picture.cells().length, System.currentTimeMillis() - now);
            }
        }
    }

    private static void paint(Album album, Direction side, ShipPainter.Blocks blocks) {
        long start = System.currentTimeMillis();
        ShipPicture picture = ShipPainter.paint(blocks, side);
        if (picture == null) {
            album.pictures.remove(side);
        } else if (!picture.sameAs(album.pictures.get(side))) {
            album.pictures.put(side, picture);
        }
        long end = System.currentTimeMillis();
        album.nextCheck = Math.max(album.nextCheck, end + (end - start) * REST);
    }

    /** The side of the contraption that is most turned to the sky. */
    public static Direction sideUp(Pose3dc pose) {
        Direction best = Direction.UP;
        double highest = -1.0;
        for (Direction side : Direction.values()) {
            double height = pose.orientation().transform(new Vector3d(side.getStepX(), side.getStepY(), side.getStepZ())).y;
            if (height > highest) {
                highest = height;
                best = side;
            }
        }
        return best;
    }

    private static long versionOf(ServerSubLevel ship) {
        long version = 1L;
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            version += 1L + ((BlockChanges) holder).pipinha$blockChanges();
        }
        return version;
    }

    private static long versionOf(AbstractContraptionEntity contraption) {
        long version = 1L;
        for (var block : contraption.getContraption().getBlocks().entrySet()) {
            version += (block.getKey().asLong() + 1L) * System.identityHashCode(block.getValue().state().getBlock());
        }
        return version;
    }

    private static void visit(AbstractContraptionEntity contraption, ShipPainter.Visitor visitor) {
        contraption.getContraption().getBlocks().forEach((pos, info) -> {
            if (!info.state().isAir()) {
                visitor.visit(pos.getX(), pos.getY(), pos.getZ(), info.state());
            }
        });
    }

    private static void visit(ServerLevel level, ServerSubLevel ship, ShipPainter.Visitor visitor) {
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            LevelChunk chunk = holder.getChunk();
            int left = chunk.getPos().getMinBlockX();
            int top = chunk.getPos().getMinBlockZ();
            for (int index = 0; index < chunk.getSectionsCount(); index++) {
                LevelChunkSection section = chunk.getSection(index);
                if (section.hasOnlyAir()) {
                    continue;
                }
                int bottom = level.getSectionYFromSectionIndex(index) << 4;
                for (int cell = 0; cell < 4096; cell++) {
                    BlockState state = section.getBlockState(cell & 15, cell >> 8, cell >> 4 & 15);
                    if (!state.isAir()) {
                        visitor.visit(left + (cell & 15), bottom + (cell >> 8), top + (cell >> 4 & 15), state);
                    }
                }
            }
        }
    }
}
