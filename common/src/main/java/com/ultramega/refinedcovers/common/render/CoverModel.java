package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.CoverShapes;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

/**
 * Creates the models of all covers that look like the same block and are connected in the same way. Every model is only created once.
 */
public final class CoverModel {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Vector3fc MIN = new Vector3f(0, 0, 0);
    private static final Vector3fc MAX = new Vector3f(1, 1, 1);

    private final ModelAccess access;
    private final Map<Direction, List<FaceQuad>> faces;
    private final Map<Direction, List<FaceQuad>> unconnectedFaces;
    private final Map<Direction, List<FaceQuad>> holderFaces;
    private final Material.Baked particleMaterial;
    private final boolean opaque;
    private final Map<CoverGeometry, BlockStateModelPart> parts = new ConcurrentHashMap<>();

    /**
     * @param access           the model access
     * @param quads            the quads of the block model
     * @param particleMaterial is used for the sides that the block model has no suitable quads for
     * @param holderFaces      the quads for the rod between the cover and the cable
     * @param opaque           whether nothing can be seen through the cover
     * @param unconnected      the model of a cover with nothing around it, or null if this is that model
     */
    CoverModel(final ModelAccess access,
               final List<BakedQuad> quads,
               final Material.Baked particleMaterial,
               final Map<Direction, List<FaceQuad>> holderFaces,
               final boolean opaque,
               @Nullable final CoverModel unconnected) {
        this.access = access;
        this.particleMaterial = particleMaterial;
        this.faces = createFaces(
            quads,
            unconnected == null ? createFullFaces(access, particleMaterial) : unconnected.faces
        );
        this.unconnectedFaces = unconnected == null ? this.faces : unconnected.faces;
        this.holderFaces = holderFaces;
        this.opaque = opaque;
    }

    private static Map<Direction, List<FaceQuad>> createFaces(final List<BakedQuad> quads,
                                                              final Map<Direction, List<FaceQuad>> fallback) {
        final Map<Direction, List<FaceQuad>> faces = new EnumMap<>(Direction.class);
        for (final BakedQuad quad : quads) {
            final FaceQuad face = FaceQuad.create(quad);
            if (face != null) {
                faces.computeIfAbsent(face.getDirection(), direction -> new ArrayList<>()).add(face);
            }
        }
        fallback.forEach(faces::putIfAbsent);
        return faces;
    }

    /**
     * @param access   the model access
     * @param material the material
     * @return the quads of a full block that looks the same on all sides
     */
    static Map<Direction, List<FaceQuad>> createFullFaces(final ModelAccess access, final Material.Baked material) {
        final Map<Direction, List<FaceQuad>> faces = new EnumMap<>(Direction.class);
        for (final Direction direction : DIRECTIONS) {
            faces.put(direction, List.of(createFullFace(access, direction, material)));
        }
        return faces;
    }

