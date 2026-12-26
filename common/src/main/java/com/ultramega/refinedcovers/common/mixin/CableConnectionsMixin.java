package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.Covers;

import com.refinedmods.refinedstorage.common.networking.CableConnections;

import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CableConnections.class)
public abstract class CableConnectionsMixin {
    // The covers are dropped when dismantling a device, so they can't be saved on the item as well
    @Inject(method = "stripTag", at = @At("TAIL"))
    private static void refinedcovers$stripCovers(final CompoundTag tag, final CallbackInfo ci) {
        tag.remove(Covers.TAG);
    }
}
