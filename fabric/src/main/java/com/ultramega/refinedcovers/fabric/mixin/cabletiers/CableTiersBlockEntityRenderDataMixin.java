package com.ultramega.refinedcovers.fabric.mixin.cabletiers;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.fabric.render.CoveredRenderData;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.ultramega.cabletiers.fabric.constructordestructor.FabricTieredConstructorBlockEntity;
import com.ultramega.cabletiers.fabric.constructordestructor.FabricTieredDestructorBlockEntity;
import com.ultramega.cabletiers.fabric.exporter.FabricTieredExporterBlockEntity;
import com.ultramega.cabletiers.fabric.importer.FabricTieredImporterBlockEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({
    FabricTieredImporterBlockEntity.class,
    FabricTieredExporterBlockEntity.class,
    FabricTieredConstructorBlockEntity.class,
    FabricTieredDestructorBlockEntity.class
})
public abstract class CableTiersBlockEntityRenderDataMixin {
    @ModifyReturnValue(method = "getRenderData", at = @At("RETURN"))
    @Nullable
    private Object refinedcovers$addCovers(@Nullable final Object original) {
        final Covers covers = ((CoverableBlockEntity) this).refinedcovers$getCovers();
        return covers.isEmpty() ? original : new CoveredRenderData(original, covers);
    }
}
