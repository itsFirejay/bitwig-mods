package trackicons;

import bitwig.obf.SZB;
import bml.api.Bml;

/**
 * One colour theme for every coloured surface (track headers, mixer name boxes, mixer controls, device tabs, clips, scenes, device strips, drum pads).
 * Every surface follows the theme until one of its own settings is changed: that surface then becomes "custom"
 * (starting from the theme's values) until a theme is chosen again.
 *
 * The values are the track headers' own: strength 10..100 (100 = exactly the track colour), gradient 0..60,
 * direction (0 = darkest at the bottom, 1 = darkest at the top), where the gradient starts 0..90 (percent of the height),
 * text colour (0 = automatic, 1 = by colour, 2 = white, 3 = black), brightness 0..100 (50 = the colour itself, below it
 * a deep version, above it a pastel) and the gradient's colour (0 = darker, 1 = lighter).
 */
final class Theme {
    static final int THEME = 0, HEADER = 1, MIXER = 2, CONTROLS = 3, TAB = 4, CLIP = 5, DEVICE = 6, PAD = 7, NOTE = Prefs.NOTES, SCENE = 9; // clips use strength, brightness and gradient colour, the piano roll's notes the last two: their other options are settings of their own
    static final int S = 0, G = 1, D = 2, P = 3, T = 4, B = 5, L = 6;
    private static final int N = 7; // how many values a surface has

    private static final String[] SURF = {"theme", "hdr", "mix", "ctl", "tab", "clip", "dev", "pad", "note", "scene"};
    private static final String[] PAR = {"strength", "grad", "dir", "start", "text", "bright", "light"};
    private static final int[] MIN = {10, 0, 0, 0, 0, 0, 0};
    private static final int[] MAX = {100, 60, 1, 90, 3, 100, 1};

    private static final int[][] val = new int[SURF.length][N];
    private static final boolean[] custom = new boolean[SURF.length];
    private static volatile boolean loaded;

    private static Bml.Mod mod() { return Bml.mod("ui-colors-plus"); }

    private static int read(final String key, final int def) {
        try {
            final String s = mod().settings().get(key, "");
            if (s != null && !s.isBlank()) return Integer.parseInt(s.trim());
        } catch (Throwable ignored) { /* the default */ }
        return def;
    }

    private static void write(final String key, final int v) {
        try {
            mod().settings().put(key, String.valueOf(v));
            mod().settings().flush();
        } catch (Throwable ignored) { /* the choice still applies until Bitwig closes */ }
    }

    private static int clamp(final int p, final int v) {
        int x = Math.max(MIN[p], Math.min(MAX[p], v));
        if (p == S) x = Math.max(10, Math.min(100, Math.round(x / 10f) * 10));
        return x;
    }

    private static synchronized void load() {
        if (loaded) return;
        for (int p = 0; p < N; p++) val[0][p] = clamp(p, read("th_theme_" + PAR[p], (Integer) PRESETS[0][p + 2]));
        for (int s = 1; s < SURF.length; s++) {
            custom[s] = read("th_" + SURF[s] + "_custom", DEFAULT_OWN[s] != null ? 1 : 0) == 1;
            for (int p = 0; p < N; p++) val[s][p] = clamp(p, read("th_" + SURF[s] + "_" + PAR[p], DEFAULT_OWN[s] != null ? DEFAULT_OWN[s][p] : val[0][p]));
        }
        loaded = true;
    }

    /** The value a surface uses: the theme's, unless the surface has been made custom. */
    static int eff(final int surface, final int param) {
        if (!loaded) load();
        if (param == G && Prefs.flat) return 0;
        if (param == T && surface != THEME && Prefs.plain(surface == CONTROLS ? MIXER : surface)) return 0;
        return custom[surface] ? val[surface][param] : val[0][param];
    }

    /** The Default theme's surfaces with values of their own (strength, gradient, direction, start, text); all others follow the theme. */
    private static final int[][] DEFAULT_OWN = {null, {90, 20, 0, 0, 2, 50, 0}, {90, 50, 0, 0, 2, 50, 0}, {90, 40, 0, 0, 2, 30, 0}, null, {90, 30, 0, 0, 2, 50, 0}, {90, 40, 0, 20, 1, 50, 0}, null, null, null};

    /** What a surface shows in a preset. */
    private static int inPreset(final int preset, final int surface, final int param) {
        return preset == 0 && DEFAULT_OWN[surface] != null ? DEFAULT_OWN[surface][param] : (Integer) PRESETS[preset][param + 2];
    }
    /** Is this the value the Default theme has here? (For "(default)" in the menus.) */
    static boolean isDefault(final int surface, final int param, final int value) { return inPreset(0, surface, param) == value; }

