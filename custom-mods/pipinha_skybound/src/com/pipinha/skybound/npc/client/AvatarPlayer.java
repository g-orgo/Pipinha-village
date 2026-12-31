package com.pipinha.skybound.npc.client;

import com.mojang.authlib.GameProfile;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.Hull;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.lang.ref.WeakReference;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

/**
 * A player that is never in the world and copies an NPC, because Punchy Moves only animates players. It never ticks;
 * what Punchy Moves reads from it comes from the NPC.
 */
final class AvatarPlayer extends RemotePlayer {
    private static final double STANDING = 0.01;

    // Null while the constructors of the game run. Weak, so the NPC can be forgotten when it leaves the world.
    @Nullable
    private final WeakReference<PathfinderMob> source;

    AvatarPlayer(ClientLevel level, PathfinderMob npc) {
        super(level, new GameProfile(npc.getUUID(), "npc"));
        this.source = new WeakReference<>(npc);
        this.setId(npc.getId());
    }

    @Nullable
    private PathfinderMob npc() {
        return this.source == null ? null : this.source.get();
    }

    void copyTick(PathfinderMob npc, boolean atStation) {
        this.tickCount = npc.tickCount;
        Vec3 step = atStation ? Vec3.ZERO : ownStep(npc);
        this.setPos(npc.getX(), npc.getY(), npc.getZ());
        this.xo = this.getX() - step.x;
        this.yo = this.getY() - step.y;
        this.zo = this.getZ() - step.z;
        this.setYRot(npc.getYRot());
        this.yRotO = npc.yRotO;
        this.setXRot(npc.getXRot());
        this.xRotO = npc.xRotO;
        this.yBodyRot = npc.yBodyRot;
        this.yBodyRotO = npc.yBodyRotO;
        this.yHeadRot = npc.yHeadRot;
        this.yHeadRotO = npc.yHeadRotO;
        this.fallDistance = npc.fallDistance;
        this.swinging = npc.swinging;
        this.swingingArm = npc.swingingArm;
        this.swingTime = npc.swingTime;
        this.attackAnim = npc.attackAnim;
        this.oAttackAnim = npc.oAttackAnim;
        this.hurtTime = npc.hurtTime;
    }

    /** How far the NPC went in this tick by its own legs: a contraption carrying it does not count. */
    private static Vec3 ownStep(PathfinderMob npc) {
        Vec3 before = new Vec3(npc.xo, npc.yo, npc.zo);
        SubLevel ship = Sable.HELPER.getTrackingSubLevel(npc);
        Hull deck = ship != null ? Hull.of(ship) : Hull.of(CreateDecks.under(npc));
        if (deck != null) {
            before = before.add(deck.motionAt(before));
        }
        Vec3 step = npc.position().subtract(before);
        return step.horizontalDistance() < STANDING ? new Vec3(0.0, step.y, 0.0) : step;
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        PathfinderMob npc = this.npc();
        return npc == null ? super.getItemBySlot(slot) : npc.getItemBySlot(slot);
    }

    @Override
    public Pose getPose() {
        PathfinderMob npc = this.npc();
        return npc == null ? super.getPose() : npc.getPose();
    }

    @Override
    public boolean onGround() {
        PathfinderMob npc = this.npc();
        return npc == null ? super.onGround() : npc.onGround();
    }

    @Override
    public boolean onClimbable() {
        PathfinderMob npc = this.npc();
        return npc == null ? super.onClimbable() : npc.onClimbable();
    }

    @Override
    public boolean isSprinting() {
        PathfinderMob npc = this.npc();
        return npc == null ? super.isSprinting() : npc.isSprinting();
    }

    @Override
    public boolean isInWater() {
        PathfinderMob npc = this.npc();
        return npc == null ? super.isInWater() : npc.isInWater();
    }

    @Override
    public boolean isUnderWater() {
        PathfinderMob npc = this.npc();
        return npc == null ? super.isUnderWater() : npc.isUnderWater();
    }

    @Override
    public boolean isInLava() {
        PathfinderMob npc = this.npc();
        return npc == null ? super.isInLava() : npc.isInLava();
    }

    @Override
    public boolean isEyeInFluid(TagKey<Fluid> fluid) {
        PathfinderMob npc = this.npc();
        return npc == null ? super.isEyeInFluid(fluid) : npc.isEyeInFluid(fluid);
    }

    @Override
    public double getFluidHeight(TagKey<Fluid> fluid) {
        PathfinderMob npc = this.npc();
        return npc == null ? super.getFluidHeight(fluid) : npc.getFluidHeight(fluid);
    }
}
