package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;
import com.ultramega.refinedcovers.common.cover.CoveredShape;
import com.ultramega.refinedcovers.common.cover.Covers;

import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode;
import com.refinedmods.refinedstorage.common.networking.CableConnections;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractCableLikeBlockEntity.class)
public abstract class AbstractCableLikeBlockEntityMixin<T extends AbstractNetworkNode>
    extends AbstractBaseNetworkNodeContainerBlockEntity<T> implements CoverableBlockEntity {
    @Unique
    private Covers refinedcovers$covers = Covers.EMPTY;
    @Unique
    @Nullable
    private CoveredShape refinedcovers$coveredShape;

    protected AbstractCableLikeBlockEntityMixin(final BlockEntityType<?> type,
                                                final BlockPos pos,
                                                final BlockState state,
                                                final T networkNode) {
        super(type, pos, state, networkNode);
    }

    @Override
    public Covers refinedcovers$getCovers() {
        return this.refinedcovers$covers;
    }

    @Override
    public void refinedcovers$setCovers(final Covers covers) {
        this.refinedcovers$covers = covers;
        this.setChanged();
    }

    @Override
    public VoxelShape refinedcovers$addCoversTo(final BlockState state, final VoxelShape shape) {
        final Covers covers = this.refinedcovers$covers;
        if (covers.isEmpty()) {
            return shape;
        }
        final CoveredShape cached = this.refinedcovers$coveredShape;
        if (cached != null && cached.shape() == shape && cached.covers() == covers) {
            return cached.result();
        }
        final VoxelShape result = CoverShapes.addCovers(state, shape, covers);
        this.refinedcovers$coveredShape = new CoveredShape(shape, covers, result);
        return result;
    }

    @Override
    public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            CoverManager.dropCovers(this.level, pos, this);
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void refinedcovers$saveCovers(final ValueOutput output, final CallbackInfo ci) {
        if (!this.refinedcovers$covers.isEmpty()) {
            output.store(Covers.TAG, Covers.CODEC, this.refinedcovers$covers);
        }
    }

    // Must run first, as loading the connections also updates the model
    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void refinedcovers$loadCovers(final ValueInput input, final CallbackInfo ci) {
        final Covers oldCovers = this.refinedcovers$covers;
        this.refinedcovers$covers = input.read(Covers.TAG, Covers.CODEC).orElse(Covers.EMPTY);
        if (this.level instanceof ServerLevel serverLevel) {
            CoverManager.onLoadedIntoLevel(
                serverLevel,
                (AbstractCableLikeBlockEntity<?>) (Object) this,
                oldCovers,
                this.mainNetworkNode.getNetwork() != null
            );
        }
    }

    @Override
    public void setLevel(final Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel serverLevel) {
            CoverManager.onAddedToLevel(serverLevel, (AbstractCableLikeBlockEntity<?>) (Object) this);
        }
    }

    @Inject(method = "getUpdateTag", at = @At("RETURN"))
    private void refinedcovers$syncCovers(final HolderLookup.Provider registries,
                                          final CallbackInfoReturnable<CompoundTag> cir) {
        if (!this.refinedcovers$covers.isEmpty()) {
            cir.getReturnValue().store(Covers.TAG, Covers.CODEC, this.refinedcovers$covers);
        }
    }

    @ModifyExpressionValue(
        method = "updateConnections",
        at = @At(
            value = "INVOKE",
            target = "Lcom/refinedmods/refinedstorage/common/support/AbstractCableLikeBlockEntity;computeConnections("
                + "Lnet/minecraft/world/level/Level;"
                + "Lnet/minecraft/world/level/block/state/BlockState;"
                + "Lnet/minecraft/core/BlockPos;"
                + ")Lcom/refinedmods/refinedstorage/common/networking/CableConnections;"
        )
    )
    private CableConnections refinedcovers$removeBlockedConnections(final CableConnections original) {
        final Covers covers = this.refinedcovers$covers;
        if (!covers.isAnyBlocked()) {
            return original;
        }
        return new CableConnections(
            original.north() && !covers.isBlocked(Direction.NORTH),
            original.east() && !covers.isBlocked(Direction.EAST),
            original.south() && !covers.isBlocked(Direction.SOUTH),
            original.west() && !covers.isBlocked(Direction.WEST),
            original.up() && !covers.isBlocked(Direction.UP),
            original.down() && !covers.isBlocked(Direction.DOWN)
        );
    }
}
