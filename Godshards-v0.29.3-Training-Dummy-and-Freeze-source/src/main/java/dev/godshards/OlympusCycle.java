package dev.godshards;
/** Eight consecutive 5–6 second phases over the 45 second Reality domain. */
final class OlympusCycle {
    private OlympusCycle() {}
    static int phase(int pulse) { return Math.min(7, (Math.max(1, Math.min(45,pulse))-1)*8/45); }
    static boolean starts(int pulse) { return pulse==1 || (pulse>1 && pulse<=45 && phase(pulse)!=phase(pulse-1)); }
}
