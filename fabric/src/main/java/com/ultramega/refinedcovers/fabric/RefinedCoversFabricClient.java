package com.ultramega.refinedcovers.fabric;

import com.ultramega.refinedcovers.common.registry.ContentIds;
import com.ultramega.refinedcovers.common.render.CoverItemModel;
import com.ultramega.refinedcovers.common.render.CoverModels;
import com.ultramega.refinedcovers.fabric.render.FabricModelAccess;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.item.ItemModels;

public final class RefinedCoversFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CoverModels.setAccess(new FabricModelAccess());
        ItemModels.ID_MAPPER.put(ContentIds.COVER, CoverItemModel.Unbaked.CODEC);
    }
}
