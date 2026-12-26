package com.ultramega.refinedcovers.fabric.mixin;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.fabric.render.CoveredRenderData;

import com.refinedmods.refinedstorage.fabric.constructordestructor.FabricConstructorBlockEntity;
import com.refinedmods.refinedstorage.fabric.constructordestructor.FabricDestructorBlockEntity;
import com.refinedmods.refinedstorage.fabric.exporter.FabricExporterBlockEntity;
import com.refinedmods.refinedstorage.fabric.importer.FabricImporterBlockEntity;
import com.refinedmods.refinedstorage.fabric.networking.FabricCableBlockEntity;
import com.refinedmods.refinedstorage.fabric.storage.externalstorage.FabricExternalStorageBlockEntity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({
    FabricCableBlockEntity.class,
    FabricImporterBlockEntity.class,
    FabricExporterBlockEntity.class,
    FabricExternalStorageBlockEntity.class,
    FabricConstructorBlockEntity.class,
    FabricDestructorBlockEntity.class
})
public abstract class CableLikeBlockEntityRenderDataMixin {
    @ModifyReturnValue(method = "getRenderData", at = @At("RETURN"))
    @Nullable
    private Object refinedcovers$addCovers(@Nullable final Object original) {
        final Covers covers = ((CoverableBlockEntity) this).refinedcovers$getCovers();
        return covers.isEmpty() ? original : new CoveredRenderData(original, covers);
    }
}
