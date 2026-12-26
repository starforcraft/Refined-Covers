package com.ultramega.refinedcovers.common.registry;

import com.ultramega.refinedcovers.common.item.CoverItem;

import java.util.function.Consumer;

import net.minecraft.world.item.ItemStack;

public final class CreativeModeTabItems {
    private CreativeModeTabItems() {
    }

    public static void append(final Consumer<ItemStack> consumer) {
        consumer.accept(Items.INSTANCE.getCover().createStack(CoverItem.DEFAULT_BLOCK));
        consumer.accept(Items.INSTANCE.getHollowCover().createStack(CoverItem.DEFAULT_BLOCK));
    }
}
