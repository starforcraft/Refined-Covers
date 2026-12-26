package com.ultramega.refinedcovers.neoforge.mixin.buildinggadgets;

import com.ultramega.refinedcovers.common.cover.Covers;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "com.direwolf20.buildinggadgets2.util.datatypes.StatePos")
public abstract class BuildingGadgetsStatePosMixin {
    // Building Gadgets rotates the block states and positions, but keeps the block entity data as it is
    @ModifyArg(
        method = "rotate90Degrees",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
        ),
        index = 1
    )
    private static Object refinedcovers$rotateCovers(final Object data) {
        if (!(data instanceof CompoundTag tag) || !tag.contains(Covers.TAG)) {
            return data;
        }
        final CompoundTag rotatedTag = tag.copy();
        tag.read(Covers.TAG, Covers.CODEC).ifPresent(covers -> rotatedTag.store(
            Covers.TAG,
            Covers.CODEC,
            covers.transform(Mirror.NONE, Rotation.CLOCKWISE_90)
        ));
        return rotatedTag;
    }
}
