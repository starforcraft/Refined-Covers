package com.ultramega.refinedcovers.common.registry;

import com.refinedmods.refinedstorage.common.content.RegistryCallback;

import java.util.function.Supplier;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;
import static java.util.Objects.requireNonNull;

public final class DataComponents {
    public static final DataComponents INSTANCE = new DataComponents();

    @Nullable
    private Supplier<DataComponentType<Block>> coverBlock;

    private DataComponents() {
    }

    public void register(final RegistryCallback<DataComponentType<?>> callback) {
        this.coverBlock = callback.register(
            createRefinedCoversIdentifier("cover_block"),
            () -> DataComponentType.<Block>builder()
                .persistent(BuiltInRegistries.BLOCK.byNameCodec())
                .networkSynchronized(ByteBufCodecs.registry(Registries.BLOCK))
                .build()
        );
    }

    public DataComponentType<Block> getCoverBlock() {
        return requireNonNull(this.coverBlock).get();
    }
}
