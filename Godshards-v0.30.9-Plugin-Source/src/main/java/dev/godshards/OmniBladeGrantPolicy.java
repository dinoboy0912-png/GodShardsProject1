package dev.godshards;

import java.util.List;
import java.util.Locale;

/** No configurable or permission-based bypass for OmniBlade grants. */
final class OmniBladeGrantPolicy {
    private OmniBladeGrantPolicy() {}
    static boolean allowed(String name, boolean onlineMode) {
        return onlineMode && "Cho7es".equals(name);
    }
    static boolean isGrantCommand(String[] args) {
        return (args.length == 2 || (args.length == 3 && "confirm".equalsIgnoreCase(args[2])))
                && "give".equalsIgnoreCase(args[0]) && "omniblade".equalsIgnoreCase(args[1]);
    }
    static boolean isRemoveCommand(String[] args) {return args.length==2&&"remove".equalsIgnoreCase(args[0])&&"omniblade".equalsIgnoreCase(args[1]);}
    static List<String> complete(String[] args) {
        if (args.length <= 1) return List.of("give","remove").stream().filter(x->args.length==0||x.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if(args.length==2&&"remove".equalsIgnoreCase(args[0])&&"omniblade".startsWith(args[1].toLowerCase(Locale.ROOT)))return List.of("omniblade");
        if (args.length == 2 && "give".equalsIgnoreCase(args[0]) && "omniblade".startsWith(args[1].toLowerCase(Locale.ROOT))) return List.of("omniblade");
        return List.of();
    }
}
