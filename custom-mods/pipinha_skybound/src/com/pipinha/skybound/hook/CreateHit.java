package com.pipinha.skybound.hook;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A ray that stopped on a Create contraption. Point and position are in the world, where there is no
 * block: the real one is only in the contraption, at {@link #localPos()}.
 */
public final class CreateHit extends BlockHitResult {
    private final AbstractContraptionEntity contraption;
    private final BlockPos localPos;

    public CreateHit(Vec3 point, Direction side, AbstractContraptionEntity contraption, BlockPos localPos) {
        super(point, side, BlockPos.containing(point), false);
        this.contraption = contraption;
        this.localPos = localPos;
    }

    public AbstractContraptionEntity contraption() {
        return this.contraption;
    }

    public BlockPos localPos() {
        return this.localPos;
    }
}
