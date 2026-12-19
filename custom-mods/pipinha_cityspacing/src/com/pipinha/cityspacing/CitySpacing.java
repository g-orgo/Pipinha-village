package com.pipinha.cityspacing;

import com.mojang.logging.LogUtils;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.ChunkHeightmap;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.City;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rare, spaced Lost Cities cities for the pack's profiles (world style sunlit:towns, normal and floating landscape).
 * The world is split into a grid of cells; each cell holds at most one city center, placed inside a
 * jitter window that keeps any two centers at least the minimum distance apart. The cell at world 0,0
 * always holds a city near the origin. In the floating landscape (Ilhas Flutuantes) the center is a point of the
 * window where the whole city fits on an island (IslandCities). Only worlds created with this mod installed use the rule: the
 * decision is stored in the world (data/pipinha_cityspacing.properties) so older saves keep their cities.
 * "enabled" is the rule of the normal landscape; "islands", added on 2026-12-19, the one of the floating landscape:
 * island saves from before it carry enabled=true without "islands" and keep the Lost Cities roll.
 */
@Mod("pipinha_cityspacing")
public class CitySpacing {
    public static final Logger LOG = LogUtils.getLogger();
    private static final String WORLD_STYLE = "sunlit:towns";
    private static final String MARKER = "data/pipinha_cityspacing.properties";
    private static final int MAX_LOGGED_CELLS = 256;

    // null while no world is loaded (Lost Cities preview on the create world screen): rule applies.
    private static volatile Boolean worldEnabled;
    private static volatile Boolean islandsEnabled;
    private static volatile int minGapBlocks = 2000;
    private static volatile int jitterBlocks = 800;
    private static volatile int islandCellBlocks = 3200;
    private static volatile double cellChance = 0.75;
    /** City center of each island cell already resolved; NO_CENTER when no city fits in the cell. */
    private static final Map<IslandCell, CompletableFuture<Long>> ISLAND_CENTERS = new ConcurrentHashMap<>();
    private static final long NO_CENTER = Long.MIN_VALUE;

    private record IslandCell(ResourceKey<Level> dimension, int x, int z) {
    }

    private static final Set<Long> LOGGED_CELLS = ConcurrentHashMap.newKeySet();

