package dev.godshards;

/** No server or external dependencies: exercise the production timer arithmetic. */
public final class DurationTimerTest {
    private static int checks;
    private static void check(Object expected, Object actual) {
        checks++;
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
    }
    public static void main(String[] args) {
        check(45L, DurationTimer.fromMillis(45000));
        check(45L, DurationTimer.fromMillis(44001));
        check(44L, DurationTimer.fromMillis(44000));
        check(1L, DurationTimer.fromMillis(1));
        check(0L, DurationTimer.fromMillis(0));
        check(0L, DurationTimer.fromMillis(-100));
        check(15L, DurationTimer.fromTicks(300));
        check(15L, DurationTimer.fromTicks(281));
        check(14L, DurationTimer.fromTicks(280));
        check(1L, DurationTimer.fromTicks(1));
        check(0L, DurationTimer.fromTicks(0));
        check(0L, DurationTimer.fromTicks(-20));
        check("0:45", DurationTimer.format(45));
        check("0:01", DurationTimer.format(1));
        check("0:00", DurationTimer.format(0));
        check("1:00", DurationTimer.format(60));
        check("2:05", DurationTimer.format(125));
        check("8:00", DurationTimer.format(480));
        check("0:00", DurationTimer.format(-1));
        for (int elapsed = 0; elapsed <= 300; elapsed++) {
            check((long)Math.ceil((300 - elapsed) / 20.0), DurationTimer.fromTicks(300 - elapsed));
        }
        for (int elapsed = 0; elapsed <= 45000; elapsed += 250) {
            check((long)Math.ceil((45000 - elapsed) / 1000.0), DurationTimer.fromMillis(45000 - elapsed));
        }
        System.out.println("PASS: " + checks + " duration timer assertions");
    }
}
