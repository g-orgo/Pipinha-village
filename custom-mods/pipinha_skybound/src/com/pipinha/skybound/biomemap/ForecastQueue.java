package com.pipinha.skybound.biomemap;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/** Answers the map requests on one low priority thread, a tile of each player at a time. */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
final class ForecastQueue {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Blocks from the origin where the world ends. */
    private static final long WORLD_END = 30_000_000L;
    private static final Map<UUID, Job> JOBS = new ConcurrentHashMap<>();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Pipinha biome map");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    /** Only the worker uses these. */
    private static boolean firstLogged;
    private static boolean failureLogged;

    private ForecastQueue() {
    }

    private record Job(ServerPlayer player, ServerLevel level, int step, Deque<Long> tiles) {
    }

    static void request(ServerPlayer player, BiomeMapNetwork.Request request) {
        ServerLevel level = player.server.getLevel(request.dimension());
        int step = request.step();
        if (level == null || step < BiomeForecast.MIN_STEP || step > BiomeForecast.MAX_STEP
                || Integer.bitCount(step) != 1) {
            return;
        }
        Deque<Long> tiles = new ArrayDeque<>();
        long size = (long) step * BiomeForecast.CELLS;
        for (long tile : request.tiles()) {
            if (Math.abs(BiomeMapNetwork.tileX(tile) * size) <= WORLD_END
                    && Math.abs(BiomeMapNetwork.tileZ(tile) * size) <= WORLD_END) {
                tiles.add(tile);
            }
        }
        // A job already waiting has its turn on the worker, so only a new one asks for it.
        if (JOBS.put(player.getUUID(), new Job(player, level, step, tiles)) == null) {
            WORKER.execute(() -> work(player.getUUID()));
        }
    }

    private static void work(UUID id) {
        Job job = JOBS.get(id);
        if (job == null) {
            return;
        }
        Long tile = job.player.hasDisconnected() ? null : job.tiles.poll();
        if (tile == null) {
            // A newer job may have come meanwhile: it stays and keeps the turn.
            if (!JOBS.remove(id, job)) {
                WORKER.execute(() -> work(id));
            }
            return;
        }
        try {
            answer(job, tile);
        } catch (RuntimeException e) {
            if (!failureLogged) {
                failureLogged = true;
                LOGGER.error("[biomeMap] forecast failed in {}", job.level.dimension().location(), e);
            }
        }
        WORKER.execute(() -> work(id));
    }

    private static void answer(Job job, long key) {
        long start = System.nanoTime();
        BiomeForecast.Tile tile = BiomeForecast.tile(job.level, job.step, BiomeMapNetwork.tileX(key),
                BiomeMapNetwork.tileZ(key));
        if (!firstLogged) {
            firstLogged = true;
            LOGGER.info("[biomeMap] first tile of {}: step {}, {} biomes, {} ms", job.level.dimension().location(),
                    job.step, tile.palette().size(), (System.nanoTime() - start) / 1_000_000L);
        }
        PacketDistributor.sendToPlayer(job.player, new BiomeMapNetwork.Reply(job.level.dimension(), job.step, key,
                tile.palette(), tile.cells()));
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        JOBS.clear();
    }
}
