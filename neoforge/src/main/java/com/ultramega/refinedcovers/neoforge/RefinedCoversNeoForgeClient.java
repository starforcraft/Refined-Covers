package com.ultramega.refinedcovers.neoforge;

import com.ultramega.refinedcovers.common.RefinedCovers;
import com.ultramega.refinedcovers.common.registry.ContentIds;
import com.ultramega.refinedcovers.common.render.CoverItemModel;
import com.ultramega.refinedcovers.common.render.CoverModels;
import com.ultramega.refinedcovers.common.render.CoverPreviewRenderer;
import com.ultramega.refinedcovers.common.render.CoverRenderer;
import com.ultramega.refinedcovers.neoforge.render.CoverBlockExtensions;
import com.ultramega.refinedcovers.neoforge.render.CoverableBlockStateModel;
import com.ultramega.refinedcovers.neoforge.render.NeoForgeModelAccess;

import com.refinedmods.refinedstorage.common.networking.CableBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = RefinedCovers.MOD_ID, dist = Dist.CLIENT)
public final class RefinedCoversNeoForgeClient {
    public RefinedCoversNeoForgeClient(final IEventBus eventBus) {
        CoverModels.setAccess(new NeoForgeModelAccess());
        eventBus.addListener(CoverableBlockStateModel::wrapModels);
        eventBus.addListener(RefinedCoversNeoForgeClient::registerItemModels);
        eventBus.addListener(RefinedCoversNeoForgeClient::registerClientExtensions);
        NeoForge.EVENT_BUS.addListener(RefinedCoversNeoForgeClient::submitGeometry);
    }

    private static void registerItemModels(final RegisterItemModelsEvent event) {
        event.register(ContentIds.COVER, CoverItemModel.Unbaked.CODEC);
    }

    private static void submitGeometry(final SubmitCustomGeometryEvent event) {
        CoverRenderer.submitBreakingAnimation(event.getLevelRenderState(), event.getSubmitNodeCollector(), event.getPoseStack());
        CoverPreviewRenderer.submit(event.getLevelRenderState(), event.getSubmitNodeCollector(), event.getPoseStack());
    }

    private static void registerClientExtensions(final RegisterClientExtensionsEvent event) {
        final Block[] blocks = BuiltInRegistries.BLOCK.stream()
            .filter(block -> block instanceof CableBlock || block instanceof AbstractDirectionalCableBlock)
            .filter(block -> !event.isBlockRegistered(block))
            .toArray(Block[]::new);
        if (blocks.length > 0) {
            event.registerBlock(new CoverBlockExtensions(), blocks);
        }
    }
}
