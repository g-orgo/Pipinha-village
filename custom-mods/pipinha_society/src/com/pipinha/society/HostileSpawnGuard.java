package com.pipinha.society;

import com.mojang.logging.LogUtils;
import dev.latvian.mods.kubejs.core.WithPersistentData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * With "no hostile spawns" on, there is no hostile mob in the world. None: the owner asked for zero exceptions, so
 * bosses, raids, spawn eggs, commands, named, leashed, tamed and persistent mobs are all removed too. Do not add
 * exceptions here without being asked.
 *
 * The option is the KubeJS persistent data key written by kubejs/startup_scripts/hostileSpawnToggle.js, which also
 * owns the buttons. Hostile mobs are stopped at the spawn event and when entering the world (new or loaded), and a
 * sweep every 5 seconds removes any that is still loaded. Mobs that are not hostile by type (animals) cannot attack
 * a player who did not hit them first.
 */
public final class HostileSpawnGuard {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String KEY = "sunlitHostileSpawnsOff";
    private static final int SWEEP_TICKS = 100;
    /** One log line per barrier and mob. */
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    private HostileSpawnGuard() {
    }

    public static boolean isOff(MinecraftServer server) {
        return server != null && ((WithPersistentData) (Object) server).kjs$getPersistentData().getBoolean(KEY);
    }

    /** Hostile = MONSTER category or Enemy, vanilla or modded. No exceptions, see the class comment. */
    private static boolean isHostile(Entity entity) {
        return entity instanceof Enemy || isHostileType(entity.getType());
    }

    private static boolean isHostileType(EntityType<?> type) {
        return type.getCategory() == MobCategory.MONSTER;
    }

    /** Removes every loaded hostile mob. Also called by the toggle. Returns how many were removed. */
    public static int clear(MinecraftServer server) {
        List<Entity> doomed = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity != null && isHostile(entity)) {
                    doomed.add(entity);
                }
            }
        }
        for (Entity entity : doomed) {
            log("sweep", entity);
            entity.discard();
        }
        return doomed.size();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % SWEEP_TICKS == 0 && isOff(server)) {
            clear(server);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        Mob mob = event.getEntity();
        if (isHostile(mob) && isOff(mob.getServer())) {
            event.setSpawnCancelled(true);
            log("spawn " + event.getSpawnType(), mob);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isHostile(event.getEntity()) && isOff(level.getServer())) {
            event.setCanceled(true);
            log(event.loadedFromDisk() ? "load" : "join", event.getEntity());
        }
    }

    /** A villager or pig hit by lightning stays as it is, or it would vanish along with the blocked hostile mob. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onConversion(LivingConversionEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide() && isHostileType(event.getOutcome()) && isOff(entity.getServer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player player && stopAttack("target", event.getEntity(), player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && stopAttack("hurt", event.getSource().getEntity(), player)) {
            event.setCanceled(true);
        }
    }

    /** True when the attack must not happen. A hostile attacker is removed as well. */
    private static boolean stopAttack(String barrier, Entity attacker, Player player) {
        if (attacker instanceof EnderDragonPart part) {
            attacker = part.parentMob;
        }
        if (attacker == null || attacker.level().isClientSide() || !isOff(attacker.getServer())) {
            return false;
        }
        if (isHostile(attacker)) {
            log(barrier, attacker);
            attacker.discard();
            return true;
        }
        // Wolves, bees and the like (NeutralMob) only attack when provoked; the others must have been hit first.
        if (attacker instanceof Mob mob && !(mob instanceof NeutralMob) && mob.getLastHurtByMob() != player) {
            log(barrier + " (animal, attack stopped)", mob);
            return true;
        }
        return false;
    }

    private static void log(String barrier, Entity entity) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        if (LOGGED.add(barrier + "/" + id)) {
            LOGGER.info("[HostileGuard] {}: {} at {} (first occurrence)", barrier, id, entity.blockPosition());
        }
    }
}