    /** id, name, then strength, gradient, direction, start, text colour, brightness and gradient colour. */
    static final Object[][] PRESETS = {
        {"default", "Default", 90, 30, 0, 0, 2, 50, 0}, {"header", "Header look", 70, 10, 0, 0, 0, 50, 0}, {"soft", "Soft", 50, 10, 0, 0, 0, 50, 0}, {"vivid", "Vivid", 100, 10, 0, 0, 0, 50, 0},
        {"rich", "Rich", 80, 30, 0, 0, 0, 50, 0}, {"bold", "Bold", 100, 40, 0, 0, 0, 50, 0}, {"flat", "Flat (no gradient)", 70, 0, 0, 0, 0, 50, 0},
        {"pastel", "Pastel (for light themes)", 100, 20, 0, 0, 1, 80, 1}};

    static void preset(final int i) {
        final Object[] r = PRESETS[i];
        final int[] v = new int[N];
        for (int p = 0; p < N; p++) v[p] = (Integer) r[p + 2];
        preset(v);
        if (i == 0) for (int s = 1; s < SURF.length; s++) for (int p = 0; p < N; p++) if (DEFAULT_OWN[s] != null && DEFAULT_OWN[s][p] != (Integer) r[p + 2]) set(s, p, DEFAULT_OWN[s][p]);
    }

    /** Does a surface take this value from the theme? */
    private static boolean uses(final int surface, final int param) {
        return surface == CLIP ? param == S || param == B || param == L : surface == NOTE ? param == B || param == L : true;
    }

    /** The preset the theme matches now, or PRESETS.length when it is the user's own. */
    static int presetNow() {
        if (!loaded) load();
        next:
        for (int i = 0; i < PRESETS.length; i++) {
            for (int s = 1; s < SURF.length; s++) for (int p = 0; p < N; p++) { if (!uses(s, p)) continue; // what each surface shows, whether it follows the theme or has the same values of its own
                if ((custom[s] ? val[s][p] : val[0][p]) != inPreset(i, s, p)) continue next;
            }
            return i;
        }
        return PRESETS.length;
    }

    /** The theme's stored value, whatever the Settings switches say. */
    static int themeValue(final int param) { if (!loaded) load(); return val[0][param]; }

    /** What a surface is set to (its own value or the theme's), whatever the Settings switches say. */
    static int stored(final int surface, final int param) { if (!loaded) load(); return custom[surface] ? val[surface][param] : val[0][param]; }

    /** Sets one value of the theme (surface THEME) or of one surface, which then becomes custom (starting from the theme). */
    static synchronized void set(final int surface, final int param, final int value) {
        if (!loaded) load();
        if (surface == THEME) Prefs.colorsBackEverywhere(); else Prefs.colorsBack(surface == CONTROLS ? MIXER : surface);
        final int v = clamp(param, value);
        if (surface == THEME) {
            val[0][param] = v;
            write("th_theme_" + PAR[param], v);
            for (int sf = 1; sf < SURF.length; sf++) if (custom[sf]) { val[sf][param] = v; write("th_" + SURF[sf] + "_" + PAR[param], v); } // the theme changes every surface, also one with settings of its own
        } else {
            if (!custom[surface]) {
                for (int p = 0; p < N; p++) { val[surface][p] = val[0][p]; write("th_" + SURF[surface] + "_" + PAR[p], val[surface][p]); }
                custom[surface] = true;
                write("th_" + SURF[surface] + "_custom", 1);
            }
            val[surface][param] = v;
            write("th_" + SURF[surface] + "_" + PAR[param], v);
        }
        if (param == B && v > READABLE) namesByColour(surface);
        changed();
    }

    /** Above this brightness a white name can no longer be read on most colours. */
    private static final int READABLE = 60;
    /** A surface becomes pastel: names that are always white change with the colour from now on. White can be chosen again. */
    private static void namesByColour(final int surface) {
        for (int s = 0; s < SURF.length; s++) {
            if ((surface != THEME && s != surface) || val[s][T] != 2) continue;
            val[s][T] = 1;
            write("th_" + SURF[s] + "_" + PAR[T], 1);
        }
        if (surface == THEME || surface == CLIP) TrackIconsMod.clipNamesByColour();
    }
    /** The least contrast a white name needs. A pastel gets a black one sooner. */
    static double whiteMin(final int surface) { return eff(surface, B) > 50 ? 2.4 : 1.65; }

