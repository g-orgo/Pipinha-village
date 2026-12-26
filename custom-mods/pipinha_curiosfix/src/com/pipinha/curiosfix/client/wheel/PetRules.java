package com.pipinha.curiosfix.client.wheel;

import com.evandev.redomesticate.util.TameableUtils;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Which mobs the pet wheel works on, what the crosshair is on, and raw key state. */
final class PetRules {

    /** Blocks from the eyes, for opening the wheel and for aiming an attack. */
    static final double RANGE = 15D;

    private static final TagKey<EntityType<?>> COMMAND_WHITELIST = tag("redomesticate", "command_whitelist");
    private static final TagKey<EntityType<?>> MODE_EXCLUDE = tag("society", "pet_mode_exclude");

    private PetRules() {
    }

    private static TagKey<EntityType<?>> tag(String namespace, String path) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    /**
     * Same rule as global.isModePetOf in kubejs/startup_scripts/forgeEvents/petModeWheel.js, which the
     * server checks again: change both together. Horses and the orchestra musicians have no wheel.
     */
    static boolean isOwnPet(LocalPlayer player, Entity entity) {
        if (!(entity instanceof LivingEntity) || entity instanceof AbstractHorse || !TameableUtils.isTamed(entity)
                || entity.isPassenger() || entity.isVehicle()) {
            return false;
        }
        boolean excluded = entity.getType().is(MODE_EXCLUDE);
        boolean tamable = entity instanceof TamableAnimal;
        boolean commandPet = entity.getType().is(COMMAND_WHITELIST) || (excluded && !tamable);
        return (commandPet || (tamable && !excluded))
                && player.getUUID().equals(TameableUtils.getOwnerUUIDOf(entity));
    }

    /** Only wild mobs may be attacked; the residents of the towns are left out. The server checks again. */
    static boolean isAttackTarget(Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && !TameableUtils.isTamed(mob)
                && !BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace().equals("easy_npc");
    }

    /** Nearest entity under the crosshair within RANGE, stopped by blocks, or null. */
    static Entity pick(LocalPlayer player, Entity ignored) {
        Vec3 eye = player.getEyePosition(1F);
        Vec3 view = player.getViewVector(1F).scale(RANGE);
        HitResult block = player.pick(RANGE, 1F, false);
        double reach = block.getType() == HitResult.Type.MISS ? RANGE * RANGE : eye.distanceToSqr(block.getLocation());
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, eye.add(view),
                player.getBoundingBox().expandTowards(view).inflate(1D),
                entity -> !entity.isSpectator() && entity.isPickable() && entity != ignored, reach);
        return hit == null ? null : hit.getEntity();
    }

    /** The key or button itself, whatever the game was told about it. */
    static boolean isHeld(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return key.getType() == InputConstants.Type.KEYSYM && key.getValue() != InputConstants.UNKNOWN.getValue()
                && InputConstants.isKeyDown(window, key.getValue());
    }

    /** Hides the mapping from the game for this tick. */
    static void swallow(KeyMapping mapping) {
        while (mapping.consumeClick()) {
            // Drop every queued click.
        }
        mapping.setDown(false);
    }
}
