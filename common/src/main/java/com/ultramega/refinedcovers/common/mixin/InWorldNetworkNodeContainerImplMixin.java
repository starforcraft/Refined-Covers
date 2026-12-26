package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;
import com.ultramega.refinedcovers.common.cover.CoveredConnectionSink;
import com.ultramega.refinedcovers.common.cover.Covers;

import com.refinedmods.refinedstorage.common.api.support.network.ConnectionSink;
import com.refinedmods.refinedstorage.common.support.network.InWorldNetworkNodeContainerImpl;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InWorldNetworkNodeContainerImpl.class)
public abstract class InWorldNetworkNodeContainerImplMixin {
    @Shadow
    @Final
    private BlockEntity blockEntity;

    @ModifyVariable(method = "addOutgoingConnections", at = @At("HEAD"), argsOnly = true)
    private ConnectionSink refinedcovers$removeBlockedConnections(final ConnectionSink sink) {
        if (this.blockEntity instanceof CoverableBlockEntity coverable) {
            final Covers covers = coverable.refinedcovers$getCovers();
            if (covers.isAnyBlocked()) {
                return new CoveredConnectionSink(sink, this.blockEntity.getBlockPos(), covers);
            }
        }
        return sink;
    }

    @Inject(method = "canAcceptIncomingConnection", at = @At("HEAD"), cancellable = true)
    private void refinedcovers$rejectBlockedConnection(final Direction incomingDirection,
                                                       final BlockState connectingState,
                                                       final CallbackInfoReturnable<Boolean> cir) {
        if (this.blockEntity instanceof CoverableBlockEntity coverable
            && coverable.refinedcovers$getCovers().isBlocked(incomingDirection)) {
            cir.setReturnValue(false);
        }
    }
}
