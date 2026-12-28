package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverPlacement;
import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.item.CoverItem;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Shows a translucent version of the cover in the hand of the player, at the place where it would end up.
 */
public final class CoverPreviewRenderer {
    private static final int ALPHA = 160;
    private static final long PLACED_DURATION = 100;

    @Nullable
    private static Preview lastPreview;
    private static long lastPreviewTime;

    private CoverPreviewRenderer() {
    }

    public static void submit(final LevelRenderState renderState,
                              final SubmitNodeCollector collector,
                              final PoseStack poseStack) {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        final Vec3 cameraPos = renderState.cameraRenderState.pos;
        final Preview preview = createPreview(level, minecraft.player, minecraft.hitResult);
        if (preview != null) {
            submitPreview(level, preview, cameraPos, collector, poseStack);
        }
        if (lastPreview != null && !lastPreview.equals(preview) && isWaitingForMesh(level, lastPreview)) {
            submitPreview(level, lastPreview, cameraPos, collector, poseStack);
        } else {
            lastPreview = preview;
            lastPreviewTime = Util.getMillis();
        }
    }

    /**
     * A cover that was just placed is only visible once the mesh of its chunk is rebuilt. Without the preview, there would be nothing to see until then.
     */
    private static boolean isWaitingForMesh(final ClientLevel level, final Preview preview) {
        return preview.cover.equals(CoverManager.getCovers(level, preview.pos).get(preview.side)) && Util.getMillis() - lastPreviewTime < PLACED_DURATION;
    }

    private static void submitPreview(final ClientLevel level,
                                      final Preview preview,
                                      final Vec3 cameraPos,
                                      final SubmitNodeCollector collector,
                                      final PoseStack poseStack) {
        final BlockPos pos = preview.pos;
        poseStack.pushPose();
        poseStack.translate(pos.getX() - cameraPos.x(), pos.getY() - cameraPos.y(), pos.getZ() - cameraPos.z());
        collector.submitCustomGeometry(
            poseStack,
            RenderTypes.translucentMovingBlock(),
            (pose, buffer) -> render(level, preview, pose, buffer)
        );
        poseStack.popPose();
    }

    @Nullable
    private static Preview createPreview(final ClientLevel level,
                                         final Player player,
                                         @Nullable final HitResult hitResult) {
        if (!(hitResult instanceof BlockHitResult blockHitResult) || hitResult.getType() == HitResult.Type.MISS) {
            return null;
        }
        final ItemStack stack = getHeldCover(player);
        if (!(stack.getItem() instanceof CoverItem coverItem)) {
            return null;
        }
        final CoverPlacement placement = CoverPlacement.find(
            level,
            blockHitResult.getBlockPos(),
            blockHitResult.getDirection(),
            coverItem.getCover(stack)
        );
        return placement != null && placement.isAllowed(player, stack)
            ? new Preview(placement.pos(), placement.side(), placement.cover())
            : null;
    }

    private static ItemStack getHeldCover(final Player player) {
        for (final InteractionHand hand : InteractionHand.values()) {
            final ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof CoverItem || stack.getItem() instanceof BlockItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Goes through the same steps as the mesh of a chunk, so the lighting doesn't change once the cover is placed.
     */
    private static void render(final ClientLevel level,
                               final Preview preview,
                               final PoseStack.Pose pose,
                               final VertexConsumer buffer) {
        final Minecraft minecraft = Minecraft.getInstance();
        final BlockPos pos = preview.pos;
        final BlockState state = level.getBlockState(pos);
        final Covers covers = Covers.EMPTY.with(preview.side, preview.cover);
        new ModelBlockRenderer(
            minecraft.options.ambientOcclusion().get(),
            true,
            minecraft.getBlockColors()
        ).tesselateBlock(
            (_, _, _, quad, instance) -> {
                // The game would look up the tint index for the cable instead of the cover
                final int tint = CoverTints.getColor(covers, quad.materialInfo().tintIndex(), level, pos);
                instance.multiplyColor(ARGB.color(ALPHA, tint));
                buffer.putBakedQuad(pose, quad, instance);
            },
            0,
            0,
            0,
            level,
            pos,
            state,
            createModel(level, state, preview),
            state.getSeed(pos)
        );
    }

    private static BlockStateModel createModel(final ClientLevel level, final BlockState state, final Preview preview) {
        final BlockPos pos = preview.pos;
        final Direction side = preview.side;
        final Cover cover = preview.cover;
        final CoverGeometry geometry = CoverGeometry.createPreview(
            side,
            cover,
            CoverShapes.getHoleBorder(state, side, cover),
            CoverManager.getCovers(level, pos),
            new LevelNeighbors(level, pos)
        );
        return new SingleVariant(CoverModels.get(cover.state(), level, pos, side).getPart(geometry));
    }

    // Is remembered for longer than a frame, so this shouldn't keep the block entity or the level alive
    private record Preview(BlockPos pos, Direction side, Cover cover) {
    }
}
