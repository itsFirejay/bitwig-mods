package trackicons;

import bitwig.obf.bBO; // an automation lane's content builder
import bitwig.obf.brB; // the arranger clip widget
import bitwig.obf.bef; // a clip in the clip launcher
import bitwig.obf.bEN; // a channel's input and output choosers (mixer, and the panel of the selected track)
import bitwig.obf.biI; // the input chooser
import bitwig.obf.bis; // the output chooser
import bitwig.obf.dDi; // a chooser: a button that opens a menu and shows the choice
import bitwig.obf.dBs; // the monitor button beside the input
import bitwig.obf.beO; // a scene's header, above the launcher (arranger and mixer)
import bitwig.obf.beY; // a scene's cell in the row of a group track
import bitwig.obf.bff; // base of the two: what shows a scene
import bitwig.obf.bfs; // a drag that starts in the clip launcher
import bitwig.obf.dKo; // any drag and drop
import bitwig.obf.RSA; // a slot of the clip launcher
import bitwig.obf.bfu; // the slot it sits in
import bitwig.obf.PiT; // a track
import bitwig.obf.bFx; // the symbol of a track's type: instrument, audio, hybrid, effect, group or master
import bitwig.obf.dsq; // an icon
import bitwig.obf.dBC; // a button
import bitwig.obf.apl; // a button that switches a setting on and off (M is one)
import com.bitwig.graphics.haN; // the picture an icon shows
import com.bitwig.graphics.pQW; // a picture that can be painted into
import com.bitwig.graphics.PPR; // the kinds of picture
import com.bitwig.graphics.qAF; // stands in for a picture that is still loading
import com.bitwig.flt.widget.core.device.Ymy; // the strip at the left of a device
import com.bitwig.flt.widget.core.device.e3H; // a device in the device panel
import bitwig.obf.brN; // the clip color rules
import bitwig.obf.brz; // paints the body of a clip
import bitwig.obf.brp; // base of the clip painters (note, audio...)
import com.bitwig.flt.widget.core.timeline.KSR;
import bitwig.obf.tmE;
import bitwig.obf.brk;
import bitwig.obf.AGf; // a clip as the note painter gets it
import bitwig.obf.bqS; // a note (as the painter sees it)
import com.bitwig.flt.widget.core.timeline.zsx; // the base of the grid editors (the piano roll is one)
import com.bitwig.base.geom.Yk; // a visible area
import bitwig.obf.bsD; // base of the content painters
import bitwig.obf.bke;
import bitwig.obf.c1N; // the piano roll's note-name source
import bitwig.obf.bkw;
import com.bitwig.flt.widget.core.timeline.lP; // the piano roll
import bitwig.obf.gum; // a note or event kind
import bitwig.obf.BVS; // a clip
import bitwig.obf.DyF; // an audio clip
import bitwig.obf.ehb; // a font style
import bitwig.obf.ehe; // the font style registry
import bitwig.obf.btR;
import com.bitwig.base.geom.DoubleRectangle; // a rectangle
import com.bitwig.graphics.ofb; // a gradient paint // one row of a lane list (rebuilt when lanes are dragged into a new order)
import bitwig.obf.bup; // an automation lane header (the whole lane)
import bitwig.obf.bwi; // an automation lane header
import bitwig.obf.buQ; // the arranger track header builder (6.1.7 name of 6.1.4's btF)
import bitwig.obf.aXU; // a pad of the Drum Machine
import bitwig.obf.aYa; // the small overview of all its pads
import bitwig.obf.aqb; // the little bar on a pad that shows how many devices it has
import bitwig.obf.vg3; // what is on a pad: a drum chain
import bitwig.obf.dXL; // a row or column of widgets
import bitwig.obf.bxa; // the name box of a mixer channel (a group's too)
import bitwig.obf.bya; // its base: colour, name, selection outline
import bitwig.obf.doV;
import bitwig.obf.eqw; // which mouse button // a padded box
import bitwig.obf.dwF; // a widget
import bitwig.obf.bjv; // the arranger's time selection
import com.bitwig.flt.widget.core.timeline.SYP; // the arranger timeline
import bitwig.obf.egG; // a background style
import bitwig.obf.SZB; // a colour
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;
import com.bitwig.graphics.ijY; // a graphics context

import java.lang.reflect.Method;

/**
 * UI Colors Plus: track-colour tinting for the arranger track headers, plus clip and note styling. (Track icons
 * are their own mod, Track Icons.) Options are in the track right-click menu (TrackIconActions).
 */
public final class TrackIconsMod {
    private static final Bml.Mod MOD = Bml.mod("ui-colors-plus");

    /** The track whose header is being built right now. */
    private static final ThreadLocal<Object> CURRENT_TRACK = new ThreadLocal<>();
    private static Method trackGetter;

    /** Runs when Bitwig starts building a track header: notes which track it is for. */
    @Hook(target = buQ.class, method = "af(Z)LdwF;", at = At.ENTRY, id = "note-track")
    public static void noteTrack(@This final buQ self) {
        try {
            if (trackGetter == null) {
                for (Class<?> c = self.getClass(); c != null && trackGetter == null; c = c.getSuperclass()) {
                    for (final Method m : c.getDeclaredMethods()) {
                        if (m.getParameterCount() == 0
                            && m.getReturnType().getName().equals("com.bitwig.flt.document.core.iface.zCn")) {
                            m.setAccessible(true);
                            trackGetter = m;
                            break;
                        }
                    }
                }
            }
            CURRENT_TRACK.set(trackGetter == null ? null : trackGetter.invoke(self));
        } catch (Throwable t) {
            CURRENT_TRACK.remove();
            MOD.log("Could not note the track", t);
        }
    }

    private static boolean tintLogged;

    /**
     * Gives the finished header a background: the track colour, darkened. The header's outermost
     * widget is a padded box; boxes take a background style through a one-argument "set style"
     * method, which is looked up by its parameter type so it works whether or not it is public.
     */
    @Hook(target = buQ.class, method = "af(Z)LdwF;", at = At.WRAP_RETURN, allReturns = true, id = "tint-header")
    public static dwF tintHeader(@Return final dwF header) {
        try {
            final Object track = CURRENT_TRACK.get();
            if (track == null || header == null) return header;
            final TrackTint tint = new TrackTint(track);
            if (applyTint(header, tint)) tint.attachTo(header);
            Known.add(header); STRIPS.put(header, TrackTint.forStrip(track));
        } catch (Throwable t) {
            MOD.log("Could not tint the header", t);
        }
        return header;
    }

    /**
     * Gives each automation lane header (a "bwi") a darker copy of its track's colour. The lane's own
     * style is kept for as long as the lane lives, however often Bitwig rebuilds or reselects it.
     */
    private static volatile int boldLabels = -1; // 1 = bold clip labels, 0 = Bitwig default

    static boolean boldLabels() {
        if (Prefs.original) return false;
        int v = boldLabels;
        if (v < 0) {
            v = 0;
            try {
                final String saved = Bml.mod("ui-colors-plus").settings().get("clip_bold", "off");
                if (saved != null && saved.trim().equalsIgnoreCase("on")) v = 1;
            } catch (Throwable t) {
                v = 0;
            }
            boldLabels = v;
        }
        return v == 1;
    }

    private static volatile int clipGradient = -1; // percent 0..60

    static int clipGradientPercent() { return Prefs.flat || Prefs.plain(Theme.CLIP) ? 0 : clipGradientSet(); }
    /** The stored choice, also while the clips' colours are off. */
    static int clipGradientSet() {
        int v = clipGradient;
        if (v < 0) {
            v = 30;
            try {
                final String saved = Bml.mod("ui-colors-plus").settings().get("clip_gradient", "30");
                if (saved != null && !saved.isBlank()) v = Math.max(0, Math.min(60, Integer.parseInt(saved.trim())));
            } catch (Throwable t) {
                v = 30;
            }
            clipGradient = v;
        }
        return v;
    }

    static void setClipGradientPercent(final int pct) {
        Prefs.colorsBack(Theme.CLIP);
        clipGradient = Math.max(0, Math.min(60, pct));
        try {
            Bml.mod("ui-colors-plus").settings().put("clip_gradient", String.valueOf(clipGradient));
            Bml.mod("ui-colors-plus").settings().flush();
        } catch (Throwable t) {
            // the choice still applies until Bitwig closes
        }
    }

    // ---- Clip name strip: the top part of an arranger clip (where its name is written) can be darker ----
    private static final double CLIP_STRIP_PX = 23.0;
    private static volatile int clipTextMode = -1;    // 0 = automatic (by background), 1 = always white, 2 = always black
    static int clipTextModeValue() { int v = clipTextMode; if (v < 0) clipTextMode = v = clipSetting("clip_text_mode", 0, 2); return v; }
    static void setClipTextMode(final int m) { Prefs.colorsBack(Theme.CLIP); clipTextMode = Math.max(0, Math.min(2, m)); saveClipSetting("clip_text_mode", clipTextMode); }

    private static volatile int clipStripDark = -1;   // percent 0..100, 0 = off
    private static volatile int clipStripStart = -1;  // percent 0..100, where the fade begins, measured from the dark end
    private static volatile int clipStripDir = -1;    // 0 = dark at the top, 1 = dark at the bottom

    private static int clipSetting(final String key, final int def, final int max) {
        try {
            final String saved = Bml.mod("ui-colors-plus").settings().get(key, String.valueOf(def));
            if (saved != null && !saved.isBlank()) return Math.max(0, Math.min(max, Integer.parseInt(saved.trim())));
        } catch (Throwable t) {
            // use the default
        }
        return def;
    }

    private static void saveClipSetting(final String key, final int value) {
        try {
            Bml.mod("ui-colors-plus").settings().put(key, String.valueOf(value));
            Bml.mod("ui-colors-plus").settings().flush();
        } catch (Throwable t) {
            // the choice still applies until Bitwig closes
        }
    }

    static int clipStripDarkPercent() { return Prefs.plain(Theme.CLIP) ? 0 : clipStripDarkSet(); }
    static int clipStripDarkSet() { int v = clipStripDark; if (v < 0) clipStripDark = v = clipSetting("clip_strip_dark", 50, 100); return v; }
    static int clipStripStartPercent() { if (Prefs.flat) return 100; int v = clipStripStart; if (v < 0) clipStripStart = v = clipSetting("clip_strip_start", 10, 100); return v; }
    static int clipStripDirection() { int v = clipStripDir; if (v < 0) clipStripDir = v = clipSetting("clip_strip_dir", 1, 1); return v; }
    static void setClipStripDarkPercent(final int p) { Prefs.colorsBack(Theme.CLIP); clipStripDark = Math.max(0, Math.min(100, p)); saveClipSetting("clip_strip_dark", clipStripDark); }
    static void setClipStripStartPercent(final int p) { Prefs.colorsBack(Theme.CLIP); clipStripStart = Math.max(0, Math.min(100, p)); saveClipSetting("clip_strip_start", clipStripStart); }
    static void setClipStripDirection(final int d) { Prefs.colorsBack(Theme.CLIP); clipStripDir = d == 1 ? 1 : 0; saveClipSetting("clip_strip_dir", clipStripDir); }

    /** A clip colour's own darker, richer version (never just black laid over it). */
    private static float[] stripColour(final int argb) {
        final double[] in = {((argb >> 16) & 0xFF) / 255.0, ((argb >> 8) & 0xFF) / 255.0, (argb & 0xFF) / 255.0};
        final double luma = 0.2126 * in[0] + 0.7152 * in[1] + 0.0722 * in[2];
        final float[] o = new float[3];
        for (int i = 0; i < 3; i++) o[i] = (float) Math.max(0.0, Math.min(1.0, (luma + (in[i] - luma) * 1.5) * 0.45));
        return o;
    }

    /**
     * The darker strip behind a clip's name, over exactly the clip's header and never past its edges. It is painted before
     * Bitwig's header painter runs: that one limits itself to the room for the name, which ends 2 px before the clip does
     * (11 px when the clip has a take symbol), and a strip painted from there stops short.
     */
    private static void drawClipStrip(final ijY g, final DoubleRectangle r, final int argb, final int header, final boolean headerOnly) {
        final int dark = clipStripDarkPercent();
        if (dark <= 0) return;
        try {
            final double sc = g.beI(100L) / 100.0; // the display scale (1 at 100%)
            if (header <= g.beI(10L) || r.BBg() < 16.6 * sc) return; // Bitwig shows no name here
            final double top = r.MgQ();
            double band = header; // 23 or 11 px, by the "clip headers" setting
            if (headerOnly) { // a clip on a very low track is all header: the strip follows its name row
                final double name = header * 0.75;
                band = Math.round(name > 15.0 * sc ? name + 5.0 * sc : name);
                if (band < 8.0 || band > 60.0 * sc) band = CLIP_STRIP_PX * sc;
            }
            final double h = Math.min(band, r.unz());
            if (h <= 0) return;
            final float[] o = stripColour(argb);
            final SZB solid = new SZB(o[0], o[1], o[2], dark / 100f);
            final SZB clear = new SZB(o[0], o[1], o[2], 0f);
            final double s = Math.min(0.999, clipStripStartPercent() / 100.0);
            final ofb grad = g.sCA(0.0, top, 0.0, top + h);
            if (clipStripDirection() == 0) { // dark at the top, fading downward
                grad.beI(0.0, solid);
                grad.beI(s, solid);
                grad.beI(1.0, clear);
            } else {                          // dark at the bottom, fading upward
                grad.beI(0.0, clear);
                grad.beI(1.0 - s, solid);
                grad.beI(1.0, solid);
            }
            g.beI(grad);
            // Three pieces, so the top corners follow the clip's rounded corners instead of poking out square.
            final double l = r.sCA(), w = r.BBg(); // the same rectangle Bitwig fills
            if (h > 3 && w > 8) {
                g.Gef(l + 2.0, top, w - 4.0, 1.0);
                g.scr();
                g.Gef(l + 1.0, top + 1.0, w - 2.0, 2.0);
                g.scr();
                g.Gef(l, top + 3.0, w, h - 3.0);
                g.scr();
            } else {
                g.Gef(l, top, w, h);
                g.scr();
            }
            try {
                Dispose.H.invoke(grad);
            } catch (Throwable t) {
                // Bitwig releases the paint later
            }
        } catch (Throwable t) { }
    }

    /** Constant method handles for the calls made on every clip, note and gradient: the JVM inlines them (reflection allocates on every call). */
    private static final class Dispose {
        static final java.lang.invoke.MethodHandle H;
        static {
            try { H = java.lang.invoke.MethodHandles.lookup().unreflect(ofb.class.getMethod("iz_")); }
            catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }

