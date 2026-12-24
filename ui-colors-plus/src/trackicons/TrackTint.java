package trackicons;

import bitwig.obf.PiT; // a track
import com.bitwig.flt.document.core.master.wDt; // a group of tracks (the project itself is the outermost one)
import bitwig.obf.NVD; // a listener
import bitwig.obf.SZB; // a colour
import bitwig.obf.dwF; // a widget
import bitwig.obf.egG; // a background style: Bitwig asks it for a colour each time it paints
import bml.api.Bml;

import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A background style for a track header: a darkened copy of the track's own colour. Bitwig asks
 * for the colour every time it paints, so a colour change shows up straight away. Tracks with
 * no colour of their own get a fully transparent style, so their header stays Bitwig's grey.
 */
final class TrackTint extends egG {
    private static final Bml.Mod MOD = Bml.mod("ui-colors-plus");
    private static final Pattern COLOR = Pattern.compile(
        "red=([0-9.Ee-]+),green=([0-9.Ee-]+),blue=([0-9.Ee-]+),alpha=([0-9.Ee-]+)");
    private static final SZB NONE = new SZB(0f, 0f, 0f, 0f);

    /**
     * Header colour strength, in percent (10 to 100). 100 = exactly the colour the user picked; lower values
     * move the header toward Bitwig's grey and mute the colour. Per step: {saturation, mix}. Saturation:
     * 0 = fully grey, 1 = the track's full colour. Mix: how far the header moves from Bitwig's grey toward
     * that colour (0 = no tint, 1 = the colour itself). 40% is the old "original" look, 70% the old "vivid" default.
     */
    static final float[] SATURATION = {0.25f, 0.35f, 0.45f, 0.55f, 0.65f, 0.75f, 0.85f, 0.90f, 0.95f, 1.0f};
    /** The strength of the header colour (the theme's, unless the headers have their own). */
    static int tintPercent() { return Theme.eff(Theme.HEADER, Theme.S); }

    /** The grey the tint is blended into (about Bitwig's own header grey). */
    static final float BASE = 0.27f;

    private java.lang.ref.WeakReference<Object> track; // weak: a tint in one of our maps must not keep a closed project in memory
    private boolean colourFound;
    private SZB cached = NONE;
    private int cachedGen = -1;
    private int cachedReg = -1;
    private int syncedReg = -1;
    private int laneRegSeen = -1;

    /** Bumped when a track colour or a strength setting changes: cached colours are made again only then (no timers). */
    static volatile int GEN;
    /** Bumped when a new widget or track is registered: a failed search is repeated only after this has moved. */
    static volatile int REG;
    /** Something new was registered: mixer widgets whose track was not found yet get another look. */
    static void bumpReg() { REG++; TrackIconsMod.retryFailedMixer(); }

    /** The header this tint colours, shared by every replacement tint made for it (weak: never keeps a header alive). */
    private static final class Link {
        java.lang.ref.WeakReference<dwF> header;
        TrackTint latest;
        boolean listening;
        java.lang.ref.WeakReference<Object> laneWidget;
        boolean laneDirty = true;
        final java.util.WeakHashMap<Object, Object> applied = new java.util.WeakHashMap<>();
    }

    private Link link = new Link();

    /** 1 for the track header itself; below 1 for the (darker) automation lane under it. */
    private final float darken;

    TrackTint(final Object track) {
        this(track, 1f);
    }

    /** The track this tint belongs to (used by the middle-click plugin-window action). */
    Object trackObject() { return track == null ? null : track.get(); }

    /** Set for the dark band at the top of a header: its darkness is the "strip" setting, read at every paint. */
    private boolean strip;

    /** A tint for the dark band painted over the top of a header (see TrackIconsMod). */
    static TrackTint forStrip(final Object track) {
        final TrackTint t = new TrackTint(track, 0.99f); // not 1: 1 marks a real header tint
        t.strip = true;
        return t;
    }

    private static volatile int stripPercent = -1;

    /** How much of the header's brightness the strip keeps: 100 = strip off, 60 = default, lower = darker. */
    static int stripPercent() {
        int v = stripPercent;
        if (v < 0) {
            try {
                v = Integer.parseInt(MOD.settings().get("strip_off", "100").trim());
            } catch (Throwable t) {
                v = 100;
            }
            stripPercent = v = Math.max(10, Math.min(100, v));
        }
        return v;
    }

    /** How much darker the far end of a header gets, in percent (0 = no gradient). */
    static int fadePercent() { return Theme.eff(Theme.HEADER, Theme.G); }

    private static volatile int stripHeight = -1;

    /** Height of the dark strip along the top of a header, in pixels (20 to 30). */
    static int stripHeightPx() {
        int v = stripHeight;
        if (v < 0) {
            try {
                v = Integer.parseInt(MOD.settings().get("strip_height", "21").trim());
            } catch (Throwable t) {
                v = 20;
            }
            stripHeight = v = Math.max(20, Math.min(30, v));
        }
        return v;
    }

