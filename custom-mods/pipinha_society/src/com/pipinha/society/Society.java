package com.pipinha.society;

import com.mojang.logging.LogUtils;
import com.pipinha.society.morning.MorningReportPayload;
import com.pipinha.society.morning.SleepUntilMorning;
import com.pipinha.society.morning.client.MorningReportHud;
import com.pipinha.society.memory.NestedJars;
import com.pipinha.society.ram.PerfWatch;
import com.pipinha.society.ram.RamWatch;
import com.pipinha.society.ram.ServerBeat;
import com.pipinha.society.ram.client.FrameClock;
import com.pipinha.society.ram.client.PlayerActivity;
import com.pipinha.society.season.SeasonCommand;
import com.pipinha.society.season.SeasonPlanPayload;
import com.pipinha.society.season.SeasonPlans;
import com.pipinha.society.season.client.SeasonButtons;
import java.nio.file.Path;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

// Registers the "society" mod id so the KubeJS items under that namespace show "Society" as their
// mod name (EMI, JEI, Jade, mod list), as the 1.20.1 society jar did, the hostile spawn guard and
// its chat warnings, the check of the town palettes, the season plan (region and length of the seasons),
// the sleep that lasts until 6:00, the morning report and the memory and speed watches that write to the log.
@Mod("society")
public class Society {

    private static final Logger LOGGER = LogUtils.getLogger();

    public Society(IEventBus modBus) {
        NeoForge.EVENT_BUS.register(HostileSpawnGuard.class);
        NeoForge.EVENT_BUS.register(HostileNotices.class);
        NeoForge.EVENT_BUS.register(TownPaletteCheck.class);
        NeoForge.EVENT_BUS.register(SeasonPlans.class);
        NeoForge.EVENT_BUS.register(SeasonCommand.class);
        NeoForge.EVENT_BUS.register(ServerBeat.class);
        modBus.addListener(SeasonPlanPayload::register);
        modBus.addListener(MorningReportPayload::register);
        if (ModList.get().isLoaded("seamlesssleep")) {
            NeoForge.EVENT_BUS.register(SleepUntilMorning.class);
        }
        if (FMLEnvironment.dist.isClient()) {
            NeoForge.EVENT_BUS.register(SeasonButtons.class);
            NeoForge.EVENT_BUS.register(MorningReportHud.class);
            modBus.addListener(MorningReportHud::registerLayer);
            NeoForge.EVENT_BUS.register(PlayerActivity.class);
            NeoForge.EVENT_BUS.register(FrameClock.class);
            RamWatch.activity = PlayerActivity::summary;
        }
        new RamWatch(Path.of("/proc")).start();
        new PerfWatch().start();
        Thread nestedJars = new Thread(Society::moveNestedJars, "nestedJars");
        nestedJars.setDaemon(true);
        nestedJars.start();
    }

    private static void moveNestedJars() {
        try {
            var moved = NestedJars.moveToDisk(FMLPaths.GAMEDIR.get().resolve(".cache/pipinha_nested_jars"));
            LOGGER.info("[memFix] nested jars: {} copies in memory ({} MB) now read from {} files on disk",
                    moved.channels(), moved.bytes() >> 20, moved.files());
        } catch (Throwable e) {
            LOGGER.warn("[memFix] nested jars stay in memory", e);
        }
    }
}