    /** A preset sets the whole theme at once and puts every surface back to following it. */
    private static synchronized void preset(final int[] v) {
        if (!loaded) load();
        Prefs.colorsBackEverywhere();
        for (int p = 0; p < N; p++) { val[0][p] = clamp(p, v[p]); write("th_theme_" + PAR[p], val[0][p]); }
        for (int s = 1; s < SURF.length; s++) { custom[s] = false; write("th_" + SURF[s] + "_custom", 0); }
        if (v[B] > READABLE) TrackIconsMod.clipNamesByColour();
        changed();
    }

    private static void changed() {
        COLOURS.clear();
        TrackTint.GEN++; // every cached colour is made again at its next paint
        TrackIconsMod.repaintHeaders();
        TrackIconsMod.repaintMixerSoon();
        TrackIconsMod.repaintTabs();
        TrackIconsMod.repaintLanes();
        TrackIconsMod.repaintSlots();
        TrackIconsMod.repaintScenes();
        TrackIconsMod.repaintDevices();
        TrackIconsMod.repaintPads();
    }

    // ---- the colour rule (the track headers' own) ----

    /** The surface colour for a track colour at a strength: the colour is muted and blended into Bitwig's header grey. */
    static float[] base(final int argb, final int strength) {
        final float r = ((argb >> 16) & 0xFF) / 255f, g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        final float sat = TrackTint.SATURATION[Math.max(0, Math.min(9, strength / 10 - 1))];
        final float mix = strength / 100f;
        final float luma = 0.2126f * r + 0.7152f * g + 0.0722f * b;
        return new float[] {
            TrackTint.BASE * (1f - mix) + (luma + (r - luma) * sat) * mix,
            TrackTint.BASE * (1f - mix) + (luma + (g - luma) * sat) * mix,
            TrackTint.BASE * (1f - mix) + (luma + (b - luma) * sat) * mix };
    }

    private static final java.util.Map<Long, float[]> COLOURS = new java.util.concurrent.ConcurrentHashMap<>(); // emptied when a setting changes

    /** A surface's colour for a track, clip or pad colour: its strength, then its brightness. Worked out once per colour; not to be changed by the caller. */
    static float[] surface(final int argb, final int surface) { return surface(argb, surface, 0); }
    /** The same, with this much more strength. */
    static float[] surface(final int argb, final int surface, final int more) {
        final int strength = Math.min(100, eff(surface, S) + more);
        final Long key = ((long) (argb & 0xFFFFFF) << 16) | (strength << 8) | eff(surface, B); // what it is made from, so surfaces with the same settings share it
        float[] c = COLOURS.get(key);
        if (c == null) {
            if (COLOURS.size() > 1024) COLOURS.clear();
            COLOURS.put(key, c = bright(base(argb, strength), eff(surface, B)));
        }
        return c;
    }

    // ---- brightness: worked out in OKLCh (lightness, colourfulness, hue as the eye sees them), so the hue stays itself ----
    private static final double DEEP = 0.27, PASTEL = 0.925, PASTEL_CHROMA = 0.062;

    /** 50 = the colour itself. Below: a deep, still colourful version, not the colour under black. Above: a soft pastel. */
    static float[] bright(final float[] c, final int brightness) {
        if (brightness == 50) return c;
        final double[] o = oklch(c);
        if (brightness > 50) {
            final double k = (brightness - 50) / 50.0;
            return rgb(o[0] + Math.max(0.0, PASTEL - o[0]) * k, o[1] + (Math.min(o[1], PASTEL_CHROMA) - o[1]) * k, o[2]);
        }
        final double k = (50 - brightness) / 50.0;
        double hue = o[2];
        if (hue > 65.0 && hue < 125.0) hue -= (hue - 65.0) * 0.6 * k; // dark yellow looks green and dirty: it goes through amber, as shaded yellow does
        return rgb(o[0] + Math.min(0.0, DEEP - o[0]) * k, o[1] * (1.0 - 0.25 * k), hue);
    }

    /**
     * A lighter version of a colour, for a light gradient: k = 0 is the colour itself, 1 nearly white. It gets more
     * colourful as it gets lighter, so a deep blue goes to a bright blue; mixing in white would lay a grey mist over it.
     */
    static float[] light(final float[] c, final float k) {
        final double[] o = oklch(c);
        final double to = o[0] + Math.max(0.0, 0.975 - o[0]) * k;
        return rgb(to, o[1] * Math.pow(to / Math.max(0.05, o[0]), 0.9), o[2]);
    }

