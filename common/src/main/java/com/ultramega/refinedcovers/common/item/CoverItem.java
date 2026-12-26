package com.ultramega.refinedcovers.common.item;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverType;
import com.ultramega.refinedcovers.common.registry.DataComponents;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.HelpTooltipComponent;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import java.util.Optional;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversTranslation;

public class CoverItem extends Item {
    public static final Block DEFAULT_BLOCK = Blocks.STONE_BRICKS;

    private final CoverType type;
    private final Component helpText;

    public CoverItem(final Identifier id, final CoverType type) {
        super(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id))
            .component(DataComponents.INSTANCE.getCoverBlock(), DEFAULT_BLOCK));
        this.type = type;
        this.helpText = createRefinedCoversTranslation("item", id.getPath() + ".help");
    }

    public CoverType getType() {
        return this.type;
    }

    public ItemStack createStack(final Block block) {
        return this.createStack(block, 1);
    }

    public ItemStack createStack(final Block block, final int count) {
        final ItemStack stack = new ItemStack(this, count);
        stack.set(DataComponents.INSTANCE.getCoverBlock(), block);
        return stack;
    }

    public static Block getBlock(final ItemStack stack) {
        return stack.getOrDefault(DataComponents.INSTANCE.getCoverBlock(), DEFAULT_BLOCK);
    }

    @Override
    public InteractionResult useOn(final UseOnContext context) {
        final BlockPos pos = context.getClickedPos();
        final Direction side = context.getClickedFace();
        final InteractionResult result = this.place(context, pos, side);
        if (result != InteractionResult.PASS) {
            return result;
        }
        // The outside of a cable is hard to reach: also support clicking on the block that is next to it.
        return this.place(context, pos.relative(side), side.getOpposite());
    }

    private InteractionResult place(final UseOnContext context, final BlockPos pos, final Direction side) {
        final Level level = context.getLevel();
        final Player player = context.getPlayer();
        final ItemStack stack = context.getItemInHand();
        final Cover cover = new Cover(getBlock(stack), this.type);
        final AbstractCableLikeBlockEntity<?> blockEntity = CoverManager.getCoverable(level, pos);
        if (blockEntity == null || !CoverManager.canPlace(blockEntity, side, cover)) {
            return InteractionResult.PASS;
        }
        if (player != null && (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, side, stack))) {
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (player instanceof ServerPlayer serverPlayer && !this.canBuild(blockEntity, serverPlayer, stack)) {
                return InteractionResult.FAIL;
            }
            CoverManager.setCover(serverLevel, blockEntity, side, cover);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, blockEntity.getBlockState()));
        }
        this.playSound(level, player, pos, cover);
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    private boolean canBuild(final AbstractCableLikeBlockEntity<?> blockEntity,
                             final ServerPlayer player,
                             final ItemStack stack) {
        if (blockEntity.getContainerProvider().canBuild(player)) {
            return true;
        }
        RefinedStorageApi.INSTANCE.sendNoPermissionMessage(
            player,
            createTranslation("misc", "no_permission.build.place", stack.getHoverName())
        );
        return false;
    }

    private void playSound(final Level level, @Nullable final Player player, final BlockPos pos, final Cover cover) {
        final SoundType soundType = cover.state().getSoundType();
        level.playSound(
            player,
            pos,
            soundType.getPlaceSound(),
            SoundSource.BLOCKS,
            (soundType.getVolume() + 1.0F) / 2.0F,
            soundType.getPitch() * 0.8F
        );
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(final ItemStack stack,
                                final Item.TooltipContext context,
                                final TooltipDisplay display,
                                final Consumer<Component> builder,
                                final TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        builder.accept(getBlock(stack).getName().withStyle(ChatFormatting.GRAY));
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(final ItemStack stack) {
        return Optional.of(new HelpTooltipComponent(this.helpText));
    }
}
