package com.ultramega.refinedcovers.common.cover;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.Codec;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import org.jspecify.annotations.Nullable;

import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;

/**
 * The covers of a block, at most one per side.
 * This has to stay immutable, as the threads that build the chunk meshes read it directly from the block entity.
 */
public final class Covers {
    public static final Covers EMPTY = new Covers(new @Nullable Cover[Direction.values().length]);
    public static final Codec<Covers> CODEC = Codec.unboundedMap(Direction.CODEC, Cover.CODEC)
        .xmap(Covers::of, Covers::toMap);
    public static final Identifier ID = createRefinedCoversIdentifier("covers");

    private static final Direction[] SIDES = Direction.values();
    private static final int BITS_PER_SIDE = 2;
    private static final int SOLID_BIT = 1;
    private static final int HOLLOW_BIT = 2;
    private static final int ALL_SOLID_BITS = 0b01_01_01_01_01_01;

    private final @Nullable Cover[] covers;
    private final int layout;

    private Covers(final @Nullable Cover[] covers) {
        this.covers = covers;
        this.layout = calculateLayout(covers);
    }

    private static int calculateLayout(final @Nullable Cover[] covers) {
        int layout = 0;
        for (int i = 0; i < covers.length; ++i) {
            final Cover cover = covers[i];
            if (cover != null) {
                layout |= (cover.isSolid() ? SOLID_BIT : HOLLOW_BIT) << (i * BITS_PER_SIDE);
            }
        }
        return layout;
    }

    public static Covers of(final Map<Direction, Cover> map) {
        if (map.isEmpty()) {
            return EMPTY;
        }
        final @Nullable Cover[] covers = new @Nullable Cover[SIDES.length];
        map.forEach((side, cover) -> covers[side.ordinal()] = cover);
        return new Covers(covers);
    }

    public Map<Direction, Cover> toMap() {
        final Map<Direction, Cover> map = new EnumMap<>(Direction.class);
        for (final Direction side : SIDES) {
            final Cover cover = this.get(side);
            if (cover != null) {
                map.put(side, cover);
            }
        }
        return map;
    }

    @Nullable
    public Cover get(final Direction side) {
        return this.covers[side.ordinal()];
    }

    public boolean has(final Direction side) {
        return this.get(side) != null;
    }

    public boolean isEmpty() {
        return this.layout == 0;
    }

    /**
     * @param side the side
     * @return true if nothing can connect through the given side
     */
    public boolean isBlocked(final Direction side) {
        return (this.layout & (SOLID_BIT << (side.ordinal() * BITS_PER_SIDE))) != 0;
    }

    public boolean isAnyBlocked() {
        return (this.layout & ALL_SOLID_BITS) != 0;
    }

    public boolean hasSameBlockedSides(final Covers other) {
        return (this.layout & ALL_SOLID_BITS) == (other.layout & ALL_SOLID_BITS);
    }

    /**
     * @return a number that is the same for all covers that have the same cover types on the same sides
     */
    public int getLayout() {
        return this.layout;
    }

    public Covers with(final Direction side, @Nullable final Cover cover) {
        final @Nullable Cover[] newCovers = Arrays.copyOf(this.covers, this.covers.length);
        newCovers[side.ordinal()] = cover;
        final Covers result = new Covers(newCovers);
        return result.isEmpty() ? EMPTY : result;
    }

    /**
     * @return the covers after their block was mirrored first, and then rotated
     */
    public Covers transform(final Mirror mirror, final Rotation rotation) {
        if (this.isEmpty()) {
            return this;
        }
        final @Nullable Cover[] newCovers = new @Nullable Cover[SIDES.length];
        for (final Direction side : SIDES) {
            newCovers[rotation.rotate(mirror.mirror(side)).ordinal()] = this.get(side);
        }
        return new Covers(newCovers);
    }

    @Override
    public boolean equals(final Object o) {
        return this == o || o instanceof Covers other && Arrays.equals(this.covers, other.covers);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(this.covers);
    }

    @Override
    public String toString() {
        return "Covers" + this.toMap();
    }
}
