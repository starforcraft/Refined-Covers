package com.ultramega.refinedcovers.common.cover;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum CoverType implements StringRepresentable {
    SOLID("solid"),
    HOLLOW("hollow");

    public static final Codec<CoverType> CODEC = StringRepresentable.fromEnum(CoverType::values);

    private final String name;

    CoverType(final String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