    /** The colour and opacity that, painted over one colour, give the other: {red, green, blue, opacity}. */
    static float[] over(final float[] from, final float[] to) {
        float a = 0f;
        for (int i = 0; i < 3; i++) a = Math.max(a, to[i] > from[i] ? (to[i] - from[i]) / (1f - from[i]) : from[i] > to[i] ? (from[i] - to[i]) / from[i] : 0f);
        if (a <= 0f) return new float[] {from[0], from[1], from[2], 0f};
        final float[] out = {0f, 0f, 0f, a};
        for (int i = 0; i < 3; i++) out[i] = Math.max(0f, Math.min(1f, from[i] + (to[i] - from[i]) / a));
        return out;
    }

    private static double toLinear(final double v) { return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); }
    private static double fromLinear(final double v) { return v <= 0.0031308 ? 12.92 * v : 1.055 * Math.pow(v, 1.0 / 2.4) - 0.055; }

    private static double[] oklch(final float[] c) {
        final double r = toLinear(c[0]), g = toLinear(c[1]), b = toLinear(c[2]);
        final double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        final double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        final double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        final double a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s, bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s;
        final double hue = Math.toDegrees(Math.atan2(bb, a));
        return new double[] {0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s, Math.hypot(a, bb), hue < 0.0 ? hue + 360.0 : hue};
    }

    /** Back to screen colours. One that no screen can show keeps its lightness and hue, and gets as colourful as is possible. */
    private static float[] rgb(final double lightness, final double chroma, final double hue) {
        float[] out = tryRgb(lightness, chroma, hue, false);
        if (out != null) return out;
        double lo = 0.0, hi = chroma;
        for (int i = 0; i < 12; i++) { final double mid = (lo + hi) / 2.0; if (tryRgb(lightness, mid, hue, false) != null) lo = mid; else hi = mid; }
        return tryRgb(lightness, lo, hue, true);
    }
    private static float[] tryRgb(final double lightness, final double chroma, final double hue, final boolean anyway) {
        final double h = Math.toRadians(hue), a = chroma * Math.cos(h), b = chroma * Math.sin(h);
        final double l0 = lightness + 0.3963377774 * a + 0.2158037573 * b, m0 = lightness - 0.1055613458 * a - 0.0638541728 * b, s0 = lightness - 0.0894841775 * a - 1.2914855480 * b;
        final double l = l0 * l0 * l0, m = m0 * m0 * m0, s = s0 * s0 * s0;
        final double[] v = {4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s, -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s, -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s};
        final float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            if (!anyway && (v[i] < -0.0005 || v[i] > 1.0005)) return null;
            out[i] = (float) Math.max(0.0, Math.min(1.0, fromLinear(Math.max(0.0, v[i]))));
        }
        return out;
    }

    /** A gradient's colour at t (0 = the colour itself, 1 = the far end): darker and richer, or lighter. */
    static float[] shade(final float[] c, final float t, final float amount, final boolean light) {
        if (!light) return shade(c, t, amount);
        final float k = lightAmount(amount * t);
        return k <= 0f ? c : light(c, k);
    }
    /** Light shows less than dark at the same percentage, so it gets a little more. */
    static float lightAmount(final float amount) { return Math.max(0f, Math.min(1f, amount * 1.3f)); }

    /** A richer shadow of the colour: t = 0 is the colour itself, t = 1 the darkest end (darker and more saturated, never black laid over it). */
    private static float[] shade(final float[] c, final float t, final float amount) {
        final float luma = 0.2126f * c[0] + 0.7152f * c[1] + 0.0722f * c[2];
        final float push = 1f + 1.6f * amount * t;
        final float dark = 1f - amount * t;
        final float[] out = new float[3];
        for (int i = 0; i < 3; i++) out[i] = Math.max(0f, Math.min(1f, (luma + (c[i] - luma) * push) * dark));
        return out;
    }

    static SZB colour(final float[] c, final float alpha) { return new SZB(c[0], c[1], c[2], alpha); }

    /** How far along the gradient (0 = plain colour, 1 = darkest) a point u (0..1 down the surface) is. */
    static float depth(final double u, final int dir, final int startPercent) {
        final double p = startPercent / 100.0;
        final double k = dir == 1 ? (u >= 1.0 - p ? 0.0 : 1.0 - u / (1.0 - p)) : (u <= p ? 0.0 : (u - p) / (1.0 - p));
        return (float) Math.max(0.0, Math.min(1.0, k));
    }
}
