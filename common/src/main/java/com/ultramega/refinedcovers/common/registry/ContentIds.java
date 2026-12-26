package com.ultramega.refinedcovers.common.registry;

import net.minecraft.resources.Identifier;

import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;

public final class ContentIds {
    public static final Identifier COVER = createRefinedCoversIdentifier("cover");
    public static final Identifier HOLLOW_COVER = createRefinedCoversIdentifier("hollow_cover");

    private ContentIds() {
    }
}
