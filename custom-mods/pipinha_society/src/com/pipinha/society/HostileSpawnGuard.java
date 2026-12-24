package com.pipinha.society;

import com.mojang.logging.LogUtils;
import dev.latvian.mods.kubejs.core.WithPersistentData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps hostile mobs out of worlds with "no hostile spawns" on. The option is the KubeJS persistent data key written
 * by kubejs/startup_scripts/hostileSpawnToggle.js, which also owns the buttons. Four barriers, each one covering what
 * slips past the previous: the spawn event, entering the world (new or loaded), targeting a player, hurting a player.
 */
public final class HostileSpawnGuard {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String KEY = "sunlitHostileSpawnsOff";
    private static final TagKey<EntityType<?>> BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));
    /** One log line per barrier, mob and spawn type. */
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    private HostileSpawnGuard() {
    }

    public static boolean isOff(MinecraftServer server) {
        return server != null && ((WithPersistentData) (Object) server).kjs$getPersistentData().getBoolean(KEY);
    }

    /** Called by the toggle when hostile spawns are turned off. Returns how many mobs were removed. */
    public static int clear(MinecraftServer server) {
        List<Entity> doomed = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Mob mob && blocked(mob, false, mob.getSpawnType())) {
                    doomed.add(mob);
                }
            }
        }
        doomed.forEach(Entity::discard);
        return doomed.size();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        Mob mob = event.getEntity();
        if (isOff(mob.getServer()) && blocked(mob, true, event.getSpawnType())) {
            event.setSpawnCancelled(true);
            log("spawn", mob, event.getSpawnType());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        if (isOff(level.getServer()) && blocked(mob, !event.loadedFromDisk(), mob.getSpawnType())) {
            event.setCanceled(true);
            log(event.loadedFromDisk() ? "load" : "join", mob, mob.getSpawnType());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player && event.getEntity() instanceof Mob mob
                && removeAttacker("target", mob)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getSource().getEntity() instanceof Mob mob)) {
            return;
        }
        if (removeAttacker("hurt", mob)) {
            event.setCanceled(true);
        } else if (!mob.level().isClientSide() && isOff(mob.getServer())) {
            log("allowed attacker", mob, mob.getSpawnType());
        }
    }

    private static boolean removeAttacker(String barrier, Mob mob) {
        if (mob.level().isClientSide() || !isOff(mob.getServer()) || !blocked(mob, false, mob.getSpawnType())) {
            return false;
        }
        log(barrier, mob, mob.getSpawnType());
        mob.discard();
        return true;
    }

    private static boolean blocked(Mob mob, boolean fresh, MobSpawnType spawnType) {
        boolean monster = mob.getType().getCategory() == MobCategory.MONSTER;
        boolean enemy = mob instanceof Enemy;
        if (!monster && !enemy) {
            return false;
        }
        return HostileRule.blocked(new HostileRule.Facts(
                BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString(),
                monster,
                enemy,
                mob.getType() == EntityType.WITHER || mob.getType() == EntityType.ENDER_DRAGON || mob.getType().is(BOSSES),
                mob.hasCustomName(),
                mob.isLeashed(),
                mob instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null,
                mob instanceof Raider raider && raider.getCurrentRaid() != null,
                mob instanceof ZombieVillager villager && villager.isConverting(),
                mob.hasPassenger(passenger -> passenger instanceof Player),
                mob.isPersistenceRequired(),
                fresh,
                spawnType == null ? null : spawnType.name()));
    }

    private static void log(String barrier, Mob mob, MobSpawnType spawnType) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        if (LOGGED.add(barrier + "/" + id + "/" + spawnType)) {
            LOGGER.info("[HostileGuard] {}: {} spawnType={} persistent={} at {} (first occurrence)",
                    barrier, id, spawnType, mob.isPersistenceRequired(), mob.blockPosition());
        }
    }
}
