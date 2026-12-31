package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import de.markusbordihn.easynpc.entity.easynpc.data.NavigationDataCapable;
import com.pipinha.skybound.hull.Hull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Brings a villager now and then to something of their trade, on land and on a contraption: the blocks of the block tag
 * society:workplace/ID, trees for the carpenter, farm animals for the shepherd. Faces it for a short while, then
 * strolls freely for longer and goes back, to the same one or to another nearby. The shepherd does rounds instead: goes
 * from one animal to the next, petting each, and only takes the long break after seeing them all.
 */
final class WorkplaceGoal extends AboardGoal {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final TagKey<EntityType<?>> FARM_ANIMALS =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("society", "husbandry_animal"));
    private static final int SEARCH_INTERVAL_TICKS = 200;
    private static final int RADIUS = 16;
    private static final int HEIGHT = 6;
    private static final int MAX_HOME_DISTANCE = 32;
    // The nearest ones the villager picks from, and how many are looked at to find them.
    private static final int CHOICES = 6;
    private static final int MAX_LOOKED_AT = 300;
    private static final int MIN_STAY_TICKS = 200;
    private static final int MAX_STAY_TICKS = 500;
    private static final int MIN_BREAK_TICKS = 900;
    private static final int MAX_BREAK_TICKS = 2400;
    // The rounds of the shepherd: time with each animal, pause before the next, and how often she pets it.
    private static final int MIN_ANIMAL_TICKS = 120;
    private static final int MAX_ANIMAL_TICKS = 240;
    private static final int MIN_NEXT_ANIMAL_TICKS = 40;
    private static final int MAX_NEXT_ANIMAL_TICKS = 120;
    private static final int PET_DELAY_TICKS = 20;
    private static final int PET_INTERVAL_TICKS = 80;
    private static final int MAX_WALK_TICKS = 600;
    private static final int REWALK_TICKS = 40;
    private static final int TREE_HEIGHT = 16;
    private static final double HELM_DISTANCE = 3.5;
    private static final double ANIMAL_LEASH = 4.0;
    // She stands this far from the skin of the animal, and never touches its box, which would push it away.
    private static final double PET_GAP = 0.45;
    private static final double BOX_GAP = 0.35;
    // How far from the middle of her cell she may go for that, and how much the animal may move before she does again.
    private static final double MAX_STEP_CLOSER = 0.7;
    private static final double RESTAND = 0.35;
    // An animal waits for her from here on.
    private static final double CALL_DISTANCE = 3.0;
    private static final double SAME_PLACE = 0.8;
    private static final double NEAR = 1.2;
    private static final double CENTERED = 0.25;
    private static final float MAX_FACING_PITCH = 40.0F;

    /** What to stay beside, and where. The lower rank is preferred. */
    private record Target(BlockPos pos, @Nullable LivingEntity animal, int rank) {
    }

    private record Place(Target target, BlockPos spot) {
    }

    private final EasyNPC<?> npc;
    private final GiveWayGoal space;
    private final String villager;
    private final TagKey<Block> workplaces;
    @Nullable
    private Place place;
    @Nullable
    private Hull placeShip;
    @Nullable
    private Block block;
    private int nextSearchTick;
    private int nextWalkTick;
    private int endTick;
    private boolean arrived;
    private int nextPetTick;
    // Where she stands to reach the animal, in the coordinates of the contraption.
    @Nullable
    private Vec3 besideAnimal;
    // The animals already seen in this round.
    private final Set<UUID> seen = new HashSet<>();
    private boolean lost;
    @Nullable
    private Station hands;
    private String status = "";

    WorkplaceGoal(EasyNPC<?> npc, PathfinderMob mob, String villager, GiveWayGoal space) {
        super(mob);
        this.npc = npc;
        this.villager = villager;
        this.space = space;
        this.workplaces = TagKey.create(Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("society", "workplace/" + villager));
        // Villagers loaded together do not search in the same tick.
        this.nextSearchTick = mob.tickCount + mob.getRandom().nextInt(SEARCH_INTERVAL_TICKS);
        // Not LOOK: EasyNPC still turns the head to a player.
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.mob.tickCount < this.nextSearchTick || this.mob.isPassenger() || this.mob.isVehicle()) {
            return false;
        }
        this.nextSearchTick = this.mob.tickCount + SEARCH_INTERVAL_TICKS;
        Hull ship = this.ship();
        Deck deck = new Deck(ship, this.mob);
        this.place = this.choosePlace(deck);
        if (this.place == null) {
            this.report("no workplace nearby");
            return false;
        }
        BlockState state = deck.stateAt(this.place.target.pos);
        this.placeShip = ship;
        this.block = this.place.target.animal != null || state == null ? null : state.getBlock();
        return true;
    }

    @Nullable
    private Place choosePlace(Deck deck) {
        BlockPos center = this.searchCenter(deck);
        List<Target> targets = this.targets(deck, center);
        List<BlockPos> helms = deck.helms();
        for (int rank = 0; rank <= 1; rank++) {
            List<Place> places = new ArrayList<>();
            int lookedAt = 0;
            for (Target target : targets) {
                if (target.rank != rank) {
                    continue;
                }
                if (places.size() == CHOICES || lookedAt++ == MAX_LOOKED_AT) {
                    break;
                }
                BlockPos spot = this.spotBeside(deck, target, helms);
                if (spot != null) {
                    places.add(new Place(target, spot));
                }
            }
            Collections.shuffle(places, new Random(this.mob.getRandom().nextLong()));
            for (Place candidate : places) {
                if (candidate.spot.equals(deck.cellOf(this.mob)) || this.walkTo(candidate.spot)) {
                    return candidate;
                }
            }
            if (rank == 0) {
                // Nobody left to see: the round is over, and the next one starts after the break.
                this.seen.clear();
            }
        }
        return null;
    }

    /** The home when it is close by, so the villager does not drift away from it, or else the villager's own place. */
    private BlockPos searchCenter(Deck deck) {
        BlockPos cell = deck.cellOf(this.mob);
        NavigationDataCapable<?> navigation = this.npc.getEasyNPCNavigationData();
        if (navigation == null || !navigation.hasHomePosition()) {
            return cell;
        }
        BlockPos home = BlockPos.containing(deck.toLocal(Vec3.atCenterOf(navigation.getHomePosition())));
        return home.closerThan(cell, MAX_HOME_DISTANCE) ? home : cell;
    }

    /** Everything of the trade in reach, nearest first. */
    private List<Target> targets(Deck deck, BlockPos center) {
        List<Target> targets = new ArrayList<>();
        if (this.villager.equals("shepherd")) {
            AABB area = AABB.ofSize(deck.toWorld(Vec3.atCenterOf(center)), RADIUS * 2, HEIGHT * 2, RADIUS * 2);
            for (LivingEntity animal : this.mob.level().getEntitiesOfClass(LivingEntity.class, area,
                    entity -> entity.isAlive() && entity.getType().is(FARM_ANIMALS)
                            && !this.seen.contains(entity.getUUID()))) {
                targets.add(new Target(deck.cellOf(animal), animal, 0));
            }
        }
        for (BlockPos pos : this.workBlocks(deck, center, RADIUS, HEIGHT)) {
            BlockState state = deck.stateAt(pos);
            boolean preferred = !this.villager.equals("shepherd") && (!this.villager.equals("carpenter")
                    || state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS));
            targets.add(new Target(pos, null, preferred ? 0 : 1));
        }
        targets.sort(Comparator.comparingDouble(target -> center.distSqr(target.pos)));
        return targets;
    }

    /** The blocks of the trade around a cell, without the logs of houses and the water under a surface. */
    private List<BlockPos> workBlocks(Deck deck, BlockPos center, int radius, int height) {
        List<BlockPos> blocks = deck.findBlocks(center, radius, height, this::isWorkplace);
        blocks.removeIf(pos -> {
            BlockState state = deck.stateAt(pos);
            return state == null || state.is(BlockTags.LOGS) && !this.isTreeBase(deck, pos)
                    || state.is(Blocks.WATER) && !this.isAir(deck, pos.above());
        });
        return blocks;
    }

    private boolean isWorkplace(BlockState state) {
        return state.is(this.workplaces) && (!state.is(Blocks.WATER) || state.getFluidState().isSource());
    }

    private boolean isAir(Deck deck, BlockPos pos) {
        BlockState state = deck.stateAt(pos);
        return state != null && state.isAir();
    }

    /** The lowest log of a trunk that reaches leaves. The logs of a house do not count. */
    private boolean isTreeBase(Deck deck, BlockPos pos) {
        BlockState below = deck.stateAt(pos.below());
        if (below == null || below.is(BlockTags.LOGS)) {
            return false;
        }
        for (int up = 0; up < TREE_HEIGHT; up++) {
            BlockPos trunk = pos.above(up);
            BlockState state = deck.stateAt(trunk);
            if (state == null || !state.is(BlockTags.LOGS)) {
                return false;
            }
            for (Direction side : Direction.values()) {
                BlockState beside = deck.stateAt(trunk.relative(side));
                if (beside != null && beside.is(BlockTags.LEAVES)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A free cell at one side of the target, never at an open edge, in a doorway nor in the way of who steers. */
    @Nullable
    private BlockPos spotBeside(Deck deck, Target target, List<BlockPos> helms) {
        for (int dy : new int[] {0, -1, -2, 1}) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos spot = target.pos.relative(side).above(dy);
                if (deck.canStandOnShore(spot) && deck.openSides(spot) == 0 && !deck.isDoorway(spot)
                        && !this.isTaken(deck, spot) && !this.space.avoids(spot)
                        && helms.stream().noneMatch(helm -> helm.closerThan(spot, HELM_DISTANCE))) {
                    return spot;
                }
            }
        }
        return null;
    }

    private boolean isTaken(Deck deck, BlockPos spot) {
        AABB body = AABB.ofSize(deck.toWorld(Vec3.atCenterOf(spot)), 0.8, 1.0, 0.8);
        return !this.mob.level().getEntitiesOfClass(LivingEntity.class, body,
                entity -> entity != this.mob && !entity.isSpectator()).isEmpty();
    }

    /** Logs where the villager is, only when it changes. */
    private void report(String newStatus) {
        if (!newStatus.equals(this.status)) {
            this.status = newStatus;
            LOGGER.info("[npcsAboard] {}: {}", this.villager, newStatus);
        }
    }

    @Override
    public void start() {
        this.lost = false;
        this.arrived = false;
        this.besideAnimal = null;
        this.endTick = this.mob.tickCount + MAX_WALK_TICKS;
        // The goal this one interrupts clears the path found in canUse, so tick() walks right away.
        this.nextWalkTick = this.mob.tickCount;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.lost && this.place != null && this.mob.tickCount < this.endTick
                && !this.mob.isPassenger() && !this.mob.isVehicle() && Objects.equals(this.ship(), this.placeShip);
    }

    @Override
    public void stop() {
        super.stop();
        boolean onRounds = this.place != null && this.place.target.animal != null;
        if (onRounds && this.arrived) {
            this.seen.add(this.place.target.animal.getUUID());
        }
        this.place = null;
        this.arrived = false;
        this.hands = null;
        this.placeShip = null;
        this.nextSearchTick = this.mob.tickCount
                + (onRounds ? Mth.nextInt(this.mob.getRandom(), MIN_NEXT_ANIMAL_TICKS, MAX_NEXT_ANIMAL_TICKS)
                : Mth.nextInt(this.mob.getRandom(), MIN_BREAK_TICKS, MAX_BREAK_TICKS));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.place == null) {
            return;
        }
        this.passReachedNode();
        Deck deck = new Deck(this.placeShip, this.mob);
        if (this.place.target.animal != null) {
            this.meetAnimal(deck, this.place.target.animal);
        }
        Target target = this.place.target;
        Vec3 station = target.animal != null ? this.standBeside(deck, target.animal)
                : Vec3.atBottomCenterOf(this.place.spot);
        Vec3 offset = deck.toLocal(this.mob.position()).subtract(station);
        // On another floor, right above or below the spot, the villager has not arrived yet.
        double distance = Math.abs(offset.y) > NEAR ? offset.length() : offset.horizontalDistance();
        if (this.mob.tickCount % 20 == 0 && !this.isStillGood(deck, target, station, distance)) {
            this.lost = true;
            return;
        }
        if (distance > NEAR) {
            if (this.walk().isDone() && this.mob.tickCount >= this.nextWalkTick) {
                this.nextWalkTick = this.mob.tickCount + REWALK_TICKS;
                this.lost = !this.walkTo(this.place.spot);
            }
            return;
        }
        if (!this.walk().isDone()) {
            return;
        }
        Vec3 stand = deck.toWorld(station);
        if (distance > CENTERED) {
            this.mob.getMoveControl().setWantedPosition(stand.x, this.mob.getY(), stand.z, SPEED);
            return;
        }
        if (!this.arrived) {
            this.arrived = true;
            this.endTick = this.mob.tickCount + (target.animal != null
                    ? Mth.nextInt(this.mob.getRandom(), MIN_ANIMAL_TICKS, MAX_ANIMAL_TICKS)
                    : Mth.nextInt(this.mob.getRandom(), MIN_STAY_TICKS, MAX_STAY_TICKS));
            this.nextPetTick = this.mob.tickCount + PET_DELAY_TICKS;
            this.report("at " + (target.animal != null ? target.animal.getType().toShortString()
                    : BuiltInRegistries.BLOCK.getKey(this.block)) + " " + target.pos.toShortString());
        }
        if (target.animal != null) {
            if (this.mob.tickCount >= this.nextPetTick) {
                this.nextPetTick = this.mob.tickCount + PET_INTERVAL_TICKS;
                this.pet(target.animal);
            }
        }
    }

    /** The animal waits while she is close, and she goes after one that walked on before that. */
    private void meetAnimal(Deck deck, LivingEntity animal) {
        if (animal instanceof Mob waiting && animal.distanceTo(this.mob) < CALL_DISTANCE && !animal.isVehicle()
                && animal.getLastHurtByMob() == null) {
            waiting.getNavigation().stop();
        }
        BlockPos cell = deck.cellOf(animal);
        if (this.arrived || this.mob.tickCount % 20 != 0 || cell.equals(this.place.target.pos)) {
            return;
        }
        Target moved = new Target(cell, animal, this.place.target.rank);
        BlockPos spot = this.spotBeside(deck, moved, deck.helms());
        if (spot != null && (spot.equals(this.place.spot) || this.walkTo(spot))) {
            this.place = new Place(moved, spot);
            this.besideAnimal = null;
        }
    }

    /** Within reach of the animal, on the line between it and the cell she walked to. */
    private Vec3 standBeside(Deck deck, LivingEntity animal) {
        Vec3 spot = Vec3.atBottomCenterOf(this.place.spot);
        Vec3 there = deck.toLocal(animal.position());
        Vec3 away = new Vec3(spot.x - there.x, 0.0, spot.z - there.z);
        if (away.lengthSqr() < 1.0E-4) {
            return spot;
        }
        double gap = Math.max(Station.halfBody(animal, away) + PET_GAP, animal.getBbWidth() / 2.0 + BOX_GAP);
        double closer = Mth.clamp(away.length() - gap, -BOX_GAP, MAX_STEP_CLOSER);
        Vec3 stand = spot.subtract(away.normalize().scale(closer));
        // Not down a step nor up one: from another height she stays in her cell.
        if (Math.abs(there.y - spot.y) > 0.3) {
            stand = spot;
        }
        if (this.besideAnimal == null || this.besideAnimal.distanceTo(stand) > RESTAND) {
            this.besideAnimal = stand;
        }
        return this.besideAnimal;
    }

    /** Only for show: the affection and the daily petting of the animal belong to the player. */
    private void pet(LivingEntity animal) {
        if (this.hands == null) {
            // Out of reach of the pose.
            this.mob.swing(InteractionHand.MAIN_HAND);
        }
        if (animal instanceof Mob petted) {
            petted.getNavigation().stop();
            petted.getLookControl().setLookAt(this.mob);
            petted.playAmbientSound();
        }
        if (animal.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + animal.getBbHeight() + 0.3,
                    animal.getZ(), 2, 0.25, 0.1, 0.25, 0.0);
        }
    }

    private boolean isStillGood(Deck deck, Target target, Vec3 station, double distance) {
        if (target.animal != null) {
            if (!target.animal.isAlive()
                    || deck.toLocal(target.animal.position()).distanceTo(station) > ANIMAL_LEASH) {
                return false;
            }
        } else {
            BlockState state = deck.stateAt(target.pos);
            if (state == null || !state.is(this.block)) {
                return false;
            }
        }
        if (distance > NEAR) {
            return !this.isTaken(deck, this.place.spot);
        }
        // Players come close to talk and trade, so only one in the very same place makes the villager leave.
        Player player = this.mob.level().getNearestPlayer(this.mob, SAME_PLACE);
        return player == null || player.isSpectator();
    }

    private float yawTo(Vec3 point) {
        return (float) (Mth.atan2(point.z - this.mob.getZ(), point.x - this.mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** What the hands do at the block or animal being visited, or null while the villager is not facing one. */
    @Nullable
    Station station() {
        return this.hands;
    }

    /**
     * Faces the block of the trade, or the animal, during a visit to it. Called after the tick of the mob: the client
     * turns the body after the head, so the head must not be left to the goals of EasyNPC that look at players and
     * other mobs.
     */
    void faceWork() {
        if (!this.arrived || this.place == null || !this.walk().isDone() || this.mob.getTarget() != null) {
            this.hands = null;
            return;
        }
        // zza is the forward movement the move control asked for in this tick.
        if (this.mob.zza != 0.0F) {
            return;
        }
        Deck deck = new Deck(this.placeShip, this.mob);
        LivingEntity animal = this.place.target.animal;
        if (animal != null) {
            Vec3 offset = deck.toLocal(animal.position()).subtract(deck.toLocal(this.mob.position()));
            boolean starts = this.hands == null;
            this.hands = Station.atAnimal(animal, offset, this.hands);
            if (starts && this.hands != null) {
                // The hearts come with the first stroke.
                this.nextPetTick = this.mob.tickCount + PET_DELAY_TICKS;
            }
            this.face(animal.position().add(0.0, animal.getBbHeight() * 0.8, 0.0));
            return;
        }
        BlockPos pos = this.place.target.pos;
        BlockState state = deck.stateAt(pos);
        if (this.hands == null && state != null) {
            this.hands = Station.atWork(this.mob, this.villager, state, pos, deck.toLocal(this.mob.position()).y);
        }
        this.face(deck.toWorld(Vec3.atCenterOf(pos)));
    }

    private void face(Vec3 work) {
        Vec3 offset = work.subtract(this.mob.getEyePosition());
        float yaw = this.yawTo(work);
        float pitch = (float) (-Mth.atan2(offset.y, offset.horizontalDistance()) * Mth.RAD_TO_DEG);
        this.mob.setYRot(yaw);
        this.mob.setYBodyRot(yaw);
        this.mob.setYHeadRot(yaw);
        this.mob.setXRot(Mth.clamp(pitch, -MAX_FACING_PITCH, MAX_FACING_PITCH));
    }
}
