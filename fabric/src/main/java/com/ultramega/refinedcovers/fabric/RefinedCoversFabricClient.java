package com.ultramega.refinedcovers.fabric;

import com.ultramega.refinedcovers.common.registry.ContentIds;
import com.ultramega.refinedcovers.common.render.CoverItemModel;
import com.ultramega.refinedcovers.common.render.CoverModels;
import com.ultramega.refinedcovers.common.render.CoverPreviewRenderer;
import com.ultramega.refinedcovers.common.render.CoverRenderer;
import com.ultramega.refinedcovers.fabric.render.CoverableBlockStateModel;
import com.ultramega.refinedcovers.fabric.render.FabricModelAccess;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.item.ItemModels;

public final class RefinedCoversFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CoverModels.setAccess(new FabricModelAccess());
        ModelLoadingPlugin.register(CoverableBlockStateModel::wrapModels);
        ItemModels.ID_MAPPER.put(ContentIds.COVER, CoverItemModel.Unbaked.CODEC);
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            CoverRenderer.submitBreakingAnimation(context.levelState(), context.submitNodeCollector(), context.poseStack());
            CoverPreviewRenderer.submit(context.levelState(), context.submitNodeCollector(), context.poseStack());
        });
    }
}
