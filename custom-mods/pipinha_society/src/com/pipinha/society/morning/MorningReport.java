package com.pipinha.society.morning;

import com.mojang.logging.LogUtils;
import com.pipinha.society.season.SeasonText;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import sereneseasons.api.season.SeasonHelper;

/** What the player sees after the shipping bins sell: earnings and days to the next season, then, in the morning, a friendship tip. */
public final class MorningReport {

    private static final Logger LOGGER = LogUtils.getLogger();

    private MorningReport() {
    }

    /** Called by kubejs/startup_scripts/morningReport.js. Both texts are component JSON; an empty tip shows only the earnings. */
    public static void send(ServerPlayer player, String earningsJson, String tipJson) {
        HolderLookup.Provider registries = player.registryAccess();
        ServerLevel overworld = player.server.overworld();
        boolean tropical = player.level().dimension() == Level.OVERWORLD
                && SeasonHelper.usesTropicalSeasons(overworld.getBiome(player.blockPosition()));
        Component season = SeasonText.untilNext(overworld, tropical);
        PacketDistributor.sendToPlayer(player, new MorningReportPayload(
                Component.Serializer.fromJson(earningsJson, registries), season,
                tipJson.isEmpty() ? Component.empty() : Component.Serializer.fromJson(tipJson, registries)));
        LOGGER.info("[MorningReport] sent to {} at day tick {}", player.getScoreboardName(), overworld.getDayTime() % 24000L);
    }
}
