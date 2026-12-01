package com.starfantasy.pigworld.enchantment;

import java.util.function.Supplier;

public final class UnbreakableSelection {
    private static final ThreadLocal<Boolean> FILTER_UNBREAKABLE = new ThreadLocal<>();

    private UnbreakableSelection() {}

    public static boolean isFiltering() {
        return Boolean.TRUE.equals(FILTER_UNBREAKABLE.get());
    }

    public static <T> T withoutUnbreakable(Supplier<T> action) {
        Boolean previous = FILTER_UNBREAKABLE.get();
        FILTER_UNBREAKABLE.set(true);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                FILTER_UNBREAKABLE.remove();
            } else {
                FILTER_UNBREAKABLE.set(previous);
            }
        }
    }
}
