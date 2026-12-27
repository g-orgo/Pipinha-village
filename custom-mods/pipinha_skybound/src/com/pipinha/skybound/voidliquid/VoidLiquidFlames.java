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

/** Small blue flames under the last block of a liquid that has the void right below it, for the player close to it. */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class VoidLiquidFlames {
    /** Chunks around the player. One is read per tick, so the whole area takes about two seconds. */
    private static final int RADIUS = 3;
    private static final int SIDE = 2 * RADIUS + 1;
    private static final int MOST_PER_CHUNK = 64;
    /** One flame in this many ticks, at each end. */
    private static final int RARITY = 5;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Long2ObjectOpenHashMap<List<BlockPos>> ENDS = new Long2ObjectOpenHashMap<>();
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
        List<BlockPos> found = level.hasChunk(at.x, at.z) ? find(level, level.getChunk(at.x, at.z)) : List.of();
        if (found.isEmpty()) {
            ENDS.remove(at.toLong());
        } else {
            ENDS.put(at.toLong(), found);
        }
        for (List<BlockPos> ends : ENDS.values()) {
            for (BlockPos end : ends) {
                if (level.random.nextInt(RARITY) == 0) {
                    flame(level, end);
                }
            }
        }
    }

    private static List<BlockPos> find(ClientLevel level, LevelChunk chunk) {
        List<BlockPos> ends = new ArrayList<>();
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
                beyond.set(liquid.getX(), liquid.getY() - 1, liquid.getZ());
                if (level.getBlockState(beyond).isAir() && VoidLiquids.overVoid(level, beyond)) {
                    ends.add(liquid);
                    if (ends.size() >= MOST_PER_CHUNK) {
                        return ends;
                    }
                }
            }
        }
        return ends;
    }

    /** On the bottom face of the liquid, a little outside of it. */
    private static void flame(ClientLevel level, BlockPos liquid) {
        RandomSource random = level.random;
        double x = liquid.getX() + 0.5 + random.nextDouble() * 0.8 - 0.4;
        double y = liquid.getY() - 0.1;
        double z = liquid.getZ() + 0.5 + random.nextDouble() * 0.8 - 0.4;
        level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, random.nextGaussian() * 0.005, -0.01,
                random.nextGaussian() * 0.005);
        if (!logged) {
            logged = true;
            LOGGER.info("[voidliquid] first flame where a liquid ends: {}", liquid);
        }
    }
}
