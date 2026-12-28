package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverAttachment;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverType;
import com.ultramega.refinedcovers.common.cover.Covers;

import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;
import com.refinedmods.refinedstorage.common.support.direction.DefaultDirectionType;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;

import static com.ultramega.refinedcovers.common.GameTestUtil.CENTER;
import static com.ultramega.refinedcovers.common.GameTestUtil.HOLLOW;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.TAG_ATTACHMENTS;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.createPlayer;
import static com.ultramega.refinedcovers.common.GameTestUtil.getBlockEntity;
import static com.ultramega.refinedcovers.common.GameTestUtil.getCovers;
import static com.ultramega.refinedcovers.common.GameTestUtil.middle;
import static com.ultramega.refinedcovers.common.GameTestUtil.setCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.setDevices;
import static com.ultramega.refinedcovers.common.GameTestUtil.sneak;
import static com.ultramega.refinedcovers.common.GameTestUtil.use;
import static com.ultramega.refinedcovers.common.GameTestUtil.whenReady;

public final class CoverStorageTest {
    private CoverStorageTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldSaveAndLoad(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        setCover(helper, CENTER, Direction.WEST, HOLLOW);
        final HolderLookup.Provider registries = helper.getLevel().registryAccess();
        final CompoundTag tag = getBlockEntity(helper, CENTER).saveWithFullMetadata(registries);
        helper.assertValueEqual(load(helper, CENTER, tag), getCovers(helper, CENTER), "Loaded covers");
        helper.assertValueEqual(load(helper, CENTER, tag).toMap(), Map.of(
            Direction.UP, SOLID,
            Direction.WEST, HOLLOW
        ), "Loaded covers");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldSaveAndLoadOnEveryDevice(final GameTestHelper helper) {
        final HolderLookup.Provider registries = helper.getLevel().registryAccess();
        setDevices(helper).forEach((pos, state) -> {
            setCover(helper, pos, state.getValue(DefaultDirectionType.FACE_CLICKED.getProperty()), HOLLOW);
            final CompoundTag tag = getBlockEntity(helper, pos).saveWithFullMetadata(registries);
            helper.assertValueEqual(load(helper, pos, tag), getCovers(helper, pos), "Loaded covers of " + state);
        });
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldOnlyLoseCoverOfMissingBlock(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        setCover(helper, CENTER, Direction.WEST, HOLLOW);
        final CompoundTag tag = getBlockEntity(helper, CENTER).saveWithFullMetadata(helper.getLevel().registryAccess());
        // This is what happens if a mod gets removed
        tag.getCompoundOrEmpty(TAG_ATTACHMENTS)
            .getCompoundOrEmpty(Covers.ID.toString())
            .getCompoundOrEmpty("up")
            .putString("block", "missing:block");
        helper.assertValueEqual(load(helper, CENTER, tag).toMap(), Map.of(Direction.WEST, HOLLOW), "Loaded covers");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldLoadCoversNextToUnknownAttachment(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        final CompoundTag tag = getBlockEntity(helper, CENTER).saveWithFullMetadata(helper.getLevel().registryAccess());
        // This is what happens if another addon gets removed
        tag.getCompoundOrEmpty(TAG_ATTACHMENTS).put("missing:attachment", new CompoundTag());
        helper.assertValueEqual(load(helper, CENTER, tag).toMap(), Map.of(Direction.UP, SOLID), "Loaded covers");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldTransformSavedCovers(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        setCover(helper, CENTER, Direction.WEST, HOLLOW);
        final CompoundTag tag = getBlockEntity(helper, CENTER).saveWithFullMetadata(helper.getLevel().registryAccess());
        CoverAttachment.transformSavedCovers(tag, Mirror.FRONT_BACK, Rotation.CLOCKWISE_90);
        helper.assertValueEqual(load(helper, CENTER, tag).toMap(), Map.of(
            Direction.UP, SOLID,
            Direction.SOUTH, HOLLOW
        ), "Loaded covers");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldOnlyFindSavedCoversIfThereAreAny(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        final HolderLookup.Provider registries = helper.getLevel().registryAccess();
        final AbstractCableLikeBlockEntity<?> blockEntity = getBlockEntity(helper, CENTER);
        final CompoundTag tag = blockEntity.saveWithFullMetadata(registries);
        helper.assertFalse(CoverAttachment.hasSavedCovers(tag), "Found covers without attachments");
        final CompoundTag otherAttachments = new CompoundTag();
        otherAttachments.put("missing:attachment", new CompoundTag());
        tag.put(TAG_ATTACHMENTS, otherAttachments);
        helper.assertFalse(CoverAttachment.hasSavedCovers(tag), "Found covers in the data of another attachment");
        setCover(helper, CENTER, Direction.UP, SOLID);
        helper.assertTrue(CoverAttachment.hasSavedCovers(blockEntity.saveWithFullMetadata(registries)), "Covers not found");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldNotSaveAnythingWithoutCovers(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        final HolderLookup.Provider registries = helper.getLevel().registryAccess();
        final AbstractCableLikeBlockEntity<?> blockEntity = getBlockEntity(helper, CENTER);
        helper.assertFalse(blockEntity.saveWithFullMetadata(registries).contains(TAG_ATTACHMENTS), "Saved without covers");
        helper.assertFalse(blockEntity.getUpdateTag(registries).contains(TAG_ATTACHMENTS), "Synced without covers");
        setCover(helper, CENTER, Direction.UP, SOLID);
        helper.assertTrue(blockEntity.saveWithFullMetadata(registries).contains(TAG_ATTACHMENTS), "Not saved");
        helper.assertTrue(blockEntity.getUpdateTag(registries).contains(TAG_ATTACHMENTS), "Not synced");
        setCover(helper, CENTER, Direction.UP, null);
        helper.assertFalse(blockEntity.saveWithFullMetadata(registries).contains(TAG_ATTACHMENTS), "Saved after removal");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldKeepCoversWhenDyed(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        setCover(helper, CENTER, Direction.WEST, HOLLOW);
        whenReady(helper, () -> {
            final ServerPlayer player = createPlayer(helper);
            sneak(player);
            use(helper, player, new ItemStack(Items.RED_DYE), CENTER, Direction.EAST, middle(Direction.EAST, 6 / 16D));
            final Block redCable = com.refinedmods.refinedstorage.common.content.Blocks.INSTANCE.getCable()
                .get(DyeColor.RED);
            helper.assertBlockPresent(redCable, CENTER);
            assertCover(helper, CENTER, Direction.UP, SOLID);
            assertCover(helper, CENTER, Direction.WEST, HOLLOW);
            helper.assertItemEntityNotPresent(com.ultramega.refinedcovers.common.registry.Items.INSTANCE.getCover());
        });
    }

    @MinecraftIntegrationTest
    public static void coversShouldBeImmutable(final GameTestHelper helper) {
        final Covers covers = Covers.EMPTY.with(Direction.UP, SOLID);
        final Covers changed = covers.with(Direction.UP, null).with(Direction.DOWN, HOLLOW);
        helper.assertTrue(Covers.EMPTY.isEmpty(), "The empty covers were changed");
        helper.assertValueEqual(covers.toMap(), Map.of(Direction.UP, SOLID), "Original covers");
        helper.assertValueEqual(changed.toMap(), Map.of(Direction.DOWN, HOLLOW), "Changed covers");
        helper.assertTrue(covers.isBlocked(Direction.UP), "Solid covers should block");
        helper.assertFalse(changed.isBlocked(Direction.DOWN), "Hollow covers shouldn't block");
        helper.assertFalse(changed.isAnyBlocked(), "Hollow covers shouldn't block");
        helper.assertTrue(changed.with(Direction.DOWN, null) == Covers.EMPTY, "Should reuse the empty covers");
        helper.assertValueEqual(
            covers.with(Direction.UP, new Cover(Blocks.STONE, CoverType.SOLID)), covers, "Equal covers");
        helper.succeed();
    }

    private static Covers load(final GameTestHelper helper, final BlockPos pos, final CompoundTag tag) {
        final BlockEntity blockEntity = BlockEntity.loadStatic(
            helper.absolutePos(pos),
            helper.getBlockState(pos),
            tag,
            helper.getLevel().registryAccess()
        );
        if (blockEntity instanceof AbstractCableLikeBlockEntity<?> cable) {
            return CoverManager.getCovers(cable);
        }
        throw helper.assertionException("Block entity wasn't loaded");
    }
}
