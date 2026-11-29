package dev.godshards;

import java.util.Locale;

/** Pure countdown arithmetic, shared by the HUD, menu and awakening. */
final class DurationTimer {
    private DurationTimer() {}
    static long fromMillis(long remaining) { return ceilUnits(remaining, 1000); }
    static long fromTicks(long remaining) { return ceilUnits(remaining, 20); }
    private static long ceilUnits(long remaining, long units) {
        return remaining <= 0 ? 0 : 1 + (remaining - 1) / units;
    }
    static String format(long seconds) {
        long s = Math.max(0, seconds);
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
}
