package com.ultramega.refinedcovers.fabric.mixin;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// NeoForge already has a method for this in the block entity
@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin {
    @WrapOperation(
        method = "placeInWorld",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents("
                + "Lnet/minecraft/world/level/storage/ValueInput;)V"
        )
    )
    private void refinedcovers$transformCovers(final BlockEntity blockEntity,
                                               final ValueInput input,
                                               final Operation<Void> original,
                                               @Local(argsOnly = true) final StructurePlaceSettings settings) {
        original.call(blockEntity, input);
        if (blockEntity instanceof CoverableBlockEntity coverable) {
            coverable.refinedcovers$transform(settings.getMirror(), settings.getRotation());
        }
    }
}
