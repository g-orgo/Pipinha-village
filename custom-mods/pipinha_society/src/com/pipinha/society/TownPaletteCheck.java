package com.pipinha.society;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

// Checks every block state of the Lost Cities palettes (datapack sunlit_towns) with the parser of the
// game: an invalid state makes Lost Cities drop the whole chunk, so it shows up here as "INVALID".
// It runs on its own thread, so the world does not wait for it, and a clean result is kept in
// local/pipinha_cache: the palettes are only read again when one of them, or the mod list, changes.
public final class TownPaletteCheck {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_ERRORS = 30;

    private TownPaletteCheck() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        HolderLookup<Block> blocks = event.getServer().registryAccess().lookupOrThrow(Registries.BLOCK);
        Thread thread = new Thread(() -> run(blocks), "pipinha-town-palettes");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    private static void run(HolderLookup<Block> blocks) {
        try {
            Path game = FMLPaths.GAMEDIR.get();
            Path root = game.resolve("moonlight-global-datapacks/sunlit_towns/data/sunlit/lostcities/palettes");
            Path cache = game.resolve("local/pipinha_cache/town_palettes.txt");
            if (!Files.isDirectory(root)) return;
            List<Path> files = new ArrayList<>();
            String fingerprint = fingerprint(root, files);
            if (Files.exists(cache) && Files.readString(cache).equals(fingerprint)) {
                LOGGER.info("[Sunlit Towns] {} palettes unchanged since the last check", files.size());
                return;
            }
            Set<String> seen = new HashSet<>();
            int bad = 0;
            for (Path file : files) bad += checkFile(blocks, file, seen, bad);
            LOGGER.info("[Sunlit Towns] {} palettes, {} block states checked, {} invalid", files.size(), seen.size(), bad);
            // A result with errors is not kept, so they are logged again on the next world load.
            if (bad == 0) {
                Files.createDirectories(cache.getParent());
                Files.writeString(cache, fingerprint);
            } else {
                Files.deleteIfExists(cache);
            }
        } catch (Exception e) {
            LOGGER.error("[Sunlit Towns] palette check failed", e);
        }
    }

    // Sum of per-file hashes (path, size, modification time), so the order of the walk does not matter.
    private static String fingerprint(Path root, List<Path> files) throws IOException {
        long[] sum = new long[1];
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (file.toString().endsWith(".json")) {
                    files.add(file);
                    long hash = root.relativize(file).toString().hashCode();
                    hash = hash * 1_000_003L + attributes.size();
                    hash = hash * 1_000_003L + attributes.lastModifiedTime().toMillis();
                    sum[0] += hash * 0x9E3779B97F4A7C15L;
                }
                return FileVisitResult.CONTINUE;
            }
        });
        long mods = 0;
        for (var mod : ModList.get().getMods()) mods += (mod.getModId() + "@" + mod.getVersion()).hashCode() * 0x9E3779B97F4A7C15L;
        return files.size() + ":" + Long.toHexString(sum[0]) + ":" + Long.toHexString(mods);
    }

    private static int checkFile(HolderLookup<Block> blocks, Path file, Set<String> seen, int alreadyBad) throws IOException {
        int bad = 0;
        JsonArray palette;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            palette = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("palette");
        }
        for (JsonElement element : palette) {
            JsonObject entry = element.getAsJsonObject();
            List<String> states = new ArrayList<>();
            if (entry.has("block")) states.add(entry.get("block").getAsString());
            if (entry.has("blocks")) {
                for (JsonElement option : entry.getAsJsonArray("blocks")) {
                    states.add(option.getAsJsonObject().get("block").getAsString());
                }
            }
            for (String state : states) {
                if (!seen.add(state)) continue;
                try {
                    BlockStateParser.parseForBlock(blocks, state, false);
                } catch (Exception e) {
                    bad++;
                    if (alreadyBad + bad <= MAX_ERRORS) {
                        LOGGER.error("[Sunlit Towns] INVALID in {}: {} ({})", file.getFileName(), state, e.getMessage());
                    }
                }
            }
        }
        return bad;
    }
}
