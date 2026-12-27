package com.ultramega.refinedcovers.neoforge;

import com.ultramega.refinedcovers.common.RefinedCovers;
import com.ultramega.refinedcovers.common.cover.CoverAttachmentType;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.registry.CreativeModeTabItems;
import com.ultramega.refinedcovers.common.registry.DataComponents;
import com.ultramega.refinedcovers.common.registry.Items;
import com.ultramega.refinedcovers.common.registry.RecipeSerializers;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.content.RegistryCallback;

import java.util.function.Supplier;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(RefinedCovers.MOD_ID)
public final class RefinedCoversNeoForge {
    private static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
        DeferredRegister.create(BuiltInRegistries.DATA_COMPONENT_TYPE, RefinedCovers.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(BuiltInRegistries.ITEM, RefinedCovers.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
        DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, RefinedCovers.MOD_ID);

    public RefinedCoversNeoForge(final IEventBus eventBus) {
        DataComponents.INSTANCE.register(new ForgeRegistryCallback<>(DATA_COMPONENTS));
        Items.INSTANCE.register(new ForgeRegistryCallback<>(ITEMS));
        RecipeSerializers.INSTANCE.register(new ForgeRegistryCallback<>(RECIPE_SERIALIZERS));
        RefinedStorageApi.INSTANCE.getCableAttachmentTypeRegistry().register(Covers.ID, CoverAttachmentType.INSTANCE);

        DATA_COMPONENTS.register(eventBus);
        ITEMS.register(eventBus);
        RECIPE_SERIALIZERS.register(eventBus);
        eventBus.addListener(RefinedCoversNeoForge::buildCreativeTab);
    }

    private static void buildCreativeTab(final BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RefinedCovers.creativeTab())) {
            CreativeModeTabItems.append(event::accept);
        }
    }

    private record ForgeRegistryCallback<T>(DeferredRegister<T> registry) implements RegistryCallback<T> {
        @Override
        public <R extends T> Supplier<R> register(final Identifier id, final Supplier<R> value) {
            return this.registry.register(id.getPath(), value);
        }
    }
}
