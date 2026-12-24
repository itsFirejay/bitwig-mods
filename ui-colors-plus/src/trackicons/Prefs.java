package trackicons;

import bml.api.Bml;

/**
 * The switches of the Settings page that sit above every other option. They override, they never overwrite:
 * the user's own choices stay stored and come back when the switch is turned off.
 */
final class Prefs {
    /** Every visual of this mod is off: Bitwig paints as it would without it. */
    static volatile boolean original = read("original_look", 0) == 1;
    /** Nothing fades: changes show at once, and deleted clips and notes simply go. */
    static volatile boolean still = read("reduce_animations", 0) == 1;
    /** Every surface is one flat colour. */
    static volatile boolean flat = read("no_gradients", 0) == 1;
    /** The mouse shortcuts on a track header: middle-click for the plug-in window, Ctrl + middle-click for the height. */
    static volatile boolean shortcuts = read("secret_shortcuts", 1) == 1;
    /** 0 = fast, 1 = normal, 2 = slow. */
    private static volatile int speed = Math.max(0, Math.min(2, read("animation_speed", 1)));

    // ---- "Toggle Colors" on the right-click menus: one area goes back to Bitwig's own colours. Only a switch: every choice stays stored. ----
    static final int NOTES = 8; // the piano roll's notes; the other areas are Theme's surfaces (the mixer's name boxes and controls are one, a clip and the notes in it are one)
    private static final int[] AREAS = {Theme.HEADER, Theme.MIXER, Theme.TAB, Theme.CLIP, Theme.DEVICE, Theme.PAD, NOTES, Theme.SCENE};
    private static final String[] AREA_KEY = {null, "header", "mixer", null, "tab", "clip", "device", "pad", "notes", "scene"};
    private static final boolean[] plain = new boolean[AREA_KEY.length];
    static { for (final int a : AREAS) plain[a] = read("colors_off_" + AREA_KEY[a], 0) == 1; }

    /** Is this area without the mod's colours (its own switch, or the original look)? */
    static boolean plain(final int area) { return original || plain[area]; }

    static void toggleColors(final int area) {
        plain[area] = !plain[area];
        write("colors_off_" + AREA_KEY[area], plain[area] ? 1 : 0);
        refresh();
    }

    /** One of these areas' settings is being changed: colours that were toggled off there come back, with the change. */
    static void colorsBack(final int... areas) {
        boolean any = false;
        for (final int a : areas) if (plain[a]) { plain[a] = false; write("colors_off_" + AREA_KEY[a], 0); any = true; }
        if (any) refresh();
    }
    static void colorsBackEverywhere() { colorsBack(AREAS); }

    /** How long the fades take now (ms). Hover, mute and mixer selection; the clip selection outline; a deleted clip. */
    static volatile double hoverMs, selMs, delMs;
    static { times(); }

    private static void times() {
        final double k = still || original ? 1.0e-5 : speed == 0 ? 0.5 : speed == 2 ? 2.0 : 1.0; // practically zero: the first repaint after a change shows the end of it
        hoverMs = 150.0 * k; selMs = 120.0 * k; delMs = 200.0 * k;
    }

    static int speed() { return speed; }
    static void setSpeed(final int s) { speed = Math.max(0, Math.min(2, s)); write("animation_speed", speed); times(); }
    static void setShortcuts(final boolean on) { shortcuts = on; write("secret_shortcuts", on ? 1 : 0); }
    static void setOriginal(final boolean on) { colorsBackEverywhere(); original = on; write("original_look", on ? 1 : 0); changed(); }
    static void setStill(final boolean on) { still = on; write("reduce_animations", on ? 1 : 0); changed(); }
    static void setFlat(final boolean on) { colorsBackEverywhere(); flat = on; write("no_gradients", on ? 1 : 0); changed(); }

    private static void changed() { times(); TrackIconsMod.forgetSelections(); refresh(); }

    /** Repaints everything this mod draws on, so a change in Settings shows at once. */
    static void refresh() {
        TrackTint.GEN++;
        TrackIconsMod.repaintHeaders();
        TrackIconsMod.repaintMixerSoon();
        TrackIconsMod.repaintTabs();
        TrackIconsMod.repaintLanes();
        TrackIconsMod.repaintSlots();
        TrackIconsMod.repaintScenes();
        TrackIconsMod.repaintDevices();
        TrackIconsMod.repaintPads();
    }

    private static int read(final String key, final int def) {
        try {
            final String s = Bml.mod("ui-colors-plus").settings().get(key, "");
            if (s != null && !s.isBlank()) return Integer.parseInt(s.trim());
        } catch (Throwable ignored) { /* the default */ }
        return def;
    }

    private static void write(final String key, final int v) {
        try {
            Bml.mod("ui-colors-plus").settings().put(key, String.valueOf(v));
            Bml.mod("ui-colors-plus").settings().flush();
        } catch (Throwable ignored) { /* the choice still applies until Bitwig closes */ }
    }

    private Prefs() { }
}