    /** Two plain values the clip painter keeps: how high a clip's header is, and whether its clips are nothing but header. */
    private static final class ClipHeader {
        static final java.lang.invoke.MethodHandle PX, ONLY;
        static {
            try {
                final java.lang.reflect.Field px = brB.class.getDeclaredField("Gef"), only = brB.class.getDeclaredField("scr");
                px.setAccessible(true); only.setAccessible(true);
                PX = java.lang.invoke.MethodHandles.lookup().unreflectGetter(px);
                ONLY = java.lang.invoke.MethodHandles.lookup().unreflectGetter(only);
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }

    private static final class ClipPaint {
        static final java.lang.invoke.MethodHandle H;
        static {
            try {
                final Method m = brB.class.getDeclaredMethod("beI", BVS.class, ijY.class, double.class, double.class,
                    double.class, double.class, double.class, boolean.class, boolean.class, boolean.class, DoubleRectangle.class);
                m.setAccessible(true);
                H = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }

    /** Bitwig's own clip selection outline (the brB method that strokes the frame), so it can be called with a fading colour. */
    private static final class OutlinePaint {
        static final java.lang.invoke.MethodHandle H;
        static {
            try {
                final Method m = brB.class.getDeclaredMethod("beI", ijY.class, SZB.class, DoubleRectangle.class, boolean.class, BVS.class, SZB.class);
                m.setAccessible(true);
                H = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }

    private static final class NoteLabel {
        static final java.lang.invoke.MethodHandle H;
        static {
            try {
                final Method m = bsD.class.getDeclaredMethod("beI", ijY.class, gum.class, String.class, long.class, boolean.class,
                    boolean.class, boolean.class, DoubleRectangle.class, float.class, SZB.class, double.class);
                m.setAccessible(true);
                H = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }

    private static final class NoteRect {
        static final java.lang.invoke.MethodHandle H;
        static {
            try {
                final Method m = bsD.class.getDeclaredMethod("beI", ijY.class, DoubleRectangle.class, boolean.class, boolean.class, int.class);
                m.setAccessible(true);
                H = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }

    // ---- Piano roll notes: rounded corners ----
    private static volatile int noteCorner = -1; // radius in pixels, 0 = square
    static int noteCornerSet() { int v = noteCorner; if (v < 0) noteCorner = v = clipSetting("note_corner", 3, 8); return v; }
    static int noteCornerPx() { if (Prefs.original) return 0; return noteCornerSet(); }
    static void setNoteCornerPx(final int px) { Prefs.colorsBack(Prefs.NOTES); noteCorner = Math.max(0, Math.min(8, px)); saveClipSetting("note_corner", noteCorner); }

    // How the last note label was drawn: the preview label is drawn the same way.
    private static bsD lblSelf; private static gum lblG2; private static long lblHeight;
    private static float lblAlpha; private static SZB lblCol; private static double lblD;
    private static double pvX, pvY, pvW, pvH; private static boolean pvHave;

    /** The faded bar is filled; then the name of the key it is over is written in it, where a note's name goes. */
    public static void previewFill(final ijY g) {
        g.scr();
        try {
            if (!pvHave || lblSelf == null || !noteLabelOn()) return;
            if (!(lblSelf instanceof bitwig.obf.bsO)) return;
            final dwF w = ((bitwig.obf.bsO) lblSelf).tWW();
            if (!(w instanceof lP)) return;
            final lP roll = (lP) w;
            final int key = roll.byf(pvY + pvH * 0.5, 0.0);
            final bkw names = roll.mYH();
            if (!(names instanceof bke)) return;
            final String text = ((bke) names).beI(0.0).Gef(key);
            if (text == null || text.isEmpty()) return;
            // Before any note has been painted there is no style to copy: use a stand-in note and the usual look.
            final gum ctx = lblG2 != null ? lblG2 : (lblG2 = c1N.MgQ(0.0, 1.0));
            final long hgt = lblHeight > 0 ? lblHeight : Math.max(1L, Math.round(pvH));
            final double px1 = g.beI(1L);
            // The text starts about 2px inside its box and each character is about 7.3px wide.
            final double textW = px1 * (2.0 + 7.3 * text.length());
            final double dd = lblD > 0 ? lblD : 0.5;
            int mode = previewLabelMode();
            if (mode == 2 && pvW < textW + px1 * 8.0) mode = 0; // too short to right-align: keep it at the left
            if (mode == 1) {
                // Floating left of the bar, so the pencil never covers it; the colour suits the roll's background, not a note.
                final SZB col = clipTextModeValue() == 2 ? BLACK : WHITE;
                NoteLabel.H.invoke(lblSelf, g, ctx, text, hgt, false, false, false,
                    new DoubleRectangle(pvX - px1 * previewLabelGap() - textW, pvY, px1 * 40.0, pvH), 0.9f, col, dd);
            } else {
                final SZB col = lblCol != null ? lblCol : (clipTextModeValue() == 2 ? BLACK : WHITE);
                final float al = lblCol != null ? Math.min(lblAlpha, 0.8f) : 0.8f;
                final double x0 = mode == 2 ? pvX + pvW - textW - px1 * 4.0 : pvX;
                NoteLabel.H.invoke(lblSelf, g, ctx, text, hgt, false, false, false, new DoubleRectangle(x0, pvY, pvW, pvH), al, col, dd);
            }
        } catch (Throwable t) { }
    }
    private static boolean noteLabelOn() { return !Prefs.original; }

    // Where the preview's note name goes: 0 inside the bar at the left, 1 outside to the left (default), 2 inside the bar, right-aligned.
    private static volatile int pvLabelMode = -1, pvLabelGap = -1;
    static int previewLabelMode() { int v = pvLabelMode; if (v < 0) pvLabelMode = v = clipSetting("preview_label_mode", 1, 2); return v; }
    static void setPreviewLabelMode(final int m) { Prefs.colorsBack(Prefs.NOTES); pvLabelMode = Math.max(0, Math.min(2, m)); saveClipSetting("preview_label_mode", pvLabelMode); }
    static int previewLabelGap() { int v = pvLabelGap; if (v < 0) pvLabelGap = v = clipSetting("preview_label_gap", 2, 40); return v; }
    static void setPreviewLabelGap(final int px) { Prefs.colorsBack(Prefs.NOTES); pvLabelGap = Math.max(0, Math.min(40, px)); saveClipSetting("preview_label_gap", pvLabelGap); }

    /** The piano roll's painter is made fresh every paint; keep hold of it so the preview can write its label with no note on screen. */
    public static void painterSeen(final bitwig.obf.bsO self, final boolean flag) {
        lblSelf = self;
        self.gNZ(flag);
    }

    /** The pencil and spray can show a faded bar where the next note will go: its rectangle gets the same rounded corners as a note. */
    public static void previewRect(final ijY g, final double x, final double y, final double w, final double h) {
        pvAt = System.nanoTime();
        pvX = x; pvY = y; pvW = w; pvH = h; pvHave = true;
        try {
            final int px = noteCornerPx();
            final double rad = Math.min(px * (double) g.beI(1L), Math.min(w / 2.0, h / 2.0));
            if (px <= 0 || rad <= 0.5) { g.Gef(x, y, w, h); return; }
            g.beI(x, y, w, h, rad, com.bitwig.base.geom.bNN.BBg);
        } catch (Throwable t) {
            g.Gef(x, y, w, h);
        }
    }

    /** Replaces the call that lays down a note's outline path (used for both its fill and its edge): a plain note gets rounded corners. */
    public static void noteShape(final bsD self, final ijY g, final DoubleRectangle r, final boolean a, final boolean b, final int n) {
        try {
            final int px = noteCornerPx();
            if (px <= 0 || a || b) { NoteRect.H.invoke(self, g, r, a, b, n); return; } // notes with slanted ends keep Bitwig's shape
            noteRectSeen(self, r); // Bitwig's own shape code reports the note's rectangle (the delete fade needs it); ours must too
            final double l = r.sCA(), rt = r.Anf(), t = r.MgQ(), bt = r.byf();
            final double rad = Math.min(px * (double) g.beI(1L), Math.min((rt - l) / 2.0, (bt - t) / 2.0));
            if (rad <= 0.5) { NoteRect.H.invoke(self, g, r, a, b, n); return; }
            final int seg = SEG;
            g.Gef(l + rad, t);
            g.beI(rt - rad, t);
            for (int i = 1; i <= seg; i++) g.beI(rt - rad + rad * SIN_T[i], t + rad - rad * COS_T[i]);
            g.beI(rt, bt - rad);
            for (int i = 1; i <= seg; i++) g.beI(rt - rad + rad * COS_T[i], bt - rad + rad * SIN_T[i]);
            g.beI(l + rad, bt);
            for (int i = 1; i <= seg; i++) g.beI(l + rad - rad * SIN_T[i], bt - rad + rad * COS_T[i]);
            g.beI(l, t + rad);
            for (int i = 1; i <= seg; i++) g.beI(l + rad - rad * COS_T[i], t + rad - rad * SIN_T[i]);
        } catch (Throwable t) { }
    }

    private static final int SEG = 4;
    private static final double[] SIN_T = new double[SEG + 1], COS_T = new double[SEG + 1];
    static { for (int i = 0; i <= SEG; i++) { final double an = Math.PI / 2.0 * i / SEG; SIN_T[i] = Math.sin(an); COS_T[i] = Math.cos(an); } }

    // ---- Clip selection fade: the white selection outline eases in and out instead of switching in one frame ----
    private static volatile int selFade = -1;
    static boolean selFadeSet() { int v = selFade; if (v < 0) selFade = v = clipSetting("selection_fade", 1, 1); return v == 1; }
    static boolean selFadeOn() { return !(Prefs.original || Prefs.still) && selFadeSet(); }
    static void setSelFade(final boolean on) { Prefs.colorsBack(Theme.CLIP); selFade = on ? 1 : 0; saveClipSetting("selection_fade", selFade); }

    private static final class Out { double level, from, start; boolean target, hit; SZB col, col2; DoubleRectangle rect; }
    private static final java.util.Map<Object, Out> OUTS = new java.util.WeakHashMap<>();

    /** Where the fade has got for this clip right now. */
    private static void outStep(final Out o, final double now) {
        final double k = Math.min(1.0, (now - o.start) / Prefs.selMs);
        final double e = k * k * (3.0 - 2.0 * k);
        o.level = k >= 1.0 ? (o.target ? 1.0 : 0.0) : o.from + ((o.target ? 1.0 : 0.0) - o.from) * e;
    }

    /** After a clip has been painted: one that Bitwig drew no outline for is not selected. Just deselected, its outline fades out. */
    private static void outAfter(final brB self, final BVS clip, final ijY g) {
        try {
            final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
            Out o = OUTS.get(clip);
            if (o == null) { o = new Out(); o.start = now - Prefs.selMs * 2; OUTS.put(clip, o); return; }
            if (o.hit) { o.hit = false; }
            else {
                if (o.target) { o.from = o.level; o.target = false; o.start = now; }
                outStep(o, now);
                if (o.level > 0.003 && o.col != null) OutlinePaint.H.invoke(self, g, o.col.beI((float) o.level), o.rect, false, clip, o.col2);
            }
            if (now - o.start < Prefs.selMs) { final Object lane = painterWidget(self); if (lane != null) hoverRepaint(lane); }
        } catch (Throwable t) { /* no fade this time */ }
    }

    /**
     * Replaces Bitwig's call that strokes a clip's selection outline. Bitwig makes it only while the clip is selected, and before it
     * paints the clip body, so this is also where a clip is found to have become selected. While fading in, the outline is drawn at part strength.
     */
    public static void clipOutline(final brB self, final ijY g, final SZB col, final DoubleRectangle rect, final boolean ring, final BVS clip, final SZB col2) {
        try {
            if (selFadeOn()) {
                final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
                Out o = OUTS.get(clip);
                if (o == null) { o = new Out(); o.level = 1.0; o.target = true; o.start = now - Prefs.selMs * 2; OUTS.put(clip, o); } // first sight: no fade in
                else if (!o.target) { o.from = o.level; o.target = true; o.start = now; }
                outStep(o, now);
                o.hit = true; o.col = col; o.col2 = col2; o.rect = rect;
                if (o.level < 0.999) {
                    OutlinePaint.H.invoke(self, g, col.beI((float) o.level), rect, false, clip, col2);
                    return;
                }
            }
            OutlinePaint.H.invoke(self, g, col, rect, ring, clip, col2);
        } catch (Throwable t) { }
    }

    /**
     * The clip's header-and-content painter is called from the clip's main paint method. We call it ourselves
     * (the same arguments, through reflection since it is private), then lay a top-to-bottom shade over the clip.
     */
    @Hook(target = brB.class, method = CLIP_PAINT, at = At.REPLACE_CALL, callOwner = brB.class,
          call = "beI(LBVS;Lcom/bitwig/graphics/ijY;DDDDDZZZLcom/bitwig/base/geom/DoubleRectangle;)V", occurrence = 1, id = "clip-shade")
    public static void clipShade(final brB self, final BVS clip, final ijY g, final double a, final double b, final double c,
                                 final double d, final double e, final boolean f, final boolean h, final boolean i,
                                 final DoubleRectangle rect) {
        try {
            if (nbColour() >= 3) nbRemember(clip, clipArgb(clip)); // the notes inside this clip take their colour from it
            if (rect != null && clipLight() && clipGradientPercent() > 0) lightRect(g, rect.sCA(), rect.MgQ(), rect.BBg(), rect.unz(), clipArgb(clip), clipGradientPercent(), 1f); // under the name and the notes, so they stay as they are
            if (rect != null) drawClipStrip(g, rect, clipArgb(clip), (int) ClipHeader.PX.invokeExact(self), (boolean) ClipHeader.ONLY.invokeExact(self));
            ClipPaint.H.invoke(self, clip, g, a, b, c, d, e, f, h, i, rect);
        } catch (Throwable t) {
            return;
        }
        if (rect != null && selFadeOn()) outAfter(self, clip, g);
        if (fadeThis && !Prefs.original) fadeGhost(g, fadeL, fadeT, fadeW, fadeH);
        if (rect != null && muteDullOn()) {
            final Object lane = painterWidget(self);
            if (lane != null) {
                // The dulling fades in and out over Prefs.hoverMs when the track is muted or unmuted (repainting only until it is done).
                final double[] ms = laneState(lane);
                final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
                final double tgt = TrackTint.laneMuted(lane) ? 1.0 : 0.0;
                if (ms[11] == 0.0) { ms[11] = 1.0; ms[9] = tgt; ms[10] = tgt; ms[8] = now - Prefs.hoverMs * 2; } // first sight: no fade
                else if (ms[9] != tgt) { ms[10] = ms[10] + (ms[9] - ms[10]) * Math.min(1.0, (now - ms[8]) / Prefs.hoverMs); ms[9] = tgt; ms[8] = now; }
                final double prog = Math.min(1.0, (now - ms[8]) / Prefs.hoverMs);
                final double level = ms[10] + (ms[9] - ms[10]) * prog;
                if (level >= 1.0) fillShade(g, rect.sCA(), rect.MgQ(), rect.BBg(), rect.unz(), MUTED_CLIP);
                else if (level > 0.0) fillShade(g, rect.sCA(), rect.MgQ(), rect.BBg(), rect.unz(), new SZB(0f, 0f, 0f, (float) (MUTED_ALPHA * level)));
                if (prog < 1.0) hoverRepaint(lane);
            }
        }
        double boost = 0.0; // 0..1: how far the hover fade has got (darker-gradient style)
        if (rect != null) {
            try {
                final Object lane = painterWidget(self);
                if (lane != null) {
                    final double[] hv = laneState(lane);
                    hoverPercentSet();
                    hoverSeen(hv, rect); 
                    if (delFadeOn()) { final boolean tsa = timeSelActive(); trackSelection(lane, clip, h || tsa, rect, !h && tsa, tsa); }
                    final float ha = Prefs.original ? 0f : hoverAlpha;
                    if (ha > 0f && hv[2] >= 0 && hv[0] >= rect.sCA() && hv[0] <= rect.sCA() + rect.BBg() && hv[1] >= rect.MgQ() && hv[1] <= rect.MgQ() + rect.unz()) {
                        // Fade in over Prefs.hoverMs, repainting only until it is done.
                        final double nowMs = (System.nanoTime() - HOVER_BASE) / 1.0e6;
                        final double id = System.identityHashCode(clip);
                        if (hv[3] != rect.sCA()) { if (hv[3] == -1 || hv[16] != id) hv[4] = nowMs; hv[3] = rect.sCA(); hv[16] = id; } // an audio clip is painted in pieces: going from one to the next must not start the fade again (it would never end)
                        if (hv[5] == rect.sCA()) hv[5] = -1;
                        final double fade = Math.min(1.0, (nowMs - hv[4]) / Prefs.hoverMs);
                        if (hoverStyleValue() == 1) boost = fade;
                        else fillShade(g, rect.sCA(), rect.MgQ(), rect.BBg(), rect.unz(), fade >= 1.0 ? hoverWash : new SZB(1f, 1f, 1f, (float) (ha * fade)));
                        if (fade < 1.0) hoverRepaint(lane);
                    } else {
                        // Not under the pointer: if it just stopped being hovered, start fading it out from where it was.
                        final double nowMs = (System.nanoTime() - HOVER_BASE) / 1.0e6;
                        if (hv[3] == rect.sCA()) {
                            hv[5] = hv[3]; hv[6] = nowMs; hv[7] = Math.min(1.0, (nowMs - hv[4]) / Prefs.hoverMs);
                            hv[3] = -1;
                        }
                        if (hv[5] == rect.sCA()) {
                            final double left = 1.0 - (nowMs - hv[6]) / Prefs.hoverMs;
                            if (left > 0.0) {
                                if (hoverStyleValue() == 1) boost = hv[7] * left;
                                else fillShade(g, rect.sCA(), rect.MgQ(), rect.BBg(), rect.unz(), new SZB(1f, 1f, 1f, (float) (ha * hv[7] * left)));
                                hoverRepaint(lane);
                            } else hv[5] = -1;
                        }
                    }
                }
            } catch (Throwable t) { /* no hover wash */ }
        }
        if (rect != null && clipLight()) { // the gradient itself is there already
            if (boost > 0.0) lightRect(g, rect.sCA(), rect.MgQ(), rect.BBg(), rect.unz(), clipArgb(clip), (int) Math.round(boost * 2.0 * hoverPercent), 1f);
            return;
        }
        final int pct = boost > 0.0 ? (int) Math.min(100, Math.round(clipGradientPercent() + boost * 2.0 * hoverPercent)) : clipGradientPercent();
        if (pct <= 0 || rect == null) return;
        try {
            final double top = rect.MgQ();
            final ofb grad = g.sCA(0.0, top, 0.0, top + rect.unz());
            grad.beI(0.0, SZB.beI.beI(0f));          // black, fully clear at the top
            grad.beI(1.0, SZB.beI.beI(pct / 100f));  // black, a little solid at the bottom
            g.beI(grad);
            g.Gef(rect.sCA(), top, rect.BBg(), rect.unz());
            g.scr();

            try {
                Dispose.H.invoke(grad);
            } catch (Throwable t) {
                // Bitwig releases the paint later
            }
        } catch (Throwable t) { }
    }

    /** The arranger's background, which a ghost is faded toward (50% of it over the clip leaves 50% of the clip). */
    private static final SZB GHOST_BACKGROUND = new SZB(33f / 255f, 33f / 255f, 33f / 255f, 0.5f);
    private static volatile boolean fadeThis;
    private static double fadeL, fadeT, fadeW, fadeH; // the ghost being painted, when fadeThis
    private static final long GHOST_LIVE_NANOS = 600_000_000_000L; // a ghost lasts as long as the mouse button is held (the button-up check ends it)

    // One slot per clip being dragged (several when a selection is dragged together).
    private static final int SLOTS = 16;
    private static final int[] slotId = new int[SLOTS];
    private static final boolean[] slotHave = new boolean[SLOTS];
    private static final long[] slotAt = new long[SLOTS];
    private static final long[] slotBorn = new long[SLOTS];
    private static final long SEARCH_NANOS = 1_500_000_000L; // how long a new drag keeps looking for its ghost
    private static final int[] slotSeen = new int[SLOTS];
    private static final double[] slotFirstL = new double[SLOTS], slotFirstT = new double[SLOTS],
        slotFirstW = new double[SLOTS], slotFirstH = new double[SLOTS];
    private static final double[] slotL = new double[SLOTS], slotT = new double[SLOTS],
        slotW = new double[SLOTS];

    // Whether the left mouse button is held (Windows). A drag is over the moment it is let go, however the clip was moved.
    private static java.lang.invoke.MethodHandle lbState;
    private static boolean lbStateTried;
    private static long keyPolledAt;
    private static boolean keyDown = true;

    private static boolean mouseDown(final long now) {
        if (now - keyPolledAt < 3_000_000L) return keyDown;
        keyPolledAt = now;
        try {
            if (lbState == null) {
                if (lbStateTried) return true;
                lbStateTried = true;
                final Class<?> linkerC = Class.forName("java.lang.foreign.Linker");
                final Class<?> arenaC = Class.forName("java.lang.foreign.Arena");
                final Class<?> lookupC = Class.forName("java.lang.foreign.SymbolLookup");
                final Class<?> layoutC = Class.forName("java.lang.foreign.MemoryLayout");
                final Class<?> valueC = Class.forName("java.lang.foreign.ValueLayout");
                final Class<?> descC = Class.forName("java.lang.foreign.FunctionDescriptor");
                final Class<?> segC = Class.forName("java.lang.foreign.MemorySegment");
                final Class<?> optC = Class.forName("java.lang.foreign.Linker$Option");
                final Object linker = linkerC.getMethod("nativeLinker").invoke(null);
                final Object arena = arenaC.getMethod("global").invoke(null);
                final Object lookup = lookupC.getMethod("libraryLookup", String.class, arenaC).invoke(null, "user32", arena);
                final Object seg = ((java.util.Optional<?>) lookupC.getMethod("find", String.class).invoke(lookup, "GetAsyncKeyState")).orElseThrow();
                final Object jShort = valueC.getField("JAVA_SHORT").get(null);
                final Object jInt = valueC.getField("JAVA_INT").get(null);
                final Object args = java.lang.reflect.Array.newInstance(layoutC, 1);
                java.lang.reflect.Array.set(args, 0, jInt);
                final Object desc = descC.getMethod("of", layoutC, args.getClass()).invoke(null, jShort, args);
                final Object opts = java.lang.reflect.Array.newInstance(optC, 0);
                lbState = (java.lang.invoke.MethodHandle) linkerC.getMethod("downcallHandle", segC, descC, opts.getClass()).invoke(linker, seg, desc, opts);
            }
            keyDown = (((short) lbState.invoke(1)) & 0x8000) != 0; // VK_LBUTTON
        } catch (Throwable t) {
            keyDown = true; // cannot tell: behave as if the button were held

            lbState = null;
        }
        return keyDown;
    }

    private static long movingAt;   // when a clip was last painted as being dragged
    private static long releasedAt; // when a drag's button was first seen up (0 = no drag has just ended)

    /** The mouse was let go, but the dragged clip is still painted as moving: the drop has not landed yet. Never longer than half a second. */
    private static boolean dropPending(final long now) {
        boolean any = false;
        for (int i = 0; i < SLOTS; i++) if (slotHave[i]) any = true;
        if (!any) return false;
        if (releasedAt == 0L) releasedAt = now;
        final long since = now - releasedAt;
        return since < 8_000_000L || since < 500_000_000L && movingAt >= releasedAt && now - movingAt < 50_000_000L;
    }

    /** No drag is going on: nothing is a ghost any more, and the next drag starts fresh. */
    private static void freeSlots() {
        for (int i = 0; i < SLOTS; i++) { slotHave[i] = false; slotId[i] = 0; slotAt[i] = 0L; }
        dragActive = false;
        pressFirstAt = 0L;
        releasedAt = 0L;
    }

    private static boolean sameRect(final double l1, final double t1, final double w1, final double l2, final double t2, final double w2) {
        return Math.abs(l1 - l2) < 0.5 && Math.abs(t1 - t2) < 0.5 && Math.abs(w1 - w2) < 0.5;
    }

    /**
     * As each clip starts painting. A resting clip (and the ghost left behind by a drag, which paints the same way) is
     * noted down, and faded if it is the starting place of a clip being dragged. A dragged clip (several when a
     * selection is dragged) paints through its own clip object; each is given a slot holding the place it came from.
     */
    @Hook(target = brB.class, method = CLIP_PAINT, at = At.ENTRY, id = "ghost-probe")
    public static void ghostProbe(@This final brB self, @Arg(0) final BVS clip, @Arg(1) final ijY g,
                                  @Arg(9) final double top, @Arg(11) final double height,
                                  @Arg(12) final double left, @Arg(13) final double right,
                                  @Arg(14) final boolean f26, @Arg(15) final boolean f27,
                                  @Arg(16) final boolean f28, @Arg(17) final boolean f29) {
        try {
            final long now = System.nanoTime();
            final double width = right - left;
            if (f28 && !f26 && !f27) { // a resting clip (the last flag differs for clips that have a neighbour on their left)
                noteResting(left, top, width, height, now);
                // Is this the starting place of a clip being dragged? Faded as it finishes.
                fadeThis = false;
                final boolean down = mouseDown(now);
                if (!down) {
                    // The button is up, but Bitwig can paint the old place once or twice more before the move lands: the ghost stays dark
                    // for as long as the dragged clip is still being painted too (its paints stop when it has landed or the drag was cancelled).
                    if (!dropPending(now)) { freeSlots(); return; }
                    final Object lane0 = painterWidget(self);
                    if (lane0 != null) hoverRepaint(lane0); // look again right away, so a cancelled drag gets its colour back
                } else if (releasedAt != 0L) freeSlots(); // a new press: whatever was left of the last drag is over
                for (int i = 0; i < SLOTS; i++) {
                    if (slotHave[i] && now - slotAt[i] < GHOST_LIVE_NANOS && sameRect(left, top, width, slotL[i], slotT[i], slotW[i])) {
                        fadeThis = true;
                        fadeL = left; fadeT = top; fadeW = width; fadeH = height;
                        break;
                    }
                }
                return;
            }
            fadeThis = false;
            if (f26 || !f27 || f28) return; // not a clip being moved (note, audio and hybrid clips alike)
            movingAt = now; // whichever object it is: Bitwig swaps the dragged clip for a new one now and then
            final int dragId = System.identityHashCode(clip);
            int slot = -1;
            for (int i = 0; i < SLOTS; i++) if (slotId[i] == dragId && slotAt[i] != 0L) { slot = i; break; }
            if (slot < 0) { // a clip object not seen before
                // While a drag is going on its ghosts are fixed: Bitwig swaps the dragged clips for new objects every so often as they
                // move, and those are the same drag, so only the clips picked up together (painted in the same instant) count.
                if (dragActive && now - dragGroupAt >= 12_000_000L) return;
                if (now - lastAllocAt > 100_000_000L) dragGroupAt = now;
                lastAllocAt = now;
                long oldest = Long.MAX_VALUE;
                for (int i = 0; i < SLOTS; i++) if (!slotHave[i] && slotAt[i] < oldest) { oldest = slotAt[i]; slot = i; } // never take a slot that holds a ghost
                if (slot < 0) return;
                slotId[slot] = dragId;
                slotHave[slot] = false;
                slotBorn[slot] = now;
                slotSeen[slot] = 1;
                slotFirstL[slot] = left; slotFirstT[slot] = top; slotFirstW[slot] = width; slotFirstH[slot] = height;
                // The first clips painted as moving after the mouse button went down are exactly where they rested: the ghost is known
                // at once, before the clip has moved (so the very first frame that uncovers the ghost already shows it faded). Later new
                // objects are not trusted this way: a clip being drawn with the spray can is a new object on every paint.
                if (now - pressLastAAt > 300_000_000L) pressFirstAt = 0L;
                if (pressFirstAt == 0L) pressFirstAt = now;
                pressLastAAt = now;
                if (now - pressFirstAt < 12_000_000L) matchGhost(slot, now, true);
            } else {
                if (slotSeen[slot] < 1000) slotSeen[slot]++;
            }
            if (!slotHave[slot] && slotSeen[slot] >= 2 && now - slotBorn[slot] < SEARCH_NANOS) {
                matchGhost(slot, now, false);
            }
            slotAt[slot] = now;
        } catch (Throwable t) { }
    }

    // Every distinct place a resting clip has been painted lately (a registry, not a ring), so a drag's ghost can be found.
    private static boolean dragActive;
    private static long pressFirstAt, pressLastAAt;
    private static long dragGroupAt, lastAllocAt;
    private static final int REG = 64;
    private static final double[] regL = new double[REG], regT = new double[REG], regW = new double[REG], regH = new double[REG];
    private static final long[] regAt = new long[REG];
    private static final long REG_LIVE_NANOS = 15_000_000_000L; // resting clips are not repainted while the mouse is held still

    private static void noteResting(final double l, final double t, final double w, final double h, final long now) {
        int free = 0;
        long oldest = Long.MAX_VALUE;
        for (int i = 0; i < REG; i++) {
            if (regAt[i] != 0L && Math.abs(regL[i] - l) < 0.5 && Math.abs(regT[i] - t) < 0.5 && Math.abs(regW[i] - w) < 0.5 && Math.abs(regH[i] - h) < 0.5) {
                regAt[i] = now;
                return;
            }
            if (regAt[i] < oldest) { oldest = regAt[i]; free = i; }
        }
        regL[free] = l; regT[free] = t; regW[free] = w; regH[free] = h; regAt[free] = now;
    }

    private static boolean sameSize(final double w1, final double h1, final double w2, final double h2) {
        return Math.abs(w1 - w2) <= 1.0 && Math.abs(h1 - h2) <= 1.0;
    }

    /**
     * Finds the place a dragged clip came from. Clips dragged together all moved by the same distance, so we look for the
     * distance that puts the most of them back on top of clips resting where they were (nearest distance wins a tie).
     */
    private static void matchGhost(final int slot, final long now, final boolean exactOnly) {
        int bestReg = -1, bestScore = 0;
        double bestDist = Double.MAX_VALUE;
        for (int c = 0; c < REG; c++) {
            if (regAt[c] == 0L || now - regAt[c] > REG_LIVE_NANOS) continue;
            if (!sameSize(regW[c], regH[c], slotFirstW[slot], slotFirstH[slot])) continue;
            final double dx = slotFirstL[slot] - regL[c], dy = slotFirstT[slot] - regT[c];
            if (exactOnly && (Math.abs(dx) > 1.0 || Math.abs(dy) > 1.0)) continue; // the clip is still exactly on its resting place
            boolean taken = false;
            for (int k = 0; k < SLOTS; k++) {
                if (k != slot && slotHave[k] && sameRect(regL[c], regT[c], regW[c], slotL[k], slotT[k], slotW[k])) { taken = true; break; }
            }
            if (taken) continue;
            int score = 0;
            for (int g = 0; g < SLOTS; g++) { // the clips dragged along with this one (born in the same moment)
                if (slotAt[g] == 0L || Math.abs(slotBorn[g] - slotBorn[slot]) > 150_000_000L) continue;
                for (int r = 0; r < REG; r++) {
                    if (regAt[r] == 0L || now - regAt[r] > REG_LIVE_NANOS) continue;
                    if (sameSize(regW[r], regH[r], slotFirstW[g], slotFirstH[g])
                        && Math.abs(slotFirstL[g] - dx - regL[r]) <= 1.0 && Math.abs(slotFirstT[g] - dy - regT[r]) <= 1.0) { score++; break; }
                }
            }
            final double dist = Math.abs(dx) + Math.abs(dy);
            if (score > bestScore || (score == bestScore && dist < bestDist)) { bestScore = score; bestDist = dist; bestReg = c; }
        }
        if (bestReg < 0) return;
        slotL[slot] = regL[bestReg]; slotT[slot] = regT[bestReg]; slotW[slot] = regW[bestReg];
        slotHave[slot] = true;
        dragActive = true;
    }

    // ---- Clips on muted tracks are dulled ----
    private static final float MUTED_ALPHA = 0.40f;
    private static final SZB MUTED_CLIP = new SZB(0f, 0f, 0f, MUTED_ALPHA);
    private static volatile int muteDull = -1;
    static boolean muteDullSet() { int v = muteDull; if (v < 0) muteDull = v = clipSetting("clip_mute_dull", 1, 1); return v == 1; }
    static boolean muteDullOn() { return !(Prefs.original) && muteDullSet(); }
    static void setMuteDull(final boolean on) { muteDull = on ? 1 : 0; saveClipSetting("clip_mute_dull", muteDull); }

    private static java.lang.reflect.Field painterWidgetField;
    private static boolean painterWidgetSearched;

    /** The lane widget the clip painter draws into (found once, by looking for a widget field on the painter or its parents). */
    private static Object painterWidget(final Object painter) {
        try {
            if (!painterWidgetSearched) {
                painterWidgetSearched = true;
                search:
                for (Class<?> c = painter.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                    for (final java.lang.reflect.Field f : c.getDeclaredFields()) {
                        if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) && dwF.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            painterWidgetField = f;
                            break search;
                        }
                    }
                }
            }
            return painterWidgetField == null ? null : painterWidgetField.get(painter);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Lays a flat colour over a clip's rectangle. */
    private static void fillShade(final ijY g, final double left, final double top, final double width, final double height, final SZB colour) {
        try {
            g.Gef(left, top, width, height);
            g.sCA(colour);
            g.scr();
        } catch (Throwable t) { }
    }

    /** Fades the area toward the background so it shows 50% of itself. */
    private static void fadeGhost(final ijY g, final double left, final double top, final double width, final double height) {
        try {
            final ofb grad = g.sCA(0.0, top, 0.0, top + height);
            grad.beI(0.0, GHOST_BACKGROUND);
            grad.beI(1.0, GHOST_BACKGROUND);
            g.beI(grad);
            g.Gef(left, top, width, height);
            g.scr();
            try {
                Dispose.H.invoke(grad);
            } catch (Throwable t) {
                // Bitwig releases the paint later
            }
        } catch (Throwable t) { }
    }

    /** How much of the clip's own colour the ghost keeps; the rest is lane background. Lower is dimmer. */
    private static final float GHOST_TONE = 0.28f; // matches the dim look the selected clip has just before it is deleted, so the fade starts from the same darkness (no flash)
    private static final float GHOST_BG = 0.21f;
    private static final float GHOST_TONE_REST = 1.0f; // a clip deleted at rest fades from exactly its own colour
    private static final float GHOST_BG_REST = 0.0f;

    /** A rectangle with rounded corners, made of plain rectangles (so it cannot disturb the graphics state). */
    private static void fillRounded(final ijY g, final double l, final double t, final double w, final double h, final SZB colour) {
        try {
            g.sCA(colour);
            if (w > 8.0 && h > 8.0) {
                g.Gef(l + 2.0, t, w - 4.0, 1.0); g.scr();
                g.Gef(l + 1.0, t + 1.0, w - 2.0, 2.0); g.scr();
                g.Gef(l, t + 3.0, w, h - 6.0); g.scr();
                g.Gef(l + 1.0, t + h - 3.0, w - 2.0, 2.0); g.scr();
                g.Gef(l + 2.0, t + h - 1.0, w - 4.0, 1.0); g.scr();
            } else {
                g.Gef(l, t, w, h); g.scr();
            }
        } catch (Throwable ex) { }
    }

    /** Do clips have a light gradient? */
    private static boolean clipLight() { return Theme.eff(Theme.CLIP, Theme.L) == 1 && !Prefs.plain(Theme.CLIP); }
    private static final java.util.HashMap<Long, float[]> LIGHT_ENDS = new java.util.HashMap<>(); // clip colour and percentage -> what is painted at the light end
    /** Clear at the top, and at the bottom what turns the clip's colour into its lighter version; fade is for the whole of it (a clip that is going away). */
    private static ofb lightPaint(final ijY g, final double top, final double h, final int argb, final int pct, final float fade) {
        if (LIGHT_ENDS.size() > 1024) LIGHT_ENDS.clear();
        final float[] c = LIGHT_ENDS.computeIfAbsent((long) (argb & 0xFFFFFF) << 8 | pct, k -> {
            final float[] own = {((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f};
            return Theme.over(own, Theme.light(own, Theme.lightAmount(pct / 100f)));
        });
        final ofb grad = g.sCA(0.0, top, 0.0, top + h);
        grad.beI(0.0, Theme.colour(c, 0f));
        grad.beI(1.0, Theme.colour(c, c[3] * fade));
        return grad;
    }
    /** The same as shadeRect, but lighter: toward a lighter version of the clip's own colour. */
    private static void lightRect(final ijY g, final double l, final double t, final double w, final double h, final int argb, final int pct, final float fade) {
        if (w <= 0.0 || h <= 0.0 || pct <= 0) return;
        try {
            final ofb grad = lightPaint(g, t, h, argb, Math.min(100, pct), fade);
            g.beI(grad);
            g.Gef(l, t, w, h);
            g.scr();
            try { Dispose.H.invoke(grad); } catch (Throwable ignored) { /* Bitwig releases the paint later */ }
        } catch (Throwable ex) { }
    }

    /** A black shade over (l, t, w, h): clear (topA) to solid (botA) from top to bottom. */
    private static void shadeRect(final ijY g, final double l, final double t, final double w, final double h, final float topA, final float botA) {
        if (w <= 0.0 || h <= 0.0) return;
        try {
            final ofb grad = g.sCA(0.0, t, 0.0, t + h);
            grad.beI(0.0, new SZB(0f, 0f, 0f, topA));
            grad.beI(1.0, new SZB(0f, 0f, 0f, botA));
            g.beI(grad);
            g.Gef(l, t, w, h);
            g.scr();
            try { Dispose.H.invoke(grad); } catch (Throwable ignored) { /* Bitwig releases the paint later */ }
        } catch (Throwable ex) { }
    }

    /**
     * Paints a clip that is going away as it looked: its own colour, the gradient chosen in the settings and the darker strip at the top.
     * alpha fades the whole thing; dim marks the dimmed copy left behind in a drag (a darker tone).
     */
    private static void drawGhostLook(final ijY g, final double l, final double t, final double w, final double h, final int argb, final boolean dim, final float alpha) {
        final float m = dim ? GHOST_TONE : GHOST_TONE_REST;
        final float bgk = dim ? GHOST_BG : GHOST_BG_REST;
        final float rr = (((argb >> 16) & 0xFF) / 255f) * m + (33f / 255f) * bgk;
        final float gg = (((argb >> 8) & 0xFF) / 255f) * m + (33f / 255f) * bgk;
        final float bb = ((argb & 0xFF) / 255f) * m + (33f / 255f) * bgk;
        fillRounded(g, l, t, w, h, new SZB(rr, gg, bb, alpha));
        if (w <= 8.0 || h <= 8.0) return;
        double px = 1.0;
        try { px = (double) g.beI(1L); } catch (Throwable ignored) { /* one unit per pixel */ }
        final double sh = Math.min(px * 15.0, h * 0.30);                         // the strip at the top
        if (!Prefs.flat) shadeRect(g, l + 1.0, t + 1.0, w - 2.0, sh - 1.0, 0f, 0.14f * alpha);      // the strip darkens a little toward its lower edge
        final int pct = clipGradientPercent();
        if (pct > 0 && clipLight()) lightRect(g, l + 1.0, t + sh, w - 2.0, h - sh - 1.0, argb, pct, alpha);
        else if (pct > 0) shadeRect(g, l + 1.0, t + sh, w - 2.0, h - sh - 1.0, 0.03f * alpha, (pct / 100f) * alpha); // the clip gradient below it, as the settings have it
        fillRounded(g, l + 2.0, t, w - 4.0, 1.0, new SZB(1f, 1f, 1f, 0.30f * alpha));  // the light top edge
    }

    // ---- Piano roll notes: gradient and text colour (the note painter is bsO, drawing through bsD) ----
    private static volatile int noteGrad = -1, noteDir = -1, noteStart = -1;
    static int noteGradPercent() { return Prefs.flat || Prefs.plain(Prefs.NOTES) ? 0 : noteGradSet(); }
    static int noteGradSet() { int v = noteGrad; if (v < 0) noteGrad = v = clipSetting("note_grad", 20, 100); return v; }
    static int noteGradDirection() { int v = noteDir; if (v < 0) noteDir = v = clipSetting("note_dir", 0, 1); return v; }
    static int noteGradStart() { int v = noteStart; if (v < 0) noteStart = v = clipSetting("note_start", 30, 100); return v; }
    static void setNoteGradPercent(final int p) { Prefs.colorsBack(Prefs.NOTES); noteGrad = Math.max(0, Math.min(100, p)); saveClipSetting("note_grad", noteGrad); }
    static void setNoteGradDirection(final int d) { Prefs.colorsBack(Prefs.NOTES); noteDir = d == 1 ? 1 : 0; saveClipSetting("note_dir", noteDir); }
    static void setNoteGradStart(final int p) { Prefs.colorsBack(Prefs.NOTES); noteStart = Math.max(0, Math.min(100, p)); saveClipSetting("note_start", noteStart); }

    // ---- Piano roll: selected notes glow instead of a hard outline ----
    private static volatile int noteGlow = -1; // 0 off, 1 soft, 2 strong
    static int noteGlowMode() { if (Prefs.plain(Prefs.NOTES)) return 0; int v = noteGlow; if (v < 0) noteGlow = v = clipSetting("note_glow", 0, 2); return v; }
    private static SZB noteStrokeCol;       // the colour Bitwig sets for the outline of the note being painted

    /** The outline colour is being set: remember it, set it as Bitwig does. */
    public static void noteStrokeColour(final ijY g, final SZB c) { noteStrokeCol = c; g.sCA(c); }

    private static SZB[] glowCache;
    private static int glowArgb, glowMode;

    /** The note's outline is stroked: a selected note gets a soft glow of the same colour instead of the hard line. */
    public static void noteStroke(final ijY g) {
        final int mode = noteGlowMode();
        final SZB c = noteStrokeCol;
        if (mode == 0 || !noteSel || noteIsGhost || noteGhost || c == null) { g.wLf(); return; }
        try {
            final int argb = argbOf(c);
            final double px = (double) g.beI(1L);   // one pixel in drawing units
            final int layers = mode == 2 ? 6 : 4;
            final double step = mode == 2 ? 1.7 : 1.5;
            if (glowCache == null || argb != glowArgb || mode != glowMode) {
                final float r = ((argb >> 16) & 0xFF) / 255f, gr = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f, a = ((argb >>> 24) & 0xFF) / 255f;
                final float each = mode == 2 ? 0.13f : 0.10f;
                final SZB[] built = new SZB[2];
                built[0] = new SZB(r, gr, b, a * each);
                built[1] = new SZB(r, gr, b, a * 0.60f);
                glowCache = built; glowArgb = argb; glowMode = mode;
            }
            final SZB[] gc = glowCache;
            for (int k = layers; k >= 1; k--) {      // widest and faintest first, so the light builds toward the note edge
                g.sCA(gc[0]);
                g.BBg(px * (0.8 + step * k));
                g.wLf();
            }
            g.sCA(gc[1]);                            // a faint thin edge, so the note keeps its shape
            g.BBg(px);
            g.wLf();
        } catch (Throwable t) {
            g.wLf();
        }
    }

    private static SZB noteBase;            // the fill colour of the note being painted (null when it is not drawn flat)
    private static double noteTop, noteHeight;
    private static boolean noteGhost;

    private static int argbOf(final SZB c) throws Exception {
        if (colourBits == null) {
            colourBits = SZB.class.getDeclaredField("iMb");
            colourBits.setAccessible(true);
        }
        return colourBits.getInt(c);
    }

    // Ghost notes: while a note is dragged, Bitwig paints the note at its old place (marked) as well as at the new one.
    private static final LongSet noteResting = new LongSet();
    private static boolean noteDragSeen, noteWasDown, noteSel, noteIsGhost, noteDrawing;
    private static long pvAt; // when the pencil/spray preview was last painted
    private static SZB noteNormalBase;   // the colour a note of this track normally has (from the last unmarked note painted)
    private static final double GHOST_NOTE_DARK = 0.45;

    /** A note starts painting: remember where it is (top and height in pixels) and whether it is the faint drag preview. */
    public static void noteEventEnter(final bsD self, final long top, final long height, final boolean selected, final boolean ghost,
                                      final boolean f21, final boolean f22, final boolean f23,
                                      final double d4, final double d8, final double d10, final double d12) {
        noteBase = null;
        noteTop = top;
        noteHeight = height;
        noteGhost = ghost;
        noteSel = selected;
        noteIsGhost = false;
        final long now = System.nanoTime();
        try {
            final boolean down = mouseDown(now);
            final long key = Math.round((d4 - d8) * 1000.0) * 100000L + top;
            if (!down) {
                if (noteWasDown) { noteWasDown = false; noteDragSeen = false; noteDrawing = false; noteResting.clear(); }
                if (noteResting.size() > 20000) noteResting.clear(); // never grows without limit while the mouse is idle
                noteResting.add(key);
            } else {
                // Pressing the mouse right after the pencil or spray preview was showing means a note is being drawn, not dragged.
                if (!noteWasDown) noteDrawing = pvAt != 0L && now - pvAt < 600_000_000L;
                noteWasDown = true;
                if (!noteDragSeen) {
                    if (noteResting.contains(key) || selected) noteResting.add(key);
                    else if (!noteResting.isEmpty() && !noteDrawing) noteDragSeen = true; // a note where none was: it is being dragged
                    else noteResting.add(key);
                }
                noteIsGhost = noteDragSeen && selected; // the marked note, left behind at its old place
            }
        } catch (Throwable ignored) { }
    }

    private static final java.util.HashMap<Integer, SZB> NOTE_COLOURS = new java.util.HashMap<>();
    private static int noteColoursFor = -1;
    /** A note's colour at the chosen brightness (its opacity, which shows the velocity, stays). Worked out once per colour. */
    private static SZB noteColour(final SZB c) throws Exception {
        final int bright = Theme.eff(Theme.NOTE, Theme.B);
        if (bright == 50 || c == null) return c;
        if (noteColoursFor != bright || NOTE_COLOURS.size() > 1024) { NOTE_COLOURS.clear(); noteColoursFor = bright; }
        final int argb = argbOf(c);
        SZB out = NOTE_COLOURS.get(argb);
        if (out == null) NOTE_COLOURS.put(argb, out = Theme.colour(Theme.bright(new float[] {((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f}, bright), (argb >>> 24) / 255f));
        return out;
    }

    /** The note's flat fill colour is being set: note it, and set it as Bitwig does. */
    public static void noteFillColour(final ijY g, final SZB c) {
        SZB use = c;
        try {
            if (Prefs.plain(Prefs.NOTES)) { /* Bitwig's own colour */ }
            else if (!noteIsGhost) {
                if (!noteSel) noteNormalBase = use = noteColour(c); // a selected note keeps Bitwig's own colour for it, so it stands out as before
            } else {
                final SZB from = noteNormalBase != null ? noteNormalBase : c; // a darker version of the note being dragged
                final int argb = argbOf(from);
                final float k = (float) GHOST_NOTE_DARK;
                use = new SZB(((argb >> 16) & 0xFF) / 255f * k, ((argb >> 8) & 0xFF) / 255f * k, (argb & 0xFF) / 255f * k, ((argb >>> 24) & 0xFF) / 255f);
            }
        } catch (Throwable t) {
            use = c;
        }
        noteBase = use;
        try { final NState ns = nCur; if (ns != null && ns.cur != null && ns.cur.argb == 0) ns.cur.argb = argbOf(use); } catch (Throwable ignored) { }
        g.sCA(use);
    }

    private static SZB fillCacheLight, fillCacheDark;
    private static int fillCacheArgb, fillCachePct;
    private static boolean fillCachePale;

    /** The note's body is filled: with a gradient of its own colour (darker toward one edge) when that is switched on. */
    public static void noteFill(final ijY g) {
        final SZB base = noteBase;
        final int pct = noteGradPercent();
        if (base == null || noteGhost || noteIsGhost || pct <= 0 || noteHeight < 3) {
            g.scr();
            return;
        }
        ofb grad = null;
        try {
            final int argb = argbOf(base);
            final boolean pale = Theme.eff(Theme.NOTE, Theme.L) == 1;
            if (fillCacheLight == null || argb != fillCacheArgb || pct != fillCachePct || pale != fillCachePale) {
                final float r = ((argb >> 16) & 0xFF) / 255f, gr = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f, a = ((argb >>> 24) & 0xFF) / 255f;
                final float k = 1f - pct / 100f;
                fillCacheLight = new SZB(r, gr, b, a);
                fillCacheDark = pale ? Theme.colour(Theme.shade(new float[] {r, gr, b}, 1f, pct / 100f, true), a) : new SZB(r * k, gr * k, b * k, a);
                fillCacheArgb = argb; fillCachePct = pct; fillCachePale = pale;
            }
            final SZB light = fillCacheLight, dark = fillCacheDark;
            final double s = Math.min(0.999, noteGradStart() / 100.0);
            grad = g.sCA(0.0, noteTop, 0.0, noteTop + noteHeight);
            if (noteGradDirection() == 0) { // darkest at the bottom
                grad.beI(0.0, light);
                grad.beI(1.0 - s, dark);
                grad.beI(1.0, dark);
            } else {                         // darkest at the top
                grad.beI(0.0, dark);
                grad.beI(s, dark);
                grad.beI(1.0, light);
            }
            g.beI(grad);
            g.scr();
        } catch (Throwable t) {
            g.scr();
        }
        try {
            if (grad != null) {
                Dispose.H.invoke(grad);
            }
        } catch (Throwable t) {
            // Bitwig releases the paint later
        }
    }

    /** The note's name is drawn: black or white by the same rule as the clip names, then drawn as Bitwig would. */
    public static void noteLabel(final bsD self, final ijY g, final gum g2, final String text, final long height,
                                 final boolean a, final boolean b, final boolean c, final DoubleRectangle rect,
                                 final float alpha, final SZB colour, final double d) {
        SZB use = colour;
        try {
            final SZB base = noteBase;
            if (base != null && !Prefs.plain(Prefs.NOTES)) {
                final int argb = argbOf(base);
                final double r = ((argb >> 16) & 0xFF) / 255.0, gg = ((argb >> 8) & 0xFF) / 255.0, bb = (argb & 0xFF) / 255.0;
                final double lum = 0.2126 * lin(r) + 0.7152 * lin(gg) + 0.0722 * lin(bb);
                SZB pick = 1.05 / (lum + 0.05) < Theme.whiteMin(Theme.NOTE) ? BLACK : WHITE;
                final int mode = Theme.eff(Theme.NOTE, Theme.B) > 60 ? 0 : clipTextModeValue(); // on a pastel note the name is always one that can be read
                if (mode == 1) pick = WHITE; else if (mode == 2) pick = BLACK;
                use = pick;
            }
            lblSelf = self; lblG2 = g2; lblHeight = height; lblAlpha = alpha; lblCol = use; lblD = d;
            NoteLabel.H.invoke(self, g, g2, text, height, a, b, c, rect, alpha, use, d);
        } catch (Throwable t) { }
    }

    private static final String CLIP_PAINT = "beI(LBVS;Lcom/bitwig/graphics/ijY;LSZB;DDDDDDDDDDDZZZZDDD)V";

    private static final SZB WHITE = new SZB(1f, 1f, 1f, 1f);
    private static final SZB BLACK = new SZB(0f, 0f, 0f, 1f);
    private static volatile SZB clipTextColour = WHITE;
    /** Clips become pastel: names that are always white change with the colour from now on. */
    static void clipNamesByColour() { if (clipTextModeValue() == 1) { clipTextMode = 0; saveClipSetting("clip_text_mode", 0); } }
    private static double lin(final double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
    private static java.lang.reflect.Field colourBits;
    private static int memoArgb = 0x00123456; // no real colour has this alpha
    private static double memoContrast;

    /** As a clip's header painter starts: white text, unless the clip's own colour is light, then black. */
    @Hook(target = brB.class, method = "beI(LBVS;Lcom/bitwig/graphics/ijY;DDDDDZZZLcom/bitwig/base/geom/DoubleRectangle;)V",
          at = At.ENTRY, id = "clip-text-colour")
    public static void clipTextColour(@Arg(0) final BVS clip, @Arg(10) final DoubleRectangle rect) {
        SZB pick = WHITE;
        try {
            final SZB c = clipColour(clip.iqe());
            if (colourBits == null) {
                colourBits = SZB.class.getDeclaredField("iMb");
                colourBits.setAccessible(true);
            }
            final int argb = colourBits.getInt(c);
            if (argb != memoArgb) { // the contrast sum is costly (three powers): worked out once per colour
                final double r = ((argb >> 16) & 0xFF) / 255.0, g = ((argb >> 8) & 0xFF) / 255.0, b = (argb & 0xFF) / 255.0;
                memoContrast = 1.05 / (0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b) + 0.05);
                memoArgb = argb;
            }
            final double whiteContrast = memoContrast;
            if (whiteContrast < Theme.whiteMin(Theme.CLIP)) pick = BLACK;
            final int mode = clipTextModeValue();
            if (mode == 1) pick = WHITE; else if (mode == 2) pick = BLACK;
            final double luma = whiteContrast;
        } catch (Throwable t) { }
        clipTextColour = pick;
    }

    /** The first text in a clip's header takes the chosen color. */
    @Hook(target = brB.class, method = "beI(LBVS;Lcom/bitwig/graphics/ijY;DDDDDZZZLcom/bitwig/base/geom/DoubleRectangle;)V",
          at = At.REPLACE_CALL, callOwner = ijY.class, call = "beI(DDLjava/lang/String;LSZB;)V", occurrence = 1, id = "clip-text-green")
    public static void clipText(final ijY g, final double x, final double y, final String text, final SZB colour) {
        g.beI(x, y, text, Prefs.plain(Theme.CLIP) ? colour : clipTextColour);
    }

    /** The second text in a clip's header takes the same color. */
    @Hook(target = brB.class, method = "beI(LBVS;Lcom/bitwig/graphics/ijY;DDDDDZZZLcom/bitwig/base/geom/DoubleRectangle;)V",
          at = At.REPLACE_CALL, callOwner = ijY.class, call = "beI(DDLjava/lang/String;LSZB;)V", occurrence = 2, id = "clip-text-green-2")
    public static void clipText2(final ijY g, final double x, final double y, final String text, final SZB colour) {
        g.beI(x, y, text, Prefs.plain(Theme.CLIP) ? colour : clipTextColour);
    }

    private static final String CLIP_CTOR =
        "<init>(Lcom/bitwig/graphics/ijY;Lcom/bitwig/flt/widget/core/timeline/zsx;Lcom/bitwig/flt/widget/core/timeline/c2C;"
        + "Lbjs;Ljava/util/Collection;Lcom/bitwig/base/geom/Yk;Z)V";

    /** The arranger clip header (the strip with the clip's name) picks its font once, when the clip widget is made. */
    @Hook(target = brB.class, method = CLIP_CTOR, at = At.REPLACE_CALL, callOwner = ehe.class, call = "ymo()Lehb;",
          occurrence = 1, id = "clip-name-font")
    public static ehb clipNameFont(final ehe fonts) {
        return boldOr(fonts, fonts.ymo());
    }

    /** The same for the other branch of that choice (a different kind of clip header). */
    @Hook(target = brB.class, method = CLIP_CTOR, at = At.REPLACE_CALL, callOwner = ehe.class, call = "cCV()Lehb;",
          occurrence = 1, id = "clip-name-font-b")
    public static ehb clipNameFontB(final ehe fonts) {
        return boldOr(fonts, null);
    }

    private static ehb boldOr(final ehe fonts, final ehb original) {
        if (boldLabels()) {
            try {
                final ehb bold = fonts.beI("Bold Smaller");
                if (bold != null) return bold;
            } catch (Throwable t) {
                // fall through to Bitwig's own font
            }
        }
        if (original != null) return original;
        try {
            return (ehb) ehe.class.getMethod("cCV").invoke(fonts); // Bitwig's own choice
        } catch (Throwable t) {
            return fonts.ymo();
        }
    }

    /** Bitwig paints most widgets here: a lane widget gets our colour instead of whatever style it was handed. */
    @Hook(target = dwF.class, method = "a_(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL,
          callOwner = egG.class, call = "beI(LdwF;)LSZB;", occurrence = 1, id = "paint-base")
    public static SZB paintBase(final egG style, final dwF widget) {
        final SZB c = TrackTint.paintColour(style, widget);
        return c;
    }

    /** The same for padded boxes, which paint themselves. */
    @Hook(target = doV.class, method = "a_(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL,
          callOwner = egG.class, call = "beI(LdwF;)LSZB;", occurrence = 1, id = "paint-box")
    public static SZB paintBox(final egG style, final dwF widget) {
        final SZB c = TrackTint.paintColour(style, widget);
        return c;
    }

    /** A lane's content was just built (for the first time, or again after a click): register it. */
    @Hook(target = bBO.class, method = "BBg(LmIM;)LdwF;", at = At.WRAP_RETURN, allReturns = true, id = "lane-built")
    public static dwF laneBuilt(@Return final dwF content) {
        TrackTint.registerBuilt(content);
        return content;
    }

    /** A whole lane was just built (a new one, or one rebuilt when lanes are dragged into a new order): register it. */
    @Hook(target = bup.class, method = "beI(Lcom/bitwig/flt/document/core/iface/zCn;Lbuv;LaZJ;)Lbup;", at = At.WRAP_RETURN,
          allReturns = true, id = "lane-header-built")
    public static bup laneHeaderBuilt(@Return final bup lane) {
        TrackTint.registerBuilt(lane);
        return lane;
    }

    /** One lane row was just built (what Bitwig does for each lane when lanes are re-ordered): register it. */
    @Hook(target = btR.class, method = "beI(LmIM;LdwF;ZLaZJ;)LbtR;", at = At.WRAP_RETURN, allReturns = true, id = "lane-row-built")
    public static btR laneRowBuilt(@Return final btR row) {
        TrackTint.registerBuilt(row);
        return row;
    }

    @Hook(target = bwi.class, method = "beI(LKTS;LlCl;)Lbwi;", at = At.WRAP_RETURN, allReturns = true, id = "tint-lane")
    public static bwi tintLane(@Return final bwi lane) {
        try {
            if (lane != null) {
                applyTint(lane, new TrackTint(null, 0.70f, true));
                TrackTint.registerBuilt(lane);
            }
        } catch (Throwable t) {
            MOD.log("Could not tint the automation lane", t);
        }
        return lane;
    }

    /** Puts this tint on the header as its background style. Returns false if no setter was found. */
    static boolean applyTint(final Object header, final TrackTint tint) {
        for (Class<?> c = header.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (final Method m : c.getDeclaredMethods()) {
                if (m.getParameterCount() == 1 && m.getReturnType() == void.class
                    && m.getParameterTypes()[0].isInstance(tint)
                    && m.getParameterTypes()[0].getName().equals("ekS")) {
                    try {
                        m.setAccessible(true);
                        m.invoke(header, tint);
                    } catch (Throwable t) {
                        MOD.log("Could not set the header tint", t);
                        return false;
                    }
                    if (!tintLogged) {
                        tintLogged = true;
                        MOD.log("Header tint set on " + header.getClass().getName() + " via " + c.getName() + "." + m.getName());
                    }
                    return true;
                }
            }
        }
        if (!tintLogged) {
            tintLogged = true;
            MOD.log("Header tint: no style setter found on " + header.getClass().getName());
        }
        return false;
    }

    /** How tall the strip is, in pixels (about the name row). */

    /** Widget classes that have ever been registered in STRIPS / LANES / MIXER / PAINT. Any other widget skips the locked map lookups entirely. */
    /** What a widget class means to this mod: one look-up per class, asked for every widget Bitwig paints, so nearly all of them are let through at once. */
    private static final class Role {
        static final int NAME = 1, CELL = 2, BUTTON = 4, TAB = 8, BOX = 16, TAB_ALL = 32, PAD = 64, SLOT = 128, SLOT_BOX = 256, SCENE = 512, CHOOSER = 1024;
        final int bits;
        volatile boolean tab;   // some widget of this class is part of a device tab
        volatile boolean known; // some widget of this class is in one of our maps
        Role(final int bits) { this.bits = bits; }
    }
    private static final ClassValue<Role> ROLE = new ClassValue<Role>() {
        @Override protected Role computeValue(final Class<?> c) {
            return new Role((bxa.class.isAssignableFrom(c) ? Role.NAME : 0) | (CELL_KIND.get(c) != 0 ? Role.CELL : 0) | (BTN_CLASS.get(c) ? Role.BUTTON : 0)
                | (TAB_BODY.get(c) ? Role.TAB : 0) | (c == doV.class ? Role.BOX : 0) | (TAB_ROOT.get(c) ? Role.TAB_ALL : 0) | (c == aXU.class ? Role.PAD : 0)
                | (bef.class.isAssignableFrom(c) ? Role.SLOT : 0) | (bfu.class.isAssignableFrom(c) ? Role.SLOT_BOX : 0) | (beO.class.isAssignableFrom(c) ? Role.SCENE : 0)
                | (biI.class.isAssignableFrom(c) || bis.class.isAssignableFrom(c) || c == dBs.class ? Role.CHOOSER : 0));
        }
    };
    /** The classes of the widgets in our maps: anything else is let through without a map look-up. */
    static final class Known {
        static void add(final Object w) { if (w != null) ROLE.get(w.getClass()).known = true; }
        static boolean has(final Object w) { return ROLE.get(w.getClass()).known; }
    }

    /** A plain set of longs (no boxing): open addressing, never more than ~20000 entries. */
    static final class LongSet {
        private static final long EMPTY = Long.MIN_VALUE;
        private final long[] keys = new long[65536];
        private int size;
        LongSet() { java.util.Arrays.fill(keys, EMPTY); }
        private static int slot(final long k) { final long h = k * 0x9E3779B97F4A7C15L; return (int) (h >>> 48); }
        boolean add(final long k) {
            int i = slot(k);
            while (keys[i] != EMPTY) { if (keys[i] == k) return false; i = (i + 1) & 0xFFFF; }
            keys[i] = k; size++; return true;
        }
        boolean contains(final long k) {
            int i = slot(k);
            while (keys[i] != EMPTY) { if (keys[i] == k) return true; i = (i + 1) & 0xFFFF; }
            return false;
        }
        int size() { return size; }
        boolean isEmpty() { return size == 0; }
        void clear() { if (size > 0) { java.util.Arrays.fill(keys, EMPTY); size = 0; } }
    }

    /** The headers that get a strip, each with the (darker) colour it paints. Weak: never keeps a header alive. */
    private static final java.util.Map<Object, TrackTint> STRIPS =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** The generic version: any widget is about to paint what is inside it (after its own background). */
    @Hook(target = dwF.class, method = "beI(Lcom/bitwig/graphics/ijY;)V", at = At.ENTRY, id = "strip-inside")
    public static void stripInside(@This final dwF widget, @Arg(0) final ijY graphics) {
        final Role role = ROLE.get(widget.getClass());
        final int bits = role.bits;
        if (bits == 0 && !role.known) return; // nothing of ours
        if (role.known && ACTIVE.length != 0) drawLaneGhosts(widget, graphics); // third chance (the lane's content phase)
        if ((bits & Role.CELL) != 0) mixerCellTint(widget, graphics);
        if ((bits & Role.BUTTON) != 0 && !BTN_COL.isEmpty()) mixerButtonTint(widget, graphics);
        if ((bits & Role.TAB) != 0) tabBody(widget, graphics);
        if (role.known) drawStrip(widget, graphics);
    }

    private static long lastMiddle;
    private static long lastMiddleCall;
    private static boolean middleArmed = true; // set again once the middle button has been seen released

    private static Object user32;
    private static java.lang.reflect.Method keyState;
    private static boolean user32Tried;

    /** Is the middle mouse button physically held down right now? (Windows: GetAsyncKeyState, through JNA, which Bitwig ships.) */
    private static boolean ctrlDown() {
        try {
            if (!user32Tried) middleButtonDown(); // loads the key-state call
            return keyState != null && (((Short) keyState.invoke(user32, 0x11)) & 0x8000) != 0; // VK_CONTROL
        } catch (Throwable t) { return false; }
    }

    // ---- Ctrl + middle click on a header: small <-> medium height ----
    static final int HEADER_SMALL_PX = 43; // Bitwig's own smallest (default) track height: buttons and level only
    private static volatile int headerMedium = -1;
    static int headerMediumPx() { int v = headerMedium; if (v < 0) headerMedium = v = Math.max(60, clipSetting("header_medium_px", 104, 300)); return v; }

    /** Small -> medium -> small. Any other height (dragged by hand) snaps to the nearer of the two first. */
    private static void cycleHeight(final Object track) {
        final int cur = TrackIconStore.heightOf(track);
        if (cur < 0) return;
        final int small = HEADER_SMALL_PX, med = headerMediumPx();
        final int target;
        if (cur <= small + 2) target = med;
        else if (Math.abs(cur - med) <= 2) target = small;
        else target = Math.abs(cur - small) <= Math.abs(cur - med) ? small : med;
        if (target != cur) TrackIconStore.setHeight(track, target);
    }

    private static boolean middleButtonDown() {
        try {
            if (!user32Tried) {
                user32Tried = true;
                final Class<?> c = Class.forName("com.sun.jna.platform.win32.User32");
                user32 = c.getField("INSTANCE").get(null);
                keyState = c.getMethod("GetAsyncKeyState", int.class);
            }
            if (keyState == null) return false;
            return (((Short) keyState.invoke(user32, 0x04)) & 0x8000) != 0; // VK_MBUTTON
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * A middle click on an empty part of a track header (nothing but a layout container under the pointer)
     * shows or hides the plugin window of the track's plugin device, if it has one. Bitwig also asks these
     * methods what a press "would do" while the mouse just hovers, so a real press is recognised by the
     * middle button actually being down, once per press.
     */
    private static void noteClick(final String via, final dwF widget, final eqw button, final double x, final double y, final int count) {
        try {
            if (paintDepth > 0) return; // questions asked while painting (some tools do) say nothing about where the pointer is
            final long tq = System.nanoTime();
            if (tq - lastQuery > 3_000_000L) { hoverEpoch++; if (hotLane != null || hotHeader != null) queueHoverCheck(); } // a new round of hover questions: a pause since the last one
            lastQuery = tq;
            final Role role = ROLE.get(widget.getClass());
            if (role.tab && TAB_KIDS.contains(widget)) { menuZone = 3; return; } // a device tab widget: the right-click menu is the tab's
            if (!role.known) return; // not a header, lane or mixer box: nothing below applies
            if (!STRIPS.isEmpty() && STRIPS.containsKey(widget) && hdrHoverPercentValue() > 0) {
                hdrState(widget)[2] = hoverEpoch;
                if (hotHeader != widget) { final Object oh = hotHeader; if (oh != null) { hdrState(oh)[2] = -1; ((dwF) oh).OCx(); } hotHeader = widget; widget.OCx(); queueHoverCheck(); } // newly under the pointer: start its fade
            }
            if (widget instanceof bef && !Prefs.original && hoverPercentSet() > 0) { // a launcher clip glows like an arranger clip does
                hdrState(widget)[2] = hoverEpoch;
                if (hotHeader != widget) { final Object oh = hotHeader; if (oh != null) { hdrState(oh)[2] = -1; ((dwF) oh).OCx(); } hotHeader = widget; widget.OCx(); queueHoverCheck(); }
            }
            if (!LANES.isEmpty()) {
                final double[] h = LANES.get(widget);
                if (h != null) {
                    final boolean moved = h[0] != x || h[1] != y || hotLane != widget; // position only: a repaint must never cause another repaint
                    h[0] = x; h[1] = y; h[2] = hoverEpoch;
                    if (hotLane != widget) { final Object ol = hotLane; if (ol != null) { final double[] oh = LANES.get(ol); if (oh != null) oh[2] = -1; ((dwF) ol).OCx(); } hotLane = widget; queueHoverCheck(); }
                    if (moved && !sameSpot(widget, h, x, y)) widget.OCx();
                }
            }
            if ((ROLE.get(widget.getClass()).bits & Role.NAME) != 0) menuZone = 2;
            else if (CELL_KIND.get(widget.getClass()) != 0) menuZone = 2;
            else if (!STRIPS.isEmpty() && STRIPS.containsKey(widget)) menuZone = 1;
            if (!Prefs.shortcuts || button == null || !"MIDDLE".equals(button.toString())) return;
            final TrackTint tint = STRIPS.get(widget);
            if (tint == null) return;
            if (!middleButtonDown()) { middleArmed = true; return; } // a hover question, or the button was released
            // One press makes a quick burst of these calls. A new burst (a pause since the last call) is a new press, so a click is never lost when the mouse is idle and no release was ever seen.
            final long nq = System.nanoTime();
            if (nq - lastMiddleCall > 150_000_000L) middleArmed = true;
            lastMiddleCall = nq;
            if (!middleArmed) return;                                 // still the same press
            final long now = System.currentTimeMillis();
            if (now - lastMiddle < 250) return;
            final dwF hit = widget.wGt(x, y);
            final boolean empty = hit == null || hit == widget || "dXL".equals(hit.getClass().getName());
            if (!empty) return;
            middleArmed = false;
            lastMiddle = now;
            if (ctrlDown()) cycleHeight(tint.trackObject());
            else PluginWindow.toggle(tint.trackObject());
        } catch (Throwable t) {
            MOD.log("Middle click failed", t);
        }
    }

    @Hook(target = dwF.class, method = "sCA(Leqw;DDLeqv;I)Ldtt;", at = At.ENTRY, id = "click-a")
    public static void clickA(@This final dwF w, @Arg(0) final eqw b, @Arg(1) final double x, @Arg(2) final double y, @Arg(4) final int n) { noteClick("sCA", w, b, x, y, n); }

    @Hook(target = dwF.class, method = "MgQ(Leqw;DDLeqv;I)Ldtt;", at = At.ENTRY, id = "click-b")
    public static void clickB(@This final dwF w, @Arg(0) final eqw b, @Arg(1) final double x, @Arg(2) final double y, @Arg(4) final int n) { noteClick("MgQ", w, b, x, y, n); }

    @Hook(target = dwF.class, method = "BBg(Leqw;DDLeqv;I)Ldtt;", at = At.ENTRY, id = "click-c")
    public static void clickC(@This final dwF w, @Arg(0) final eqw b, @Arg(1) final double x, @Arg(2) final double y, @Arg(4) final int n) { noteClick("BBg", w, b, x, y, n); }

    // ---- Mixer: the channel name boxes. Bitwig has one widget class for them (bxa), whatever their size, for tracks and groups alike, and it knows its own colour, track and state. ----
    /** The name boxes that have painted, each with what its text style was last set for (colour and white or black). */
    private static final java.util.Map<Object, Long> MIXER = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static SZB nameText; // while a name box paints what is in it: the colour of its name

    /** Paints what is inside a name box: the theme's gradient first, then Bitwig's own name and folder button on top. */
    private static void nameBox(final bxa box, final ijY g) throws Throwable {
        final SZB own = box.LXi();
        if (own == null) { Children.B.invokeExact((dwF) box, g); return; }
        final int argb = argbOf(own);
        final double w = box.rtK(), h = box.cBV();
        if (Prefs.plain(Theme.MIXER)) { // Bitwig's own box, and its own rule for the text
            nameStyle(box, own, argb, own.Gef() <= 0.55f);
            Children.B.invokeExact((dwF) box, g);
            dull(box, g, h, TrackTint.dark(box.vlg()));
            return;
        }
        final float[] c = Theme.surface(argb, Theme.MIXER);
        final int mode = Theme.eff(Theme.MIXER, Theme.T); // 2 = always white, 3 = always black, else whichever reads better on the colour
        final SZB text = pickText(mode == 2 || mode == 3 ? mode : 1, c[0], c[1], c[2], WHITE, Theme.MIXER);
        drawThemeBox(g, argb, 0.0, 0.0, w, h, Theme.MIXER);
        if (box.GGt()) cutCorner(box, g, w);
        nameStyle(box, own, argb, text == WHITE);
        nameText = text;
        try { Children.B.invokeExact((dwF) box, g); } finally { nameText = null; }
        dull(box, g, h, TrackTint.dark(box.vlg())); // the finished name box dims with its channel
        nameOutline(box, g, w, h);
    }

    /** The cut corner of a box inside a group, exactly as Bitwig draws it (our gradient covered it). */
    private static void cutCorner(final bxa box, final ijY g, final double w) {
        final double r = g.beI(10L) + 0.5 * g.beI(1L), x = w - 2.0 * r;
        g.Gef(x, 0.0); g.beI(x + r, r); g.beI(w, r); g.beI(w, 0.0);
        g.sCA(box.wBT());
        g.scr();
        g.BBg((double) g.beI(1L));
        g.Gef(x, 0.0); g.beI(x + r, r); g.beI(w, r);
        g.sCA(SZB.beI);
        g.wLf();
    }

    /** The folder button (and the name while it is edited) follow the box's text style: light or dark. Set after the paint, and only when the colour or the choice has changed. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void nameStyle(final bxa box, final SZB own, final int argb, final boolean light) {
        final long key = ((long) argb << 1) | (light ? 1L : 0L);
        final Long set = MIXER.get(box);
        if (set != null && set == key) return;
        if (set == null) Known.add(box);
        MIXER.put(box, key);
        try {
            bitwig.obf.drf.EO().runAsNextEvent(() -> {
                try {
                    final egG style = box.mum().beI(light ? BLACK : WHITE); // Bitwig picks light text for a dark colour, and dark text for a light one
                    final bitwig.obf.uB1 now = box.fBD();
                    if (now.getValue() != style) now.setValue(style);
                } catch (Throwable t) { /* Bitwig's own style stays */ }
            });
        } catch (Throwable t) { /* likewise: the box itself must still paint */ }
    }

    private static java.lang.reflect.Method ownOutline;
    /** The selection outline, above our gradient. A plain box gets it with an ease-in fade; a box with a cut or round corner gets Bitwig's own, which follows its shape. */
    private static void nameOutline(final bxa box, final ijY g, final double w, final double h) {
        try {
            final boolean selected = box.MvA();
            if (selected && (box.GGt() || box.vlg() instanceof com.bitwig.flt.document.core.iface.uVN)) {
                if (ownOutline == null) { final java.lang.reflect.Method m = bya.class.getDeclaredMethod("Anf", ijY.class); m.setAccessible(true); ownOutline = m; }
                ownOutline.invoke(box, g);
                return;
            }
            mixerSelectOutline(box, g, w, h, selected, box.UnB());
        } catch (Throwable t) { /* no outline this time */ }
    }

    private static java.lang.ref.WeakReference<?>[] weak(final java.util.Collection<?> widgets) {
        final java.lang.ref.WeakReference<?>[] out = new java.lang.ref.WeakReference<?>[widgets.size()];
        int i = 0;
        for (final Object w : widgets) out[i++] = new java.lang.ref.WeakReference<>(w);
        return out;
    }

    /** Every label's text draw goes through here: inside a mixer name box the colour follows the mixer text setting. */
    public static void mixerLabel(final ijY g, final double x, final double y, final String text, final SZB colour) {
        SZB use = colour;
        if (nameText != null) use = nameText;
        else if (hdrTint != null) use = headerLabelColour(text, colour);
        else if (tabRgb != null) use = tabLabelColour(colour);
        g.beI(x, y, text, use);
    }
    /** The vertical name text of a device tab (its own label class). Manifest hook "tab-label": dwC.paint, the first ijY.beI(DDString SZB Z) call. */
    public static void tabLabel(final ijY g, final double x, final double y, final String text, final SZB colour, final boolean flag) {
        g.beI(x, y, text, tabRgb != null ? tabLabelColour(colour) : colour, flag);
    }

    // ---- text colour of track headers and device tabs: Bitwig's own (0), by colour (1), always white (2), always black (3) ----
    private static volatile TrackTint hdrTint;
    private static volatile float[] tabRgb;
    private static volatile int tabTextMode, tabSurface; // the text setting that goes with tabRgb, and the surface it is
    static int hdrTextMode() { return Theme.eff(Theme.HEADER, Theme.T); }
    static int dtTextMode() { return Theme.eff(Theme.TAB, Theme.T); }
    static void repaintHeaders() {
        final Object[] hs;
        synchronized (STRIPS) { hs = STRIPS.keySet().toArray(); }
        for (final Object h : hs) hoverRepaint(h);
    }
    private static SZB pickText(final int mode, final double r, final double gg, final double b, final SZB fallback, final int surface) {
        if (mode == 2) return WHITE;
        if (mode == 3) return BLACK;
        if (mode != 1) return fallback;
        final double lum = 0.2126 * lin(r) + 0.7152 * lin(gg) + 0.0722 * lin(b);
        return 1.05 / (lum + 0.05) < Theme.whiteMin(surface) ? BLACK : WHITE;
    }
    private static SZB tabLabelColour(final SZB colour) {
        final float[] c = tabRgb;
        return c == null ? colour : pickText(tabTextMode, c[0], c[1], c[2], colour, tabSurface);
    }
    private static SZB headerLabelColour(final String text, final SZB colour) {
        final TrackTint t = hdrTint;
        if (t == null || text == null || !t.isNameText(text)) return colour; // only the track's name, never the level read-out
        final float[] c = t.headerRgb();
        return c == null ? colour : pickText(hdrTextMode(), c[0], c[1], c[2], colour, Theme.HEADER);
    }

    // ---- Mixer: the sends, input/output and arm/solo/mute cells of each channel take a soft tint of the track colour ----
    private static final ClassValue<Integer> CELL_KIND = new ClassValue<Integer>() {
        @Override protected Integer computeValue(final Class<?> c) {
            final String n = c.getName();
            return n.equals("bEK") ? 1 : n.equals("bEN") ? 2 : n.equals("bAS") ? 3 : 0; // sends cell, input/output cell, the record/solo/mute strip's cell
        }
    };

    /** The channel cells that have painted: when a track's colour (or one of these options) changes they are repainted, since nothing in them is tied to the colour except what we draw. */
    private static final java.util.Set<Object> MIXCELLS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    /** Mixer widgets whose track could not be found when they first painted (a file still loading): repainted once more tracks are registered. */
    private static final java.util.Set<Object> MIXFAILED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static boolean retryQueued;
    static void retryFailedMixer() {
        synchronized (MIXFAILED) { if (retryQueued || MIXFAILED.isEmpty()) return; retryQueued = true; }
        try {
            bitwig.obf.drf.EO().runAsNextEvent(() -> {
                final Object[] w;
                synchronized (MIXFAILED) { retryQueued = false; w = MIXFAILED.toArray(); MIXFAILED.clear(); }
                for (final Object o : w) { try { ((dwF) o).OCx(); } catch (Throwable ignored) { /* the next paint tries again */ } }
            });
        } catch (Throwable t) { synchronized (MIXFAILED) { retryQueued = false; } }
    }
    private static void mixerFailed(final Object widget) { synchronized (MIXFAILED) { MIXFAILED.add(widget); } }

    /** The channel name boxes repaint at once after one of their options changes. */
    static void repaintMixerNames() {
        final Object[] boxes;
        synchronized (MIXER) { boxes = MIXER.keySet().toArray(); }
        for (final Object b : boxes) hoverRepaint(b);
    }

    private static final java.util.concurrent.atomic.AtomicBoolean MIX_SOON = new java.util.concurrent.atomic.AtomicBoolean();
    /** Any number of mute / solo / colour changes in one go (a solo changes every track) repaint the mixer once. */
    static void repaintMixerSoon() {
        if (!MIX_SOON.compareAndSet(false, true)) return;
        try {
            bitwig.obf.drf.EO().runAsNextEvent(() -> { MIX_SOON.set(false); repaintMixerCells(); repaintMixerNames(); repaintDevices(); repaintTabs(); });
        } catch (Throwable t) { MIX_SOON.set(false); }
    }

    private static final java.util.concurrent.atomic.AtomicBoolean MUTE_SOON = new java.util.concurrent.atomic.AtomicBoolean();
    /** A mute or solo changed. One solo changes every track, so everything that shows it repaints once, together. */
    static void muteSoon() {
        if (!MUTE_SOON.compareAndSet(false, true)) return;
        try {
            bitwig.obf.drf.EO().runAsNextEvent(() -> {
                MUTE_SOON.set(false);
                repaintHeaders(); TrackTint.repaintAllClips(); repaintLanes(); repaintSlots();
                repaintMixerCells(); repaintMixerNames(); repaintDevices(); repaintTabs();
            });
        } catch (Throwable t) { MUTE_SOON.set(false); }
    }

    static void repaintMixerCells() {
        final Object[] cells;
        synchronized (MIXCELLS) { cells = MIXCELLS.toArray(); }
        for (final Object c : cells) hoverRepaint(c);
    }

    /** The colour at u (0..1 across the whole sends / input-output / record-solo-mute area): the theme's rule, laid over the three cells together. */
    private static SZB cellColour(final int argb, final double u, final float alpha) {
        final float[] base = Theme.surface(argb, Theme.CONTROLS);
        final float k = Theme.depth(u, Theme.eff(Theme.CONTROLS, Theme.D), Theme.eff(Theme.CONTROLS, Theme.P));
        return Theme.colour(Theme.shade(base, k, Theme.eff(Theme.CONTROLS, Theme.G) / 100f, Theme.eff(Theme.CONTROLS, Theme.L) == 1), alpha);
    }

    private static final double[] CELL_TOP = {0.0, 32.0, 71.0};
    private static final double CELL_TOTAL = 99.0;

    private static void mixerCellTint(final dwF widget, final ijY g) {
        final int kind = CELL_KIND.get(widget.getClass());
        if (kind == 0) return;
        try {
            if (!Known.has(widget)) Known.add(widget);
            synchronized (MIXCELLS) { MIXCELLS.add(widget); }
            final boolean solid = kind == 2 && solidChoosers(widget);
            if (Prefs.original) { if (solid) registerChoosers(widget, null); return; }
            final long w = widget.rtK(), h = widget.cBV();
            if (w < 8 || w > 400 || h < 12) return; // a channel's cells, at any channel width, however narrow
            final Integer argb = TrackTint.mixerColour(widget);
            if (argb == null) { if (solid) registerChoosers(widget, null); mixerFailed(widget); return; } // no colour: Bitwig's own buttons, not the last track's colour
            if (kind == 3) registerButtons(widget, argb);
            if (solid) { registerChoosers(widget, Prefs.plain(Theme.MIXER) ? null : argb); return; } // the colour goes on them, not behind them
            if (Prefs.plain(Theme.MIXER)) return; // the track is known from here on, so a mute still darkens the cell
            final double hh = kind == 3 ? Math.min(h, 28L) : (double) h;
            final double a = CELL_TOP[kind - 1] / CELL_TOTAL, b = (CELL_TOP[kind - 1] + hh) / CELL_TOTAL;
            final float alpha = 1f;
            final int dir = Theme.eff(Theme.CONTROLS, Theme.D), start = Theme.eff(Theme.CONTROLS, Theme.P);
            final double knee = dir == 1 ? 1.0 - start / 100.0 : start / 100.0; // where the gradient and the plain colour meet
            final double ws = (double) w;
            final boolean allPlain = dir == 0 ? b <= knee : a >= knee;
            if (allPlain) {
                fillShade(g, 0.0, 0.0, ws, hh, cellColour(argb, dir == 0 ? 0.0 : 1.0, alpha)); // all plain
            } else if (dir == 0 ? a >= knee : b <= knee) {
                fillGradient(g, 0.0, 0.0, ws, hh, cellColour(argb, a, alpha), cellColour(argb, b, alpha)); // all gradient
            } else {
                final double split = (knee - a) / (b - a) * hh; // the knee is inside this cell
                if (dir == 0) {
                    fillShade(g, 0.0, 0.0, ws, split, cellColour(argb, 0.0, alpha));
                    fillGradient(g, 0.0, split, ws, hh - split, cellColour(argb, knee, alpha), cellColour(argb, b, alpha));
                } else {
                    fillGradient(g, 0.0, 0.0, ws, split, cellColour(argb, a, alpha), cellColour(argb, knee, alpha));
                    fillShade(g, 0.0, split, ws, hh - split, cellColour(argb, 1.0, alpha));
                }
            }
            if (kind == 2) drawIoBoxes(widget, g); // after the colour, so the boxes sit on it
        } catch (Throwable t) { }
    }

    // The record, solo and mute buttons of a channel: found once per cell (the 27x21 boxes), then each gets the colour under its glyph.
    private static final java.util.Map<Object, Object[]> CELL_BUTTONS = new java.util.WeakHashMap<>();
    private static final java.util.Map<Object, Integer> BTN_COL = new java.util.WeakHashMap<>();
    private static final ClassValue<Boolean> BTN_CLASS = new ClassValue<Boolean>() {
        @Override protected Boolean computeValue(final Class<?> c) { final String n = c.getName(); return n.equals("dBC") || n.equals("dBo"); }
    };
    private static void findButtons(final Object w, final int depth, final java.util.List<Object> out) {
        if (depth > 9 || out.size() > 6) return;
        final String n = w.getClass().getName();
        if ((n.equals("dBC") || n.equals("apl")) && w instanceof dwF d && d.rtK() >= 6 && d.rtK() <= 200 && d.cBV() >= 14 && d.cBV() <= 26) {
            Object face = w; // the mute button is wrapped: the inner box of the same size is the one that draws the face
            for (int i = 0; i < 3; i++) {
                Object inner = null;
                for (final Object c : WidgetTree.children(face)) if (c instanceof dwF cw && cw.rtK() >= 6 && cw.cBV() >= 14 && cw.cBV() <= 26) { inner = c; break; }
                if (inner == null) break;
                face = inner;
            }
            out.add(face);
            return;
        }
        for (final Object c : WidgetTree.children(w)) findButtons(c, depth + 1, out);
    }
    /** Called as each cell paints (before its buttons do): makes sure its buttons are known and carry the cell's colour. */
    private static void registerButtons(final dwF cell, final int argb) {
        Object[] rec = CELL_BUTTONS.get(cell);
        final long key = cell.rtK() * 100000L + cell.cBV();
        if (rec == null || (Long) rec[0] != key) {
            final java.util.List<Object> found = new java.util.ArrayList<>();
            for (final Object c : WidgetTree.children(cell)) findButtons(c, 1, found);
            rec = new Object[] {key, weak(found), null}; // weak: a button leads back to its cell, the key
            CELL_BUTTONS.put(cell, rec);
        }
        if (!Integer.valueOf(argb).equals(rec[2])) { // only when the track's colour is new or changed
            rec[2] = argb;
            for (final java.lang.ref.WeakReference<?> r : (java.lang.ref.WeakReference<?>[]) rec[1]) if (r.get() instanceof Object bw) BTN_COL.put(bw, argb);
        }
    }
    /** A button is about to paint what is inside it (its glyph): lay the colour down first, so the glyph stays on top. */
    private static void mixerButtonTint(final dwF widget, final ijY g) {
        try {
            final Integer argb = BTN_COL.get(widget);
            if (argb == null || Prefs.plain(Theme.MIXER)) return;
            final float[] c = Theme.surface(argb, Theme.CONTROLS, 20); // a little livelier than the area around it
            fillShade(g, 1.0, 1.0, (double) widget.rtK() - 2.0, (double) widget.cBV() - 2.0, new SZB(c[0], c[1], c[2], 0.85f));
        } catch (Throwable t) { }
    }

    // The input / output choosers ("All ins", "Master"): a dark rounded box behind the text and arrow.
    private static volatile int ioBox = -1;
    static boolean ioBoxOn() { int v = ioBox; if (v < 0) ioBox = v = clipSetting("mixer_io_box", 1, 1); return v == 1; }
    static void setIoBox(final int on) { Prefs.colorsBack(Theme.MIXER); ioBox = on == 1 ? 1 : 0; saveClipSetting("mixer_io_box", ioBox); repaintMixerCells(); }
    private static final java.util.Map<Object, Object[]> CELL_IO = new java.util.WeakHashMap<>();
    private static void findIo(final Object w, final double ox, final double oy, final int depth, final java.util.List<double[]> out) {
        if (depth > 8 || out.size() > 4) return;
        final String n = w.getClass().getName();
        if ((n.equals("biO") || n.equals("biS")) && w instanceof dwF d && d.rtK() >= 6 && d.cBV() >= 12 && d.cBV() <= 26) {
            out.add(new double[] {0.0, oy, 0.0, d.cBV()}); // only the row's height and place matter: the box spans the cell, 2 px in from each side
            return;
        }
        for (final Object c : WidgetTree.children(w)) if (c instanceof dwF cw) findIo(c, ox + cw.um(), oy + cw.KLw(), depth + 1, out);
    }
    private static void drawIoBoxes(final dwF cell, final ijY g) {
        try {
            if (!ioBoxOn()) return;
            Object[] rec = CELL_IO.get(cell);
            final long key = cell.rtK() * 100000L + cell.cBV();
            if (rec == null || (Long) rec[0] != key) {
                final java.util.List<double[]> found = new java.util.ArrayList<>();
                for (final Object c : WidgetTree.children(cell)) if (c instanceof dwF cw) findIo(c, cw.um(), cw.KLw(), 1, found);
                rec = new Object[] {key, found.toArray(new double[0][])};
                CELL_IO.put(cell, rec);
            }
            for (final double[] r : (double[][]) rec[1]) fillRound(g, cell.rtK() > 12 ? 2.0 : 0.0, r[1], Math.max(1.0, cell.rtK() > 12 ? cell.rtK() - 4.0 : (double) cell.rtK()), r[3], 4.0, new SZB(0f, 0f, 0f, 0.5f));
        } catch (Throwable t) { }
    }

    // The panel of the selected track has the same choosers as solid buttons. There the track's colour is painted on the buttons themselves: over their grey, under their text.
    private static final class ChooserStyle {
        static final java.lang.invoke.MethodHandle STATE; // a chooser's own state: normal, under the pointer, pressed
        static final java.lang.invoke.MethodHandle IN_MIXER; // drawn without buttons of their own, as in the mixer
        static {
            try {
                final java.lang.reflect.Field f = bEN.class.getDeclaredField("MgQ");
                f.setAccessible(true);
                IN_MIXER = java.lang.invoke.MethodHandles.lookup().unreflectGetter(f);
                final java.lang.reflect.Field s = bitwig.obf.dDy.class.getDeclaredField("LYs");
                s.setAccessible(true);
                STATE = java.lang.invoke.MethodHandles.lookup().unreflectGetter(s).asType(java.lang.invoke.MethodType.methodType(Enum.class, Object.class));
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }
    private static boolean solidChoosers(final Object cell) {
        try { return cell instanceof bEN c && !(boolean) ChooserStyle.IN_MIXER.invokeExact(c); } catch (Throwable t) { return false; }
    }
    private static final java.util.Map<Object, Integer> CHOOSERS = new java.util.WeakHashMap<>(); // a chooser or monitor button -> its track's colour
    private static final java.util.Map<Object, java.lang.ref.WeakReference<?>[]> CHOOSERS_OF = new java.util.WeakHashMap<>();
    private static void registerChoosers(final Object cell, final Integer argb) {
        java.lang.ref.WeakReference<?>[] found = CHOOSERS_OF.get(cell);
        if (found == null || found.length == 0) {
            final java.util.List<Object> out = new java.util.ArrayList<>();
            findChoosers(cell, 0, out);
            CHOOSERS_OF.put(cell, found = weak(out));
            watchChoosers(out);
        }
        boolean muted = false;
        try { muted = muteDullOn() && TrackTint.mixerMuted((dwF) cell); } catch (Throwable t) { /* shown bright */ }
        for (final java.lang.ref.WeakReference<?> r : found) {
            final Object w = r.get();
            if (w == null) continue;
            if (argb == null) CHOOSERS.remove(w); else CHOOSERS.put(w, muted ? argb & 0xFFFFFF : argb | 0xFF000000); // the top bits say whether the track is heard
        }
    }
    private static final java.util.Map<Object, java.lang.ref.WeakReference<Object>> INPUT_OF = new java.util.WeakHashMap<>(); // a monitor button -> the input chooser it is joined to
    private static final java.util.Set<Object> CHOOSER_WATCHED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    /** Another choice repaints its button at once. The text alone would not always: two tracks can have the same name. */
    private static void watchChoosers(final java.util.List<Object> found) {
        Object input = null, monitor = null;
        for (final Object o : found) { if (o instanceof biI) input = o; else if (o instanceof dBs) monitor = o; }
        if (input != null && monitor != null) INPUT_OF.put(monitor, new java.lang.ref.WeakReference<>(input));
        final java.lang.ref.WeakReference<Object> beside = new java.lang.ref.WeakReference<>(monitor);
        for (final Object o : found) {
            if (!(o instanceof dDi chooser) || !CHOOSER_WATCHED.add(o)) continue;
            final java.lang.ref.WeakReference<Object> self = new java.lang.ref.WeakReference<>(o);
            final boolean in = o instanceof biI;
            try {
                chooser.waK().addListener((bitwig.obf.NVD) event -> {
                    final Object w = self.get(), m = in ? beside.get() : null;
                    if (w != null) hoverRepaint(w);
                    if (m != null) hoverRepaint(m);
                });
            } catch (Throwable t) { MOD.log("Could not listen for another input or output", t); }
        }
    }
    /** The colour of the track chosen in this button, or its own track's when the choice is no track (All ins, a keyboard, an audio input, nothing). The top bits stay: they say whether its own track is heard. */
    private static int chosenColour(final Object w, final int own) {
        try {
            Object from = w;
            if (w instanceof dBs) { final java.lang.ref.WeakReference<Object> in = INPUT_OF.get(w); from = in == null ? null : in.get(); }
            final Integer c = from instanceof dDi d ? TrackTint.targetColour(d.Iba()) : null;
            return c == null ? own : (own & 0xFF000000) | (c & 0xFFFFFF);
        } catch (Throwable t) { return own; }
    }
    /** 0 normal, 1 under the pointer, 2 pressed. */
    private static int chooserState(final Object w) {
        try {
            final Enum e = w instanceof dBs b ? (Enum) (Object) b.LUX() : (Enum) ChooserStyle.STATE.invokeExact(w);
            return e == null ? 0 : e.ordinal();
        } catch (Throwable t) { return 0; }
    }
    private static void findChoosers(final Object w, final int depth, final java.util.List<Object> out) {
        if ((ROLE.get(w.getClass()).bits & Role.CHOOSER) != 0) { out.add(w); return; }
        if (depth < 9) for (final Object c : WidgetTree.inside(w)) findChoosers(c, depth + 1, out);
    }
    /** One of those buttons: Bitwig has painted its grey, and its text and symbols come after this. */
    private static void chooser(final dwF w, final ijY g, final int colour) throws Throwable {
        final int argb = colour | 0xFF000000;
        final float[] c = Theme.surface(argb, Theme.CONTROLS);
        final boolean monitor = w instanceof dBs;
        try {
            final java.util.EnumSet corners = w.jG_(); // a button joined to another one is square on that side
            final double px = (double) g.beI(1L), left = corners.contains(com.bitwig.base.geom.bNN.beI) ? px : 0.0, right = corners.contains(com.bitwig.base.geom.bNN.Gef) ? px : 0.0; // Bitwig's thin dark edge stays
            final double wd = w.rtK() - left - right, h = w.cBV() - 2.0 * px;
            if (wd > 2.0 && h > 2.0) {
                final int state = chooserState(w);
                final float keep = ((colour >>> 24) == 0 ? 1f - (float) MUTED_ALPHA : 1f) * (monitor ? 0.62f : 1f) * (state == 2 ? 0.8f : 1f); // the monitor symbol is yellow when on: it needs a darker ground
                final boolean flip = Theme.eff(Theme.CONTROLS, Theme.D) == 1;
                final SZB[] stops = themeStops(Theme.CONTROLS, argb, flip);
                final ofb paint = g.sCA(0.0, px, 0.0, px + h);
                for (int k = 0; k < 6; k++) paint.beI(k / 5.0, keep == 1f ? stops[k] : scaled(stops[k], keep));
                g.beI(left, px, wd, h, 2.5 * px, corners);
                g.beI(paint);
                g.scr();
                try { Dispose.H.invoke(paint); } catch (Throwable t) { /* Bitwig releases it later */ }
                if (state == 1) { // under the pointer: a little lighter, as Bitwig's own buttons are
                    g.beI(left, px, wd, h, 2.5 * px, corners);
                    g.sCA(new SZB(1f, 1f, 1f, 0.12f));
                    g.scr();
                }
                fillShade(g, left + 2.0 * px, px, wd - 4.0 * px, px, new SZB(1f, 1f, 1f, 0.22f)); // the light upper edge of a button
            }
        } catch (Throwable t) { /* it keeps Bitwig's grey */ }
        final int mode = Theme.eff(Theme.MIXER, Theme.T);
        final SZB before = nameText;
        nameText = pickText(mode == 2 || mode == 3 ? mode : 1, c[0], c[1], c[2], WHITE, Theme.CONTROLS);
        try { Children.B.invokeExact(w, g); } finally { nameText = before; }
    }
    private static SZB scaled(final SZB c, final float k) throws Exception {
        final int argb = argbOf(c);
        return new SZB(((argb >> 16) & 0xFF) / 255f * k, ((argb >> 8) & 0xFF) / 255f * k, (argb & 0xFF) / 255f * k, 1f);
    }

    private static void fillRound(final ijY g, final double left, final double top, final double width, final double height, final double radius, final SZB colour) {
        try {
            g.beI(left, top, width, height, Math.min(radius, height / 2.0), com.bitwig.base.geom.bNN.BBg);
            g.sCA(colour);
            g.scr();
        } catch (Throwable t) { }
    }

    /** Bitwig's own children-paint method as a constant handle: the JVM inlines it, so every ordinary widget pays almost nothing. */
    private static final class Children {
        static final java.lang.invoke.MethodHandle B;
        static {
            try {
                final java.lang.reflect.Method m = dwF.class.getDeclaredMethod("b_", ijY.class);
                m.setAccessible(true);
                B = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            } catch (Throwable t) {
                throw new ExceptionInInitializerError(t);
            }
        }
    }

    /** Replaces the call that paints a widget's children: runs it, then (for a mixer name box only) lays the gradient over it. */
    /** How many widgets are painting their children right now (above 0 = Bitwig is painting, not handling the mouse). */
    private static int paintDepth;

    public static void afterChildren(final dwF widget, final ijY g) {
        paintDepth++;
        try { afterChildren0(widget, g); } finally { paintDepth--; }
    }

    /** The fading ghosts of deleted clips, laid over the finished lane. */
    private static void drawLaneGhosts(final Object lane, final ijY g) {
        try {
            final SelState st = SEL.get(lane);
            if (st == null || st.ghosts.isEmpty()) return;
            final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
            for (final Ghost gh : st.ghosts) {
                final double level = 1.0 - (now - gh.start) / Prefs.delMs;
                if (level <= 0.004) continue;
                final double eased = level * level * (3.0 - 2.0 * level); // smoothstep: gentle at both ends, so the fade reads as one smooth motion
                drawGhostLook(g, gh.l, gh.t, gh.w, gh.h, gh.argb, gh.dim, (float) eased);
            }
        } catch (Throwable ignored) { /* a missing fade, never a broken paint */ }
    }

    /** A muted track's header (also every track but the soloed one) dims like its clips do: same shade, same fade time. Laid over the whole header, buttons and text included. */
    private static final java.util.Map<Object, double[]> HMUTE = new java.util.WeakHashMap<>();
    private static void headerMuteDull(final dwF widget, final ijY g) {
        if (!muteDullOn()) return;
        try {
            final TrackTint tint = STRIPS.get(widget);
            if (tint == null) return;
            double[] ms = HMUTE.get(widget); // [0] fade start (ms), [1] level when it began, [2] target
            final double tgt = TrackTint.mutedOf(tint) ? 1.0 : 0.0;
            final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
            if (ms == null) { ms = new double[] {now - Prefs.hoverMs * 2, tgt, tgt}; HMUTE.put(widget, ms); } // first sight: no fade
            else if (ms[2] != tgt) { ms[1] = ms[1] + (ms[2] - ms[1]) * Math.min(1.0, (now - ms[0]) / Prefs.hoverMs); ms[2] = tgt; ms[0] = now; }
            final double prog = Math.min(1.0, (now - ms[0]) / Prefs.hoverMs);
            final double level = ms[1] + (ms[2] - ms[1]) * prog;
            shadeButM(widget, g, (double) widget.rtK(), (double) widget.cBV(), level, tgt == 1.0, TrackTint.pressedMute(tint.trackObject()));
            if (prog < 1.0) hoverRepaint(widget);
        } catch (Throwable t) { /* no dimming this time */ }
    }

    // ---- A pressed M stays lit: it is why the rest is dark, so the shade goes around it ----
    private static final class MSpot { long key; int tries; java.lang.ref.WeakReference<?>[] path = NO_SYMBOL; boolean lit, only; double x, y; dwF button; }
    private static final java.util.Map<Object, MSpot> M_SPOTS = new java.util.WeakHashMap<>();

    /** Shades an area, leaving out the M button when it is the one that is pressed. While the shade fades away again the button stays out of it too. */
    private static void shadeButM(final dwF area, final ijY g, final double w, final double h, final double level, final boolean muted, final Object mute) {
        if (level <= 0.0) return;
        final SZB shade = level >= 1.0 ? MUTED_CLIP : new SZB(0f, 0f, 0f, (float) (MUTED_ALPHA * level));
        MSpot spot = M_SPOTS.get(area);
        if (spot == null && mute != null) M_SPOTS.put(area, spot = new MSpot());
        if (spot == null) { fillShade(g, 0.0, 0.0, w, h, shade); return; }
        if (muted) { if (!spot.lit && mute != null) spot.tries = 0; spot.lit = mute != null; } // pressed again: look again
        if (!spot.lit || !findM(area, spot, mute)) { fillShade(g, 0.0, 0.0, w, h, shade); return; }
        final double l = Math.max(0.0, spot.x + 1.0), t = Math.max(0.0, spot.y + 1.0); // the button's face is one pixel in from its edge
        final double r = Math.min(w, spot.x + spot.button.rtK() - 1.0), b = Math.min(h, spot.y + spot.button.cBV() - 1.0);
        spot.button = null;
        if (r <= l || b <= t) { fillShade(g, 0.0, 0.0, w, h, shade); return; }
        if (t > 0.0) fillShade(g, 0.0, 0.0, w, t, shade);
        if (b < h) fillShade(g, 0.0, b, w, h - b, shade);
        if (l > 0.0) fillShade(g, 0.0, t, l, b - t, shade);
        if (r < w) fillShade(g, r, t, w - r, b - t, shade);
    }

    /** Where the M button is in this area now (spot.x, spot.y, spot.button). Searched for once; again only if the area was rebuilt or resized. */
    private static boolean findM(final dwF area, final MSpot spot, final Object mute) {
        if (walkM(area, spot, mute)) { spot.tries = 0; return true; }
        final long key = area.rtK() * 100000L + area.cBV();
        if (spot.key == key && spot.tries >= 10) return false; // there is none here, or it is hidden (a very low header, say)
        if (spot.key != key) { spot.key = key; spot.tries = 0; }
        spot.tries++;
        final java.util.ArrayDeque<dwF> way = new java.util.ArrayDeque<>();
        spot.path = NO_SYMBOL;
        spot.only = false;
        if (mute != null && searchM(area, way, mute, 0)) spot.path = weak(way);
        else if (countM(area, 0) == 1) { // arm and solo are another kind of button: the only one of this kind is the M
            way.clear();
            spot.only = searchM(area, way, null, 0);
            if (spot.only) spot.path = weak(way);
        }
        return walkM(area, spot, mute);
    }
    private static boolean walkM(final dwF area, final MSpot spot, final Object mute) {
        if (spot.path.length == 0) return false;
        double x = 0.0, y = 0.0;
        Object above = area;
        dwF last = null;
        for (final java.lang.ref.WeakReference<?> r : spot.path) {
            last = (dwF) r.get();
            if (last == null || last.oRH() != above || !last.KrW()) return false; // rebuilt or hidden since
            x += last.um(); y += last.KLw();
            above = last;
        }
        if (mute != null && !spot.only && ((apl) last).Bqd() != mute) return false; // it belongs to something else now
        spot.x = x; spot.y = y; spot.button = last;
        return true;
    }
    private static int countM(final Object w, final int depth) {
        int n = 0;
        if (depth <= 12) for (final Object c : WidgetTree.inside(w)) n += c instanceof apl ? 1 : countM(c, depth + 1);
        return n;
    }
    private static boolean searchM(final Object w, final java.util.ArrayDeque<dwF> way, final Object mute, final int depth) {
        if (depth > 12) return false;
        for (final Object c : WidgetTree.inside(w)) {
            if (!(c instanceof dwF d)) continue;
            way.addLast(d);
            if (d instanceof apl a && (mute == null || a.Bqd() == mute) || searchM(d, way, mute, depth + 1)) return true;
            way.removeLast();
        }
        return false;
    }

    /** A muted channel (also every channel but the soloed one) dims in the mixer like its track header does: same shade, same fade time. */
    private static final java.util.Map<Object, double[]> MMUTE = new java.util.WeakHashMap<>();
    private static void mixerMuteDull(final dwF widget, final ijY g, final double h) { 
        dull(widget, g, h, TrackTint.mixerMuted(widget), CELL_KIND.get(widget.getClass()) == 3 ? TrackTint.mixerPressedMute(widget) : null); // only this cell has the M
    }
    private static void dull(final dwF widget, final ijY g, final double h, final boolean muted) { dull(widget, g, h, muted, null); }
    private static void dull(final dwF widget, final ijY g, final double h, final boolean muted, final Object mute) {
        if (!muteDullOn()) return;
        try {
            double[] ms = MMUTE.get(widget);
            final double tgt = muted ? 1.0 : 0.0;
            final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
            if (ms == null) { if (tgt == 0.0) return; ms = new double[] {now - Prefs.hoverMs * 2, tgt, tgt}; MMUTE.put(widget, ms); }
            else if (ms[2] != tgt) { ms[1] = ms[1] + (ms[2] - ms[1]) * Math.min(1.0, (now - ms[0]) / Prefs.hoverMs); ms[2] = tgt; ms[0] = now; }
            final double prog = Math.min(1.0, (now - ms[0]) / Prefs.hoverMs);
            final double level = ms[1] + (ms[2] - ms[1]) * prog;
            final double w = widget.rtK();
            if (widget instanceof aXU) { // a pad has round corners
                if (level > 0.0) { padShape(g, w, h); g.sCA(level >= 1.0 ? MUTED_CLIP : new SZB(0f, 0f, 0f, (float) (MUTED_ALPHA * level))); g.scr(); }
            } else if (widget instanceof bef b) {
                if (level > 0.0) { slotShape(g, b, w, h); g.sCA(level >= 1.0 ? MUTED_CLIP : new SZB(0f, 0f, 0f, (float) (MUTED_ALPHA * level))); g.scr(); }
            } else shadeButM(widget, g, w, h, level, muted, mute);
            if (prog < 1.0) hoverRepaint(widget);
        } catch (Throwable t) { /* no dimming this time */ }
    }

    // The device panel's vertical track tabs: the body of each takes its track's colour and gradient, under its text and icons.
    private static final ClassValue<Boolean> TAB_BODY = new ClassValue<Boolean>() {
        @Override protected Boolean computeValue(final Class<?> c) { return c.getName().equals("com.bitwig.flt.widget.core.device.BC"); }
    };
    private static final java.util.Set<Object> TAB_KIDS = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>())); // every widget of a tab: right-clicking any of them is a tab menu
    private static final java.util.Set<Object> TAB_BODIES = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));
    private static void tabBody(final dwF widget, final ijY g) {
        try {
            final long w = widget.rtK(), h = widget.cBV();
            if (w < 20 || w > 40 || h < 150) return;
            final Integer argb = TrackTint.tabColour(widget);
            if (argb == null) return;
            if (TAB_BODIES.add(widget)) {
                final Object root = TrackTint.tabRoot(widget);
                registerTabWidgets(root, 0);
                if (root instanceof dwF rw && rw.rtK() <= 40) TAB_ROOTS.put(root, new java.lang.ref.WeakReference<>(widget)); // only ever the narrow tab itself
            }
            if (Prefs.plain(Theme.TAB)) return;
            drawThemeBox(g, argb, 0.0, 0.0, (double) w, (double) h, Theme.TAB);
            if (!outlineOn()) return;
            g.sCA(outlineColour(Theme.surface(argb, Theme.TAB)));
            outlineIcons(g, widget, 0.0, 0.0, (double) g.beI((long) outlinePx()), 0, TAB_SYMBOLS);
        } catch (Throwable t) { /* the tab keeps Bitwig's own look */ }
    }
    private static void registerTabWidgets(final Object w, final int depth) {
        if (w == null || depth > 7) return;
        TAB_KIDS.add(w);
        ROLE.get(w.getClass()).tab = true;
        for (final Object c : WidgetTree.children(w)) registerTabWidgets(c, depth + 1);
    }

    // ---- The strip at the left of every device (power, folder, name, plug-in window...): the colour of the track the device is on ----
    private static final java.util.Map<Object, Object> DEVICE_BOXES = new java.util.WeakHashMap<>(); // the box of a strip -> that strip (weak: the strip holds its box, which is the key); the box of a whole device -> its Body

    /** Bitwig builds a device: this call puts its strip in the box that paints the strip's background. */
    @Hook(target = e3H.class, method = "BBg(Lsgf;)V", at = At.REPLACE_CALL, callOwner = doV.class, call = "sCA(LdwF;I)LdoV;", occurrence = 3, id = "device-strip")
    public static doV deviceStripBox(final dwF child, final int pad) {
        final doV box = doV.sCA(child, pad);
        if (child instanceof Ymy s) synchronized (DEVICE_BOXES) { DEVICE_BOXES.put(box, new java.lang.ref.WeakReference<>(s)); }
        return box;
    }

    /** What of ours is in this box: a device's strip, a whole device (its Body), or null for nearly every box. */
    private static Object deviceIn(final Object box) {
        final Object o;
        synchronized (DEVICE_BOXES) { o = DEVICE_BOXES.get(box); }
        return o instanceof java.lang.ref.WeakReference<?> r ? r.get() : o;
    }

    /** The colour of the track a strip's device is on (asked each time, as a device can be moved), or null: Bitwig's own look. */
    private static Integer deviceColour(final Ymy s) {
        final Object track = deviceTrack(s);
        return track == null ? null : TrackTint.deviceTrackColour(track);
    }
    private static Object deviceTrack(final Ymy s) { return s.GKF() == null ? null : s.GKF().BBg(PiT.class); }

    // ---- A muted track's devices (also those of every track but the soloed one) dim like its clips do: same shade, same fade time ----
    private static final class Body { java.lang.ref.WeakReference<Ymy> strip; double start, from, to = -1.0; }
    private static int bodyDepth; // a device inside a device (in a layer, say) is dimmed with the outer one, not twice

    /** Bitwig builds a device: this call puts everything in it, strip included, in the box that has the round corners. */
    @Hook(target = e3H.class, method = "BBg(Lsgf;)V", at = At.REPLACE_CALL, callOwner = doV.class, call = "sCA(LdwF;I)LdoV;", occurrence = 4, id = "device-body")
    public static doV deviceBodyBox(final dwF child, final int pad) {
        final doV box = doV.sCA(child, pad);
        synchronized (DEVICE_BOXES) { DEVICE_BOXES.put(box, new Body()); }
        return box;
    }

    /** The strip of the device in this box: the nearest one below it. */
    private static Ymy stripIn(final Object box) {
        java.util.List<Object> level = java.util.List.of(box);
        for (int depth = 0; depth < 6 && !level.isEmpty(); depth++) {
            final java.util.List<Object> next = new java.util.ArrayList<>();
            for (final Object w : level) for (final Object c : WidgetTree.children(w)) {
                if (c instanceof Ymy s) return s;
                if (!(c instanceof e3H)) next.add(c);
            }
            level = next;
        }
        return null;
    }

    private static void bodyMuteDull(final dwF box, final Body b, final ijY g) {
        if (!muteDullOn()) { b.to = -1.0; return; }
        try {
            Ymy s = b.strip == null ? null : b.strip.get();
            if (s == null) { s = stripIn(box); if (s == null) return; b.strip = new java.lang.ref.WeakReference<>(s); }
            final Object track = deviceTrack(s);
            dim(box, b, track != null && TrackTint.devicesDark(track), g); // Bitwig rounds the corners after this
        } catch (Throwable t) { /* no dimming this time */ }
    }

    /** The mute shade over a whole widget, fading when the mute changes. */
    private static void dim(final dwF w, final Body b, final boolean muted, final ijY g) {
        final double want = muted ? 1.0 : 0.0, now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
        if (b.to < 0.0) { b.start = now - Prefs.hoverMs * 2; b.from = b.to = want; } // first sight: no fade
        else if (b.to != want) { b.from += (b.to - b.from) * Math.min(1.0, (now - b.start) / Prefs.hoverMs); b.to = want; b.start = now; }
        final double prog = Math.min(1.0, (now - b.start) / Prefs.hoverMs), level = b.from + (b.to - b.from) * prog;
        if (level >= 1.0) fillShade(g, 0.0, 0.0, (double) w.rtK(), (double) w.cBV(), MUTED_CLIP);
        else if (level > 0.0) fillShade(g, 0.0, 0.0, (double) w.rtK(), (double) w.cBV(), new SZB(0f, 0f, 0f, (float) (MUTED_ALPHA * level)));
        if (prog < 1.0) hoverRepaint(w);
    }

    /** The whole of a track's tab, with the tab body that knows its track. */
    private static final java.util.Map<Object, java.lang.ref.WeakReference<Object>> TAB_ROOTS = new java.util.WeakHashMap<>();
    private static final java.util.Map<Object, Body> TAB_DIM = new java.util.WeakHashMap<>();
    private static void tabMuteDull(final dwF root, final Object body, final ijY g) {
        try {
            if (!muteDullOn()) { TAB_DIM.remove(root); return; }
            dim(root, TAB_DIM.computeIfAbsent(root, k -> new Body()), TrackTint.tabMuted(body), g);
        } catch (Throwable t) { /* no dimming this time */ }
    }
    private static final ClassValue<Boolean> TAB_ROOT = new ClassValue<Boolean>() {
        @Override protected Boolean computeValue(final Class<?> c) { return c.getName().equals("com.bitwig.flt.widget.core.device.EdY"); }
    };
    private static Object tabBodyIn(final Object root) { final java.lang.ref.WeakReference<Object> r = TAB_ROOTS.get(root); return r == null ? null : r.get(); }

    private static void deviceStrip(final dwF box, final Ymy s, final ijY g) {
        try {
            if (Prefs.plain(Theme.DEVICE)) return;
            final Integer argb = deviceColour(s);
            if (argb == null) return;
            drawThemeBox(g, argb, 0.0, 0.0, (double) box.rtK(), (double) box.cBV(), Theme.DEVICE); // the device rounds its corners after this
            if (!outlineOn()) return;
            g.sCA(outlineColour(Theme.surface(argb, Theme.DEVICE)));
            outlineIcons(g, s, s.um(), s.KLw(), (double) g.beI((long) outlinePx()), 0, DEVICE_SYMBOLS);
        } catch (Throwable t) { /* the strip keeps Bitwig's own look */ }
    }

    // A dark edge around each symbol, so an orange power button reads on an orange track: the symbol's own picture,
    // stamped in the dark colour on two rings around its place. The symbol itself is painted on top by Bitwig.
    // The stamping happens once per symbol (see Edge); after that the edge is one picture.
    private static final float OUTLINE_DARK = 0.22f;
    private static volatile int outlinePx = -1;
    /** How thick the edge is: 1 to 3 pixels, at 100% interface scale. */
    static int outlinePx() { int v = outlinePx; if (v < 1) outlinePx = v = Math.max(1, clipSetting("symbol_outline_px", 1, 3)); return v; }
    static void setOutlinePx(final int px) { Prefs.colorsBack(Theme.HEADER, Theme.TAB, Theme.DEVICE, Theme.PAD); outlinePx = Math.max(1, Math.min(3, px)); saveClipSetting("symbol_outline_px", outlinePx); repaintHeaders(); repaintTabs(); repaintDevices(); repaintPads(); }
    private static final double[][] RINGS = new double[18][];
    static {
        for (int i = 0; i < 12; i++) RINGS[i] = new double[] { Math.cos(i * Math.PI / 6), Math.sin(i * Math.PI / 6) };
        for (int i = 0; i < 6; i++) RINGS[12 + i] = new double[] { 0.5 * Math.cos(i * Math.PI / 3), 0.5 * Math.sin(i * Math.PI / 3) };
    }
    private static SZB outlineColour(final float[] c) { return new SZB(c[0] * OUTLINE_DARK, c[1] * OUTLINE_DARK, c[2] * OUTLINE_DARK, 1f); }

    /** Where a track header keeps its type symbol: the widgets from just inside the header down to the symbol. Found once per header. */
    private static final java.util.Map<Object, java.lang.ref.WeakReference<?>[]> HEADER_SYMBOL = new java.util.WeakHashMap<>();
    private static final java.lang.ref.WeakReference<?>[] NO_SYMBOL = new java.lang.ref.WeakReference<?>[0];
    private static void headerSymbol(final dwF header, final TrackTint tint, final ijY g) throws IllegalAccessException, NoSuchFieldException {
        if (!outlineOn()) return;
        java.lang.ref.WeakReference<?>[] path = HEADER_SYMBOL.get(header);
        if (path == null) {
            final java.util.ArrayDeque<dwF> way = new java.util.ArrayDeque<>();
            path = NO_SYMBOL;
            if (!findSymbol(header, way, 0)) { // perhaps not there yet: look again at the next few paints
                final int tries = SYMBOL_TRIES.merge(header, 1, Integer::sum);
                if (tries < 10) return;
            } else {
                path = weak(way);
            }
            HEADER_SYMBOL.put(header, path);
        }
        if (path.length == 0) return;
        double x = 0.0, y = 0.0;
        dwF last = null;
        for (final java.lang.ref.WeakReference<?> r : path) {
            last = (dwF) r.get();
            if (last == null || !last.KrW()) return;
            x += last.um(); y += last.KLw();
        }
        final double r = (double) g.beI((long) outlinePx());
        if (!inPaintArea(g, x - r - 1.0, y - r - 1.0, last.rtK() + 2 * r + 2.0, last.cBV() + 2 * r + 2.0)) return;
        final float[] c = tint.headerRgb();
        g.sCA(outlineColour(c != null ? c : new float[] { TrackTint.BASE, TrackTint.BASE, TrackTint.BASE }));
        if (last instanceof bFx symbol) outlineTypeSymbol(g, symbol, x, y, r); // its own picture only: other mods can put more into this widget
        else outlineIcons(g, last, x, y, r, 0, TRACK_SYMBOLS);
    }
    private static final java.util.Map<Object, Integer> SYMBOL_TRIES = new java.util.WeakHashMap<>();
    /** A group's symbol is a button: a folder, open or closed. Its picture changes, the button stays. */
    private static boolean isFolder(final dwF w) {
        if (!(w instanceof dBC)) return false;
        for (final Object c : WidgetTree.inside(w)) if (folderIn(c, 0)) return true;
        return false;
    }
    private static boolean folderIn(final Object w, final int depth) {
        if (w instanceof dsq i) return String.valueOf(i.MvA()).startsWith("group_track");
        if (depth < 4) for (final Object c : WidgetTree.inside(w)) if (folderIn(c, depth + 1)) return true;
        return false;
    }
    private static boolean findSymbol(final Object w, final java.util.ArrayDeque<dwF> way, final int depth) {
        if (depth > 12) return false;
        for (final Object c : WidgetTree.inside(w)) {
            if (!(c instanceof dwF d)) continue;
            way.addLast(d);
            if (d instanceof bFx || isFolder(d) || findSymbol(d, way, depth + 1)) return true;
            way.removeLast();
        }
        return false;
    }

    private static java.lang.reflect.Field typeIcon;
    private static void outlineTypeSymbol(final ijY g, final bFx symbol, final double x, final double y, final double r) throws IllegalAccessException, NoSuchFieldException {
        if (typeIcon == null) { final java.lang.reflect.Field f = bFx.class.getDeclaredField("Gef"); f.setAccessible(true); typeIcon = f; }
        if (!(typeIcon.get(symbol) instanceof dwF icon)) return;
        outlineOnly(g, symbol, icon, x, y, r, 0);
    }
    /** Looks for one picture below w (at x, y) and draws its edge. */
    private static boolean outlineOnly(final ijY g, final dwF w, final dwF icon, final double x, final double y, final double r, final int depth) throws IllegalAccessException, NoSuchFieldException {
        if (!w.KrW() || w.pEy()) return false;
        if (w == icon) { outlineIcons(g, icon, x, y, r, 0, null); return true; }
        if (depth < 9) for (final Object c : WidgetTree.inside(w)) if (c instanceof dwF d && outlineOnly(g, d, icon, x + d.um(), y + d.KLw(), r, depth + 1)) return true;
        return false;
    }

    private static java.lang.reflect.Field iconPicture;
    // The symbols that get an edge, by the name of Bitwig's picture. Only these: whatever another mod puts next to them is left alone.
    private static final java.util.Set<String> TRACK_SYMBOLS = java.util.Set.of("instrument_track.svg", "audio_track.svg", "hybrid_track.svg", "return_track.svg", "master_track.svg",
        "group_track.svg", "group_track_open.svg", "group_track_small.svg", "group_track_open_small.svg", "chain_drum.svg", "chain_output.svg", "chain_output_horizontal.svg");
    private static final java.util.Set<String> KNOB_SYMBOLS = java.util.Set.of("knob.svg", "knob_ring.svg", "knob_ring_partial.svg", "modulator_view.svg", "modulator_view_empty.svg"); // remote controls and modulators
    private static final java.util.Set<String> TAB_SYMBOLS = union(TRACK_SYMBOLS, KNOB_SYMBOLS, java.util.Set.of("sends_section_view.svg"));
    private static final java.util.Set<String> DEVICE_SYMBOLS = union(KNOB_SYMBOLS, java.util.Set.of("device_on.svg", "device_off.svg", "device_deactivated.svg", "device_processing.svg", "device_sleeping.svg",
        "hotswap.svg", "plugin_window.svg", "layer_locked.svg"));
    private static final java.util.Set<String> PAD_SYMBOLS = java.util.Set.of("drum_play.svg", "drum_solo.svg", "drum_mute.svg", "deactivated.svg");
    @SafeVarargs
    private static java.util.Set<String> union(final java.util.Set<String>... sets) {
        final java.util.Set<String> all = new java.util.HashSet<>();
        for (final java.util.Set<String> one : sets) all.addAll(one);
        return java.util.Set.copyOf(all);
    }

    /** Draws the edge of the chosen symbols in w (at x, y; null: any) that this repaint reaches, in the colour set on g. */
    private static void outlineIcons(final ijY g, final dwF w, final double x, final double y, final double r, final int depth, final java.util.Set<String> chosen) throws IllegalAccessException, NoSuchFieldException {
        final double m = r + 1.0;
        if (!inPaintArea(g, x - m, y - m, w.rtK() + 2 * m, w.cBV() + 2 * m)) return; // most repaints (a moving meter, say) don't touch the symbols
        if (!w.KrW() || w.pEy()) return; // not showing here, with everything in it (Bitwig's own test when it paints)
        if (w instanceof dsq named) {
            if (chosen != null && !(named.MvA() instanceof String name && chosen.contains(name))) return;
            if (iconPicture == null) { final java.lang.reflect.Field f = dsq.class.getDeclaredField("ymo"); f.setAccessible(true); iconPicture = f; }
            if (!(iconPicture.get(w) instanceof haN picture) || picture instanceof qAF) return;
            if (w.YU() < 0.05) return; // there, but see-through: an edge around it would be a dark box around nothing
            final Edge e = edgeOf(g, picture, r);
            if (e.image != null) e.image.beI(g, x - e.pad, y - e.pad);
            else for (final double[] o : RINGS) picture.beI(g, x + o[0] * r, y + o[1] * r); // could not keep a picture: stamp it each time
            return;
        }
        if (depth < 9) for (final Object c : WidgetTree.inside(w)) if (c instanceof dwF d) outlineIcons(g, d, x + d.um(), y + d.KLw(), r, depth + 1, chosen);
    }

    /** A symbol's edge, stamped once into a picture of its own. It is only a shape: the colour is chosen when it is drawn, so one picture serves every track. */
    private static final class Edge { pQW image; double r; int pad; }
    private static final int EDGES_MAX = 96; // far more than there are symbols; the least used goes first
    private static final java.util.LinkedHashMap<haN, Edge> EDGES = new java.util.LinkedHashMap<>(32, 0.75f, true) {
        @Override protected boolean removeEldestEntry(final java.util.Map.Entry<haN, Edge> eldest) {
            if (size() <= EDGES_MAX) return false;
            free(eldest.getValue());
            return true;
        }
    };
    private static void free(final Edge e) { try { if (e.image != null) e.image.iz_(); } catch (Throwable t) { /* Bitwig releases it later */ } e.image = null; }
    private static Edge edgeOf(final ijY g, final haN picture, final double r) {
        Edge e = EDGES.get(picture);
        if (e != null && e.r == r) return e;
        if (e != null) free(e); // the thickness changed
        e = new Edge();
        e.r = r; e.pad = (int) Math.ceil(r) + 1;
        try {
            final pQW image = g.beI(picture.unz() + 2 * e.pad, picture.BBg() + 2 * e.pad, PPR.beI);
            final ijY into = image.beI();
            try {
                into.sCA(WHITE);
                for (final double[] o : RINGS) picture.beI(into, e.pad + o[0] * r, e.pad + o[1] * r);
            } finally { into.iz_(); }
            e.image = image;
        } catch (Throwable t) { MOD.log("Could not keep a symbol's outline as a picture", t); }
        EDGES.put(picture, e);
        return e;
    }

    /** Sets the colour the name on a device's strip has to be read on. False: not a strip, or the name keeps Bitwig's colour. */
    private static boolean deviceText(final Ymy d) {
        try {
            if (Theme.eff(Theme.DEVICE, Theme.T) == 0) return false;
            final Integer argb = deviceColour(d);
            if (argb == null) return false;
            tabTextMode = Theme.eff(Theme.DEVICE, Theme.T); tabSurface = Theme.DEVICE;
            tabRgb = Theme.surface(argb, Theme.DEVICE);
            return true;
        } catch (Throwable t) { return false; }
    }

    private static volatile int outline = -1;
    /** The dark edge around the symbols on track headers, device tabs and devices. */
    static boolean outlineOn() { int v = outline; if (v < 0) outline = v = clipSetting("symbol_outline", 1, 1); return v == 1; }
    static void setOutline(final boolean on) { outline = on ? 1 : 0; saveClipSetting("symbol_outline", outline); repaintHeaders(); repaintTabs(); repaintDevices(); repaintPads(); }

    // ---- The Drum Machine: a pad with something on it is filled with its colour, like the lit pads of a real drum machine. Empty pads stay as they are. ----
    /** On a track without a colour: a muted light grey that white text still reads well on. */
    private static final int PAD_GREY = 0xFF828282;
    private static final java.util.HashMap<Integer, Integer> PASTELS = new java.util.HashMap<>(); // track colour -> the pads' default colour
    /** A pad nobody has given a colour: a lighter, softer version of its track's colour. */
    private static int padDefault(final vg3 chain) {
        final Object track = chain.BBg(PiT.class); // the track the Drum Machine is on
        final Integer argb = track == null ? null : TrackTint.deviceTrackColour(track);
        if (argb == null) return PAD_GREY;
        if (PASTELS.size() > 256) PASTELS.clear();
        return PASTELS.computeIfAbsent(argb, TrackIconsMod::pastel);
    }
    private static final double PASTEL = 0.38, PASTEL_LEAST = 0.20, PASTEL_LIGHT = 0.42; // how much white is mixed in; less on a colour that gets this light, so a white name can still be read
    static int pastel(final int argb) {
        final double r = ((argb >> 16) & 0xFF) / 255.0, g = ((argb >> 8) & 0xFF) / 255.0, b = (argb & 0xFF) / 255.0;
        double white = PASTEL;
        while (white > PASTEL_LEAST && 0.2126 * lin(r + (1.0 - r) * white) + 0.7152 * lin(g + (1.0 - g) * white) + 0.0722 * lin(b + (1.0 - b) * white) > PASTEL_LIGHT) white -= 0.02;
        return 0xFF000000 | (int) Math.round((r + (1.0 - r) * white) * 255.0) << 16 | (int) Math.round((g + (1.0 - g) * white) * 255.0) << 8 | (int) Math.round((b + (1.0 - b) * white) * 255.0);
    }
    private static final java.util.Set<Object> PADS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()); // pads and overviews that have painted
    private static aXU padToFill;     // the pad that is painting, until its box is reached
    private static boolean inPad;     // what is on a filled pad is painting
    private static int padArgb;       // its colour, or 0: leave it to Bitwig (used by what the pad paints next: the bar, then the flash)
    static void repaintPads() {
        final Object[] all;
        synchronized (PADS) { all = PADS.toArray(); }
        for (final Object p : all) if (p != null) hoverRepaint(p);
    }

    /** The colour of what is on a pad (asked at every paint, so a new colour shows at once). */
    private static int padColour(final vg3 chain) {
        try {
            final SZB c = (SZB) (Object) chain.ccv().getValue();
            return c == null || !c.PJ3() ? padDefault(chain) : argbOf(c) | 0xFF000000; // PJ3: a colour was chosen
        } catch (Throwable t) { return PAD_GREY; }
    }

    private static void pad(final aXU pad, final ijY g) throws Throwable {
        synchronized (PADS) { PADS.add(pad); }
        final vg3 chain = pad.WYl();
        if (chain == null || Prefs.plain(Theme.PAD)) { padArgb = 0; Children.B.invokeExact((dwF) pad, g); return; }
        final int argb = padArgb = padColour(chain);
        final float[] c = Theme.surface(argb, Theme.PAD);
        final int mode = Theme.eff(Theme.PAD, Theme.T);
        final SZB before = nameText;
        padToFill = pad; inPad = true;
        nameText = pickText(mode == 2 || mode == 3 ? mode : 1, c[0], c[1], c[2], WHITE, Theme.PAD);
        try { Children.B.invokeExact((dwF) pad, g); } finally { padToFill = null; inPad = false; nameText = before; }
        padLitM(pad, chain, g);
    }

    /** Bitwig dims everything on a muted pad, its M too: a pressed M is painted once more on top, at full strength. */
    private static void padLitM(final aXU pad, final vg3 chain, final ijY g) {
        try {
            if (!muteDullOn()) return;
            final bitwig.obf.yr2 mute = chain.CKj().Bqk();
            if (!mute.GwM().getBoolValue()) return;
            MSpot spot = M_SPOTS.get(pad);
            if (spot == null) M_SPOTS.put(pad, spot = new MSpot());
            if (!findM(pad, spot, mute)) return;
            final dwF button = spot.button;
            spot.button = null;
            if (!inPaintArea(g, spot.x, spot.y, button.rtK(), button.cBV())) return;
            g.ZRB();
            try { g.MgQ(spot.x, spot.y); button.sCA(g); } finally { g.jTs(); }
        } catch (Throwable t) { /* it stays dimmed */ }
    }

    // A pad is a rounded shape: the fill, the frame around it, the flash and the mute shade all follow the same corner.
    private static final double PAD_ROUND = 3.0, PAD_EDGE = 3.0; // the corner, and where the frame's inner edge is
    /** The filled part. It reaches half a pixel under the frame, so no gap shows between them. */
    private static void padShape(final ijY g, final double w, final double h) {
        g.sCA(PAD_EDGE - 0.5, PAD_EDGE - 0.5, w - 2.0 * PAD_EDGE + 1.0, h - 2.0 * PAD_EDGE + 1.0, PAD_ROUND + 0.5);
    }
    /** The theme's colour and gradient as one paint, from the top of the pad to its bottom. */
    private static ofb padPaint(final ijY g, final int argb, final double h) {
        final double start = Theme.eff(Theme.PAD, Theme.P) / 100.0;
        final boolean darkTop = Theme.eff(Theme.PAD, Theme.D) == 1;
        final SZB[] stops = themeStops(Theme.PAD, argb, darkTop); // the plain colour is at the light end
        final ofb paint = g.sCA(0.0, PAD_EDGE, 0.0, h - PAD_EDGE);
        if (!darkTop && start > 0.0) paint.beI(0.0, stops[0]);
        for (int k = 0; k < 6; k++) paint.beI((darkTop ? 0.0 : start) + k / 5.0 * (1.0 - start), stops[k]);
        if (darkTop && start > 0.0) paint.beI(1.0, stops[5]);
        return paint;
    }

    /** The frame (also the selection outline) Bitwig draws around a pad: rounded to match a filled one. */
    @Hook(target = aXU.class, method = "Gef(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "sCA(DDDDD)V", occurrence = 1, id = "pad-frame")
    public static void padFrame(final ijY g, final double x, final double y, final double w, final double h, final double round) {
        g.sCA(x, y, w, h, padArgb != 0 ? PAD_ROUND + 1.0 : round); // the frame is 2 px thick, so its middle is 1 px further out
    }
    /** The shape of the flash. */
    @Hook(target = aXU.class, method = "Gef(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "Gef(DDDD)V", occurrence = 1, id = "pad-flash-shape")
    public static void padFlashShape(final ijY g, final double x, final double y, final double w, final double h) {
        if (padArgb != 0) g.sCA(PAD_EDGE, PAD_EDGE, w + 2.0 * (x - PAD_EDGE), h + 2.0 * (y - PAD_EDGE), PAD_ROUND);
        else g.Gef(x, y, w, h);
    }

    private static void fillPad(final aXU pad, final dwF box, final ijY g) {
        try {
            final double w = box.rtK(), h = box.cBV();
            final ofb paint = padPaint(g, padArgb, h);
            padShape(g, w, h);
            g.beI(paint);
            g.scr();
            try { Dispose.H.invoke(paint); } catch (Throwable t) { /* Bitwig releases it later */ }
            final boolean muted = padMuted(pad.WYl());
            if (!muted && muteDullOn() && !MMUTE.containsKey(pad)) MMUTE.put(pad, new double[] { -1.0e9, 0.0, 0.0 }); // seen bright, so its first mute fades and reaches the whole pad
            dull(pad, g, h, muted); // under the name and buttons: Bitwig dims those itself
            if (!outlineOn()) return;
            g.sCA(outlineColour(Theme.surface(padArgb, Theme.PAD)));
            outlineIcons(g, box, 0.0, 0.0, (double) g.beI((long) outlinePx()), 0, PAD_SYMBOLS);
        } catch (Throwable t) { /* the pad keeps Bitwig's own look */ }
    }

    /** Silent now? Bitwig's own rule for dimming a pad: muted, or silenced by another pad's solo, and not soloed itself. */
    private static boolean padMuted(final vg3 chain) {
        try {
            final bitwig.obf.UCh m = chain.CKj();
            return (m.Bqk().GwM().getBoolValue() || m.BCC().getBoolValue()) && !m.mEL().getBoolValue();
        } catch (Throwable t) { return false; }
    }

    // What a hit looks like: 0 = the pad's own colour, lit up; 1 = white; 2 = Bitwig's yellow.
    private static volatile int padFlash = -1;
    static int padFlash() { int v = padFlash; if (v < 0) padFlash = v = clipSetting("pad_flash", 0, 2); return v; }
    static void setPadFlash(final int m) { Prefs.colorsBack(Theme.PAD); padFlash = Math.max(0, Math.min(2, m)); saveClipSetting("pad_flash", padFlash); repaintPads(); }

    /** A pad was hit: Bitwig fills it with a colour that fades out (its strength is in the colour's opacity). Only the colour is ours, so a hit costs no extra repaint. */
    @Hook(target = aXU.class, method = "Gef(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "sCA(LSZB;)V", occurrence = 2, id = "pad-hit")
    public static void padHit(final ijY g, final SZB colour) {
        SZB use = colour;
        try {
            final int argb = padArgb, look = padFlash();
            if (argb != 0 && look != 2) {
                final int own = argbOf(colour);
                final int r = (own >> 16) & 0xFF, gg = (own >> 8) & 0xFF;
                if (gg * 2 >= r) { // not the red of a pad cut off by another one
                    final float light = look == 1 ? 1f : 0.62f, a = Math.min(1f, (own >>> 24) / 255f * 1.3f);
                    final float[] c = Theme.surface(argb, Theme.PAD);
                    use = new SZB(c[0] + (1f - c[0]) * light, c[1] + (1f - c[1]) * light, c[2] + (1f - c[2]) * light, a);
                }
            }
        } catch (Throwable t) { use = colour; }
        g.sCA(use);
    }

    /** The bar under a pad's name has the pad's colour: on a filled pad it is a darker groove instead, or it could not be seen. */
    @Hook(target = aqb.class, method = "beI(Lcom/bitwig/graphics/ijY;JJJ)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "sCA(LSZB;)V", occurrence = 1, id = "pad-bar")
    public static void padBar(final ijY g, final SZB colour) {
        g.sCA(inPad ? outlineColour(Theme.surface(padArgb, Theme.PAD)) : colour);
    }

    // The overview at the left: one small square per pad.
    private static aYa cellOf;
    private static int cellIndex;
    private static java.lang.reflect.Field cellsHit;
    @Hook(target = aYa.class, method = "beI(Lcom/bitwig/graphics/ijY;IZ)V", at = At.ENTRY, id = "pad-cell")
    public static void padCell(@This final aYa overview, @Arg(1) final int index) { cellOf = overview; cellIndex = index; }

    @Hook(target = aYa.class, method = "beI(Lcom/bitwig/graphics/ijY;IZ)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "sCA(LSZB;)V", occurrence = 1, id = "pad-cell-colour")
    public static void padCellColour(final ijY g, final SZB colour) {
        SZB use = colour;
        try {
            final aYa o = cellOf;
            cellOf = null; // set again for the next square: nothing of a closed project is kept
            if (o != null && !Prefs.plain(Theme.PAD)) {
                if (cellIndex == 0) synchronized (PADS) { PADS.add(o); }
                final vg3 chain = o.sM3().beI(cellIndex).MgQ();
                if (chain != null) {
                    if (cellsHit == null) { final java.lang.reflect.Field f = aYa.class.getDeclaredField("ymo"); f.setAccessible(true); cellsHit = f; }
                    listenPadColour(chain);
                    final boolean hit = ((boolean[]) cellsHit.get(o))[cellIndex];
                    if (!hit) use = cellShade(padColour(chain));
                    else if (padFlash() != 2) use = WHITE;
                }
            }
        } catch (Throwable t) { use = colour; }
        g.sCA(use);
    }
    private static final java.util.HashMap<Integer, SZB> CELL_COLOURS = new java.util.HashMap<>();
    private static int cellBright = -1;
    private static SZB cellShade(final int argb) {
        if (CELL_COLOURS.size() > 256) CELL_COLOURS.clear();
        if (cellBright != Theme.eff(Theme.PAD, Theme.B)) { cellBright = Theme.eff(Theme.PAD, Theme.B); CELL_COLOURS.clear(); }
        return CELL_COLOURS.computeIfAbsent(argb, a -> Theme.colour(Theme.surface(a, Theme.PAD, 100), 1f));
    }

    private static final java.util.Set<Object> PAD_LISTENED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    /** A pad's colour can be changed while it is out of view: the overview hears of it (once per pad, nothing is polled). */
    private static void listenPadColour(final vg3 chain) {
        synchronized (PAD_LISTENED) { if (!PAD_LISTENED.add(chain)) return; }
        try {
            final Object p = chain.ccv();
            p.getClass().getMethod("addListener", bitwig.obf.NVD.class).invoke(p, (bitwig.obf.NVD) event -> repaintPads());
        } catch (Throwable t) { MOD.log("Could not listen for a drum pad's colour", t); }
    }

    static void repaintDevices() {
        final Object[] b;
        synchronized (DEVICE_BOXES) { b = DEVICE_BOXES.keySet().toArray(); }
        for (final Object o : b) if (o != null) hoverRepaint(o);
    }

    static void repaintTabs() {
        final Object[] b;
        synchronized (TAB_BODIES) { b = TAB_BODIES.toArray(); }
        for (final Object o : b) hoverRepaint(o);
    }

    /** Was the right-click on a device panel tab? Cheap look-ups only. */
    static boolean menuInTab(final Object clicked) {
        try {
            if (clicked != null) {
                if (TAB_KIDS.contains(clicked)) return true;
                if (!MIXER.isEmpty() && MIXER.containsKey(clicked)) return false;
                if (clicked instanceof dwF && CELL_KIND.get(clicked.getClass()) != 0) return false;
                if (!STRIPS.isEmpty() && STRIPS.containsKey(clicked)) return false;
            }
        } catch (Throwable ignored) { /* fall back to where the pointer was */ }
        return menuZone == 3;
    }

    // ---- the selection outline of a mixer channel's name box: drawn again above our paint, with an ease-in fade ----
    private static final java.util.Map<Object, double[]> SELANIM = new java.util.WeakHashMap<>(); // [fade start (ms), level then, level wanted]
    private static final float SEL_UNFOCUSED_ALPHA = 0.40f;
    private static final double SEL_LINE = 2.0;

    private static void mixerSelectOutline(final dwF box, final ijY g, final double w, final double h, final boolean selected, final boolean focused) {
        try {
            final double want = !selected ? 0.0 : focused ? 1.0 : SEL_UNFOCUSED_ALPHA;
            double[] an = SELANIM.get(box);
            final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
            if (an == null) { if (want == 0.0) return; an = new double[] { now - Prefs.hoverMs * 2, want, want }; SELANIM.put(box, an); } // first sight: no fade
            else if (an[2] != want) { an[1] = an[1] + (an[2] - an[1]) * smooth(Math.min(1.0, (now - an[0]) / Prefs.hoverMs)); an[2] = want; an[0] = now; }
            final double prog = Math.min(1.0, (now - an[0]) / Prefs.hoverMs);
            final double level = an[1] + (an[2] - an[1]) * smooth(prog);
            if (level > 0.004) {
                final SZB c = new SZB(1f, 1f, 1f, (float) level);
                fillShade(g, 0.0, 0.0, w, SEL_LINE, c);                         // an inline outline: drawn inside the box's edge
                fillShade(g, 0.0, h - SEL_LINE, w, SEL_LINE, c);
                fillShade(g, 0.0, SEL_LINE, SEL_LINE, h - 2 * SEL_LINE, c);
                fillShade(g, w - SEL_LINE, SEL_LINE, SEL_LINE, h - 2 * SEL_LINE, c);
            }
            if (prog < 1.0) hoverRepaint(box);
        } catch (Throwable t) { /* no outline this time */ }
    }
    private static double smooth(final double t) { return t * t * (3.0 - 2.0 * t); }

    private static void afterChildren0(final dwF widget, final ijY g) {
        try {
            final Role role = ROLE.get(widget.getClass());
            if (role.bits == 0 && !role.known) { Children.B.invokeExact(widget, g); return; } // every other widget: Bitwig's own call, unchanged
            if ((role.bits & Role.NAME) != 0) { nameBox((bxa) widget, g); return; }
            if ((role.bits & Role.PAD) != 0) { pad((aXU) widget, g); return; }
            if ((role.bits & Role.SLOT) != 0) { slotClip((bef) widget, g); return; }
            if ((role.bits & Role.CHOOSER) != 0 && !CHOOSERS.isEmpty() && CHOOSERS.get(widget) instanceof Integer colour) { chooser(widget, g, chosenColour(widget, colour)); return; }
            if ((role.bits & Role.SCENE) != 0) { sceneHeader((beO) widget, g); return; }
            if ((role.bits & Role.SLOT_BOX) != 0) { Children.B.invokeExact(widget, g); slotGhost((bfu) widget, g); return; }
            if (padToFill != null && (role.bits & Role.BOX) != 0) { final aXU p = padToFill; padToFill = null; fillPad(p, widget, g); } // the pad's own box: its background is painted, its name and buttons are not
            final Object device = (role.bits & Role.BOX) != 0 ? deviceIn(widget) : null;
            if (device instanceof Ymy s) deviceStrip(widget, s, g);
            final TrackTint hts = !STRIPS.isEmpty() && role.known ? STRIPS.get(widget) : null;
            if (hts != null && hdrTextMode() != 0) { // a track header: its name text may be forced white / black / by colour
                hdrTint = hts;
                try { Children.B.invokeExact(widget, g); } finally { hdrTint = null; }
            } else if (!TAB_KIDS.isEmpty() && dtTextMode() != 0 && TAB_BODY.get(widget.getClass()) && TAB_BODIES.contains(widget)) { // a device tab body: its text likewise
                final Integer ta = TrackTint.tabColour(widget);
                if (ta != null) {
                    final float[] bc = Theme.surface(ta, Theme.TAB);
                    tabTextMode = dtTextMode(); tabSurface = Theme.TAB;
                    tabRgb = new float[] { bc[0], bc[1], bc[2] };
                }
                try { Children.B.invokeExact(widget, g); } finally { tabRgb = null; }
            } else if (device instanceof Body b) { // a whole device: dimmed when its track is muted
                bodyDepth++;
                try { Children.B.invokeExact(widget, g); } finally { bodyDepth--; }
                if (bodyDepth == 0) bodyMuteDull(widget, b, g);
            } else if ((role.bits & Role.TAB_ALL) != 0) { // a track's tab: likewise
                Children.B.invokeExact(widget, g);
                if (tabBodyIn(widget) instanceof Object tb) tabMuteDull(widget, tb, g);
            } else if (device instanceof Ymy d && deviceText(d)) { // a device's strip: its name likewise
                try { Children.B.invokeExact(widget, g); } finally { tabRgb = null; }
            } else Children.B.invokeExact(widget, g); // every other widget: Bitwig's own call, unchanged
            if (hts != null) headerMuteDull(widget, g); // laid over the finished header, buttons and text included
            else if (Known.has(widget) && CELL_KIND.get(widget.getClass()) != 0 && MIXCELLS.contains(widget) && !solidChoosers(widget)) { // the channel's sends / input-output / record-solo-mute cell
                final long ch = widget.cBV();
                mixerMuteDull(widget, g, CELL_KIND.get(widget.getClass()) == 3 ? (double) Math.min(ch, 28L) : (double) ch);
            }
        } catch (Throwable t) {
            sneaky(t);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneaky(final Throwable t) throws T { throw (T) t; }

    // The six gradient colours of a surface in a track or pad colour: worked out once, and again only when a setting changes (GEN).
    private static final java.util.HashMap<Long, SZB[]> THEME_STOPS = new java.util.HashMap<>();
    private static int themeStopsGen = -1;
    private static SZB[] themeStops(final int surface, final int argb, final boolean flip) {
        if (themeStopsGen != TrackTint.GEN || THEME_STOPS.size() > 512) { THEME_STOPS.clear(); themeStopsGen = TrackTint.GEN; }
        final Long key = ((long) argb << 6) | (surface << 1) | (flip ? 1 : 0);
        SZB[] stops = THEME_STOPS.get(key);
        if (stops == null) {
            final float[] base = Theme.surface(argb, surface);
            final float amount = Theme.eff(surface, Theme.G) / 100f;
            final boolean light = Theme.eff(surface, Theme.L) == 1;
            stops = new SZB[6];
            for (int k = 0; k < 6; k++) stops[flip ? 5 - k : k] = Theme.colour(Theme.shade(base, k / 5f, amount, light), 1f);
            THEME_STOPS.put(key, stops);
        }
        return stops;
    }

    /** A surface painted with the theme's colour rule: the plain colour, then the gradient to the darker, richer end (the track headers' own look). */
    private static void drawThemeBox(final ijY g, final int argb, final double left, final double top, final double wd, final double hd, final int surface) {
        try {
            final long w = Math.round(wd), h = Math.round(hd);
            if (w <= 0 || h <= 0) return;
            final float[] base = Theme.surface(argb, surface);
            final float amount = Theme.eff(surface, Theme.G) / 100f;
            final SZB plain = Theme.colour(base, 1f);
            if (amount <= 0f) { fillShade(g, left, top, (double) w, (double) h, plain); return; }
            final boolean darkTop = Theme.eff(surface, Theme.D) == 1;
            if (surface == Theme.DEVICE) { // a device's strip is shaded across: the same settings, with left for top and right for bottom
                final long xs = w * Theme.eff(surface, Theme.P) / 100L, wide = w - xs;
                final SZB[] across = themeStops(surface, argb, darkTop);
                if (xs > 0) fillShade(g, darkTop ? left + wide : left, top, (double) xs, (double) h, plain);
                if (wide > 0) fillAcross(g, darkTop ? left : left + xs, top, (double) wide, (double) h, across);
                return;
            }
            final long ys = h * Theme.eff(surface, Theme.P) / 100L, span = h - ys;
            final SZB[] stops = themeStops(surface, argb, darkTop);
            if (darkTop) {
                if (span > 0) fillGradient(g, left, top, (double) w, (double) span, stops);
                if (ys > 0) fillShade(g, left, top + span, (double) w, (double) ys, plain);
            } else {
                if (ys > 0) fillShade(g, left, top, (double) w, (double) ys, plain);
                if (span > 0) fillGradient(g, left, top + ys, (double) w, (double) span, stops);
            }
        } catch (Throwable t) { }
    }

    // ---- Which menu a right click belongs to: a track's header, or its mixer channel (both report the same "track" selection) ----
    /** Where the mouse last was over something of ours: 1 = a track header, 2 = a mixer channel name box. Set by the mouse hooks, never by walking the widget tree. */
    private static volatile int menuZone = 1;

    // ---- Deleted clips fade out: selected clips are remembered per lane; one that is no longer painted becomes a fading ghost ----
    private static volatile int delFade = -1;
    static boolean delFadeSet() { int v = delFade; if (v < 0) delFade = v = clipSetting("clip_delete_fade", 1, 1); return v == 1; }
    static boolean delFadeOn() { return !(Prefs.original || Prefs.still) && delFadeSet(); }
    static void setDelFade(final boolean on) {
        Prefs.colorsBack(Theme.CLIP);
        delFade = on ? 1 : 0;
        saveClipSetting("clip_delete_fade", delFade);
        if (!on) { SEL.clear(); ACTIVE = NONE_ACTIVE; }
    }
    // ---- A time selection over clips: they are remembered too, so deleting the selection fades them like deleting selected clips ----
    private static volatile java.lang.ref.WeakReference<SYP> arranger;

    /** The arranger timeline is noted whenever the mouse moves over it (Bitwig asks it what a press would do on every hover). */
    @Hook(target = SYP.class, method = "Gef(Leqw;DDLeqv;I)Ldtt;", at = At.ENTRY, id = "arranger-seen")
    public static void arrangerSeen(@This final SYP self) {
        final java.lang.ref.WeakReference<SYP> w = arranger;
        if (w == null || w.get() != self) arranger = new java.lang.ref.WeakReference<>(self);
    }

    /** Did the arranger scroll or zoom since this lane's last pass? (Where time 0 and time 1 land on screen.) */
    private static boolean viewMoved(final SelState st) {
        try {
            final java.lang.ref.WeakReference<SYP> w = arranger;
            final SYP s = w == null ? null : w.get();
            if (s == null) return false;
            final double a = s.r_(0.0), b = s.r_(1.0);
            final boolean mv = !Double.isNaN(st.vA) && (Math.abs(a - st.vA) > 0.25 || Math.abs(b - st.vB) > 0.25);
            st.vA = a; st.vB = b;
            return mv;
        } catch (Throwable t) { return false; }
    }

    /** Is there a time selection in the arranger right now? */
    private static boolean timeSelActive() {
        try {
            final java.lang.ref.WeakReference<SYP> w = arranger;
            final SYP s = w == null ? null : w.get();
            if (s == null) return false;
            final bjv v = s.ckt();
            return v != null && v.wGt() > v.ymo();
        } catch (Throwable t) {
            return false;
        }
    }

    private static final class Rec { java.lang.ref.WeakReference<Object> clip; double l, t, w, h, pl, pt, pw, ph, bl, bt, bw, bh; boolean seen, hasPrev, dim, ts, hasBest; int argb; }
    private static final class Ghost { double l, t, w, h, start; int argb; boolean dim; }
    private static final class SelState { boolean live; // in ACTIVE: its stages are being counted
        final java.util.ArrayList<Rec> recs = new java.util.ArrayList<>();
        final java.util.ArrayList<Ghost> ghosts = new java.util.ArrayList<>();
        int anchor, prevAnchor; /* which clip (its identity number; 0 = none) */ double aL, aT, aW, aH, paL, paT, paW, paH;
        double maxW, lastAw, laneH; int sameAw; int b, calls; boolean chk; long lastForce;
        double vA = Double.NaN, vB = Double.NaN; // the arranger's time-to-x mapping at the last pass (scroll/zoom detector)
        double[] painted = new double[64]; int np; // the rectangles of the clips painted in this pass (4 numbers each)
        void paintedAdd(final DoubleRectangle r) {
            if (np + 4 > painted.length) { if (painted.length >= 2048) return; painted = java.util.Arrays.copyOf(painted, painted.length * 2); }
            painted[np++] = r.sCA(); painted[np++] = r.MgQ(); painted[np++] = r.BBg(); painted[np++] = r.unz();
        }
        /** Was a clip painted in this pass at the same place, edge for edge? Bitwig shows a stand-in while a clip is resized or dragged and swaps the real one in on release. */
        boolean replaced(final Rec r) {
            for (int i = 0; i < np; i += 4) if (Math.abs(painted[i] - r.l) < 4.0 && Math.abs(painted[i] + painted[i + 2] - r.l - r.w) < 4.0) return true;
            return false;
        }
        /** Is the area (l, t, w, h) covered by a clip painted in this pass? Then the clip there changed (a resize), it was not deleted. */
        boolean covered(final double l, final double t, final double w, final double h) {
            for (int i = 0; i < np; i += 4) {
                final double ox = Math.min(l + w, painted[i] + painted[i + 2]) - Math.max(l, painted[i]);
                final double oy = Math.min(t + h, painted[i + 1] + painted[i + 3]) - Math.max(t, painted[i + 1]);
                if (ox > 1.0 && oy > 1.0) return true;
            }
            return false;
        }
    }
    private static final java.util.Map<Object, SelState> SEL = new java.util.WeakHashMap<>();
    private static final java.lang.ref.WeakReference<?>[] NONE_ACTIVE = new java.lang.ref.WeakReference<?>[0];
    private static volatile java.lang.ref.WeakReference<?>[] ACTIVE = NONE_ACTIVE; // weak: never keeps a closed project alive
    /** The delete fade was switched: nothing remembered so far may be judged as deleted. */
    static void forgetSelections() {
        SEL.clear();
        ACTIVE = NONE_ACTIVE;
    }

    /** Every clip lane and piano roll that has painted repaints. */
    static void repaintLanes() {
        try {
            for (final Object l : LANES.keySet().toArray()) if (l != null) hoverRepaint(l);
            for (final Object l : NSTATES.keySet().toArray()) if (l != null) hoverRepaint(l);
            final java.lang.ref.WeakReference<SYP> w = arranger;
            final Object a = w == null ? null : w.get();
            if (a instanceof dwF) hoverRepaint(a);
        } catch (Throwable ignored) { /* they show the change at their next paint */ }
    }

    private static void setActive(final Object lane, final boolean on) {
        final java.util.ArrayList<java.lang.ref.WeakReference<?>> l = new java.util.ArrayList<>();
        boolean was = false;
        for (final java.lang.ref.WeakReference<?> r : ACTIVE) {
            final Object o = r.get();
            if (o == lane) was = true;
            else if (o != null) l.add(r); // lanes of a closed project drop out
        }
        if (was && on) return; // already counted: a new clip found in the middle of a pass (a cut makes one) must not restart the stage count
        if (on) l.add(new java.lang.ref.WeakReference<>(lane));
        ACTIVE = l.isEmpty() ? NONE_ACTIVE : l.toArray(new java.lang.ref.WeakReference<?>[0]);
        final SelState st = SEL.get(lane);
        if (st != null) { st.live = false; st.b = 0; } // counted from the lane's next pass on (passG sets it)
    }

    // ---- Clip color strength: a clip's color is blended the way the track headers' is ----
    private static final java.util.Map<Integer, SZB> CLIP_COLOURS = new java.util.HashMap<>(); // painted on Bitwig's one interface thread
    private static int clipColoursFor = -1; // the strength and brightness the map was made for

    /** A clip's color at the chosen strength (100 = exactly its own). Worked out once per color. */
    private static SZB clipColour(final SZB own) {
        if (own == null || Prefs.plain(Theme.CLIP)) return own;
        try {
            final int strength = Theme.eff(Theme.CLIP, Theme.S), bright = Theme.eff(Theme.CLIP, Theme.B), look = strength << 8 | bright;
            if (strength >= 100 && bright == 50) return own;
            if (colourBits == null) { colourBits = SZB.class.getDeclaredField("iMb"); colourBits.setAccessible(true); }
            final int argb = colourBits.getInt(own);
            synchronized (CLIP_COLOURS) {
                if (clipColoursFor != look || CLIP_COLOURS.size() > 512) { CLIP_COLOURS.clear(); clipColoursFor = look; }
                SZB c = CLIP_COLOURS.get(argb);
                if (c == null) CLIP_COLOURS.put(argb, c = Theme.colour(Theme.surface(argb, Theme.CLIP), (argb >>> 24) / 255f));
                return c;
            }
        } catch (Throwable t) { return own; }
    }

    /** The body of an arranger clip (note and audio clips alike) is filled with this color. */
    @Hook(target = brz.class, method = CLIP_PAINT, at = At.REPLACE_CALL, callOwner = brz.class, call = "sCA(LBVS;)LSZB;", occurrence = 1, id = "clip-strength")
    public static SZB clipBodyColour(final brz self, final BVS clip) { return clipColour(clip.iqe()); }

    private static final java.util.Map<Object, Boolean> SLOTS_SEEN = new java.util.WeakHashMap<>();
    /** The same for a clip in the clip launcher. */
    @Hook(target = bef.class, method = "beI(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = brN.class, call = "beI(LdwF;LSZB;ZZ)LSZB;", occurrence = 1, id = "slot-strength")
    public static SZB slotColour(final dwF slot, final SZB own, final boolean a, final boolean b) {
        synchronized (SLOTS_SEEN) { SLOTS_SEEN.put(slot, Boolean.TRUE); }
        return brN.beI(slot, clipColour(own), a, b);
    }
    // ---- Clips in the launcher: the same strip, gradient, name colour, note colours, hover and mute shade as arranger clips, with the same settings ----
    private static boolean slotDim;  // the clip whose triangle is painted next is being dragged
    private static int slotTriangle; // the colour behind the play triangle painted next, when that triangle should be light (0 = as Bitwig has it)

    private static void slotShape(final ijY g, final bef slot, final double w, final double h) { g.beI(0.0, 0.0, w, h, (double) g.beI(4L), brN.beI(false, slot.DYQ())); } // as Bitwig rounds it
    private static void slotFill(final ijY g, final bef slot, final double w, final double h, final ofb paint) {
        slotShape(g, slot, w, h);
        g.beI(paint);
        g.scr();
        try { Dispose.H.invoke(paint); } catch (Throwable t) { /* Bitwig releases it later */ }
    }

    private static void slotClip(final bef slot, final ijY g) throws Throwable {
        slotTriangle = 0; slotDim = false;
        final BVS clip = slot.DYQ();
        if (clip == null || Prefs.original) { Children.B.invokeExact((dwF) slot, g); return; }
        Known.add(slot);
        final double w = slot.rtK(), h = slot.cBV();
        final boolean plain = Prefs.plain(Theme.CLIP);
        final int argb = clipArgb(clip) | 0xFF000000;
        final SZB before = nameText;
        final boolean lightGradient = clipLight();
        if (!plain) {
            if (lightGradient && clipGradientPercent() > 0) slotFill(g, slot, w, h, lightPaint(g, 0.0, h, argb, clipGradientPercent(), 1f)); // under the name and the notes
            slotStrip(slot, g, argb, w, h);
            final int mode = clipTextModeValue(); // 0 automatic, 1 white, 2 black
            nameText = pickText(mode == 1 ? 2 : mode == 2 ? 3 : 1, ((argb >> 16) & 0xFF) / 255.0, ((argb >> 8) & 0xFF) / 255.0, (argb & 0xFF) / 255.0, WHITE, Theme.CLIP);
        }
        final boolean light = nameText == WHITE && !plain;
        slotNotes = argb;
        try { Children.B.invokeExact((dwF) slot, g); } finally { nameText = before; slotNotes = 0; }
        final double boost = hoverPercentSet() > 0 ? headerBoost(slot) : 0.0;
        final boolean deeper = hoverStyleValue() == 1;
        if (lightGradient) {
            if (deeper && boost > 0.0) slotFill(g, slot, w, h, lightPaint(g, 0.0, h, argb, (int) Math.min(100, Math.round(boost * 2.0 * hoverPercent)), 1f));
        }
        final int pct = lightGradient ? 0 : (int) Math.min(100, Math.round(clipGradientPercent() + (deeper ? boost * 2.0 * hoverPercent : 0.0)));
        if (pct > 0) {
            final ofb paint = g.sCA(0.0, 0.0, 0.0, h);
            paint.beI(0.0, SZB.beI.beI(0f));
            paint.beI(1.0, SZB.beI.beI(pct / 100f));
            slotFill(g, slot, w, h, paint);
        }
        if (!deeper && boost > 0.0) { slotShape(g, slot, w, h); g.sCA(new SZB(1f, 1f, 1f, (float) (hoverAlpha * boost))); g.scr(); }
        dull(slot, g, h, TrackTint.dark(clip.vlg()));
        if (light) slotTriangle = argb;
        if (slotDim = slotDragging(slot)) { slotShape(g, slot, w, h); g.sCA(GHOST_BACKGROUND); g.scr(); }
    }

    /** The darker strip behind the name: the arranger clip's strip, in the launcher clip's header row. */
    private static void slotStrip(final bef slot, final ijY g, final int argb, final double w, final double h) {
        final int dark = clipStripDarkPercent();
        if (dark <= 0 || h <= 0.0) return;
        final double row = (double) g.beI(slot.GGt() ? 23L : 11L), end = Math.min(1.0, row / h); // GGt: large clip headers
        if (!inPaintArea(g, 0.0, 0.0, w, row)) return; // a playing clip mostly repaints below it
        final float[] o = stripColour(argb);
        final SZB solid = new SZB(o[0], o[1], o[2], dark / 100f), clear = new SZB(o[0], o[1], o[2], 0f);
        final double s = Math.min(0.999, clipStripStartPercent() / 100.0);
        final ofb paint = g.sCA(0.0, 0.0, 0.0, h);
        if (clipStripDirection() == 0) { // dark at the top
            paint.beI(0.0, solid);
            paint.beI(s * end, solid);
            paint.beI(end, clear);
        } else {
            paint.beI(0.0, clear);
            paint.beI((1.0 - s) * end, solid);
            paint.beI(end, solid);
            if (end < 1.0) paint.beI(end, clear); // and nothing below the header
        }
        if (end < 1.0) paint.beI(1.0, clear);
        slotFill(g, slot, w, h, paint);
    }

    /** The play triangle. Bitwig darkens the clip's colour for it, which cannot be seen on the darker strip: beside a white name it is light instead. A playing, waiting or recording clip keeps Bitwig's own. */
    @Hook(target = bef.class, method = "Anf(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "sCA(LSZB;)V", occurrence = 1, id = "slot-play")
    public static void slotPlay(final ijY g, final SZB colour) {
        SZB use = colour;
        try {
            use = lightTriangle(colour, slotTriangle);
            if (slotDim) use = dimmed(use);
        } catch (Throwable t) { use = colour; }
        g.sCA(use);
    }
    private static SZB lightTriangle(final SZB colour, final int under) throws Exception {
        if (under == 0) return colour;
        final double own = brightness(under), now = brightness(argbOf(colour));
        return own > 0.02 && now < own * 0.9 ? new SZB(1f, 1f, 1f, (float) Math.max(0.55, Math.min(1.0, 0.55 + (1.0 - now / own - 0.333) * 2.0))) : colour; // brighter still when Bitwig marks it more (the pointer is on it)
    }

    // ---- Dragging in the launcher: what is being dragged is dimmed at its old place until it is dropped, as in the arranger. Bitwig says when a drag begins and ends. ----
    private static java.util.Set<Object> dragged = java.util.Set.of(); // the slots and scenes in the drag, by identity
    private static long dragUpSince;

    /** A drag begins: Bitwig collects what goes with it, which is the launcher's selection. */
    @Hook(target = bfs.class, method = "beI(LepK;)V", at = At.ENTRY, id = "launcher-drag")
    public static void launcherDrag(@This final bfs drag) {
        try {
            if (Prefs.original) return;
            final java.util.Set<Object> now = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            if (drag.ZRB().TaR().getValue() instanceof java.util.Collection<?> selected) now.addAll(selected);
            final Object grabbed = drag.CtA();
            if (grabbed != null) now.add(grabbed);
            dragged = now;
            dragUpSince = 0L;
            repaintSlots(); repaintScenes();
        } catch (Throwable t) { dragged = java.util.Set.of(); }
    }
    /** Any drag has ended: dropped somewhere... */
    @Hook(target = dKo.class, method = "beI(Lcom/bitwig/windowing_system/odK;ZLepD;)V", at = At.ENTRY, id = "drag-dropped")
    public static void dragDropped(@This final dKo drag) { dragOver(); }
    /** ...or given up. */
    @Hook(target = dKo.class, method = "beI(LepD;)V", at = At.ENTRY, id = "drag-cancelled")
    public static void dragCancelled(@This final dKo drag) { dragOver(); }
    private static void dragOver() {
        if (dragged.isEmpty()) return;
        dragged = java.util.Set.of();
        try { repaintSlots(); repaintScenes(); } catch (Throwable t) { /* they show it at their next paint */ }
    }

    private static boolean dragging(final Object slotOrScene) {
        if (dragged.isEmpty() || slotOrScene == null) return false;
        final long now = System.nanoTime();
        if (mouseDown(now)) dragUpSince = 0L;
        else if (dragUpSince == 0L) dragUpSince = now;
        else if (now - dragUpSince > 2_000_000_000L) { dragOver(); return false; } // the button has long been up: the end of this drag was missed
        return dragged.contains(slotOrScene) || slotOrScene instanceof RSA slot && slot.kwH() instanceof Object scene && dragged.contains(scene); // a scene takes its clips along
    }
    private static boolean slotDragging(final bef slot) {
        if (dragged.isEmpty()) return false;
        try { final bfu box = slot.IKw(); return box != null && dragging(box.fBD()); } catch (Throwable t) { return false; }
    }
    /** The triangle is painted after the shade, so it is dimmed by itself. */
    private static SZB dimmed(final SZB c) throws Exception { return c.beI((argbOf(c) >>> 24) / 255f * 0.5f); }

    // ---- Scenes: a scene that has a colour gets the theme's look on its header, like a track header. One without a colour stays Bitwig's grey. ----
    private static final java.util.Set<Object> SCENES = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()); // everything that has painted a scene
    private static boolean sceneDim;  // the scene whose triangle is painted next is being dragged
    private static int sceneTriangle; // the scene's own colour, when the play triangle painted next should be light (0 = as Bitwig has it)
    private static SZB sceneLine;     // the colour of the line under the name of the scene that plays next, or null: Bitwig's
    static void repaintScenes() {
        final Object[] all;
        synchronized (SCENES) { all = SCENES.toArray(); }
        for (final Object o : all) if (o != null) hoverRepaint(o);
    }

    private static SZB sceneFlat(final bff scene) {
        final SZB own = scene.kys();
        sceneTriangle = 0; sceneLine = null; sceneDim = false; // a scene starts to paint: nothing is left over from the last one
        try {
            synchronized (SCENES) { SCENES.add(scene); }
            if (own == null || own.iMb() || Prefs.plain(Theme.SCENE)) return own;
            return Theme.colour(Theme.surface(argbOf(own), Theme.SCENE), 1f);
        } catch (Throwable t) { return own; }
    }
    /** The background of whatever shows a scene. */
    @Hook(target = bff.class, method = "a_(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = bff.class, call = "kys()LSZB;", occurrence = 1, id = "scene-colour")
    public static SZB sceneColour(final bff scene) { return sceneFlat(scene); }
    /** The band at the top of a scene's cell in a group track. */
    @Hook(target = beY.class, method = "a_(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = beY.class, call = "kys()LSZB;", occurrence = 1, id = "scene-cell-colour")
    public static SZB sceneCellColour(final beY scene) { return sceneFlat(scene); }

    /** A scene's header: the gradient over its background, then its name on top. */
    private static void sceneHeader(final beO scene, final ijY g) throws Throwable {
        scenePaint(scene, g);
        if (sceneDim = !dragged.isEmpty() && dragging(scene.wBT())) fillShade(g, 0.0, 0.0, (double) scene.rtK(), (double) scene.cBV(), GHOST_BACKGROUND);
    }
    private static void scenePaint(final beO scene, final ijY g) throws Throwable {
        final SZB own = scene.kys();
        if (own == null || own.iMb() || Prefs.plain(Theme.SCENE)) { Children.B.invokeExact((dwF) scene, g); return; }
        final int argb = argbOf(own);
        final float[] c = Theme.surface(argb, Theme.SCENE);
        final int mode = Theme.eff(Theme.SCENE, Theme.T);
        final SZB text = pickText(mode == 2 || mode == 3 ? mode : 1, c[0], c[1], c[2], WHITE, Theme.SCENE), before = nameText;
        drawThemeBox(g, argb, 0.0, 0.0, (double) scene.rtK(), (double) scene.cBV(), Theme.SCENE);
        nameText = text;
        try { Children.B.invokeExact((dwF) scene, g); } finally { nameText = before; }
        if (text == WHITE) sceneTriangle = argb;
        sceneLine = text;
    }

    /** A scene's play triangle, painted right after its name: light beside a white name, like a clip's. A playing or waiting scene keeps Bitwig's own. */
    @Hook(target = bff.class, method = "Anf(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "sCA(LSZB;)V", occurrence = 1, id = "scene-play")
    public static void scenePlay(final ijY g, final SZB colour) {
        SZB use = colour;
        try { use = lightTriangle(colour, sceneTriangle); if (sceneDim) use = dimmed(use); } catch (Throwable t) { use = colour; }
        sceneTriangle = 0; sceneDim = false;
        g.sCA(use);
    }
    /** The line under the name of the scene that is launched next. */
    @Hook(target = beO.class, method = "Gef(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL, callOwner = ijY.class, call = "sCA(LSZB;)V", occurrence = 1, id = "scene-next")
    public static void sceneNext(final ijY g, final SZB colour) {
        final SZB line = sceneLine;
        sceneLine = null;
        g.sCA(line != null ? line : colour);
    }

    private static double brightness(final int argb) { return (0.2126 * ((argb >> 16) & 0xFF) + 0.7152 * ((argb >> 8) & 0xFF) + 0.0722 * (argb & 0xFF)) / 255.0; }

    /** A clip that was in this slot is gone: it fades out, as deleted arranger clips do. */
    private static final class SlotGhost { int argb, place; double start = -1.0, dimAt = -1.0e9; }
    private static final java.util.Map<Object, SlotGhost> SLOT_GHOSTS = new java.util.WeakHashMap<>();
    private static void slotGhost(final bfu box, final ijY g) {
        try {
            SlotGhost gh = SLOT_GHOSTS.get(box);
            final bef in = box.ie();
            final BVS clip = in == null ? null : in.DYQ();
            if (clip != null) {
                if (gh == null) SLOT_GHOSTS.put(box, gh = new SlotGhost());
                gh.argb = clipArgb(clip); gh.start = -1.0; gh.place = System.identityHashCode(box.FOm());
                if (!dragged.isEmpty() && dragging(box.fBD())) gh.dimAt = (System.nanoTime() - HOVER_BASE) / 1.0e6;
                return;
            }
            if (gh == null || gh.argb == 0) return; // never had one, or its fade is over
            if (!delFadeOn() || gh.place != System.identityHashCode(box.FOm())) { gh.argb = 0; return; } // switched off, or the widget shows another slot now
            final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
            if (gh.start < 0.0) gh.start = now;
            final double left = 1.0 - (now - gh.start) / Prefs.delMs;
            if (left <= 0.0) { gh.argb = 0; return; }
            g.beI(0.0, 0.0, (double) box.rtK(), (double) box.cBV(), (double) g.beI(4L), brN.beI(false, null));
            g.sCA(new SZB(((gh.argb >> 16) & 0xFF) / 255f, ((gh.argb >> 8) & 0xFF) / 255f, (gh.argb & 0xFF) / 255f, (float) (left * (gh.start - gh.dimAt < 2000.0 ? 0.45 : 0.85)))); // a clip that was dragged away was dimmed already: it goes on from there
            g.scr();
            hoverRepaint(box);
        } catch (Throwable t) { /* no fade this time */ }
    }

    /** Every launcher clip that has painted repaints. */
    static void repaintSlots() {
        final Object[] all;
        synchronized (SLOTS_SEEN) { all = SLOTS_SEEN.keySet().toArray(); }
        for (final Object s : all) if (s != null) hoverRepaint(s);
    }

    private static int clipArgb(final BVS clip) {
        try {
            if (colourBits == null) { colourBits = SZB.class.getDeclaredField("iMb"); colourBits.setAccessible(true); }
            return colourBits.getInt(clipColour(clip.iqe()));
        } catch (Throwable t) { return 0xFF808080; }
    }

    /** Called for every painted clip of a lane (only when the setting is on). Cheap: nothing is kept for lanes with no selected clip. */
    private static void trackSelection(final Object lane, final BVS clip, final boolean selected, final DoubleRectangle rect, final boolean capped, final boolean ts) {
        SelState st = SEL.get(lane);
        // An audio clip's fade handles are painted after the lane has been judged (endPass, stage 2). Counting them made the clip look "painted" to the NEXT pass:
        // every audio delete was judged one repaint late, and a cut looked like the view moving (the handles stick out 6 px on both sides). Only the clip bodies count.
        if (st != null && st.live && st.b >= 2) return;
        if (selected && clip instanceof DyF) { // an audio clip that was just deleted is still painted for a moment, but it is no longer in the document (its parent is gone): treat it as not painted, exactly as an instrument clip that is no longer painted
            try { if (((DyF) clip).daO() == null) return; } catch (Throwable ignored) { /* judged by painting as before */ }
        }
        if (selected) {
            if (st == null) { st = new SelState(); SEL.put(lane, st); }
            st.paintedAdd(rect);
            Rec r = null;
            for (int k = 0; k < st.recs.size(); k++) { final Rec x = st.recs.get(k); if (x.clip.get() == clip) { r = x; break; } }
            if (r == null && capped && st.recs.size() >= 64) return; // a time selection over a very crowded lane: no fade, no cost
            if (r == null) { r = new Rec(); r.clip = new java.lang.ref.WeakReference<>(clip); st.recs.add(r); if (st.recs.size() == 1 && st.ghosts.isEmpty()) setActive(lane, true); }
            if (r.seen) { // an audio clip is painted in several pieces (body, fades, loop parts): together they are the clip

                final double nl = Math.min(r.l, rect.sCA()), nt = Math.min(r.t, rect.MgQ());
                final double nr = Math.max(r.l + r.w, rect.sCA() + rect.BBg()), nb = Math.max(r.t + r.h, rect.MgQ() + rect.unz());
                r.l = nl; r.t = nt; r.w = nr - nl; r.h = nb - nt;
            } else { r.l = rect.sCA(); r.t = rect.MgQ(); r.w = rect.BBg(); r.h = rect.unz(); }
            r.argb = clipArgb(clip);
            r.ts = r.seen ? (r.ts || ts) : ts; // an audio clip is painted in pieces and not every piece knows about the time selection: any one of them is enough
            r.dim = mouseDown(System.nanoTime()); // painted while held (the dimmed copy left behind in a drag) or at rest
            r.seen = true;
        } else if (st != null) {
            st.paintedAdd(rect);
            for (int k = st.recs.size() - 1; k >= 0; k--) if (st.recs.get(k).clip.get() == clip) { st.recs.remove(k); break; } // deselected, not deleted
            if (st.anchor == 0) { st.anchor = System.identityHashCode(clip); st.aL = rect.sCA(); st.aT = rect.MgQ(); st.aW = rect.BBg(); st.aH = rect.unz(); }
            if (st.recs.isEmpty() && st.ghosts.isEmpty()) setActive(lane, false);
        }
    }

    /** Does this paint reach the area? A clip left out of a partial repaint was simply not drawn this time. */
    private static boolean inPaintArea(final ijY g, final double l, final double t, final double w, final double h) {
        try {
            final DoubleRectangle c = g.Heb();
            return l < c.Anf() && l + w > c.sCA() && t < c.byf() && t + h > c.MgQ();
        } catch (Throwable x) { return true; }
    }

    private static boolean differs(final double a, final double b) { return Math.abs(a - b) > 0.5; }

    /** Fades out the parts of an old clip rectangle that no clip covers any more (one ghost per part). */
    private static boolean addGaps(final SelState st, final ijY g, final double l0, final double t0, final double w0, final double h0, final Rec r, final double now) {
        try {
            // Only the part of the old clip inside the painted area can be judged (and seen): a long clip reaching past the edge of the view is judged where it is visible.
            final DoubleRectangle c = g.Heb();
            final double l = Math.max(l0, c.sCA()), t = Math.max(t0, c.MgQ());
            final double w = Math.min(l0 + w0, c.Anf()) - l, h = Math.min(t0 + h0, c.byf()) - t;
            if (w <= 1.0 || h <= 1.0) return false; // none of it is in view
            final double right = l + w;
            double[] iv = new double[64]; int n = 0; // covering intervals [from, to] of painted clips at this height
            for (int i = 0; i < st.np && n + 2 <= iv.length; i += 4) {
                final double oy = Math.min(t + h, st.painted[i + 1] + st.painted[i + 3]) - Math.max(t, st.painted[i + 1]);
                if (oy <= 1.0) continue;
                final double a = Math.max(l, st.painted[i]), b = Math.min(right, st.painted[i] + st.painted[i + 2]);
                if (b > a) { iv[n++] = a; iv[n++] = b; }
            }
            // sweep left to right over the sorted intervals, ghosting what is not covered
            final Integer[] order = new Integer[n / 2];
            for (int i = 0; i < order.length; i++) order[i] = i;
            final double[] fiv = iv;
            java.util.Arrays.sort(order, (x, y) -> Double.compare(fiv[x * 2], fiv[y * 2]));
            double at = l;
            for (final Integer o : order) {
                final double a = iv[o * 2], b = iv[o * 2 + 1];
                if (a - at > 8.0 && st.ghosts.size() < 16) addGhost(st, at, t, a - at, h, r, now);
                at = Math.max(at, b);
            }
            if (right - at > 8.0 && st.ghosts.size() < 16) addGhost(st, at, t, right - at, h, r, now);
            return true;
        } catch (Throwable x) { return true; /* no fade this time */ }
    }

    private static void addGhost(final SelState st, final double l, double t, final double w, double h, final Rec r, final double now) {
        // An audio clip's title bar is painted apart from its waveform: if only the waveform was remembered, the ghost took just that strip. Where nothing else is painted above it, the ghost reaches the top of the lane.
        if (t > 1.0 && t < 60.0) {
            boolean free = true;
            for (int i = 0; i < st.np && free; i += 4) {
                final double ox = Math.min(l + w, st.painted[i] + st.painted[i + 2]) - Math.max(l, st.painted[i]);
                final double oy = Math.min(t, st.painted[i + 1] + st.painted[i + 3]) - Math.max(0.0, st.painted[i + 1]);
                if (ox > 1.0 && oy > 1.0) free = false;
            }
            if (free || t < 30.0) { h += t; t = 0.0; } // a clip's title bar is part of it, even if another painter's rectangle touches the strip
        }
        final Ghost gh = new Ghost();
        gh.l = l; gh.t = t; gh.w = w; gh.h = h; gh.argb = r.argb; gh.dim = r.dim; gh.start = now;
        st.ghosts.add(gh);
    }

    /** Did this paint cover the whole lane? Only then can we tell what is gone: a partial repaint only shows part of the clips. */
    /**
     * Did this paint cover the whole visible lane? A lane's own widest paint is its whole visible width (its left edge is not 0 when the view is scrolled).
     * It is kept per lane: lanes in other views are wider or narrower. If a width that is not the widest keeps coming back (the window or a panel was resized), it becomes the new full width.
     */
    private static boolean fullPaint(final SelState st, final Object lane, final ijY g) {
        try {
            final DoubleRectangle c = g.Heb();
            final dwF lw = (dwF) lane;
            final double aw = c.Anf() - c.sCA(), ah = c.byf() - c.MgQ(), h = lw.cBV();
            if (aw > st.maxW) st.maxW = aw;
            if (Math.abs(aw - st.lastAw) < 1.5) st.sameAw++; else { st.sameAw = 0; st.lastAw = aw; }
            if (st.sameAw >= 30 && aw > 100.0 && aw < st.maxW * 0.97) st.maxW = aw; // the lane got narrower and stays that way
            final boolean full = aw >= st.maxW * 0.97 && ah >= h - 3.0 && st.maxW > 100.0;

            return full;
        } catch (Throwable t) { return false; }
    }

    private static final java.util.Map<Object, int[]> PARTIALS = new java.util.WeakHashMap<>(); // consecutive partial passes that asked for a full repaint, per lane

    /**
     * The lane has finished painting. Deletions are only judged on a pass that covers the whole lane (a partial repaint shows only some clips):
     * a remembered selected clip that is no longer painted fades out where it was, and so does the part of a trimmed clip that is gone.
     * On a partial pass that looks like a change, a full repaint of the lane is requested, so the judgement is made at once.
     */
    private static void endPass(final Object lane, final ijY g) {
        final SelState st = SEL.get(lane);
        if (st == null) { setActive(lane, false); return; }
        final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
        final boolean full = fullPaint(st, lane, g);
        final boolean down = mouseDown(System.nanoTime()); // a drag in progress is not a delete
        boolean pend = false;
        if (!full) {
            // Not enough of the lane was drawn to judge. Does it look like something changed? Then ask for a full repaint (a few times at most).
            boolean suspicious = false;
            for (int k = 0; k < st.recs.size() && !suspicious; k++) {
                final Rec r = st.recs.get(k);
                if (!r.hasPrev) continue;
                if (!r.seen) { if (inPaintArea(g, r.l, r.t, r.w, r.h)) suspicious = true; }
                else {
                    // A partial pass may have painted only some pieces of an audio clip: only a clip that GREW past what is remembered is a change worth a full repaint.
                    final double ul = Math.min(r.l, r.pl), ut = Math.min(r.t, r.pt), ur = Math.max(r.l + r.w, r.pl + r.pw), ub = Math.max(r.t + r.h, r.pt + r.ph);
                    if (differs(ul, r.pl) || differs(ur, r.pl + r.pw) || differs(ut, r.pt) || differs(ub, r.pt + r.ph)) suspicious = true;
                }
            }
            int[] tries = PARTIALS.get(lane);
            if (tries == null) { tries = new int[1]; PARTIALS.put(lane, tries); }
            if (suspicious && tries[0]++ < 4) pend = true;
            for (int k = 0; k < st.recs.size(); k++) {
                final Rec r = st.recs.get(k);
                if (r.seen) {
                    // A clip painted on a partial pass still has a known place (without one, deleting it right after selecting it left nothing to fade).
                    // A partial pass may have painted just one piece of an audio clip (the waveform half, a fade handle), so it can only make the remembered
                    // rectangle bigger; the pass that covers the whole lane is the one that may change it otherwise.
                    if (r.hasPrev) {
                        final double nl = Math.min(r.l, r.pl), nt = Math.min(r.t, r.pt), nr = Math.max(r.l + r.w, r.pl + r.pw), nb = Math.max(r.t + r.h, r.pt + r.ph);
                        r.l = nl; r.t = nt; r.w = nr - nl; r.h = nb - nt;
                    }
                    r.pl = r.l; r.pt = r.t; r.pw = r.w; r.ph = r.h; r.hasPrev = true;
                    if (r.hasBest) { // the biggest the clip was seen on any partial pass since the last full one: a deleted clip fades at its whole size, not at the one piece that was painted last
                        final double bl = Math.min(r.bl, r.l), bt = Math.min(r.bt, r.t), br = Math.max(r.bl + r.bw, r.l + r.w), bb = Math.max(r.bt + r.bh, r.t + r.h);
                        r.bl = bl; r.bt = bt; r.bw = br - bl; r.bh = bb - bt;
                    } else { r.bl = r.l; r.bt = r.t; r.bw = r.w; r.bh = r.h; r.hasBest = true; }
                }
                r.seen = false; // this pass showed only some of the clips: judge nothing, keep what was remembered
            }
            st.np = 0; st.anchor = 0;
        } else {
            final int[] tries = PARTIALS.get(lane);
            if (tries != null) tries[0] = 0;
            boolean moved = viewMoved(st); // the view scrolled or zoomed: clips that left it were not deleted
            try { final double lh = ((dwF) lane).cBV(); if (st.laneH > 0 && Math.abs(lh - st.laneH) > 0.5) moved = true; st.laneH = lh; } catch (Throwable ignored) { } // the lane's height changed: a vertical zoom
            if (st.anchor != 0 && st.anchor == st.prevAnchor && (differs(st.aL, st.paL) || differs(st.aW, st.paW))) moved = true;
            for (int k = 0; k < st.recs.size(); k++) {
                final Rec r = st.recs.get(k);
                // The view moved if a clip went sideways (both its edges moved). One edge alone is a trim: a time-selection delete trims the clips at its two ends.
                // A clip moving up or down inside the lane is not the view moving: deleting clips re-stacks the ones that overlap.
                if (r.seen && r.hasPrev && differs(r.l, r.pl) && differs(r.l + r.w, r.pl + r.pw)) { moved = true; break; }
            }
            for (int k = st.recs.size() - 1; k >= 0; k--) {
                final Rec r = st.recs.get(k);
                if (!r.seen) {
                    if (r.hasBest) { r.l = r.bl; r.t = r.bt; r.w = r.bw; r.h = r.bh; }
                    if (down || moved || !r.hasPrev) { if (!r.hasPrev || moved) st.recs.remove(k); continue; } // a drag, or the view moved: not a delete
                    // The remembered rectangle of an audio clip includes its fade handles, which stick out a few pixels past the clip: a neighbour that merely touches it is not covering it.
                    final double inset = Math.min(8.0, r.w * 0.25);
                    if (!r.ts && st.replaced(r)) { st.recs.remove(k); continue; } // the end of a resize or a drag: the preview copy went, the real clip is in its place
                    if (st.covered(r.l + inset, r.t, r.w - 2.0 * inset, r.h)) { // another clip is painted where it was: resized or replaced; only what nothing covers fades

                        if (r.ts || r.dim) addGaps(st, g, r.l, r.t, r.w, r.h, r, now); // last painted while the mouse was held: a drop, so what another clip covers was not deleted
                        else { addGhost(st, r.l, r.t, r.w, r.h, r, now); } // a selected clip that is gone fades where it was, even if another clip lies under it
                        st.recs.remove(k); continue;
                    }
                    addGhost(st, r.l, r.t, r.w, r.h, r, now);

                    st.recs.remove(k);
                } else {
                    // Part of the clip was deleted (a time selection over its middle or end): the part that is gone fades out.

                    if (r.ts && r.hasPrev && !down && !moved && (differs(r.l, r.pl) || differs(r.w, r.pw))) addGaps(st, g, r.pl, r.pt, r.pw, r.ph, r, now);
                    r.pl = r.l; r.pt = r.t; r.pw = r.w; r.ph = r.h; r.hasPrev = true; r.seen = false;
                    r.bl = r.l; r.bt = r.t; r.bw = r.w; r.bh = r.h; r.hasBest = true; // a full pass saw every piece: this is the clip's size now
                }
            }
            st.np = 0;
            st.prevAnchor = st.anchor; st.paL = st.aL; st.paT = st.aT; st.paW = st.aW; st.paH = st.aH; st.anchor = 0;
        }

        // The ghosts themselves are drawn when the lane has finished painting (drawLaneGhosts): drawn here they could be painted over by what the lane paints after this point.
        boolean more = false;
        for (int k = st.ghosts.size() - 1; k >= 0; k--) {
            if (1.0 - (now - st.ghosts.get(k).start) / Prefs.delMs <= 0.004) st.ghosts.remove(k); else more = true;
        }
        if (more || pend) hoverRepaint(lane);
        else if (st.recs.isEmpty()) setActive(lane, false);
    }

    // ---- Note delete fade: a selected note that stops being painted (and nothing else changed) fades out where it was ----
    private static volatile int noteDelFade = -1;
    static boolean noteDelFadeSet() { int v = noteDelFade; if (v < 0) noteDelFade = v = clipSetting("note_delete_fade", 1, 1); return v == 1; }
    static boolean noteDelFadeOn() { return !(Prefs.original || Prefs.still) && noteDelFadeSet(); }
    static void setNoteDelFade(final boolean on) { Prefs.colorsBack(Prefs.NOTES); noteDelFade = on ? 1 : 0; saveClipSetting("note_delete_fade", noteDelFade); }

    private static final class NSel { Object note; boolean seen, hasRect; double x, y, w, h; int argb; }
    private static final class NGhost { double x, y, w, h; int argb; double start; }
    private static final class NState {
        boolean inPass;
        java.util.IdentityHashMap<Object, NSel> last = new java.util.IdentityHashMap<>();
        java.util.ArrayList<NSel> next = new java.util.ArrayList<>();
        java.util.ArrayList<NGhost> ghosts = new java.util.ArrayList<>();
        double v1 = Double.NaN, v2, v3, v4;   // the view of the last pass (scroll and visible area)
        NSel cur;
        double[] pr = new double[8192]; int np;   // the rectangles of every note painted this pass (left, top, right, bottom)
        boolean covered(final NSel s) {
            final double e = 1.0;
            for (int i = 0; i + 3 < np; i += 4) if (pr[i] < s.x + s.w + e && pr[i + 2] > s.x - e && pr[i + 1] < s.y + s.h + e && pr[i + 3] > s.y - e) return true;
            return false;
        }
    }
    private static final java.util.Map<Object, NState> NSTATES = new java.util.WeakHashMap<>();
    private static NState nCur; // the piano roll that is painting right now

    /** The piano roll starts painting. */
    public static void notePassStart(final dwF w) {
        try {
            if (!noteDelFadeOn()) { nCur = null; return; }
            NState st = NSTATES.get(w);
            if (st == null) { for (final NState old : NSTATES.values()) { old.last.clear(); old.next.clear(); old.cur = null; } st = new NState(); NSTATES.put(w, st); } // a new piano roll: earlier ones let go of their notes (and so of a closed project)
            st.inPass = true; st.cur = null; st.next.clear(); st.np = 0;
            for (final NSel s : st.last.values()) s.seen = false;
            nCur = st;
        } catch (Throwable t) { nCur = null; }
    }

    /** One note is about to be painted (bsD's note painter). */
    public static void noteSeen(final bsD self, final tmE note, final AGf clip, final boolean selected, final boolean ghost) {
        nbObj = clip;
        final NState st = nCur;
        if (st == null) return;
        try {
            NSel s = st.last.isEmpty() ? null : st.last.get(note);
            if (s != null) s.seen = true;
            st.cur = null;
            if (selected && !ghost && st.next.size() < 64) {
                if (s == null) { s = new NSel(); s.note = note; }
                s.hasRect = false; s.argb = 0;
                st.next.add(s);
                st.cur = s;
            }
        } catch (Throwable t) { st.cur = null; }
    }

    /** The note's body rectangle (in the same space the note is painted in). */
    public static void noteRectSeen(final bsD self, final DoubleRectangle r) {
        final NState st = nCur;
        if (st == null) return;
        try {
            if (st.np + 4 <= st.pr.length) { st.pr[st.np++] = r.sCA(); st.pr[st.np++] = r.MgQ(); st.pr[st.np++] = r.Anf(); st.pr[st.np++] = r.byf(); }
        } catch (Throwable t) { /* not recorded */ }
        if (st.cur == null || st.cur.hasRect) return;
        try { final NSel s = st.cur; s.x = r.sCA(); s.y = r.MgQ(); s.w = r.BBg(); s.h = r.unz(); s.hasRect = true; } catch (Throwable t) { st.cur.hasRect = false; }
    }

    private static final class GridBody {
        static final java.lang.invoke.MethodHandle H;
        static {
            try {
                final Method m = zsx.class.getDeclaredMethod("sCA", ijY.class, double.class, double.class, Yk.class);
                m.setAccessible(true);
                H = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }

    /** Replaces the call that paints a grid editor's content: runs it, then (for the piano roll) lays the fading notes on top. */
    public static void gridBody(final zsx self, final ijY g, final double a, final double b, final Yk view) {
        try { GridBody.H.invokeExact(self, g, a, b, view); } catch (Throwable t) { sneaky(t); }
        final NState st = nCur;
        if (st == null || !st.inPass) return;
        st.inPass = false; nCur = null;
        try {
            final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
            final long vt = view.MgQ(), vb = view.byf();
            final boolean sameView = st.v1 == a && st.v2 == b && st.v3 == vt && st.v4 == vb;
            st.v1 = a; st.v2 = b; st.v3 = vt; st.v4 = vb;
            if (!st.last.isEmpty() && sameView && !mouseDown(System.nanoTime())) {
                for (final NSel s : st.last.values()) {
                    if (s.seen || !s.hasRect || st.covered(s)) continue; // a note painted over its old place was resized or moved, not deleted
                    final NGhost gh = new NGhost(); gh.x = s.x; gh.y = s.y; gh.w = s.w; gh.h = s.h; gh.argb = s.argb; gh.start = now;
                    if (st.ghosts.size() < 64) st.ghosts.add(gh);
                }
            }
            st.last.clear();
            for (final NSel s : st.next) st.last.put(s.note, s);
            boolean more = false;
            for (int i = st.ghosts.size() - 1; i >= 0; i--) {
                final NGhost gh = st.ghosts.get(i);
                final double left = 1.0 - (now - gh.start) / Prefs.hoverMs;
                if (left <= 0.0) { st.ghosts.remove(i); continue; }
                final int c = gh.argb != 0 ? gh.argb : 0xFFDDDDDD;
                fillRounded(g, gh.x, gh.y, gh.w, gh.h, new SZB(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, (float) (left * 0.85)));
                more = true;
            }
            if (more) hoverRepaint(self);
        } catch (Throwable t) { /* no fade this time */ }
    }

    // ---- MIDI note previews inside arranger clips (merged from "Bold MIDI Notes"): thickness, opacity, black/white ----
    /** The clip each note belongs to: the note painter is handed it, so no guessing by position. */
    private static final java.util.Map<Object, Integer> NBC = new java.util.WeakHashMap<>();
    private static Object nbObj, nbLastObj;
    private static int nbLastCol;
    private static void nbRemember(final Object clip, final int argb) {
        if (clip == null) return;
        final Integer o = NBC.put(clip, argb);
        if (o == null || o != argb) nbLastObj = null; // the clip changed colour: look it up afresh
    }
    public static void noteClipSeen(final brk self, final AGf clip) { nbObj = clip; }
    private static int slotNotes; // while a launcher clip paints: its colour, for the notes in it (0 = none is painting)
    private static int nbClipArgb() {
        if (slotNotes != 0) return slotNotes;
        final Object o = nbObj;
        if (o == null) return 0;
        if (o == nbLastObj) return nbLastCol;
        Integer v = NBC.get(o);
        if (v == null) { try { v = clipArgb((BVS) o); } catch (Throwable t) { v = 0; } NBC.put(o, v); }
        nbLastObj = o; nbLastCol = v;
        return v;
    }
    private static volatile int nbLight = -1;
    static int nbLightPct() { int v = nbLight; if (v < 0) nbLight = v = clipSetting("note_light_pct", 90, 100); return v; }
    static void setNbLight(final int p) { Prefs.colorsBack(Theme.CLIP); nbLight = Math.max(0, Math.min(100, p)); saveClipSetting("note_light_pct", nbLight); }
    private static volatile int nbDark = -1;
    static int nbDarkPct() { int v = nbDark; if (v < 0) nbDark = v = clipSetting("note_dark_pct", 50, 100); return v; }
    static void setNbDark(final int p) { Prefs.colorsBack(Theme.CLIP); nbDark = Math.max(0, Math.min(100, p)); saveClipSetting("note_dark_pct", nbDark); }
    private static volatile int nbThick = -1, nbFloor = -1, nbCeil = -1, nbCol = -1;
    static int nbThickness() { return Prefs.original ? 1 : nbThicknessSet(); }
    static int nbThicknessSet() { int v = nbThick; if (v < 1) nbThick = v = Math.max(1, clipSetting("note_thickness", 4, 12)); return v; }
    static void setNbThickness(final int t) { Prefs.colorsBack(Theme.CLIP); nbThick = Math.max(1, Math.min(12, t)); saveClipSetting("note_thickness", nbThick); }
    static int nbFloorPct() { return Prefs.plain(Theme.CLIP) ? 0 : nbFloorSet(); }
    static int nbFloorSet() { int v = nbFloor; if (v < 0) nbFloor = v = clipSetting("note_floor_pct", 80, 100); return v; }
    static int nbCeilPct() { int v = nbCeil; if (v < 0) nbCeil = v = clipSetting("note_ceiling_pct", 80, 100); return v; }
    static void setNbRange(final int lo, final int hi) { Prefs.colorsBack(Theme.CLIP); nbFloor = lo; nbCeil = hi; saveClipSetting("note_floor_pct", lo); saveClipSetting("note_ceiling_pct", hi); }
    static int nbColour() { return Prefs.plain(Theme.CLIP) ? 0 : nbColourSet(); }
    static int nbColourSet() { int v = nbCol; if (v < 0) nbCol = v = clipSetting("note_colour", 2, 4); return v; }
    static void setNbColour(final int m) { Prefs.colorsBack(Theme.CLIP); nbCol = Math.max(0, Math.min(4, m)); saveClipSetting("note_colour", nbCol); }

    /** Bitwig shades the dashes by velocity (alpha about 8..122 of 255); stretch that to the chosen range, and optionally force white or black. */
    private static int nbStyle(final int argb, final boolean opacity, final double x, final double y) {
        int out = argb;
        if (opacity) {
            final int lo = nbFloorPct();
            if (lo > 0) {
                final double floor = 255.0 * lo / 100.0;
                final double ceil = 255.0 * Math.max(lo, nbCeilPct()) / 100.0;
                final double t = Math.min(1.0, (argb >>> 24) / 122.0);
                out = ((int) Math.round(floor + t * (ceil - floor)) << 24) | (argb & 0xFFFFFF);
            }
        }
        final int m = nbColour();
        if (m == 4) {
            final int c = nbClipArgb();
            if (c == 0) return out;
            final double k = nbLightPct() / 100.0;
            final int r = (c >> 16) & 0xFF, gg = (c >> 8) & 0xFF, b = c & 0xFF;
            return (out & 0xFF000000) | ((int) Math.round(r + (255 - r) * k) << 16) | ((int) Math.round(gg + (255 - gg) * k) << 8) | (int) Math.round(b + (255 - b) * k);
        }
        if (m == 3) {
            final int c = nbClipArgb();
            if (c == 0) return out; // unknown clip: Bitwig's own colour
            final double k = 1.0 - nbDarkPct() / 100.0;
            return (out & 0xFF000000) | ((int) Math.round(((c >> 16) & 0xFF) * k) << 16) | ((int) Math.round(((c >> 8) & 0xFF) * k) << 8) | (int) Math.round((c & 0xFF) * k);
        }
        if (m == 1) out = (out & 0xFF000000) | 0xFFFFFF;
        else if (m == 2) out = out & 0xFF000000;
        return out;
    }

    private static void nbFill(final ijY g, final double x, final double y, final double w, final double h, final int argb) {
        double nh = h, ny = y;
        try {
            final int t = nbThickness();
            if (t > 1) {
                final double wanted = t * (double) g.beI(1L); // pixels -> drawing units
                if (wanted > h) { nh = wanted; ny = y - (wanted - h) / 2.0; }
            }
        } catch (Throwable e) { nh = h; ny = y; }
        g.beI(x, ny, w, nh, argb);
    }

    private static final String NB_PAINT = "beI(Lcom/bitwig/graphics/ijY;LtmE;LMts;LYCD;IDDDDDZZZZZLcom/bitwig/base/geom/DoubleRectangle;)V";
    @Hook(target = brk.class, method = NB_PAINT, at = At.REPLACE_CALL, callOwner = ijY.class, call = "beI(DDDDI)V", occurrence = 1, id = "thicker-notes-a")
    public static void thickNoteA(final ijY g, final double x, final double y, final double w, final double h, final int argb) { nbFill(g, x, y, w, h, nbStyle(argb, true, x, y)); }
    @Hook(target = bqS.class, method = NB_PAINT, at = At.REPLACE_CALL, callOwner = ijY.class, call = "beI(DDDDI)V", occurrence = 1, id = "thicker-notes-b")
    public static void thickNoteB(final ijY g, final double x, final double y, final double w, final double h, final int argb) { nbFill(g, x, y, w, h, nbStyle(argb, slotNotes != 0, x, y)); }

    // ---- Other clip painters (audio clips, ...): the delete fade only. Note clips (brB) do it in clipShade. ----
    private static final class AnyPaint {
        static final java.lang.invoke.MethodHandle H;
        static {
            try {
                final Method m = brp.class.getDeclaredMethod("beI", BVS.class, ijY.class, SZB.class, double.class, double.class, double.class,
                    double.class, double.class, double.class, double.class, double.class, double.class, double.class, double.class,
                    boolean.class, boolean.class, boolean.class, boolean.class, double.class, double.class, double.class);
                m.setAccessible(true);
                H = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            } catch (Throwable t) { throw new ExceptionInInitializerError(t); }
        }
    }
    @Hook(target = brp.class, method = "beI(Lcom/bitwig/graphics/ijY;LBVS;DDDZZDDDDDD)V", at = At.REPLACE_CALL, callOwner = brp.class,
          call = "beI(LBVS;Lcom/bitwig/graphics/ijY;LSZB;DDDDDDDDDDDZZZZDDD)V", occurrence = 1, id = "any-clip-paint")
    public static void anyClipPaint(final brp self, final BVS clip, final ijY g, final SZB col,
                                    final double d1, final double d2, final double d3, final double d4, final double d5, final double d6,
                                    final double d7, final double d8, final double d9, final double d10, final double d11,
                                    final boolean b1, final boolean b2, final boolean b3, final boolean b4,
                                    final double e1, final double e2, final double e3) {
        try {
            AnyPaint.H.invoke(self, clip, g, col, d1, d2, d3, d4, d5, d6, d7, d8, d9, d10, d11, b1, b2, b3, b4, e1, e2, e3);
        } catch (Throwable t) {
            return;
        }
        if (self instanceof brB) return; // note clips are handled in clipShade
        try {
            if (!delFadeOn()) return;
            final Object lane = painterWidget(self);
            if (lane == null) { return; }
            final DoubleRectangle rect = new DoubleRectangle(d10, d7, Math.max(1.0, d11 - d10), Math.max(1.0, d9));
            if (d9 < 8.0 || (d11 - d10) < 2.0) return; // thin summaries (a group's overview strip) are not clips
            final boolean tsa = timeSelActive();
            trackSelection(lane, clip, b3 || tsa, rect, !b3 && tsa, tsa);
        } catch (Throwable t) { /* no fade this time */ }
    }

    // A lane paints as: G, S, B (clips are drawn here), B. The second B entry is therefore the end of the lane's clips.
    @Hook(target = KSR.class, method = "Gef(Lcom/bitwig/graphics/ijY;DDLcom/bitwig/base/geom/Yk;)V", at = At.ENTRY, id = "pass-g")
    public static void passG(@This final dwF w, @Arg(0) final ijY g0) {
        try { hoverPassStart(w, g0); } catch (Throwable t) { /* the lane repaints at every move, as before */ }
        final java.lang.ref.WeakReference<?>[] act = ACTIVE;
        if (act.length != 0) for (final java.lang.ref.WeakReference<?> o : act) {
            if (o.get() == w) { final SelState st = SEL.get(w); if (st != null) {
                if (st.b > 0) st.calls = st.b;
                if (!st.chk && (!st.recs.isEmpty() || !st.ghosts.isEmpty())) { // a lane repaint that never reached its judging stage (a delete repaints only the dirty part, and that can be no stage at all): when it is over, ask for a whole one
                    st.chk = true;
                    final dwF lw = w;
                    bitwig.obf.drf.EO().runAsNextEvent(() -> {
                        st.chk = false;
                        try {
                            if (st.b < 2 && (!st.recs.isEmpty() || !st.ghosts.isEmpty())) {
                                final long nt = System.nanoTime();
                                if (nt - st.lastForce > 8_000_000L) {
                                    st.lastForce = nt;

                                    lw.OCx();
                                }
                            }
                        } catch (Throwable ignored) { /* the next paint judges */ }
                    });
                }
                if (!st.ghosts.isEmpty()) { // keep the fade going from the lane's own paint: a repaint that only reached part of the lane must not end the chain
                    final double nowG = (System.nanoTime() - HOVER_BASE) / 1.0e6;
                    boolean liveG = false;
                    for (int k = st.ghosts.size() - 1; k >= 0; k--) { if (1.0 - (nowG - st.ghosts.get(k).start) / Prefs.delMs <= 0.004) st.ghosts.remove(k); else liveG = true; }

                    if (liveG) hoverRepaint(w);
                }
                for (int k = 0; k < st.recs.size(); k++) { // a clean slate: only what this pass paints counts
                    final Rec r = st.recs.get(k);
                    if (r.seen && !r.hasPrev) { r.pl = r.l; r.pt = r.t; r.pw = r.w; r.ph = r.h; r.hasPrev = true; } // selected during the last pass: its place is known
                    r.seen = false;
                }
                st.np = 0; st.anchor = 0;
                st.b = 0; st.live = true;
            } return; }
        }
    }
    /** One of the lane's paint phases: the fade is drawn here too. */
    @Hook(target = KSR.class, method = "sCA(Lcom/bitwig/graphics/ijY;DDLcom/bitwig/base/geom/Yk;)V", at = At.ENTRY, id = "lane-fg")
    public static void laneFg(@This final dwF w, @Arg(0) final ijY g) { if (ACTIVE.length != 0) drawLaneGhosts(w, g); } // a second chance for the fade: whichever of the lane's paint phases is the one that reaches the screen shows it
    @Hook(target = KSR.class, method = "beI(Lcom/bitwig/graphics/ijY;DDLcom/bitwig/base/geom/Yk;ZZZ)V", at = At.ENTRY, id = "pass-b")
    public static void passB(@This final dwF w, @Arg(0) final ijY g) {
        final java.lang.ref.WeakReference<?>[] act = ACTIVE;
        if (act.length == 0) return;
        for (final java.lang.ref.WeakReference<?> o : act) {
            if (o.get() != w) continue;
            final SelState st = SEL.get(w);
            if (st == null) return;
            st.b++;
            if (st.b == 2) endPass(w, g);                       // judge what the lane painted
            if (st.b == 2 || (st.calls > 2 && st.b == st.calls)) drawLaneGhosts(w, g); // stage 2 as an instrument clip's fade always did, and the last stage too
            return;
        }
    }

    // ---- Track header hover: the header gradient deepens while the pointer is over it (same 150 ms fade, no polling) ----
    private static volatile int hdrHover = -1;
    static int hdrHoverPercentSet() { int v = hdrHover; if (v < 0) hdrHover = v = clipSetting("hdr_hover", 5, 50); return v; }
    static int hdrHoverPercentValue() { if (Prefs.original) return 0; return hdrHoverPercentSet(); }
    static void setHdrHoverPercent(final int pct) { Prefs.colorsBack(Theme.HEADER); hdrHover = Math.max(0, Math.min(50, pct)); saveClipSetting("hdr_hover", hdrHover); }
    private static final java.util.Map<Object, double[]> HDR = new java.util.WeakHashMap<>();
    /** [0] level when the last fade began, [1] target (0 or 1), [2] the mouse event that last found the pointer over it, [3] when the fade began (ms) */
    private static double[] hdrState(final Object header) {
        double[] hs = HDR.get(header);
        if (hs == null) { hs = new double[]{0, 0, -1, -1.0e9}; HDR.put(header, hs); }
        return hs;
    }
    private static double headerBoost(final dwF widget) {
        final double[] hs = hdrState(widget);
        final double now = (System.nanoTime() - HOVER_BASE) / 1.0e6;
        final double tgt = hs[2] >= 0 ? 1.0 : 0.0;
        if (hs[1] != tgt) { hs[0] = hs[0] + (hs[1] - hs[0]) * Math.min(1.0, (now - hs[3]) / Prefs.hoverMs); hs[1] = tgt; hs[3] = now; }
        final double p = Math.min(1.0, (now - hs[3]) / Prefs.hoverMs);
        if (p < 1.0) hoverRepaint(widget);
        return hs[0] + (hs[1] - hs[0]) * p;
    }

    /** Per-lane animation state (hover and mute fades). */
    private static double[] laneState(final Object lane) {
        double[] hv = LANES.get(lane);
        if (hv == null) { hv = new double[]{-1, -1, -1, -1, 0, -1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}; Known.add(lane); LANES.put(lane, hv); }
        return hv;
    }

    // Repaints asked for while painting or handling a change: each widget once, all in one event. (A lane full of fading clips asks once per clip.)
    private static final java.util.Set<dwF> REPAINT = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private static boolean repaintQueued;
    private static void hoverRepaint(final Object widget) {
        synchronized (REPAINT) {
            REPAINT.add((dwF) widget);
            if (repaintQueued) return;
            repaintQueued = true;
        }
        try { bitwig.obf.drf.EO().runAsNextEvent(TrackIconsMod::repaintNow); }
        catch (Throwable t) { synchronized (REPAINT) { repaintQueued = false; REPAINT.clear(); } }
    }
    private static void repaintNow() {
        final dwF[] all;
        synchronized (REPAINT) { all = REPAINT.toArray(new dwF[0]); REPAINT.clear(); repaintQueued = false; }
        for (final dwF w : all) try { w.OCx(); } catch (Throwable ignored) { /* no longer on screen */ }
    }
    private static volatile int hoverStyle = -1; // 0 = white glow, 1 = the clip gradient gets darker
    static int hoverStyleValue() { if (Prefs.flat) return 0; int v = hoverStyle; if (v < 0) hoverStyle = v = clipSetting("clip_hover_style", 1, 1); return v; }
    private static volatile int hoverPercent = -1; // 0..50, in steps of 5
    private static volatile float hoverAlpha;
    private static volatile SZB hoverWash;
    private static void applyHover(final int pct) { hoverPercent = pct; hoverAlpha = pct / 100f; hoverWash = new SZB(1f, 1f, 1f, pct / 100f); }
    static int hoverPercentSet() { if (hoverPercent < 0) applyHover(clipSetting("clip_hover", 4, 50)); return hoverPercent; }
    static void setHoverPercent(final int pct) { Prefs.colorsBack(Theme.CLIP); applyHover(Math.max(0, Math.min(50, pct))); saveClipSetting("clip_hover", hoverPercent); }
    private static final long HOVER_BASE = System.nanoTime();
    // Per clip lane: pointer x, y in the lane's own coordinates, and which mouse event (epoch) it came from.
    private static final java.util.Map<Object, double[]> LANES = new java.util.WeakHashMap<>();
    private static volatile int hoverEpoch;
    private static long lastQuery;
    private static Object hotLane;
    private static boolean checkQueued;
    /** Once the current round of hover questions is over: whatever was lit but is no longer under the pointer gets one repaint (to fade out). */
    // Lane state [12] to [15]: the area around the pointer (left, right, top, bottom) in which the same clips stay under it. Inside it the lane looks the same, so a mouse move needs no repaint.
    private static boolean sameSpot(final dwF lane, final double[] h, final double x, final double y) {
        final SelState st = SEL.isEmpty() ? null : SEL.get(lane);
        if (st != null && (!st.recs.isEmpty() || !st.ghosts.isEmpty())) return false; // clips are being watched for a delete: every repaint helps
        return x > h[12] && x < h[13] && y > h[14] && y < h[15];
    }
    /** A lane starts to paint: every clip in the painted area follows, so if the pointer is in it, what is around the pointer is found afresh. */
    private static void hoverPassStart(final dwF lane, final ijY g) {
        final double[] h = LANES.isEmpty() ? null : LANES.get(lane);
        if (h == null) return;
        final DoubleRectangle c = g.Heb();
        if (h[0] > c.sCA() && h[0] < c.Anf() && h[1] > c.MgQ() && h[1] < c.byf()) { h[12] = c.sCA(); h[13] = c.Anf(); h[14] = c.MgQ(); h[15] = c.byf(); }
    }
    /** A clip (or a piece of one) is painted: the area ends at its edges. */
    private static void hoverSeen(final double[] h, final DoubleRectangle r) {
        final double x = h[0], y = h[1], left = r.sCA(), right = left + r.BBg(), top = r.MgQ(), bottom = top + r.unz();
        if (right < x) h[12] = Math.max(h[12], right);
        else if (left > x) h[13] = Math.min(h[13], left);
        else if (bottom < y) h[14] = Math.max(h[14], bottom);
        else if (top > y) h[15] = Math.min(h[15], top);
        else { h[12] = Math.max(h[12], left); h[13] = Math.min(h[13], right); h[14] = Math.max(h[14], top); h[15] = Math.min(h[15], bottom); }
    }
    private static void queueHoverCheck() {
        if (checkQueued) return;
        checkQueued = true;
        bitwig.obf.drf.EO().runAsNextEvent(() -> {
            checkQueued = false;
            try {
                final Object l = hotLane;
                if (l != null) { final double[] h = LANES.get(l); if (h == null || h[2] != hoverEpoch) { if (h != null) h[2] = -1; hotLane = null; ((dwF) l).OCx(); } }
                final Object hh = hotHeader;
                if (hh != null && hdrState(hh)[2] != hoverEpoch) { hdrState(hh)[2] = -1; hotHeader = null; ((dwF) hh).OCx(); }
            } catch (Throwable ignored) { /* no fade-out this time */ }
        });
    }
    private static Object hotHeader;

    /** True when the right click was on a mixer channel rather than a track header. */
    static boolean menuInMixer(final Object clicked) {
        // Only cheap look-ups here (no reflection, nothing that can build widgets): is the clicked widget itself a known mixer box / cell / header?
        try {
            if (clicked != null) {
                if (!MIXER.isEmpty() && MIXER.containsKey(clicked)) return true;
                if (clicked instanceof dwF && CELL_KIND.get(clicked.getClass()) != 0) return true;
                if (!STRIPS.isEmpty() && STRIPS.containsKey(clicked)) return false;
            }
        } catch (Throwable ignored) { /* fall back to where the pointer was */ }
        return menuZone == 2;
    }

    private static void drawStrip(final dwF widget, final ijY graphics) {
        if (STRIPS.isEmpty() || !Known.has(widget)) return;
        try {
            final TrackTint tint = STRIPS.get(widget);
            if (tint == null) return;
            final long w = widget.rtK();
            final long h = widget.cBV();
            final SZB colour = tint.beI(widget);
            if (colour != null && !colour.iMb()) { // an uncoloured track keeps Bitwig's grey: no gradient or strip
                paintGradientAndStrip(tint, colour, graphics, w, h, hdrHoverPercentValue() > 0 ? headerBoost(widget) : 0.0);
            }
            if (!Prefs.plain(Theme.HEADER)) headerSymbol(widget, tint, graphics);
        } catch (Throwable t) {
            MOD.log("Could not paint the header strip", t);
        }
    }

    /** One gradient fill over a rectangle (instead of a fill per pixel row): the stops are spread evenly from top to bottom. */
    private static void fillGradient(final ijY g, final double x, final double y, final double w, final double h, final SZB... stops) {
        if (h <= 0 || w <= 0 || stops.length < 2) return;
        fillWith(g, g.sCA(0.0, y, 0.0, y + h), x, y, w, h, stops);
    }
    /** The same, spread from left to right. */
    private static void fillAcross(final ijY g, final double x, final double y, final double w, final double h, final SZB... stops) {
        if (h <= 0 || w <= 0 || stops.length < 2) return;
        fillWith(g, g.sCA(x, 0.0, x + w, 0.0), x, y, w, h, stops);
    }
    private static void fillWith(final ijY g, final ofb grad, final double x, final double y, final double w, final double h, final SZB... stops) {
        for (int i = 0; i < stops.length; i++) grad.beI((double) i / (stops.length - 1), stops[i]);
        g.beI(grad);
        g.Gef(x, y, w, h);
        g.scr();
        try {
            Dispose.H.invoke(grad);
        } catch (Throwable t) {
            // Bitwig releases the paint later
        }
    }

    private static void paintGradientAndStrip(final TrackTint tint, final SZB colour, final ijY graphics, final long w, final long h, final double boost) {
        // Gradient: the header colour shifts to a darker, more saturated version of itself (not black).
        if (Prefs.flat && boost > 0.0) fillShade(graphics, 0.0, 0.0, (double) w, (double) h, new SZB(1f, 1f, 1f, (float) (boost * hdrHover / 100.0))); // no gradient to deepen: a light wash instead
        final int fade = boost > 0.0 && !Prefs.flat ? Math.min(60, TrackTint.fadePercent() + (int) Math.round(boost * 2.0 * hdrHover)) : TrackTint.fadePercent();
        if (fade > 0 && h > 0) {
            final long ys = h * TrackTint.fadeStartPercent() / 100L;
            final long span = h - ys;
            // One gradient fill: a handful of stops follow the header's darker, richer colour curve.
            final boolean flip = TrackTint.fadeDirection() == 1; // darkest at the top: the same gradient flipped, the plain part at the bottom
            final SZB[] stops = span > 2 ? tint.stops(fade, flip) : null;
            if (stops != null) {
                if (flip) fillGradient(graphics, 0.0, 0.0, w, span, stops);
                else fillGradient(graphics, 0.0, ys + 1, w, span - 1, stops);
            }
        }
        final int keep = TrackTint.stripPercent();
        if (keep >= 100) return; // strip switched off
        // The strip is its own gradient: darkest at the very top, fading into the header's own colour at its bottom edge.
        // Each step is a darker, richer version of the picked colour (never black at low opacity).
        final long stripH = Math.min(TrackTint.stripHeightPx(), h);
        final float amount = 1f - keep / 100f;
        final long startY = stripH * TrackTint.stripFadeStartPercent() / 100L;
        final boolean darkAtBottom = TrackTint.stripDirection() == 1; // the strip stays at the top; only its shading flips
        if (startY > 0) { // the solid, darkest part of the strip (at the top, or at the bottom of the strip when flipped)
            final SZB solid = tint.stripShade(1f, amount);
            graphics.sCA(solid != null ? solid : colour);
            graphics.beI(0L, darkAtBottom ? stripH - startY : 0L, w, startY);
            graphics.scr();
        }
        final long span = stripH - startY;
        final SZB dark = tint.stripShade(1f, amount), light = tint.stripShade(0f, amount);
        if (span > 0) { // the fade: one gradient fill
            final SZB d = dark != null ? dark : colour, l = light != null ? light : colour;
            if (darkAtBottom) fillGradient(graphics, 0.0, 0.0, w, span, l, d);
            else fillGradient(graphics, 0.0, startY, w, span, d, l);
        }
    }
}
