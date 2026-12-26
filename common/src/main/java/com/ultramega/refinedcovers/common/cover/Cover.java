package com.ultramega.refinedcovers.common.cover;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public record Cover(Block block, CoverType type) {
    public static final Codec<Cover> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Cover::block),
        CoverType.CODEC.fieldOf("type").forGetter(Cover::type)
    ).apply(instance, Cover::new));

    public BlockState state() {
        return this.block.defaultBlockState();
    }

    public boolean isSolid() {
        return this.type == CoverType.SOLID;
    }
}
