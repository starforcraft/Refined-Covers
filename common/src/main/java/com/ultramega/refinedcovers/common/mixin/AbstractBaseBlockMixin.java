package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverWrench;

import com.refinedmods.refinedstorage.common.support.AbstractBaseBlock;

import java.util.Optional;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractBaseBlock.class)
public abstract class AbstractBaseBlockMixin {
    @WrapMethod(method = "tryUseWrench")
    private Optional<InteractionResult> refinedcovers$tryUseWrenchOnCovers(
        final BlockState state,
        final Level level,
        final BlockHitResult hitResult,
        final Player player,
        final InteractionHand hand,
        final Operation<Optional<InteractionResult>> original
    ) {
        return CoverWrench.use(
            level,
            hitResult,
            player,
            hand,
            () -> original.call(state, level, hitResult, player, hand)
        );
    }
}
