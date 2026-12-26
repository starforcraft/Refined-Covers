package com.ultramega.refinedcovers.neoforge.mixin.cabletiers;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.neoforge.render.CoverModelProperties;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.ultramega.cabletiers.neoforge.constructordestructor.ForgeTieredConstructorBlockEntity;
import com.ultramega.cabletiers.neoforge.constructordestructor.ForgeTieredDestructorBlockEntity;
import com.ultramega.cabletiers.neoforge.exporter.ForgeTieredExporterBlockEntity;
import com.ultramega.cabletiers.neoforge.importer.ForgeTieredImporterBlockEntity;
import net.neoforged.neoforge.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({
    ForgeTieredImporterBlockEntity.class,
    ForgeTieredExporterBlockEntity.class,
    ForgeTieredConstructorBlockEntity.class,
    ForgeTieredDestructorBlockEntity.class
})
public abstract class CableTiersBlockEntityModelDataMixin {
    @ModifyReturnValue(method = "getModelData", at = @At("RETURN"))
    private ModelData refinedcovers$addCovers(final ModelData original) {
        final Covers covers = ((CoverableBlockEntity) this).refinedcovers$getCovers();
        return covers.isEmpty() ? original : original.derive().with(CoverModelProperties.COVERS, covers).build();
    }
}
