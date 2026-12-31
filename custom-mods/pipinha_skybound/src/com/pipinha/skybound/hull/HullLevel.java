package com.pipinha.skybound.hull;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.createmod.catnip.levelWrappers.WrappedLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The blocks of one Create contraption as a level, at the local coordinates of its hull. It has nothing else: no
 * entities and no chunks. Sounds and particles go out to the real level, where the contraption is.
 */
public final class HullLevel extends WrappedLevel {
    private static final Map<Entity, HullLevel> LEVELS = new WeakHashMap<>();

    // Weak, or the map would keep its own key alive.
    private final WeakReference<AbstractContraptionEntity> source;
    private final BlockPos origin;

    private HullLevel(CreateHull hull) {
        super(hull.contraption().level());
        this.source = new WeakReference<>(hull.contraption());
        this.origin = hull.origin();
    }

    /** Synchronized because both sides of a single player game ask for theirs. */
    static HullLevel of(CreateHull hull) {
        synchronized (LEVELS) {
            HullLevel known = LEVELS.get(hull.contraption());
            if (known == null || known.level != hull.contraption().level()) {
                known = new HullLevel(hull);
                LEVELS.put(hull.contraption(), known);
            }
            return known;
        }
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        AbstractContraptionEntity entity = this.source.get();
        Contraption contraption = entity == null ? null : entity.getContraption();
        if (contraption == null) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockPos held = pos.subtract(this.origin);
        StructureTemplate.StructureBlockInfo info = contraption.getBlocks().get(held);
        return info == null || contraption.isHiddenInPortal(held) ? Blocks.AIR.defaultBlockState() : info.state();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState state, int flags) {
        return false;
    }

    @Override
    public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> test) {
        return test.test(this.getBlockState(pos));
    }

    @Override
    public boolean isLoaded(BlockPos pos) {
        return true;
    }

    @Override
    public boolean hasChunk(int x, int z) {
        return true;
    }

    @Override
    public int getMinBuildHeight() {
        return -2048;
    }

    @Override
    public int getHeight() {
        return 4096;
    }

    @Override
    public Iterable<VoxelShape> getBlockCollisions(@Nullable Entity entity, AABB box) {
        List<VoxelShape> found = new ArrayList<>();
        CollisionContext context = entity == null ? CollisionContext.empty() : CollisionContext.of(entity);
        VoxelShape boxShape = Shapes.create(box);
        // One block more below, for the fences and walls that are taller than their block.
        for (BlockPos pos : BlockPos.betweenClosed(
                Mth.floor(box.minX), Mth.floor(box.minY) - 1, Mth.floor(box.minZ),
                Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            BlockState state = this.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            VoxelShape shape = state.getCollisionShape(this, pos, context).move(pos.getX(), pos.getY(), pos.getZ());
            if (Shapes.joinIsNotEmpty(shape, boxShape, BooleanOp.AND)) {
                found.add(shape);
            }
        }
        return found;
    }

    @Override
    public boolean noCollision(@Nullable Entity entity, AABB box) {
        return !this.getBlockCollisions(entity, box).iterator().hasNext();
    }

    @Override
    public List<VoxelShape> getEntityCollisions(@Nullable Entity entity, AABB box) {
        return List.of();
    }

    private Vec3 toWorld(double x, double y, double z) {
        AbstractContraptionEntity entity = this.source.get();
        Vec3 local = new Vec3(x, y, z);
        return entity == null ? local : new CreateHull(entity).pose().transformPosition(local);
    }

    @Override
    public void playSound(@Nullable Player player, double x, double y, double z, SoundEvent sound, SoundSource source,
            float volume, float pitch) {
        Vec3 at = this.toWorld(x, y, z);
        this.level.playSound(player, at.x, at.y, at.z, sound, source, volume, pitch);
    }

    @Override
    public void playSound(@Nullable Player player, Entity entity, SoundEvent sound, SoundSource source, float volume,
            float pitch) {
        this.playSound(player, entity.getX(), entity.getY(), entity.getZ(), sound, source, volume, pitch);
    }

    @Override
    public void playSeededSound(@Nullable Player player, double x, double y, double z, Holder<SoundEvent> sound,
            SoundSource source, float volume, float pitch, long seed) {
        Vec3 at = this.toWorld(x, y, z);
        this.level.playSeededSound(player, at.x, at.y, at.z, sound, source, volume, pitch, seed);
    }

    @Override
    public void playLocalSound(double x, double y, double z, SoundEvent sound, SoundSource source, float volume,
            float pitch, boolean distanceDelay) {
        Vec3 at = this.toWorld(x, y, z);
        this.level.playLocalSound(at.x, at.y, at.z, sound, source, volume, pitch, distanceDelay);
    }

    @Override
    public void addParticle(ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {
        Vec3 at = this.toWorld(x, y, z);
        this.level.addParticle(particle, at.x, at.y, at.z, dx, dy, dz);
    }

    @Override
    public void addParticle(ParticleOptions particle, boolean force, double x, double y, double z, double dx, double dy,
            double dz) {
        Vec3 at = this.toWorld(x, y, z);
        this.level.addParticle(particle, force, at.x, at.y, at.z, dx, dy, dz);
    }
}
