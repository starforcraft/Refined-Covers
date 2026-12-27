package com.ultramega.refinedcovers.fabric.render;

import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.render.CoverRenderer;
import com.ultramega.refinedcovers.common.render.CoverTints;

import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public final class CoverEmitter {
    private CoverEmitter() {
    }

    /**
     * Adds the covers to the model of a block. This is called while building a chunk mesh.
     */
    public static void emitCovers(final QuadEmitter emitter,
                                  final BlockAndTintGetter level,
                                  final BlockPos pos,
                                  final BlockState state,
                                  final Predicate<@Nullable Direction> cullTest) {
        final Covers covers = CoverManager.getCovers(level, pos);
        if (covers.isEmpty()) {
            return;
        }
        emitter.pushTransform(quad -> {
            applyTint(quad, covers, level, pos);
            return true;
        });
        CoverRenderer.collectParts(level, pos, state, part -> part.emitQuads(emitter, cullTest));
        emitter.popTransform();
    }

    // The tint index can't be used, as it would be looked up for the cable instead of the cover
    private static void applyTint(final MutableQuadView quad,
                                  final Covers covers,
                                  final BlockAndTintGetter level,
                                  final BlockPos pos) {
        if (quad.tintIndex() == -1) {
            return;
        }
        final int color = ARGB.opaque(CoverTints.getColor(covers, quad.tintIndex(), level, pos));
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; ++i) {
            quad.color(i, ARGB.multiply(quad.color(i), color));
        }
        quad.tintIndex(-1);
    }
}
