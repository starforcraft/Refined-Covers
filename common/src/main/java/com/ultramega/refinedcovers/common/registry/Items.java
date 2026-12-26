package com.ultramega.refinedcovers.common.registry;

import com.ultramega.refinedcovers.common.cover.CoverType;
import com.ultramega.refinedcovers.common.item.CoverItem;

import com.refinedmods.refinedstorage.common.content.RegistryCallback;

import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

public final class Items {
    public static final Items INSTANCE = new Items();

    @Nullable
    private Supplier<CoverItem> cover;
    @Nullable
    private Supplier<CoverItem> hollowCover;

    private Items() {
    }

    public void register(final RegistryCallback<Item> callback) {
        this.cover = callback.register(ContentIds.COVER, () -> new CoverItem(ContentIds.COVER, CoverType.SOLID));
        this.hollowCover = callback.register(ContentIds.HOLLOW_COVER, () -> new CoverItem(ContentIds.HOLLOW_COVER, CoverType.HOLLOW));
    }

    public CoverItem getCover(final CoverType type) {
        return switch (type) {
            case SOLID -> this.getCover();
            case HOLLOW -> this.getHollowCover();
        };
    }

    public CoverItem getCover() {
        return requireNonNull(this.cover).get();
    }

    public CoverItem getHollowCover() {
        return requireNonNull(this.hollowCover).get();
    }
}