    private static volatile int stripDirection = -1;

    /** 0 = darkest at the top of the strip, fading downward; 1 = darkest at the bottom of the strip, fading upward (the strip itself stays at the top). */
    static int stripDirection() {
        int v = stripDirection;
        if (v < 0) {
            try {
                v = Integer.parseInt(MOD.settings().get("strip_direction", "1").trim());
            } catch (Throwable t) {
                v = 0;
            }
            stripDirection = v = v == 1 ? 1 : 0;
        }
        return v;
    }

    private static volatile int stripFadeStart = -1;

    /** Where the strip's own gradient begins, as a percent of the strip's height from the top (above it the strip is solid and darkest). */
    static int stripFadeStartPercent() {
        if (Prefs.flat) return 100; // one solid strip
        int v = stripFadeStart;
        if (v < 0) {
            try {
                v = Integer.parseInt(MOD.settings().get("strip_gradient_start", "10").trim());
            } catch (Throwable t) {
                v = 0;
            }
            stripFadeStart = v = Math.max(0, Math.min(90, v));
        }
        return v;
    }

    /** Where the gradient begins, as a percent of the header's height. */
    static int fadeStartPercent() { return Theme.eff(Theme.HEADER, Theme.P); }

    /** 0 = the header gradient is darkest at the bottom, 1 = darkest at the top. */
    static int fadeDirection() { return Theme.eff(Theme.HEADER, Theme.D); }

    /** True for an automation lane's tint: it finds its track's header (and so its track) when first painted. */
    private final boolean lane;

    TrackTint(final Object track, final float darken) {
        this(track, darken, false);
    }

    TrackTint(final Object track, final float darken, final boolean lane) {
        super();
        this.track = track == null ? null : new java.lang.ref.WeakReference<>(track);
        this.darken = darken;
        this.lane = lane;
    }

    // ---- Muted tracks: which header (and so which track) a clip lane belongs to, and whether that track is muted ----
    private static final java.util.Map<Object, TrackTint> LANE_HEADER = new java.util.WeakHashMap<>();

