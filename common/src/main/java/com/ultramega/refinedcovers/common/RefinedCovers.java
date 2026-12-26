package com.ultramega.refinedcovers.common;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;

public final class RefinedCovers {
    public static final String MOD_ID = "refinedcovers";

    private RefinedCovers() {
    }

    public static Identifier createRefinedCoversIdentifier(final String value) {
        return Identifier.fromNamespaceAndPath(MOD_ID, value);
    }

    public static MutableComponent createRefinedCoversTranslation(final String category, final String value) {
        return Component.translatable("%s.%s.%s".formatted(category, MOD_ID, value));
    }

    public static ResourceKey<CreativeModeTab> creativeTab() {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, RefinedStorageApi.INSTANCE.getCreativeModeTabId());
    }
}
