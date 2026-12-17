package com.pipinha.cityspacing;

import com.mojang.logging.LogUtils;
import mcjty.lostcities.config.LostCityProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rare, spaced Lost Cities cities for the pack's profile (world style sunlit:towns, normal landscape).
 * The world is split into a grid of cells; each cell holds at most one city center, placed inside a
 * jitter window that keeps any two centers at least the minimum distance apart. The cell at world 0,0
 * always holds a city near the origin. Only worlds created with this mod installed use the rule: the
 * decision is stored in the world (data/pipinha_cityspacing.properties) so older saves keep their cities.
 */
@Mod("pipinha_cityspacing")
public class CitySpacing {
    public static final Logger LOG = LogUtils.getLogger();
    private static final String WORLD_STYLE = "sunlit:towns";
    private static final String MARKER = "data/pipinha_cityspacing.properties";
    private static final int MAX_LOGGED_CELLS = 256;

    // null while no world is loaded (Lost Cities preview on the create world screen): rule applies.
    private static volatile Boolean worldEnabled;
    private static volatile int minGapBlocks = 2000;
    private static volatile int jitterBlocks = 800;
    private static volatile double cellChance = 0.75;
    private static final Set<Long> LOGGED_CELLS = ConcurrentHashMap.newKeySet();

    public CitySpacing() {
        loadConfig();
        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, CitySpacing::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, e -> worldEnabled = null);
    }

    /** True when the spacing rule replaces Lost Cities' per-chunk city chance for this profile. */
    public static boolean applies(LostCityProfile profile) {
        Boolean enabled = worldEnabled;
        return (enabled == null || enabled) && profile != null && profile.CITY_CHANCE > 0
                && profile.isDefault() && WORLD_STYLE.equals(profile.getWorldStyle());
    }

    /** Whether the chunk is the city center of its grid cell. */
    public static boolean isCityCenter(long seed, int chunkX, int chunkZ, LostCityProfile profile) {
        // Farthest city chunk from its center: factor (r - d) / r must exceed the threshold, plus one chunk.
        double reach = (1.0 - Math.max(0f, profile.CITY_THRESHOLD)) * profile.CITY_MAXRADIUS + 16.0;
        int minCenterChunks = (int) Math.ceil((minGapBlocks + 2.0 * reach) / 16.0);
        int jitter = Math.max(0, jitterBlocks / 16);
        int cell = minCenterChunks + jitter;
        int half = jitter / 2;
        int cellX = Math.floorDiv(chunkX + half, cell);
        int cellZ = Math.floorDiv(chunkZ + half, cell);
        long hash = mix(seed ^ (cellX * 0x9E3779B97F4A7C15L) ^ (cellZ * 0xC2B2AE3D27D4EB4FL));
        int offX = (int) Math.floorMod(hash, (long) jitter + 1);
        int offZ = (int) Math.floorMod(mix(hash), (long) jitter + 1);
        if (chunkX + half - cellX * cell != offX || chunkZ + half - cellZ * cell != offZ) {
            return false;
        }
        boolean city = (cellX == 0 && cellZ == 0) || (mix(hash ^ 0x5DEECE66DL) >>> 11) * 0x1.0p-53 < cellChance;
        if (city && LOGGED_CELLS.size() < MAX_LOGGED_CELLS && LOGGED_CELLS.add(((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL))) {
            LOG.info("[CitySpacing] city center for cell {},{} at block {},{} (cell {} chunks, min center distance {} chunks)",
                    cellX, cellZ, chunkX * 16, chunkZ * 16, cell, minCenterChunks);
        }
        return city;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        Path marker = server.getWorldPath(LevelResource.ROOT).resolve(MARKER);
        LOGGED_CELLS.clear();
        Properties props = new Properties();
        String source;
        if (Files.isRegularFile(marker)) {
            try (Reader reader = Files.newBufferedReader(marker)) {
                props.load(reader);
            } catch (IOException e) {
                LOG.warn("[CitySpacing] could not read {}, keeping Lost Cities defaults", marker, e);
            }
            source = "marker";
        } else {
            // A world that is not initialized yet is being created now: it gets the rule.
            boolean created = !server.getWorldData().overworldData().isInitialized();
            props.setProperty("enabled", Boolean.toString(created));
            source = created ? "new world" : "world older than the mod";
            try {
                Files.createDirectories(marker.getParent());
                try (Writer writer = Files.newBufferedWriter(marker)) {
                    props.store(writer, "Pipinha's Village: rare spaced Lost Cities cities in this world (true/false)."
                            + " Changing it on a played world cuts cities at the edge of generated chunks.");
                }
            } catch (IOException e) {
                LOG.warn("[CitySpacing] could not write {}", marker, e);
            }
        }
        worldEnabled = Boolean.parseBoolean(props.getProperty("enabled", "false"));
        LOG.info("[CitySpacing] world {}: spacing {} ({}), min gap {} blocks, jitter {} blocks, cell chance {}",
                server.getWorldPath(LevelResource.ROOT).getParent().getFileName(), worldEnabled ? "on" : "off",
                source, minGapBlocks, jitterBlocks, cellChance);
    }

    private static void loadConfig() {
        Path file = FMLPaths.CONFIGDIR.get().resolve("pipinha_cityspacing.properties");
        Properties props = new Properties();
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                props.load(reader);
            } catch (IOException e) {
                LOG.warn("[CitySpacing] could not read {}, using defaults", file, e);
            }
        }
        minGapBlocks = Math.max(0, parseInt(props.getProperty("minGapBlocks"), minGapBlocks));
        jitterBlocks = Math.max(0, parseInt(props.getProperty("jitterBlocks"), jitterBlocks));
        cellChance = Math.min(1.0, Math.max(0.0, parseDouble(props.getProperty("cellCityChance"), cellChance)));
        if (!Files.isRegularFile(file)) {
            try (Writer writer = Files.newBufferedWriter(file)) {
                writer.write("# Pipinha's Village: Lost Cities city spacing (worlds created with this mod only).\n"
                        + "# Minimum gap in blocks between the edges of two cities.\n"
                        + "minGapBlocks=" + minGapBlocks + "\n"
                        + "# Random spread of each city center inside its grid cell, in blocks.\n"
                        + "jitterBlocks=" + jitterBlocks + "\n"
                        + "# Chance that a grid cell holds a city (the cell at world 0,0 always does).\n"
                        + "cellCityChance=" + cellChance + "\n");
            } catch (IOException e) {
                LOG.warn("[CitySpacing] could not write {}", file, e);
            }
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDouble(String value, double fallback) {
        try {
            return value == null ? fallback : Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
