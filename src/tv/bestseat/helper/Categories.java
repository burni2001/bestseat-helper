package tv.bestseat.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Groups of the main page and the glyph of every helper and group. */
final class Categories {

    static final String GENERAL = "General";
    static final String[] NAMES = {"Remote", "Apps", "System", GENERAL};
    static final int[] GLYPHS = {IconDrawable.REMOTE, IconDrawable.APPS, IconDrawable.SHIELD,
            IconDrawable.SLIDERS};
    static final String[] HINTS = {
            "Remote keys.",
            "Start apps with the TV, turn system apps on or off and refresh the home screen.",
            "Keep accessibility services running and hide the USB message.",
            "Permissions, setup, backup and about."};

    private Categories() {}

    /** Helpers of a group (none for General), without those the launcher provides itself. */
    static List<Helper> helpers(String name) {
        List<Helper> list = new ArrayList<>();
        for (Helper h : HelperRegistry.ALL) {
            if (name.equals(of(h)) && !Hub.homeProvides(h)) list.add(h);
        }
        return list;
    }

    static String of(Helper h) {
        if (h == HelperRegistry.APP_KEYS) return NAMES[0];
        if (h == HelperRegistry.AUTOSTART || h == HelperRegistry.SYSTEM_APPS
                || h == HelperRegistry.REFRESH) return NAMES[1];
        return NAMES[2];
    }

    static int glyph(String name) {
        return GLYPHS[Arrays.asList(NAMES).indexOf(name)];
    }

    static String hint(String name) {
        return HINTS[Arrays.asList(NAMES).indexOf(name)];
    }

    /** Glyph of the group a helper belongs to. */
    static int glyph(Helper h) {
        return glyph(of(h));
    }
}
