package com.ultramega.refinedcovers.common.cover;

import com.refinedmods.refinedstorage.common.api.networking.CableAttachment;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachmentContext;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachmentType;

import com.mojang.serialization.Codec;

public final class CoverAttachmentType implements CableAttachmentType<Covers> {
    public static final CoverAttachmentType INSTANCE = new CoverAttachmentType();

    private CoverAttachmentType() {
    }

    @Override
    public Codec<Covers> getCodec() {
        return Covers.CODEC;
    }

    @Override
    public CableAttachment<Covers> create(final CableAttachmentContext context) {
        return new CoverAttachment(context);
    }
}
