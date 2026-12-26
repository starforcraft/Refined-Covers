package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.CoverShapes;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * A rectangular quad that is on the outside of a block. Smaller pieces can be cut out of it, without changing the way the texture is laid out on the block.
 */
final class FaceQuad {
    private static final float MAX_DISTANCE_TO_FACE = 0.01F;
    private static final float EPSILON = 1.0E-4F;

    private final BakedQuad quad;
    private final Direction direction;
    private final Direction.Axis axisU;
    private final Direction.Axis axisV;
    private final float minU;
    private final float minV;
    private final float maxU;
    private final float maxV;
    // The vertex that is at the lowest position, and the ones that are next to it on the U and V axis
    private final long origin;
    private final long alongU;
    private final long alongV;

    private FaceQuad(final BakedQuad quad,
                     final float minU,
                     final float minV,
                     final float maxU,
                     final float maxV,
                     final long origin,
                     final long alongU,
                     final long alongV) {
        this.quad = quad;
        this.direction = quad.direction();
        this.axisU = CoverShapes.getAxisU(this.direction);
        this.axisV = CoverShapes.getAxisV(this.direction);
        this.minU = minU;
        this.minV = minV;
        this.maxU = maxU;
        this.maxV = maxV;
        this.origin = origin;
        this.alongU = alongU;
        this.alongV = alongV;
    }

    /**
     * @param quad the quad of a block model
     * @return the face quad, or null if the quad isn't a rectangle on the outside of the block
     */
    @Nullable
    static FaceQuad create(final BakedQuad quad) {
        final Direction direction = quad.direction();
        final Direction.Axis axisU = CoverShapes.getAxisU(direction);
        final Direction.Axis axisV = CoverShapes.getAxisV(direction);
        final float face = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
        float minU = Float.MAX_VALUE;
        float minV = Float.MAX_VALUE;
        float maxU = -Float.MAX_VALUE;
        float maxV = -Float.MAX_VALUE;
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; ++i) {
            final Vector3fc position = quad.position(i);
            if (Math.abs(get(position, direction.getAxis()) - face) > MAX_DISTANCE_TO_FACE) {
                return null;
            }
            minU = Math.min(minU, get(position, axisU));
            minV = Math.min(minV, get(position, axisV));
            maxU = Math.max(maxU, get(position, axisU));
            maxV = Math.max(maxV, get(position, axisV));
        }
        final int origin = findVertex(quad, axisU, minU, axisV, minV);
        final int alongU = findVertex(quad, axisU, maxU, axisV, minV);
        final int alongV = findVertex(quad, axisU, minU, axisV, maxV);
        if (origin == -1 || alongU == -1 || alongV == -1 || findVertex(quad, axisU, maxU, axisV, maxV) == -1) {
            return null;
        }
        if (maxU - minU < EPSILON || maxV - minV < EPSILON) {
            return null;
        }
        return new FaceQuad(quad, minU, minV, maxU, maxV, quad.packedUV(origin), quad.packedUV(alongU), quad.packedUV(alongV));
    }

    private static int findVertex(final BakedQuad quad,
                                  final Direction.Axis axisU,
                                  final float u,
                                  final Direction.Axis axisV,
                                  final float v) {
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; ++i) {
            final Vector3fc position = quad.position(i);
            if (Math.abs(get(position, axisU) - u) < EPSILON && Math.abs(get(position, axisV) - v) < EPSILON) {
                return i;
            }
        }
        return -1;
    }

    private static float get(final Vector3fc position, final Direction.Axis axis) {
        return switch (axis) {
            case X -> position.x();
            case Y -> position.y();
            case Z -> position.z();
        };
    }

    Direction getDirection() {
        return this.direction;
    }

    /**
     * Cuts out the part that is on the face of the given box, and moves it to that face.
     *
     * @param access     the model access
     * @param box        the box
     * @param tintOffset is added to the tint index of the quad
     * @return the piece, or null if this quad isn't on that face
     */
    @Nullable
    BakedQuad cut(final ModelAccess access, final AABB box, final int tintOffset) {
        final float fromU = Math.max(this.minU, (float) box.min(this.axisU));
        final float fromV = Math.max(this.minV, (float) box.min(this.axisV));
        final float toU = Math.min(this.maxU, (float) box.max(this.axisU));
        final float toV = Math.min(this.maxV, (float) box.max(this.axisV));
        if (toU - fromU < EPSILON || toV - fromV < EPSILON) {
            return null;
        }
        final float face = (float) (this.direction.getAxisDirection() == Direction.AxisDirection.POSITIVE
            ? box.max(this.direction.getAxis())
            : box.min(this.direction.getAxis()));
        final List<Vector3fc> positions = new ArrayList<>(BakedQuad.VERTEX_COUNT);
        final long[] packedUvs = new long[BakedQuad.VERTEX_COUNT];
        final float middleU = (this.minU + this.maxU) / 2;
        final float middleV = (this.minV + this.maxV) / 2;
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; ++i) {
            // The order of the vertices has to stay the same, as the lighting depends on it
            final Vector3fc original = this.quad.position(i);
            final float u = get(original, this.axisU) < middleU ? fromU : toU;
            final float v = get(original, this.axisV) < middleV ? fromV : toV;
            positions.add(this.createPosition(face, u, v));
            packedUvs[i] = this.getPackedUv(u, v);
        }
        final int tintIndex = this.quad.materialInfo().tintIndex();
        return access.copyQuad(
            this.quad,
            positions,
            packedUvs,
            tintIndex < 0 || tintIndex >= CoverTints.TINTS_PER_SIDE ? -1 : tintIndex + tintOffset
        );
    }

    private Vector3f createPosition(final float face, final float u, final float v) {
        return switch (this.direction.getAxis()) {
            case X -> new Vector3f(face, v, u);
            case Y -> new Vector3f(u, face, v);
            case Z -> new Vector3f(u, v, face);
        };
    }

    private long getPackedUv(final float u, final float v) {
        final float progressU = (u - this.minU) / (this.maxU - this.minU);
        final float progressV = (v - this.minV) / (this.maxV - this.minV);
        final float originU = UVPair.unpackU(this.origin);
        final float originV = UVPair.unpackV(this.origin);
        return UVPair.pack(
            Mth.lerp(progressU, originU, UVPair.unpackU(this.alongU)) + progressV * (UVPair.unpackU(this.alongV) - originU),
            Mth.lerp(progressU, originV, UVPair.unpackV(this.alongU)) + progressV * (UVPair.unpackV(this.alongV) - originV)
        );
    }
}
