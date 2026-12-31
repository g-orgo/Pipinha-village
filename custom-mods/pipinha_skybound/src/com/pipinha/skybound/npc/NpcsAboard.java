package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import de.markusbordihn.easynpc.data.objective.ObjectiveDataEntry;
import de.markusbordihn.easynpc.data.objective.ObjectiveType;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import de.markusbordihn.easynpc.entity.easynpc.data.ObjectiveDataCapable;
import com.pipinha.skybound.hull.CreateDecks;
import dev.ryanhcode.sable.Sable;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.slf4j.Logger;

/**
 * Makes every EasyNPC that walks around respect the space of the players aboard, and gives the villagers the habit of
 * visiting the blocks of their trade and their behavior on contraptions, of Sable and of Create. Only loaded when EasyNPC is present.
 */
public final class NpcsAboard {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final Pattern VILLAGER_NAME = Pattern.compile("dialog\\.npc\\.([a-z_]+)\\.name");
    private static final List<ObjectiveType> ROAMING = List.of(
            ObjectiveType.RANDOM_STROLL, ObjectiveType.RANDOM_STROLL_AROUND_HOME, ObjectiveType.MOVE_BACK_TO_HOME);

    private NpcsAboard() {
    }

    public static void init(IEventBus bus) {
        StationSync.init(bus);
        NeoForge.EVENT_BUS.addListener(NpcsAboard::onEntityTick);
    }

    // Checked again and again because EasyNPC rebuilds its goals whenever the objectives of the NPC change.
    private static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof PathfinderMob mob)
                || !(mob instanceof EasyNPC<?> npc)
                || mob.level().isClientSide()) {
            return;
        }
        RideGoal.holdStill(mob);
        DeckWalk.of(mob).tick();
        WorkplaceGoal workplace = findGoal(mob, WorkplaceGoal.class);
        if (workplace != null) {
            workplace.faceWork();
        }
        HelmGoal helm = findGoal(mob, HelmGoal.class);
        Station atWork = workplace == null ? null : workplace.station();
        StationSync.set(mob, helm != null && helm.station() != null ? helm.station() : atWork);
        GiveWayGoal space = findGoal(mob, GiveWayGoal.class);
        if (space != null) {
            // The pilot keeps the helm, wherever it was built.
            space.watch(helm != null && helm.station() != null);
        }
        if (mob.tickCount % CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        String villager = villagerId(mob);
        boolean needsWorkplace = villager != null && workplace == null;
        boolean needsDeck = (Sable.HELPER.getTrackingSubLevel(mob) != null || CreateDecks.isCarried(mob))
                && findGoal(mob, DeckStrollGoal.class) == null;
        if (space != null && !needsWorkplace && !needsDeck) {
            return;
        }
        int roamPriority = roamPriority(npc);
        // An NPC set up to stand still keeps its place.
        if (roamPriority == Integer.MAX_VALUE) {
            return;
        }
        if (space == null) {
            space = new GiveWayGoal(mob);
            mob.goalSelector.addGoal(roamPriority - 4, space);
        }
        if (needsWorkplace) {
            mob.goalSelector.addGoal(roamPriority - 2, new WorkplaceGoal(npc, mob, villager, space));
            if (villager.equals(RideGoal.SHEPHERD)) {
                mob.goalSelector.addGoal(roamPriority - 2, new RideGoal(mob, space));
            }
        }
        if (needsDeck) {
            mob.goalSelector.addGoal(roamPriority - 3, new HelmGoal(mob, space));
            mob.goalSelector.addGoal(roamPriority - 1, new DeckStrollGoal(npc, mob, space));
            LOGGER.info("[npcsAboard] {} is on a contraption, deck behavior added", mob.getName().getString());
        }
    }

    @Nullable
    private static <T extends Goal> T findGoal(PathfinderMob mob, Class<T> type) {
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (type.isInstance(wrapped.getGoal())) {
                return type.cast(wrapped.getGoal());
            }
        }
        return null;
    }

    /** The id in the name the villager presets carry (dialog.npc.ID.name), or null for any other NPC. */
    @Nullable
    static String villagerId(PathfinderMob mob) {
        Component name = mob.getCustomName();
        if (name == null || !(name.getContents() instanceof TranslatableContents contents)) {
            return null;
        }
        Matcher matcher = VILLAGER_NAME.matcher(contents.getKey());
        return matcher.matches() ? matcher.group(1) : null;
    }

    // Read from the objectives: EasyNPC hides the class of the goals inside its OutOfCombatGoal.
    private static int roamPriority(EasyNPC<?> npc) {
        ObjectiveDataCapable<?> objectives = npc.getEasyNPCObjectiveData();
        int priority = Integer.MAX_VALUE;
        if (objectives != null) {
            for (ObjectiveType type : ROAMING) {
                ObjectiveDataEntry entry = objectives.getObjective(type);
                if (entry != null) {
                    priority = Math.min(priority, entry.getPriority());
                }
            }
        }
        return priority;
    }
}
