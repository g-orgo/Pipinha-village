package com.pipinha.skybound.voidliquid;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.voidfog.VoidFog;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

/** Small blue flames where a liquid ends at the void, for the player close to it. */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class VoidLiquidFlames {
    /** Chunks around the player. One is read per tick, so the whole area takes about two seconds. */
    private static final int RADIUS = 3;
    private static final int SIDE = 2 * RADIUS + 1;
    private static final int MOST_PER_CHUNK = 64;
    /** One flame in this many ticks, at each end. */
    private static final int RARITY = 5;
    private static final Direction[] WAYS =
            {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Long2ObjectOpenHashMap<List<End>> ENDS = new Long2ObjectOpenHashMap<>();
    private static ClientLevel known;
    private static int next;
    private static boolean logged;

    private VoidLiquidFlames() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != known) {
            known = level;
            ENDS.clear();
        }
        if (level == null || minecraft.isPaused() || !VoidFog.inVoidWorld()) {
            return;
        }
        ChunkPos center = new ChunkPos(minecraft.gameRenderer.getMainCamera().getBlockPosition());
        next = (next + 1) % (SIDE * SIDE);
        ChunkPos at = new ChunkPos(center.x + next % SIDE - RADIUS, center.z + next / SIDE - RADIUS);
        if (next == 0) {
            ENDS.keySet().removeIf(chunk -> center.getChessboardDistance(new ChunkPos(chunk)) > RADIUS);
        }
        List<End> found = level.hasChunk(at.x, at.z) ? find(level, level.getChunk(at.x, at.z)) : List.of();
        if (found.isEmpty()) {
            ENDS.remove(at.toLong());
        } else {
            ENDS.put(at.toLong(), found);
        }
        for (List<End> ends : ENDS.values()) {
            for (End end : ends) {
                if (level.random.nextInt(RARITY) == 0) {
                    flame(level, end);
                }
            }
        }
    }

    private static List<End> find(ClientLevel level, LevelChunk chunk) {
        List<End> ends = new ArrayList<>();
        BlockPos.MutableBlockPos beyond = new BlockPos.MutableBlockPos();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            LevelChunkSection section = chunk.getSection(i);
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.getBlock() instanceof LiquidBlock)) {
                continue;
            }
            int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            for (int index = 0; index < 4096; index++) {
                if (!(section.getBlockState(index & 15, index >> 8, index >> 4 & 15).getBlock() instanceof LiquidBlock)) {
                    continue;
                }
                BlockPos liquid = new BlockPos(chunk.getPos().getMinBlockX() + (index & 15), bottom + (index >> 8),
                        chunk.getPos().getMinBlockZ() + (index >> 4 & 15));
                for (Direction way : WAYS) {
                    beyond.setWithOffset(liquid, way);
                    if (level.getBlockState(beyond).isAir() && level.hasChunkAt(beyond)
                            && VoidLiquids.overVoid(level, beyond)) {
                        ends.add(new End(liquid, way));
                        if (ends.size() >= MOST_PER_CHUNK) {
                            return ends;
                        }
                    }
                }
            }
        }
        return ends;
    }

    /** On the face of the liquid that looks at the void, a little outside of it. */
    private static void flame(ClientLevel level, End end) {
        RandomSource random = level.random;
        Direction way = end.way;
        double x = end.liquid.getX() + 0.5 + way.getStepX() * 0.6;
        double y = end.liquid.getY() + 0.4 + way.getStepY() * 0.5;
        double z = end.liquid.getZ() + 0.5 + way.getStepZ() * 0.6;
        x += way.getStepX() == 0 ? random.nextDouble() * 0.8 - 0.4 : 0.0;
        y += way.getStepY() == 0 ? random.nextDouble() * 0.7 - 0.35 : 0.0;
        z += way.getStepZ() == 0 ? random.nextDouble() * 0.8 - 0.4 : 0.0;
        level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, random.nextGaussian() * 0.005, -0.01,
                random.nextGaussian() * 0.005);
        if (!logged) {
            logged = true;
            LOGGER.info("[voidliquid] first flame where a liquid ends: {} {}", end.liquid, way);
        }
    }

    private record End(BlockPos liquid, Direction way) {
    }
}
