package dev.godshards;

public final class OmniBladeGrantPolicyTest {
    public static void main(String[] args) {
        int checks = 0;
        for (boolean online : new boolean[]{true, false}) {
            for (String name : new String[]{"Cho7es", "cho7es", "CHO7ES", "OtherAdmin", "CONSOLE", "Cho7es ", "", null}) {
                boolean expected = online && "Cho7es".equals(name);
                if (OmniBladeGrantPolicy.allowed(name, online) != expected)
                    throw new AssertionError("Unexpected grant decision for " + name);
                checks++;
            }
        }
        String[][] permitted = {{"give", "omniblade"}, {"GIVE", "OMNIBLADE"}, {"give", "omniblade", "confirm"}};
        String[][] denied = {{}, {"give"}, {"give", "all"}, {"give", "zeus"}, {"reset", "all"}, {"menu"}, {"give", "omniblade", "OtherPlayer"}, {"give", "omniblade", "confirm", "extra"}};
        for (String[] command : permitted) { if (!OmniBladeGrantPolicy.isGrantCommand(command)) throw new AssertionError("Grant denied"); checks++; }
        for (String[] command : denied) { if (OmniBladeGrantPolicy.isGrantCommand(command)) throw new AssertionError("Other command allowed"); checks++; }
        if (!OmniBladeGrantPolicy.complete(new String[]{"g"}).equals(java.util.List.of("give"))) throw new AssertionError("give completion"); checks++;
        if (!OmniBladeGrantPolicy.complete(new String[]{"give", "om"}).equals(java.util.List.of("omniblade"))) throw new AssertionError("blade completion"); checks++;
        if (!OmniBladeGrantPolicy.complete(new String[]{"reset", ""}).isEmpty()) throw new AssertionError("reset completion"); checks++;
        if (!OmniBladeGrantPolicy.complete(new String[]{"give", "z"}).isEmpty()) throw new AssertionError("god completion"); checks++;
        if (!OmniBladeGrantPolicy.isRemoveCommand(new String[]{"remove","omniblade"})) throw new AssertionError("remove command"); checks++;
        if (OmniBladeGrantPolicy.isRemoveCommand(new String[]{"remove","omniblade","OtherPlayer"})) throw new AssertionError("remote remove allowed"); checks++;
        if (!OmniBladeGrantPolicy.complete(new String[]{"remove","om"}).equals(java.util.List.of("omniblade"))) throw new AssertionError("remove completion"); checks++;
        System.out.println(checks + " OmniBlade grant-policy checks passed.");
    }
}
