package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;

import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import static com.ultramega.refinedcovers.common.GameTestUtil.HOLLOW;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertConnected;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertSameNetwork;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.getBlockEntity;
import static com.ultramega.refinedcovers.common.GameTestUtil.getNetwork;
import static com.ultramega.refinedcovers.common.GameTestUtil.importer;
import static com.ultramega.refinedcovers.common.GameTestUtil.setCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.whenReady;

public final class CoverRotationTest {
    private static final Vec3i SIZE = new Vec3i(3, 1, 3);
    private static final BlockPos PIVOT = new BlockPos(1, 0, 1);
    private static final BlockPos SOURCE_CORNER = new BlockPos(0, 1, 0);
    private static final BlockPos SOURCE = SOURCE_CORNER.offset(PIVOT);
    private static final BlockPos TARGET = new BlockPos(6, 1, 6);

    private static final Map<Direction, Cover> CABLE_COVERS = Map.of(
        Direction.NORTH, SOLID,
        Direction.EAST, HOLLOW,
        Direction.UP, HOLLOW
    );
    private static final Map<Direction, Cover> IMPORTER_COVERS = Map.of(
        Direction.WEST, SOLID,
        Direction.DOWN, HOLLOW
    );

    private CoverRotationTest() {
    }

    @MinecraftIntegrationTest
    public static void coversShouldRotateWithStructure(final GameTestHelper helper) {
        assertPlacedStructures(helper, false);
    }

    // Jigsaw structures don't update the shapes of their blocks
    @MinecraftIntegrationTest
    public static void coversShouldRotateWithStructureOfKnownShape(final GameTestHelper helper) {
        assertPlacedStructures(helper, true);
    }

    // During world generation, there is no level yet that could update the connections
    @MinecraftIntegrationTest
    public static void connectionsShouldRotateWithoutLevel(final GameTestHelper helper) {
        helper.setBlock(SOURCE, cable());
        helper.setBlock(SOURCE.north(), cable());
        helper.setBlock(SOURCE.east(), cable());
        setCover(helper, SOURCE, Direction.NORTH, SOLID);
        whenReady(helper, List.of(SOURCE), () -> {
            final HolderLookup.Provider registries = helper.getLevel().registryAccess();
            final CompoundTag tag = getBlockEntity(helper, SOURCE).saveWithFullMetadata(registries);
            final BlockEntity blockEntity = BlockEntity.loadStatic(BlockPos.ZERO, cable(), tag, registries);
            if (!(blockEntity instanceof AbstractCableLikeBlockEntity<?> cable)) {
                throw helper.assertionException("Block entity wasn't loaded");
            }
            ((CoverableBlockEntity) cable).refinedcovers$transform(Mirror.FRONT_BACK, Rotation.CLOCKWISE_90);
            for (final Direction side : Direction.values()) {
                helper.assertValueEqual(CoverManager.getCovers(cable).has(side), side == Direction.EAST, "Cover " + side);
                helper.assertValueEqual(cable.getConnections().isConnected(side), side == Direction.NORTH, "Arm " + side);
            }
        });
    }

    private static void assertPlacedStructures(final GameTestHelper helper, final boolean knownShape) {
        helper.setBlock(SOURCE, cable());
        helper.setBlock(SOURCE.north(), cable());
        helper.setBlock(SOURCE.east(), cable());
        helper.setBlock(SOURCE.south(), importer(Direction.SOUTH));
        helper.setBlock(SOURCE.west(), cable());
        CABLE_COVERS.forEach((side, cover) -> setCover(helper, SOURCE, side, cover));
        IMPORTER_COVERS.forEach((side, cover) -> setCover(helper, SOURCE.south(), side, cover));

        final StructureTemplate template = new StructureTemplate();
        final GameTestSequence sequence = helper.startSequence()
            .thenWaitUntil(() -> {
                getNetwork(helper, SOURCE);
                getNetwork(helper, SOURCE.north());
            })
            .thenExecute(() -> template.fillFromWorld(
                helper.getLevel(),
                helper.absolutePos(SOURCE_CORNER),
                SIZE,
                false,
                List.of(Blocks.AIR)
            ));
        for (final Mirror mirror : Mirror.values()) {
            for (final Rotation rotation : Rotation.values()) {
                sequence
                    .thenExecute(() -> place(helper, template, mirror, rotation, knownShape))
                    .thenIdle(3)
                    .thenExecute(() -> assertPlaced(helper, mirror, rotation))
                    .thenExecute(() -> remove(helper))
                    .thenIdle(1);
            }
        }
        sequence.thenSucceed();
    }

    private static void place(final GameTestHelper helper,
                              final StructureTemplate template,
                              final Mirror mirror,
                              final Rotation rotation,
                              final boolean knownShape) {
        final ServerLevel level = helper.getLevel();
        // Mirroring ignores the pivot
        final BlockPos center = StructureTemplate.transform(PIVOT, mirror, rotation, PIVOT);
        final BlockPos pos = helper.absolutePos(TARGET).subtract(center);
        final StructurePlaceSettings settings = new StructurePlaceSettings()
            .setMirror(mirror)
            .setRotation(rotation)
            .setRotationPivot(PIVOT)
            .setKnownShape(knownShape);
        template.placeInWorld(level, pos, pos, settings, level.getRandom(), Block.UPDATE_ALL);
    }

    private static void assertPlaced(final GameTestHelper helper, final Mirror mirror, final Rotation rotation) {
        final BlockPos importerPos = TARGET.relative(transform(Direction.SOUTH, mirror, rotation));
        for (final Direction side : Direction.values()) {
            final Direction newSide = transform(side, mirror, rotation);
            assertCover(helper, TARGET, newSide, CABLE_COVERS.get(side));
            assertCover(helper, importerPos, newSide, IMPORTER_COVERS.get(side));
            if (side.getAxis().isHorizontal()) {
                final boolean connected = side != Direction.NORTH;
                assertSameNetwork(helper, TARGET, TARGET.relative(newSide), connected);
                assertConnected(helper, TARGET, newSide, connected);
                assertConnected(helper, TARGET.relative(newSide), newSide.getOpposite(), connected);
            }
        }
    }

    private static Direction transform(final Direction side, final Mirror mirror, final Rotation rotation) {
        return rotation.rotate(mirror.mirror(side));
    }

    private static void remove(final GameTestHelper helper) {
        helper.setBlock(TARGET, Blocks.AIR);
        Direction.Plane.HORIZONTAL.forEach(side -> helper.setBlock(TARGET.relative(side), Blocks.AIR));
    }
}
