package com.ultramega.refinedcovers.neoforge.mixin;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;

import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractCableLikeBlockEntity.class)
public abstract class CableLikeBlockEntityStructureMixin extends BlockEntity {
    protected CableLikeBlockEntityStructureMixin(final BlockEntityType<?> type,
                                                 final BlockPos pos,
                                                 final BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void applyStructureRotation(final Mirror mirror, final Rotation rotation) {
        super.applyStructureRotation(mirror, rotation);
        ((CoverableBlockEntity) this).refinedcovers$transform(mirror, rotation);
    }
}