    private static FaceQuad createFullFace(final ModelAccess access,
                                           final Direction direction,
                                           final Material.Baked material) {
        final List<Vector3fc> positions = new ArrayList<>(BakedQuad.VERTEX_COUNT);
        final long[] packedUvs = new long[BakedQuad.VERTEX_COUNT];
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; ++i) {
            positions.add(FaceInfo.fromFacing(direction).getVertexInfo(i).select(MIN, MAX));
            packedUvs[i] = UVPair.pack(
                material.sprite().getU(i < 2 ? 0 : 1),
                material.sprite().getV(i == 0 || i == 3 ? 0 : 1)
            );
        }
        return requireNonNull(FaceQuad.create(access.createQuad(material, direction, positions, packedUvs)));
    }

    public Material.Baked getParticleMaterial() {
        return this.particleMaterial;
    }

    /**
     * @param geometry what has to be drawn
     * @return the model, with the tint indices of {@link CoverTints}
     */
    public BlockStateModelPart getPart(final CoverGeometry geometry) {
        final BlockStateModelPart part = this.parts.get(geometry);
        if (part != null) {
            return part;
        }
        final BlockStateModelPart newPart = new SimpleModelWrapper(
            this.createQuads(geometry, CoverTints.getOffset(geometry.side())),
            true,
            this.particleMaterial
        );
        final BlockStateModelPart existingPart = this.parts.putIfAbsent(geometry, newPart);
        return existingPart == null ? newPart : existingPart;
    }

    /**
     * @param geometry   what has to be drawn
     * @param tintOffset is added to all tint indices
     * @return the quads
     */
    QuadCollection createQuads(final CoverGeometry geometry, final int tintOffset) {
        final QuadConsumer consumer = new QuadConsumer(this.access, tintOffset);
        this.addOutsideAndInside(consumer, geometry);
        this.addEdges(consumer, geometry);
        if (geometry.isHollow()) {
            this.addHole(consumer, geometry);
        } else {
            this.addHolder(consumer, geometry);
        }
        return consumer.builder.build();
    }

    private void addOutsideAndInside(final QuadConsumer consumer, final CoverGeometry geometry) {
        final Direction side = geometry.side();
        final Direction inside = side.getOpposite();
        if (geometry.outsideVisible()) {
            final AABB plate = createPlate(
                side,
                geometry.getOutsideInset(0),
                geometry.getOutsideInset(1),
                geometry.getOutsideInset(2),
                geometry.getOutsideInset(3)
            );
            this.addPlate(consumer, geometry, plate, side, side);
        }
        final AABB plate = createPlate(
            side,
            geometry.getInsideInset(0),
            geometry.getInsideInset(1),
            geometry.getInsideInset(2),
            geometry.getInsideInset(3)
        );
        this.addPlate(consumer, geometry, plate, inside, null);
    }

    private static AABB createPlate(final Direction side,
                                    final int insetMinU,
                                    final int insetMaxU,
                                    final int insetMinV,
                                    final int insetMaxV) {
        return CoverShapes.createBox(
            side,
            0,
            CoverShapes.THICKNESS,
            insetMinU,
            CoverShapes.SIZE - insetMaxU,
            insetMinV,
            CoverShapes.SIZE - insetMaxV
        );
    }

    private void addPlate(final QuadConsumer consumer,
                          final CoverGeometry geometry,
                          final AABB plate,
                          final Direction direction,
                          @Nullable final Direction cullFace) {
        final List<FaceQuad> quads = this.faces.get(direction);
        if (!geometry.isHollow()) {
            consumer.add(quads, plate, cullFace);
            return;
        }
        final Direction side = geometry.side();
        final int start = geometry.holeBorder();
        final int end = CoverShapes.SIZE - geometry.holeBorder();
        // Two parts over the whole width, with the two other ones in between
        addPart(consumer, quads, plate, createPart(side, 0, CoverShapes.SIZE, 0, start), cullFace);
        addPart(consumer, quads, plate, createPart(side, 0, CoverShapes.SIZE, end, CoverShapes.SIZE), cullFace);
        addPart(consumer, quads, plate, createPart(side, 0, start, start, end), cullFace);
        addPart(consumer, quads, plate, createPart(side, end, CoverShapes.SIZE, start, end), cullFace);
    }

    private static AABB createPart(final Direction side,
                                   final int minU,
                                   final int maxU,
                                   final int minV,
                                   final int maxV) {
        return CoverShapes.createBox(side, 0, CoverShapes.THICKNESS, minU, maxU, minV, maxV);
    }

    private static void addPart(final QuadConsumer consumer,
                                final List<FaceQuad> quads,
                                final AABB plate,
                                final AABB part,
                                @Nullable final Direction cullFace) {
        if (plate.intersects(part)) {
            consumer.add(quads, plate.intersect(part), cullFace);
        }
    }

    private void addEdges(final QuadConsumer consumer, final CoverGeometry geometry) {
        for (int i = 0; i < CoverGeometry.EDGES; ++i) {
            if (!geometry.isEdgeVisible(i)) {
                continue;
            }
            final boolean alongU = i >= CoverGeometry.EDGES / 2;
            final AABB plate = createPlate(
                geometry.side(),
                alongU ? geometry.getEdgeInset(0) : 0,
                alongU ? geometry.getEdgeInset(1) : 0,
                alongU ? 0 : geometry.getEdgeInset(2),
                alongU ? 0 : geometry.getEdgeInset(3)
            );
            final Direction edge = CoverGeometry.getEdge(geometry.side(), i);
            consumer.add(this.faces.get(edge), plate, edge);
        }
    }

    private void addHole(final QuadConsumer consumer, final CoverGeometry geometry) {
        final int start = geometry.holeBorder();
        final int end = CoverShapes.SIZE - geometry.holeBorder();
        final AABB hole = createPart(geometry.side(), start, end, start, end);
        for (int i = 0; i < CoverGeometry.EDGES; ++i) {
            // If this is the case, there is nothing left between the edge and the hole
            if (geometry.getOutsideInset(i) >= start) {
                continue;
            }
            // The inside of the hole at this edge is facing away from the edge. There is nothing next to it that it could be connected to.
            final Direction edge = CoverGeometry.getEdge(geometry.side(), i);
            consumer.add(this.unconnectedFaces.get(edge.getOpposite()), flip(hole, edge), null);
        }
    }

    private static AABB flip(final AABB box, final Direction direction) {
        return box.move(direction.getUnitVec3().scale(box.max(direction.getAxis()) - box.min(direction.getAxis())));
    }

    private void addHolder(final QuadConsumer consumer, final CoverGeometry geometry) {
        final AABB holder = CoverShapes.createBox(
            geometry.side(),
            CoverShapes.THICKNESS,
            CoverShapes.HOLDER_DEPTH,
            CoverShapes.HOLDER_START,
            CoverShapes.HOLDER_END,
            CoverShapes.HOLDER_START,
            CoverShapes.HOLDER_END
        );
        for (int i = 0; i < CoverGeometry.EDGES; ++i) {
            consumer.add(this.holderFaces.get(CoverGeometry.getEdge(geometry.side(), i)), holder, null);
        }
        // The end of the holder touches the cover, so it can only be seen through the cover
        if (!this.opaque) {
            consumer.add(this.holderFaces.get(geometry.side()), holder, null);
        }
    }

    private record QuadConsumer(ModelAccess access, int tintOffset, QuadCollection.Builder builder) {
        private QuadConsumer(final ModelAccess access, final int tintOffset) {
            this(access, tintOffset, new QuadCollection.Builder());
        }

        private void add(final List<FaceQuad> quads, final AABB box, @Nullable final Direction cullFace) {
            for (final FaceQuad quad : quads) {
                final BakedQuad piece = quad.cut(this.access, box, this.tintOffset);
                if (piece == null) {
                    continue;
                }
                if (cullFace == null) {
                    this.builder.addUnculledFace(piece);
                } else {
                    this.builder.addCulledFace(cullFace, piece);
                }
            }
        }
    }
}