    public CitySpacing() {
        loadConfig();
        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, CitySpacing::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, e -> {
            worldEnabled = null;
            islandsEnabled = null;
            ISLAND_CENTERS.clear();
        });
    }

    /** True when the spacing rule replaces Lost Cities' per-chunk city chance for this profile. */
    public static boolean applies(LostCityProfile profile) {
        if (profile == null || profile.CITY_CHANCE <= 0 || !WORLD_STYLE.equals(profile.getWorldStyle())) {
            return false;
        }
        Boolean enabled = profile.isFloating() ? islandsEnabled : worldEnabled;
        return (enabled == null || enabled) && (profile.isDefault() || profile.isFloating());
    }

    /** Whether the chunk is the city center of its grid cell, in the normal landscape. */
    public static boolean isCityCenter(long seed, int chunkX, int chunkZ, LostCityProfile profile) {
        CityGrid grid = CityGrid.of(minGapBlocks, jitterBlocks, 0, profile.CITY_MAXRADIUS, profile.CITY_THRESHOLD);
        int cellX = grid.cellOf(chunkX);
        int cellZ = grid.cellOf(chunkZ);
        long hash = CityGrid.hash(seed, cellX, cellZ);
        int offX = (int) Math.floorMod(hash, (long) grid.jitter() + 1);
        int offZ = (int) Math.floorMod(CityGrid.mix(hash), (long) grid.jitter() + 1);
        if (chunkX - grid.windowStart(cellX) != offX || chunkZ - grid.windowStart(cellZ) != offZ) {
            return false;
        }
        boolean city = CityGrid.hasCity(hash, cellX, cellZ, cellChance);
        if (city && LOGGED_CELLS.size() < MAX_LOGGED_CELLS && LOGGED_CELLS.add(((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL))) {
            LOG.info("[CitySpacing] city center for cell {},{} at block {},{} (cell {} chunks, min center distance {} chunks)",
                    cellX, cellZ, chunkX * 16, chunkZ * 16, grid.cell(), grid.minCenter());
        }
        return city;
    }

    /** Whether the chunk is the city center of its grid cell, in the floating landscape. */
    public static boolean isIslandCityCenter(ChunkCoord coord, IDimensionInfo provider) {
        LostCityProfile profile = provider.getProfile();
        CityGrid grid = CityGrid.of(minGapBlocks, jitterBlocks, islandCellBlocks, profile.CITY_MAXRADIUS, profile.CITY_THRESHOLD);
        int cellX = grid.cellOf(coord.chunkX());
        int cellZ = grid.cellOf(coord.chunkZ());
        if (coord.chunkX() - grid.windowStart(cellX) > grid.jitter() || coord.chunkZ() - grid.windowStart(cellZ) > grid.jitter()) {
            return false;
        }
        long hash = CityGrid.hash(provider.getSeed(), cellX, cellZ);
        if (!CityGrid.hasCity(hash, cellX, cellZ, cellChance)) {
            return false;
        }
        if (provider.getWorld() == null) {
            // Preview of the create world screen: no terrain to look at, any fixed point of the window will do.
            return coord.chunkX() == grid.windowStart(cellX) + (int) Math.floorMod(hash, (long) grid.jitter() + 1)
                    && coord.chunkZ() == grid.windowStart(cellZ) + (int) Math.floorMod(CityGrid.mix(hash), (long) grid.jitter() + 1);
        }
        long center = islandCenter(new IslandCell(provider.getType(), cellX, cellZ), provider, grid, hash);
        return center != NO_CENTER && center == ChunkPos.asLong(coord.chunkX(), coord.chunkZ());
    }

    /**
     * The first thread that meets a cell chooses its center and the others wait for it, as Lost Cities does with its
     * height samples. The choice only reads heights, which never ask for a city center, so nobody waits in a circle.
     */
    private static long islandCenter(IslandCell cell, IDimensionInfo provider, CityGrid grid, long hash) {
        CompletableFuture<Long> known = ISLAND_CENTERS.get(cell);
        if (known != null) {
            return known.join();
        }
        CompletableFuture<Long> created = new CompletableFuture<>();
        known = ISLAND_CENTERS.putIfAbsent(cell, created);
        if (known != null) {
            return known.join();
        }
        try {
            created.complete(chooseIslandCenter(provider, grid, cell.x(), cell.z(), hash));
        } catch (Throwable e) {
            ISLAND_CENTERS.remove(cell, created);
            created.completeExceptionally(e);
            throw e;
        }
        return created.join();
    }

    private static long chooseIslandCenter(IDimensionInfo provider, CityGrid grid, int cellX, int cellZ, long hash) {
        long started = System.nanoTime();
        LostCityProfile profile = provider.getProfile();
        IslandCities.Terrain terrain = new IslandCities.Terrain() {
            private final Map<Long, Boolean> land = new HashMap<>();

            @Override
            public boolean buildable(int chunkX, int chunkZ) {
                int height = provider.getHeightmap(chunkX, chunkZ).getHeight();
                return height > 0 && height >= profile.CITY_MINHEIGHT && height <= profile.CITY_MAXHEIGHT;
            }

            @Override
            public boolean onLand(int chunkX, int chunkZ) {
                return land.computeIfAbsent(ChunkPos.asLong(chunkX, chunkZ), key -> {
                    WorldGenLevel world = provider.getWorld();
                    ChunkHeightmap corners = new ChunkHeightmap(provider.getHeightmap(chunkX, chunkZ));
                    corners.calculateAccurateHeight(world, chunkX, chunkZ);
                    return corners.getMinHeight() > world.getMinBuildHeight();
                });
            }

            @Override
            public float radius(int chunkX, int chunkZ) {
                return City.getCityRadius(new ChunkCoord(provider.getType(), chunkX, chunkZ), provider);
            }
        };
        IslandCities.Site site = IslandCities.choose(terrain, hash, grid.windowStart(cellX), grid.windowStart(cellZ),
                grid.jitter() + 1, profile.CITY_THRESHOLD);
        long ms = (System.nanoTime() - started) / 1_000_000;
        if (site == null) {
            LOG.info("[CitySpacing] island cell {},{}: no island where a city fits ({} ms)", cellX, cellZ, ms);
            return NO_CENTER;
        }
        LOG.info("[CitySpacing] island city center for cell {},{} at block {},{}: {} of {} chunks on land, {} points tried, {} ms",
                cellX, cellZ, site.chunkX() * 16, site.chunkZ() * 16, site.cityChunks(), site.circleChunks(), site.tried(), ms);
        return ChunkPos.asLong(site.chunkX(), site.chunkZ());
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        Path marker = server.getWorldPath(LevelResource.ROOT).resolve(MARKER);
        LOGGED_CELLS.clear();
        ISLAND_CENTERS.clear();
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
            props.setProperty("islands", Boolean.toString(created));
            source = created ? "new world" : "world older than the mod";
            try {
                Files.createDirectories(marker.getParent());
                try (Writer writer = Files.newBufferedWriter(marker)) {
                    props.store(writer, "Pipinha's Village: rare spaced Lost Cities cities in this world (true/false):"
                            + " enabled = normal world, islands = Ilhas Flutuantes."
                            + " Changing it on a played world cuts cities at the edge of generated chunks.");
                }
            } catch (IOException e) {
                LOG.warn("[CitySpacing] could not write {}", marker, e);
            }
        }
        worldEnabled = Boolean.parseBoolean(props.getProperty("enabled", "false"));
        islandsEnabled = Boolean.parseBoolean(props.getProperty("islands", "false"));
        LOG.info("[CitySpacing] world {}: spacing {}, on islands {} ({}), min gap {} blocks, jitter {} blocks, cell chance {}",
                server.getWorldPath(LevelResource.ROOT).getParent().getFileName(), worldEnabled ? "on" : "off", islandsEnabled ? "on" : "off",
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
        islandCellBlocks = Math.max(0, parseInt(props.getProperty("islandCellBlocks"), islandCellBlocks));
        cellChance = Math.min(1.0, Math.max(0.0, parseDouble(props.getProperty("cellCityChance"), cellChance)));
        if (!Files.isRegularFile(file)) {
            try (Writer writer = Files.newBufferedWriter(file)) {
                writer.write("# Pipinha's Village: Lost Cities city spacing (worlds created with this mod only).\n"
                        + "# Minimum gap in blocks between the edges of two cities.\n"
                        + "minGapBlocks=" + minGapBlocks + "\n"
                        + "# Random spread of each city center inside its grid cell, in blocks.\n"
                        + "jitterBlocks=" + jitterBlocks + "\n"
                        + "# Smallest grid cell of the Ilhas Flutuantes worlds, in blocks (their cities are smaller).\n"
                        + "islandCellBlocks=" + islandCellBlocks + "\n"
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
