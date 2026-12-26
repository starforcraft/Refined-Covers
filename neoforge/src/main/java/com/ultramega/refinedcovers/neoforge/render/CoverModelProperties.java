package com.ultramega.refinedcovers.neoforge.render;

import com.ultramega.refinedcovers.common.cover.Covers;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.neoforged.neoforge.model.data.ModelProperty;

public final class CoverModelProperties {
    public static final ModelProperty<Covers> COVERS = new ModelProperty<>();

    private CoverModelProperties() {
    }

    public static Covers getCovers(final BlockGetter level, final BlockPos pos) {
        final Covers covers = level.getModelData(pos).get(COVERS);
        return covers == null ? Covers.EMPTY : covers;
    }
}
