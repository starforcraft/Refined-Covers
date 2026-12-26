package com.ultramega.refinedcovers.common.cover;

@FunctionalInterface
public interface HoleBorderProvider {
    /**
     * @return the hole border, in pixels, that is needed for a hollow cover on the side the block is facing
     */
    int refinedcovers$getFacingHoleBorder();
}
