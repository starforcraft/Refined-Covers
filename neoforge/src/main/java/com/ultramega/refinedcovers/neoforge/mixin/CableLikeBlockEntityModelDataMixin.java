package com.ultramega.refinedcovers.neoforge.mixin;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.neoforge.render.CoverModelProperties;

import com.refinedmods.refinedstorage.neoforge.constructordestructor.ForgeConstructorBlockEntity;
import com.refinedmods.refinedstorage.neoforge.constructordestructor.ForgeDestructorBlockEntity;
import com.refinedmods.refinedstorage.neoforge.exporter.ForgeExporterBlockEntity;
import com.refinedmods.refinedstorage.neoforge.importer.ForgeImporterBlockEntity;
import com.refinedmods.refinedstorage.neoforge.networking.ForgeCableBlockEntity;
import com.refinedmods.refinedstorage.neoforge.storage.externalstorage.ForgeExternalStorageBlockEntity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.neoforged.neoforge.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({
    ForgeCableBlockEntity.class,
    ForgeImporterBlockEntity.class,
    ForgeExporterBlockEntity.class,
    ForgeExternalStorageBlockEntity.class,
    ForgeConstructorBlockEntity.class,
    ForgeDestructorBlockEntity.class
})
public abstract class CableLikeBlockEntityModelDataMixin {
    @ModifyReturnValue(method = "getModelData", at = @At("RETURN"))
    private ModelData refinedcovers$addCovers(final ModelData original) {
        final Covers covers = ((CoverableBlockEntity) this).refinedcovers$getCovers();
        return covers.isEmpty() ? original : original.derive().with(CoverModelProperties.COVERS, covers).build();
    }
}
