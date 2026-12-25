package com.pipinha.society.season;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModTags;
import sereneseasons.season.SeasonHandler;
import sereneseasons.season.SeasonSavedData;

/**
 * The season plan in use. Serene Seasons has one length for every world, in thirds of a season; here each world keeps
 * its own region and season length, and the mixins make Serene Seasons and the mods that read it follow the plan.
 */
public final class SeasonPlans {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile SeasonPlan current = SeasonPlan.DEFAULT;
    /** Choice made on the create world screen, for the next new world. */
    private static volatile SeasonPlan pending;

    private SeasonPlans() {
    }

    public static SeasonPlan current() {
        return current;
    }

    public static void setCurrent(SeasonPlan plan) {
        current = plan;
        SeasonState.tropicalRegion = plan.region().tropical;
    }

    public static SeasonPlan pending() {
        return pending == null ? SeasonPlan.DEFAULT : pending;
    }

    public static void setPending(SeasonPlan plan) {
        pending = plan;
    }

    /** Days in a year of four seasons. Read by kubejs/server_scripts/playerEvents/dayCounterTick.js. */
    public static int yearDays() {
        return current.days() * (current.region().tropical ? 2 : 4);
    }

    public static boolean isWet(int time) {
        return SeasonMath.isWet(time, current.phaseTicks());
    }

    /** In a tropical region every biome follows rain and dry, except the ones whose climate is fixed. */
    public static boolean convertsToTropical(Holder<?> holder) {
        return holder.value() instanceof Biome biome && biome.getBaseTemperature() >= 0.15F
                && !((Holder<Biome>) holder).is(ModTags.Biomes.BLACKLISTED_BIOMES);
    }

    /** Tropical by its own tag, not by the region. */
    public static boolean isNativeTropical(Holder<Biome> biome) {
        return biome.tags().anyMatch(tag -> tag == ModTags.Biomes.TROPICAL_BIOMES);
    }

    /** Runs before any chunk is prepared, so nothing reads the season with the plan of another world. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        SeasonPlan saved = SeasonPlanData.read(level);
        if (saved != null) {
            setCurrent(saved);
        } else if (level.getGameTime() == 0) {
            setCurrent(pending());
            SeasonPlanData.write(level, current);
        } else {
            // World older than the plan: its date was counted with the Serene Seasons config.
            setCurrent(new SeasonPlan(SeasonRegion.TEMPERATE, ModConfig.seasons.subSeasonDuration * 3));
            change(level, SeasonPlan.DEFAULT);
        }
        pending = null;
        SeasonHandler.prevServerSeasonCycleTicks.put(level.dimension(), SeasonHandler.getSeasonSavedData(level).seasonCycleTicks);
        LOGGER.info("[SeasonPlan] {} with {} days per season", current.region().id, current.days());
    }

    private static void change(ServerLevel level, SeasonPlan plan) {
        SeasonSavedData data = SeasonHandler.getSeasonSavedData(level);
        int day = sereneseasons.season.SeasonTime.ZERO.getDayDuration();
        data.seasonCycleTicks = SeasonMath.rescale(data.seasonCycleTicks, current.seasonTicks(), plan.seasonTicks(), day);
        data.setDirty();
        setCurrent(plan);
        SeasonPlanData.write(level, plan);
    }

    /** Changes the plan of a running world. Server thread only. */
    public static void apply(MinecraftServer server, SeasonPlan plan) {
        ServerLevel level = server.overworld();
        if (plan.equals(current)) {
            return;
        }
        change(level, plan);
        int time = SeasonHandler.getSeasonSavedData(level).seasonCycleTicks;
        SeasonHandler.prevServerSeasonCycleTicks.put(level.dimension(), time);
        PacketDistributor.sendToAllPlayers(SeasonPlanPayload.of(plan));
        SeasonHandler.sendSeasonUpdate(level);
        if (ModList.get().isLoaded("dew_drop_daily_weather")) {
            DewDropWeather.refresh(level);
        }
        if (plan.region().tropical && !isWet(time) && level.isRaining()
                && level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            level.setWeatherParameters(0, Integer.MAX_VALUE, false, false);
        }
        LOGGER.info("[SeasonPlan] changed to {} with {} days per season", plan.region().id, plan.days());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, SeasonPlanPayload.of(current));
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        setCurrent(SeasonPlan.DEFAULT);
    }
}
