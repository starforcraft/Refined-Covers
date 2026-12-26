package com.ultramega.refinedcovers.fabric;

import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;

public final class CableTiersMixinPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
        return FabricLoader.getInstance().isModLoaded("cabletiers");
    }
}