    private static final java.util.Map<Object, java.lang.ref.WeakReference<Object>> TRACK_OF = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()); // weak both ways: a track is a key too, and must not be kept after its project is closed
    private static Object trackOf(final Object o) { final java.lang.ref.WeakReference<Object> r = TRACK_OF.get(o); return r == null ? null : r.get(); }
    private static final java.util.Set<Object> LANE_TRIED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static int laneRetries;

    private static final java.util.Map<Object, Object[]> MIXER_TRACK = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Map<Object, Integer> MIXER_TRIED = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** The raw track colour behind a mixer channel widget: finds the track object among the fields around it. */
    static Integer mixerColour(final Object widget) {
        final Object[] known = MIXER_TRACK.get(widget);
        if (known != null) {
            final int gen = GEN;
            if ((Integer) known[1] == gen) return (Integer) known[2]; // no colour change since: nothing to read
            final Integer fresh = readTrackColour(weakly(known[0]));
            if (fresh != null) { MIXER_TRACK.put(widget, new Object[] { known[0], gen, fresh }); return fresh; }
        }
        final int reg = REG;
        final Integer tried = MIXER_TRIED.get(widget);
        if (tried != null && tried == reg) return null; // a failed search is repeated only once something new has been registered
        MIXER_TRIED.put(widget, reg);
        try {
            final java.util.List<Object> roots = new java.util.ArrayList<>();
            Object up = widget;
            for (int i = 0; i < 7 && up != null; i++) { // only the channel's own name box and wrappers, never the big containers that hold every channel
                if (up instanceof dwF dw && (dw.rtK() > 330 || dw.cBV() > 60)) break;
                roots.add(up);
                up = WidgetTree.parentOf(up);
            }
            collectBelow(widget, 0, roots);
            Object hit = null;
            Object direct = null; // a track object found without any arranger header (a project just loaded into the mixer view)
            final java.util.Set<Object> done = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            java.util.List<Object> level = new java.util.ArrayList<>(roots);
            for (int depth = 0; depth < 3 && hit == null && direct == null; depth++) {
                final java.util.List<Object> next = new java.util.ArrayList<>();
                for (final Object o : level) {
                    if (!done.add(o)) continue;
                    for (Class<?> c = o.getClass(); c != null && c != Object.class && hit == null && direct == null; c = c.getSuperclass()) {
                        for (final java.lang.reflect.Field f : c.getDeclaredFields()) {
                            if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                            try {
                                f.setAccessible(true);
                                final Object v = f.get(o);
                                if (v == null) continue;
                                hit = trackOf(v);
                                if (hit != null) break;
                                if (isTrackObject(v)) { direct = v; break; }
                                final String n = v.getClass().getName();
                                if (!n.startsWith("java.") && !(v instanceof Enum) && next.size() < 400) next.add(v);
                            } catch (Throwable ignored) { }
                        }
                    }
                    if (hit != null || direct != null) break;
                }
                level = next;
            }
            if (hit == null && direct != null) { // the track itself, straight from the channel's fields
                final Integer dc = readTrackColour(direct);
                if (dc == null) return null;

                listenMixerColour(direct);
                MIXER_TRACK.put(widget, new Object[] { new java.lang.ref.WeakReference<>(direct), GEN, dc });
                return dc;
            }
            if (hit == null) return null;
            final Integer argb = readTrackColour(hit);
            if (argb == null) return null;

            listenMixerColour(hit);
            MIXER_TRACK.put(widget, new Object[] { new java.lang.ref.WeakReference<>(hit), GEN, argb });
            return argb;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Bitwig's track class (PiT, as logged by "track object class"): matched by name so no obfuscated import is needed. */
    private static boolean isTrackObject(final Object v) {
        for (Class<?> c = v.getClass(); c != null && c != Object.class; c = c.getSuperclass()) if (c.getName().equals("PiT")) return true;
        return false;
    }

    private static final java.util.Set<Object> COLOUR_LISTENED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Listens (once per track) for its colour changing, so every cached colour is made again at the next paint. */
    private static void listenMixerColour(final Object track) {
        synchronized (COLOUR_LISTENED) { if (!COLOUR_LISTENED.add(track)) return; }
        try {
            final Object p = colourProperty(track);
            if (p != null) p.getClass().getMethod("addListener", NVD.class).invoke(p, (NVD) event -> { GEN++; TrackIconsMod.repaintMixerSoon(); TrackIconsMod.repaintDevices(); TrackIconsMod.repaintPads(); });
        } catch (Throwable t) {
            MOD.log("Could not listen for a mixer colour change", t);
        }
    }

    /** The track's display colour as 0xAARRGGBB, or null. */
    private static final java.util.Map<Object, java.lang.ref.WeakReference<Object>> COLOUR_OF = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    /** The object a map entry points to (weakly), or null once it is gone. */
    private static Object weakly(final Object ref) { return ((java.lang.ref.WeakReference<?>) ref).get(); }
    /** The track's colour property: its text is always the present colour. Looked for once per track. */
    private static Object colourProperty(final Object track) {
        if (track == null) return null;
        final java.lang.ref.WeakReference<Object> r = COLOUR_OF.get(track);
        Object p = r == null ? null : r.get();
        if (p == null) {
            p = TrackIconStore.findProperty(track, "display_color");
            if (p != null) COLOUR_OF.put(track, new java.lang.ref.WeakReference<>(p));
        }
        return p;
    }

    private static Integer readTrackColour(final Object track) {
        try {
            final Object prop = colourProperty(track);
            if (prop == null) return null;
            final Matcher m = COLOR.matcher(String.valueOf(prop));
            if (!m.find()) return null;
            final float r = Float.parseFloat(m.group(1)), g = Float.parseFloat(m.group(2)), b = Float.parseFloat(m.group(3));
            return 0xFF000000 | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
        } catch (Throwable t) {
            return null;
        }
    }

    private static final java.util.Map<Object, Object[]> TARGET = new java.util.WeakHashMap<>(); // an input or output that can be chosen -> { its track (weak), GEN it was read at, colour }
    /** The colour of the track an input or output belongs to, or null when it is no track's. Looked up once per choice, then read again only after a colour change. */
    static Integer targetColour(final Object target) {
        if (target == null) return null;
        final Object[] known = TARGET.get(target);
        if (known != null && (Integer) known[1] == GEN) return (Integer) known[2];
        Object track = known == null || known[0] == null ? null : weakly(known[0]);
        if (track == null) {
            track = target instanceof bitwig.obf.BMm device ? device.XnJ() // into a device: this one is kept by the sending track, and knows the track it leads to
                  : target instanceof com.bitwig.ramona.core.IqI item ? item.BBg(PiT.class) : null; // the same question Bitwig's menu asks for its coloured squares
            if (track != null) listenMixerColour(track);
        }
        final Integer colour = track == null ? null : readTrackColour(track);
        TARGET.put(target, new Object[] { track == null ? null : new java.lang.ref.WeakReference<>(track), GEN, colour });
        return colour;
    }

    private static void collectBelow(final Object w, final int depth, final java.util.List<Object> out) {
        if (depth > 3 || out.size() > 60) return;
        for (final Object ch : WidgetTree.children(w)) { out.add(ch); collectBelow(ch, depth + 1, out); }
    }

    /** The track behind a clip timeline widget: found once by reading its fields (no method calls) for a lane widget we tinted. */
    private static TrackTint headerFor(final Object ksr) {
        TrackTint h = LANE_HEADER.get(ksr);
        if (h != null || !LANE_TRIED.add(ksr)) return h;
        try {
            final java.util.List<Object> level = new java.util.ArrayList<>();
            level.add(ksr);
            for (int depth = 0; depth < 5 && h == null; depth++) {
                final java.util.List<Object> next = new java.util.ArrayList<>();
                for (final Object o : level) {
                    for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                        for (final java.lang.reflect.Field f : c.getDeclaredFields()) {
                            if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                            try {
                                f.setAccessible(true);
                                final Object v = f.get(o);
                                if (v == null || v == ksr) continue;
                                final Object t = trackOf(v);
                                if (t != null) { h = new TrackTint(t, 0.70f); break; }
                                final String n = v.getClass().getName();
                                if (!n.startsWith("java.") && !(v instanceof Enum) && next.size() < 300) next.add(v);
                            } catch (Throwable ignored) { }
                        }
                        if (h != null) break;
                    }
                    if (h != null) break;
                }
                level.clear();
                level.addAll(next);
            }
        } catch (Throwable t) { }
        if (h != null) {
            LANE_HEADER.put(ksr, h);
            final Object of = h.trackObject();
            final TrackTint c0 = new TrackTint(of, 0.70f); c0.clear = true; TrackIconsMod.applyTint(ksr, c0); // lane background shade for a muted track
            if (of != null) TIMELINES.computeIfAbsent(of, k -> new java.util.ArrayList<>()).add(new java.lang.ref.WeakReference<>(ksr));
        } else if (laneRetries++ < 3) {
            LANE_TRIED.remove(ksr); // look again next time (lanes may not be tinted yet)
        }
        return h;
    }

    boolean clear; // a do-nothing style: only set on a clip timeline to make Bitwig repaint it
    private static final SZB CLEAR = new SZB(0f, 0f, 0f, 0f);
    private static final SZB MUTE_SHADE = new SZB(0f, 0f, 0f, 0.40f);
    private static final java.util.Map<Object, java.util.List<java.lang.ref.WeakReference<Object>>> TIMELINES = new java.util.WeakHashMap<>();

    /** Mute changed: nudge the clip timelines of this track so they repaint (and so draw, or stop drawing, the grey). */
    static void repaintClips(final Object track) {
        try {
            final java.util.List<java.lang.ref.WeakReference<Object>> l = TIMELINES.get(track);
            if (l == null) return;
            l.removeIf(r -> r.get() == null);
            for (final java.lang.ref.WeakReference<Object> r : l) {
                final Object k = r.get();
                if (k == null) continue;
                final TrackTint c = new TrackTint(track, 0.70f);
                c.clear = true;
                final boolean ok = TrackIconsMod.applyTint(k, c);
            }
        } catch (Throwable t) { }
    }

    /** Is the track this arranger lane widget belongs to muted (by itself or by another track's solo)? Cheap to ask on every clip paint. */
    static boolean laneMuted(final Object widget) {
        try {
            final TrackTint header = headerFor(widget);
            if (header == null) return false;
            return mutedOf(header);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Should this header's track look muted? */
    static boolean mutedOf(final TrackTint header) { return dark(header.trackObject()); }

    /** The mute control of this track while its own M is pressed, or null (also when only a group's M or another track's S silences it). */
    static Object pressedMute(final Object track) {
        try {
            final PiT own = channel(track);
            if (own == null) return null;
            final bitwig.obf.yr2 mute = own.pEy().Bqk();
            return mute.GwM().getBoolValue() ? mute : null;
        } catch (Throwable t) { return null; }
    }
    static Object mixerPressedMute(final Object widget) {
        final Object[] known = MIXER_TRACK.get(widget);
        return known == null ? null : pressedMute(weakly(known[0]));
    }

    /** Is the track behind this mixer widget muted (by itself or by another track's solo)? False when the widget's track isn't known yet. */
    static boolean mixerMuted(final Object widget) {
        final Object[] known = MIXER_TRACK.get(widget);
        return known != null && dark(weakly(known[0]));
    }

    /**
     * Should this track look muted? It does when it is silenced by its own M or by another track's S, and when a group
     * around it has its M pressed (Bitwig itself only marks the group). The group whose M is pressed stays bright, so
     * it is clear where the mute is; groups inside it darken like any other track.
     */
    static boolean dark(final Object track) {
        try {
            final PiT own = channel(track);
            if (own == null) return false;
            final wDt group = groupOf(own);
            listen(own);
            if (group != null ? own.pEy().QDQ() : own.pEy().JrT()) return true; // QDQ: silenced by a solo elsewhere; JrT: silenced for either reason
            Object at = group != null ? group : own;
            for (int depth = 0; depth < 32; depth++) {
                final wDt around = around(at);
                if (around == null) return false;
                final PiT c = around.smz();
                if (c != null) {
                    listen(c);
                    if (c.pEy().JrT() && !c.pEy().QDQ()) return true;
                }
                at = around;
            }
        } catch (Throwable t) { /* not known: leave it bright */ }
        return false;
    }

    /** Are the devices on this track silent? As above, but a group's own devices go with its M too. */
    static boolean devicesDark(final Object track) {
        try {
            final PiT own = channel(track);
            return dark(track) || (own != null && own.pEy().JrT());
        } catch (Throwable t) { return false; }
    }

    /** The channel (with the M and S) of a track; a group keeps its own in a track inside it. */
    private static PiT channel(final Object track) { return track instanceof PiT p ? p : track instanceof wDt g ? g.smz() : null; }
    /** The group this channel is the own channel of, or null for an ordinary track (the project's master included). */
    private static wDt groupOf(final PiT channel) { final wDt g = around(channel); return g != null && g.smz() == channel ? g : null; }
    /** The nearest group around a track or group, or null when only the project is. */
    private static wDt around(final Object node) {
        final Object g = node instanceof PiT p ? p.BBg(wDt.class) : ((wDt) node).BBg(wDt.class);
        return g instanceof wDt w && w.BBg(wDt.class) != null ? w : null; // nothing around it: that is the project
    }

    private static final java.util.Set<Object> MUTE_LISTENED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static final NVD MUTE_CHANGED = event -> TrackIconsMod.muteSoon();
    private static void listen(final PiT channel) {
        synchronized (MUTE_LISTENED) { if (!MUTE_LISTENED.add(channel)) return; }
        channel.pEy().Heb(MUTE_CHANGED);
        channel.pEy().scr(MUTE_CHANGED);
    }

    /** Every clip lane repaints. */
    static void repaintAllClips() { for (final Object t : TIMELINES.keySet().toArray()) if (t != null) repaintClips(t); }

    /** The track behind a lane: found by looking for the header tint beside the lane in the widget tree. */
    private Object trackFor(final dwF widget) {
        Object path = widget;
        for (int up = 0; up < 10 && path != null; up++) {
            final Object parent = WidgetTree.parentOf(path);
            if (parent == null) return null;
            for (final Object sibling : WidgetTree.children(parent)) {
                if (sibling == path) continue;
                final TrackTint header = headerTintBelow(sibling, 5);
                if (header != null) return header.trackObject();
            }
            path = parent;
        }
        return null;
    }

    private static TrackTint headerTintBelow(final Object w, final int depth) {
        if (TrackIconStore.call(w, "lcJ") instanceof TrackTint t && t.darken == 1f && !t.lane) return t;
        if (depth <= 0) return null;
        for (final Object ch : WidgetTree.children(w)) {
            final TrackTint t = headerTintBelow(ch, depth - 1);
            if (t != null) return t;
        }
        return null;
    }

    /** The name of Bitwig's automation lane header widget (6.1.7). */
    private static final String LANE_CLASS = "bup";
    private static final Object NO_STYLE = new Object();


    /** Lane widgets that must paint our colour whatever style Bitwig gives them (see TrackIconsMod's paint hooks). */
    private static final java.util.Map<Object, TrackTint> PAINT = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** The colour a widget paints with: ours for a registered lane widget, otherwise Bitwig's own style, untouched. */
    static SZB paintColour(final egG style, final dwF widget) {
        if (TrackIconsMod.Known.has(widget)) {
            final TrackTint t = PAINT.get(widget);
            if (t != null) {
                final SZB c = t.beI(widget);
                if (c != NONE) return c;
            }
        }
        return style.beI(widget);
    }

    /** Called when Bitwig builds a lane's widgets: registers the new, styled ones so they paint our colour from the first frame. */
    static void registerBuilt(final Object root) {
        try {
            if (root == null) return;
            bumpReg();
            TrackIconsMod.Known.add(root); PAINT.put(root, new TrackTint(null, 0.70f, true));
            final java.util.List<Object> styled = new java.util.ArrayList<>();
            WidgetTree.collectStyled(root, 10, styled);
            for (final Object w : styled) { TrackIconsMod.Known.add(w); PAINT.put(w, new TrackTint(null, 0.70f, true)); }
        } catch (Throwable t) { }
    }

    private void syncLane(final dwF header) {
        synchronized (link) { syncLaneLocked(header); }
    }

    private void syncLaneLocked(final dwF header) {
        try {
            if (link.laneDirty) { link.applied.clear(); link.laneDirty = false; }
            Object path = header;
            for (int up = 0; up < 6 && path != null; up++) {
                final Object parent = WidgetTree.parentOf(path);
                if (parent == null) return;
                final java.util.List<Object> lanes = new java.util.ArrayList<>();
                for (final Object sibling : WidgetTree.children(parent)) {
                    if (sibling != path) WidgetTree.findAllBelow(sibling, LANE_CLASS, 3, lanes);
                }
                if (!lanes.isEmpty()) {
                    for (final Object lane : lanes) tintLane(lane);
                    return;
                }
                path = parent;
            }
        } catch (Throwable t) {
            MOD.log("Lane search failed", t);
        }
    }

    private void tintLane(final Object lane) {
        final Object track = trackObject();
        final Object body = WidgetTree.findBelow(lane, "bwi", 10);
        final Object bus = WidgetTree.findBelow(lane, "bus", 4);
        final java.util.List<Object> kids = bus == null ? java.util.List.of() : WidgetTree.children(bus);
        final Object row = kids.isEmpty() ? null : kids.get(0);
        // Lanes of other kinds (mute, sends...) have no "bwi": tint every widget in them that carries a background style.
        final java.util.List<Object> targets = new java.util.ArrayList<>();
        if (body != null) targets.add(body);
        WidgetTree.collectStyled(lane, 10, targets); // the lane's own outer styles too (a selected lane may paint with one)
        if (row != null) targets.add(row);
        for (final Object w : new java.util.LinkedHashSet<>(targets)) {
            final Object styleNow = TrackIconStore.call(w, "lcJ");
            final Object seen = link.applied.get(w);
            if (seen != null && seen == (styleNow == null ? NO_STYLE : styleNow)) continue; // still as we left it
            final TrackTint laneTint = new TrackTint(track, 0.70f);
            laneTint.link = link; // so a lane repaint (a click, say) can re-check the whole lane
            TrackIconsMod.applyTint(w, laneTint);
            final Object after = TrackIconStore.call(w, "lcJ");
            link.applied.put(w, after == null ? NO_STYLE : after);
            TrackIconsMod.Known.add(w); PAINT.put(w, laneTint);
            if (track != null) TRACK_OF.put(w, new java.lang.ref.WeakReference<>(track));
            bumpReg(); // a lane widget was newly tinted
        }
        if (track != null) {
            final java.lang.ref.WeakReference<Object> own = new java.lang.ref.WeakReference<>(track);
            if (TRACK_OF.put(lane, own) == null) bumpReg();
            if (TRACK_OF.put(track, own) == null) bumpReg();

            if (body != null) TRACK_OF.put(body, own);
            if (bus != null) TRACK_OF.put(bus, own);
        }
        if (track != null) { // the clip timelines in this lane belong to this track (looked up again when a clip asks about mute)
            final java.util.List<Object> timelines = new java.util.ArrayList<>();
            WidgetTree.findAllBelow(lane, "com.bitwig.flt.widget.core.timeline.KSR", 14, timelines);
            if (!timelines.isEmpty()) {
                final TrackTint ref = new TrackTint(track, 0.70f);
                ref.link = link;
                for (final Object k : timelines) LANE_HEADER.put(k, ref);
            }
        }
    }

    /** Remembers the header this tint is on, so a colour change can give it a fresh tint (which makes Bitwig repaint it). */
    void attachTo(final dwF header) {
        link.header = new java.lang.ref.WeakReference<>(header);
        link.latest = this;
    }

    /** Listens (once) for the track colour changing. */
    private void listenForColourChange() {
        if (link.listening) return;
        final Object prop = colourProperty(trackObject());
        if (prop == null) return;
        link.listening = true;
        try {
            prop.getClass().getMethod("addListener", NVD.class).invoke(prop, (NVD) event -> colourChanged());
        } catch (Throwable t) {
            MOD.log("Could not listen for colour changes", t);
        }
    }

    void colourChanged() {
        GEN++;
        try {
            final dwF header = link.header == null ? null : link.header.get();
            if (header == null) return;
            final TrackTint fresh = new TrackTint(trackObject());
            fresh.link = link;
            link.laneDirty = true;
            fresh.colourFound = colourFound;
            if (TrackIconsMod.applyTint(header, fresh)) link.latest = fresh;
        } catch (Throwable t) {
            MOD.log("Could not refresh the header colour", t);
        }
    }

    private int laneTries;
    private long laneTryMs;

    @Override
    public SZB beI(final dwF widget) {
        if (!clear && Prefs.plain(Theme.HEADER)) return NONE; // Bitwig's own background
        if (clear) return TrackIconsMod.muteDullOn() && laneMuted(widget) ? MUTE_SHADE : CLEAR;
        if (lane && trackObject() == null) {
            final int reg = REG;
            if (reg == laneRegSeen) return NONE; // tried already; try again only when something new has been registered
            final long nowMs = System.currentTimeMillis();
            if (laneTries >= 2 || nowMs - laneTryMs < 500L) return NONE; // the search is slow: one try, one retry, then give up
            laneTries++; laneTryMs = nowMs;
            laneRegSeen = reg;
            Object found = null;
            try { found = trackFor(widget); } catch (Throwable ex) { /* none */ }
            if (found == null) return NONE;
            track = new java.lang.ref.WeakReference<>(found);
        }
        final int gen = GEN;
        if (cachedGen != gen || (!colourFound && cachedReg != REG)) {
            cachedGen = gen;
            cachedReg = REG;
            try { cached = compute(); } catch (Throwable t) { cached = NONE; }
            if (darken == 1f) listenForColourChange();
        }
        if (darken == 1f && syncedReg != REG) {
            syncedReg = REG; // set first: the sync's own registrations must not trigger it again
            syncLane(widget);
            syncedReg = REG;
        }
        return cached;
    }

    private static float blend(final float muted) {
        final float mix = tintPercent() / 100f;
        return BASE * (1f - mix) + muted * mix;
    }

    private SZB compute() {
        final Object prop = colourProperty(trackObject());
        colourFound = prop != null;
        if (prop == null) return NONE;
        final Matcher m = COLOR.matcher(String.valueOf(prop));
        if (!m.find()) return NONE;
        final float r = Float.parseFloat(m.group(1)), g = Float.parseFloat(m.group(2)), b = Float.parseFloat(m.group(3));
        final float a = Float.parseFloat(m.group(4));
        if (a < 0.5f) return NONE; // a track with no colour at all: leave Bitwig's header alone (grey, dark and white tracks do get the tint and gradients)
        final float sat = SATURATION[tintPercent() / 10 - 1];
        final float luma = 0.2126f * r + 0.7152f * g + 0.0722f * b;
        final float dk = strip ? stripPercent() / 100f : darken;
        final float br = blend(luma + (r - luma) * sat), bg = blend(luma + (g - luma) * sat), bb = blend(luma + (b - luma) * sat);
        final float[] c = rgb = Theme.bright(new float[] {br, bg, bb}, Theme.eff(Theme.HEADER, Theme.B));
        return new SZB(c[0] * dk, c[1] * dk, c[2] * dk, 1f);
    }

    /** The header's own colour (before any strip darkening), set by compute(). */
    private volatile float[] rgb;

    /**
     * The colour rule of the arranger clip's top strip: the colour is blended toward its own darker, richer version
     * (never black laid over it). t is 0..1 along the gradient, amount 0..1 is the darkness at t = 1.
     */
    SZB stripShade(final float t, final float amount) {
        final float[] c = rgb;
        if (c == null) return null;
        final float luma = 0.2126f * c[0] + 0.7152f * c[1] + 0.0722f * c[2];
        final float a = Math.max(0f, Math.min(1f, amount * t));
        final float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            final float dark = Math.max(0f, Math.min(1f, (luma + (c[i] - luma) * 1.5f) * 0.45f));
            out[i] = c[i] * (1f - a) + dark * a;
        }
        return new SZB(out[0], out[1], out[2], 1f);
    }

    private SZB[] stops;
    private float[] stopsRgb;
    private int stopsFade;
    private boolean stopsFlip;
    /** The six colours of the header's gradient. A header repaints with every move of its level meter, so they are kept until the colour or the gradient changes. */
    SZB[] stops(final int fade, final boolean flip) {
        final float[] c = rgb;
        if (c == null) return null;
        if (stops == null || stopsRgb != c || stopsFade != fade || stopsFlip != flip) {
            final SZB[] n = new SZB[6];
            final boolean light = Theme.eff(Theme.HEADER, Theme.L) == 1; // a change makes a new rgb, so nothing old is kept
            for (int k = 0; k < 6; k++) n[flip ? 5 - k : k] = Theme.colour(Theme.shade(c, k / 5f, fade / 100f, light), 1f);
            stops = n; stopsRgb = c; stopsFade = fade; stopsFlip = flip;
        }
        return stops;
    }

    // ---- the device panel's vertical track tabs ("PROJECT", "FX 3"): the tab body takes the colour of the track it belongs to ----
    private static final java.util.Map<Object, Object[]> TAB_TRACK = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Set<Object> TAB_TRIED = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));

    /** The tab (the "EdY" widget) a tab body sits in, or null. */
    static Object tabRoot(final Object body) { final Object[] k = TAB_TRACK.get(body); return k == null ? null : ((java.lang.ref.WeakReference<?>) k[3]).get(); }

    /** Is the track this tab body belongs to muted (by itself or by another track's solo)? */
    static boolean tabMuted(final Object body) { final Object[] k = TAB_TRACK.get(body); return k != null && dark(weakly(k[0])); }

    /** The colour of the track a tab body (the widget inside the "EdY" tab) belongs to, or null while that isn't known. Looked for once per widget. */
    static Integer tabColour(final Object body) {
        Object[] known = TAB_TRACK.get(body);
        if (known == null) {
            if (!TAB_TRIED.add(body)) return null;
            try {
                Object tab = body;
                for (int i = 0; i < 8 && tab != null && !tab.getClass().getName().endsWith(".EdY"); i++) tab = WidgetTree.parentOf(tab);
                if (tab == null || !tab.getClass().getName().endsWith(".EdY")) return null;
                final java.util.List<Object> roots = new java.util.ArrayList<>();
                roots.add(tab);
                collectBelow(tab, 0, roots);
                Object track = null;
                final java.util.Set<Object> done = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
                java.util.List<Object> level = new java.util.ArrayList<>(roots);
                for (int depth = 0; depth < 3 && track == null; depth++) {
                    final java.util.List<Object> next = new java.util.ArrayList<>();
                    for (final Object o : level) {
                        if (!done.add(o)) continue;
                        for (Class<?> c = o.getClass(); c != null && c != Object.class && track == null; c = c.getSuperclass()) {
                            for (final java.lang.reflect.Field f : c.getDeclaredFields()) {
                                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                                try {
                                    f.setAccessible(true);
                                    final Object v = f.get(o);
                                    if (v == null) continue;
                                    track = trackOf(v);
                                    if (track != null) break;
                                    if (isTrackObject(v)) { track = v; break; }
                                    final String n = v.getClass().getName();
                                    if (!n.startsWith("java.") && !(v instanceof Enum) && next.size() < 400) next.add(v);
                                } catch (Throwable ignored) { }
                            }
                        }
                        if (track != null) break;
                    }
                    level = next;
                }

                if (track == null) return null;
                listenMixerColour(track);
                known = new Object[] { new java.lang.ref.WeakReference<>(track), -1, null, new java.lang.ref.WeakReference<>(tab) }; // weak: the tab holds its body, which is the key here
                TAB_TRACK.put(body, known);
            } catch (Throwable t) { return null; }
        }
        final int gen = GEN;
        if ((Integer) known[1] != gen) {
            final Integer fresh = readTrackColour(weakly(known[0]));
            if (fresh == null) return null;
            known[1] = gen; known[2] = fresh;
        }
        return (Integer) known[2];
    }

    private static final java.util.Map<Object, int[]> DEVICE_TRACK = new java.util.WeakHashMap<>(); // track -> { GEN it was read at, colour }
    /** The colour of a track the device panel shows devices of, or null. Read again only after a colour change. */
    static Integer deviceTrackColour(final Object track) {
        int[] k = DEVICE_TRACK.get(track);
        if (k == null) { listenMixerColour(track); k = new int[] { GEN - 1, 0 }; DEVICE_TRACK.put(track, k); }
        final int gen = GEN;
        if (k[0] != gen) {
            final Integer fresh = readTrackColour(track);
            if (fresh == null) return null;
            k[0] = gen; k[1] = fresh;
        }
        return k[1];
    }

    // ---- text colour of the track name in a header (see TrackIconsMod.headerLabelColour) ----
    private int txtGen = -1;
    private float[] txtRgb;
    private String nameKey = "";
    private long nameAt;

    /** The header's visible colour (the track colour blended into the header grey as the strength setting says), or null. */
    float[] headerRgb() {
        final int gen = GEN;
        if (txtGen != gen) {
            txtGen = gen;
            txtRgb = null;
            final Integer a = readTrackColour(trackObject());
            if (a != null) {
                final float k = tintPercent() / 100f;
                txtRgb = Theme.bright(new float[] {
                    BASE + (((a >> 16) & 0xFF) / 255f - BASE) * k,
                    BASE + (((a >> 8) & 0xFF) / 255f - BASE) * k,
                    BASE + ((a & 0xFF) / 255f - BASE) * k }, Theme.eff(Theme.HEADER, Theme.B));
            }
        }
        return txtRgb;
    }

    /** Is this text (a line of it, when the name wraps) part of the track's name? Letters and digits only. */
    boolean isNameText(final String text) {
        final String a = alnumKey(text);
        if (a.isEmpty()) return false;
        if (nameKey.contains(a)) return true;
        final long now = System.nanoTime();
        if (now - nameAt < 2_000_000_000L) return false; // the name is re-read at most every two seconds
        nameAt = now;
        try { nameKey = alnumKey(String.valueOf(TrackIconStore.nameOf(trackObject()))); } catch (Throwable ignored) { }
        return nameKey.contains(a);
    }

    private static String alnumKey(final String in) {
        final StringBuilder sb = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) { final char c = in.charAt(i); if (Character.isLetterOrDigit(c)) sb.append(Character.toLowerCase(c)); }
        return sb.toString();
    }
}
