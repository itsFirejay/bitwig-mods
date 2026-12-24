package trackicons;

import bml.actions.ActionContext;
import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;
import bml.actions.Submenu;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The right-click menus of UI Colors Plus. Each thing you can right-click has one menu, named after it
 * ("Clip Color Options"), and "Toggle Colors". Every list has a check mark at the current choice.
 *
 * Bitwig's menus sort a mod's entries by label: numbers come first and words last, so 100% is written as a word.
 */
public final class TrackIconActions implements ActionProvider {
    private static final Predicate<ActionContext> ANYWHERE = ctx -> true;

    /** Every kind of selection the piano roll's notes are reported as (arranger and launcher clips, instrument and audio). */
    private static final Menu[] NOTE_MENUS = Stream.of(
        "arranger_instrument_note", "arranger_audio_note", "arranger_instrument_and_audio_note",
        "arranger_clip_instrument_note", "arranger_clip_audio_note", "arranger_clip_instrument_and_audio_note",
        "launcher_instrument_note", "launcher_audio_note", "launcher_instrument_and_audio_note",
        "launcher_clip_instrument_note", "launcher_clip_audio_note", "launcher_clip_instrument_and_audio_note")
        .map(Menu::selection).toArray(Menu[]::new);

    @Override
    public void declare(final Actions actions) {
        final Menu track = Menu.selection("track"), pad = Menu.selection("drum_chain"), scene = Menu.selection("scene");
        final Menu[] clips = {Menu.selection("arranger_clip"), Menu.selection("launcher_clip")};
        // A track is right-clicked in three places, which share Bitwig's menu.
        final Predicate<ActionContext> hdr = ctx -> !TrackIconsMod.menuInMixer(ctx.widget()) && !TrackIconsMod.menuInTab(ctx.widget());
        final Predicate<ActionContext> mix = ctx -> TrackIconsMod.menuInMixer(ctx.widget());
        final Predicate<ActionContext> tab = ctx -> TrackIconsMod.menuInTab(ctx.widget());

        header(actions.submenu("ui_colors_plus_options", "Track Header Color Options").in(track), hdr);
        mixer(actions.submenu("ui_colors_plus_mixer_options", "Mixer Channel Color Options").in(track), mix);
        final Submenu tabs = actions.submenu("ui_colors_plus_tab_options", "Device Tab Color Options").in(track);
        surface(tabs, "tab", Theme.TAB, tab);
        outline(tabs, "tab", Theme.TAB, tab);
        final Submenu device = actions.submenu("ui_colors_plus_device_options", "Device Color Options").in(Menu.DEVICE);
        surface(device, "dev", Theme.DEVICE, ANYWHERE);
        outline(device, "dev", Theme.DEVICE, ANYWHERE);
        final Submenu pads = actions.submenu("ui_colors_plus_pad_options", "Drum Pad Color Options").in(pad);
        surface(pads, "pad", Theme.PAD, ANYWHERE);
        outline(pads, "pad", Theme.PAD, ANYWHERE);
        words(pads.submenu("ui_colors_plus_pad_flash", "When a pad is hit"), "ui_colors_plus_pad_flash",
            TrackIconsMod::padFlash, TrackIconsMod::setPadFlash, ANYWHERE, "Its own color, brighter (default)", "White", "Yellow (Bitwig's own)");
        clip(actions.submenu("ui_colors_plus_clip_options", "Clip Color Options").in(clips));
        final Submenu scenes = actions.submenu("ui_colors_plus_scene_options", "Scene Color Options").in(scene);
        strength(scenes, "scene", Theme.SCENE, ANYWHERE);
        brightness(scenes, "scene", Theme.SCENE, ANYWHERE);
        gradient(scenes, "scene", Theme.SCENE, ANYWHERE);
        text(scenes, "scene", "Name color", Theme.SCENE, ANYWHERE);
        notes(actions.submenu("ui_colors_plus_note_options", "MIDI Note Color Options").in(NOTE_MENUS));

        // One click, on every menu that has options of ours: that area's colours off, or on again.
        toggle(actions, "header", Theme.HEADER, hdr, track);
        toggle(actions, "mixer", Theme.MIXER, mix, track);
        toggle(actions, "tab", Theme.TAB, tab, track);
        toggle(actions, "clip", Theme.CLIP, ANYWHERE, clips);
        toggle(actions, "scene", Theme.SCENE, ANYWHERE, scene);
        toggle(actions, "notes", Prefs.NOTES, ANYWHERE, NOTE_MENUS);
        toggle(actions, "device", Theme.DEVICE, ANYWHERE, Menu.DEVICE);
        toggle(actions, "pad", Theme.PAD, ANYWHERE, pad);
    }

    /** A track header, and the colour theme of everything. The outline around symbols is in Settings; a theme sets the gradient's shape. */
    private static void header(final Submenu m, final Predicate<ActionContext> where) {
        strength(m, "hdr", Theme.HEADER, where);
        brightness(m, "hdr", Theme.HEADER, where);
        gradient(m, "hdr", Theme.HEADER, where);
        text(m, "hdr", "Name color", Theme.HEADER, where);
        final Submenu theme = m.submenu("ui_colors_plus_theme", "Color theme for everything");
        final String[] names = new String[Theme.PRESETS.length];
        for (int i = 0; i < names.length; i++) names[i] = (String) Theme.PRESETS[i][1];
        words(theme, "ui_colors_plus_theme_preset", Theme::presetNow, Theme::preset, where, names);
        // Shown only while no theme matches, so the list always says what is on screen.
        theme.action("ui_colors_plus_theme_preset_own", "Your own mix").menuOnly().icon("check")
            .visibleWhen(ctx -> Theme.presetNow() == Theme.PRESETS.length && where.test(ctx)).onRun(ctx -> { });
    }

    private static void mixer(final Submenu m, final Predicate<ActionContext> where) {
        surface(m.submenu("ui_colors_plus_th_mix", "Channel name box"), "mix", Theme.MIXER, where);
        surface(m.submenu("ui_colors_plus_th_ctl", "Channel controls"), "ctl", Theme.CONTROLS, where);
        onOff(m.submenu("ui_colors_plus_cs_io", "Dark boxes behind input / output"), "ui_colors_plus_cs_io",
            () -> TrackIconsMod.ioBoxOn() ? 1 : 0, TrackIconsMod::setIoBox, where);
    }

    /** All the options of one coloured surface. */
    private static void surface(final Submenu m, final String id, final int s, final Predicate<ActionContext> where) {
        strength(m, id, s, where);
        brightness(m, id, s, where);
        gradient(m, id, s, where);
        final boolean across = s == Theme.DEVICE; // a device's strip is shaded from left to right
        final String dir = "ui_colors_plus_th_" + id + "_dir", start = "ui_colors_plus_th_" + id + "_start";
        words(m.submenu(dir, "Gradient direction"), dir, () -> Theme.stored(s, Theme.D), v -> Theme.set(s, Theme.D, v), where,
            across ? "Strongest on the right (default)" : "Strongest at the bottom (default)", across ? "Strongest on the left" : "Strongest at the top");
        list(m.submenu(start, "Gradient starts at"), start, steps(0, 90),
            v -> v + "%" + (across ? " across" : " down") + (Theme.isDefault(s, Theme.P, v) ? " (default)" : ""),
            () -> Theme.stored(s, Theme.P), v -> Theme.set(s, Theme.P, v), where);
        if (s != Theme.CONTROLS) text(m, id, "Text color", s, where); // the channel controls have no text of their own
    }

    private static void strength(final Submenu m, final String id, final int s, final Predicate<ActionContext> where) {
        final String key = "ui_colors_plus_th_" + id + "_strength";
        list(m.submenu(key, "Color strength"), key, steps(10, 100), v -> (v == 100 ? "Full color" : v + "%") + (Theme.isDefault(s, Theme.S, v) ? " (default)" : ""),
            () -> Theme.stored(s, Theme.S), v -> Theme.set(s, Theme.S, v), where);
    }

    /** Darker or lighter than the colour itself: a deep version of it below 50, a pastel above. */
    private static void brightness(final Submenu m, final String id, final int s, final Predicate<ActionContext> where) {
        final String key = "ui_colors_plus_th_" + id + "_bright";
        list(m.submenu(key, "Color brightness"), key, steps(0, 100),
            v -> v == 0 ? "0% (deepest)" : v == 100 ? "Full (softest pastel)" : v + "%" + (Theme.isDefault(s, Theme.B, v) ? " (default)" : ""),
            () -> Theme.stored(s, Theme.B), v -> Theme.set(s, Theme.B, v), where);
    }

    private static void gradientColour(final Submenu m, final String id, final int s, final Predicate<ActionContext> where) {
        final String key = "ui_colors_plus_th_" + id + "_light";
        words(m.submenu(key, "Gradient color"), key, () -> Theme.stored(s, Theme.L), v -> Theme.set(s, Theme.L, v), where, "Dark (default)", "Light");
    }

    private static void gradient(final Submenu m, final String id, final int s, final Predicate<ActionContext> where) {
        gradientColour(m, id, s, where);
        final String key = "ui_colors_plus_th_" + id + "_grad";
        list(m.submenu(key, "Gradient"), key, steps(0, 60), v -> (v == 0 ? "Off" : v + "%") + (Theme.isDefault(s, Theme.G, v) ? " (default)" : ""),
            () -> Theme.stored(s, Theme.G), v -> Theme.set(s, Theme.G, v), where);
    }

    private static void text(final Submenu m, final String id, final String label, final int s, final Predicate<ActionContext> where) {
        final String key = "ui_colors_plus_th_" + id + "_text";
        words(m.submenu(key, label), key, () -> Theme.stored(s, Theme.T), v -> Theme.set(s, Theme.T, v), where,
            "Automatic", "Changes with the color" + (Theme.isDefault(s, Theme.T, 1) ? " (default)" : ""), "White" + (Theme.isDefault(s, Theme.T, 2) ? " (default)" : ""), "Black");
    }

    /** One setting, offered wherever its symbols are. */
    private static void outline(final Submenu m, final String id, final int area, final Predicate<ActionContext> where) {
        final String key = "ui_colors_plus_outline_" + id;
        onOff(m.submenu(key, "Dark outline around symbols"), key, () -> TrackIconsMod.outlineOn() ? 1 : 0,
            on -> { Prefs.colorsBack(area); TrackIconsMod.setOutline(on == 1); }, where);
    }

    /** A clip, in the arranger and the clip launcher. What fades is chosen in Settings. */
    private static void clip(final Submenu m) {
        strength(m, "clip", Theme.CLIP, ANYWHERE);
        brightness(m, "clip", Theme.CLIP, ANYWHERE);
        gradientColour(m, "clip", Theme.CLIP, ANYWHERE);
        percent(m, "ui_colors_plus_clip_gradient", "Gradient", 60, 30, TrackIconsMod::clipGradientSet, TrackIconsMod::setClipGradientPercent);
        percent(m, "ui_colors_plus_clip_strip", "Name strip darkness", 100, 50, TrackIconsMod::clipStripDarkSet, v -> {
            if (v > 0) { TrackIconsMod.setClipStripDirection(1); TrackIconsMod.setClipStripStartPercent(10); } // 0.1.0 had menus for these two
            TrackIconsMod.setClipStripDarkPercent(v);
        });
        words(m.submenu("ui_colors_plus_clip_text", "Name color"), "ui_colors_plus_clip_text",
            TrackIconsMod::clipTextModeValue, TrackIconsMod::setClipTextMode, ANYWHERE, "Automatic (default)", "White", "Black");

        // The notes drawn inside a clip.
        final Submenu notes = m.submenu("ui_colors_plus_clip_notes", "MIDI Note Color Options");
        words(notes.submenu("ui_colors_plus_clip_notes_colour", "Note color"), "ui_colors_plus_clip_notes_colour", TrackIconsMod::nbColourSet, v -> {
            if (v == 3) TrackIconsMod.setNbDark(50); // 0.1.0 had menus for how dark and how light
            if (v == 4) TrackIconsMod.setNbLight(90);
            TrackIconsMod.setNbColour(v);
        }, ANYWHERE, "Bitwig's own color", "White", "Black (default)", "Darker than the clip", "Lighter than the clip");
        list(notes.submenu("ui_colors_plus_clip_notes_opacity", "Note opacity"), "ui_colors_plus_clip_notes_opacity", steps(0, 100),
            v -> v == 0 ? "Louder notes are clearer (Bitwig's own)" : v == 100 ? "Full" : v + "%" + (v == 80 ? " (default)" : ""),
            () -> TrackIconsMod.nbFloorSet() == TrackIconsMod.nbCeilPct() ? TrackIconsMod.nbCeilPct() : 0, // a range from 0.1.0's menu also shades by loudness
            v -> TrackIconsMod.setNbRange(v, v), ANYWHERE);
        list(notes.submenu("ui_colors_plus_clip_notes_thick", "Note thickness"), "ui_colors_plus_clip_notes_thick", new int[] {1, 2, 3, 4, 5, 6, 7, 8},
            v -> v + " px" + (v == 1 ? " (Bitwig's own)" : v == 4 ? " (default)" : ""), TrackIconsMod::nbThicknessSet, TrackIconsMod::setNbThickness, ANYWHERE);
    }

    /** A note in the piano roll. */
    private static void notes(final Submenu m) {
        brightness(m, "note", Theme.NOTE, ANYWHERE);
        gradientColour(m, "note", Theme.NOTE, ANYWHERE);
        onOff(m.submenu("ui_colors_plus_note_delete_fade", "Fade out deleted notes"), "ui_colors_plus_note_delete_fade",
            () -> TrackIconsMod.noteDelFadeSet() ? 1 : 0, on -> TrackIconsMod.setNoteDelFade(on == 1), ANYWHERE);
        list(m.submenu("ui_colors_plus_notes_corner", "Note corners"), "ui_colors_plus_notes_corner", new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8},
            v -> v == 0 ? "Square" : v + " px" + (v == 3 ? " (default)" : ""), TrackIconsMod::noteCornerSet, TrackIconsMod::setNoteCornerPx, ANYWHERE);
        words(m.submenu("ui_colors_plus_notes_pvlabel", "Pencil preview note name"), "ui_colors_plus_notes_pvlabel",
            TrackIconsMod::previewLabelMode, TrackIconsMod::setPreviewLabelMode, ANYWHERE,
            "Inside the preview, at the left", "Outside, left of the preview (default)", "Inside the preview, at the right");
        final int[] gaps = new int[21];
        for (int i = 0; i < gaps.length; i++) gaps[i] = 2 * i;
        list(m.submenu("ui_colors_plus_notes_pvgap", "Preview name distance (when outside)"), "ui_colors_plus_notes_pvgap", gaps,
            v -> v + " px" + (v == 2 ? " (default)" : ""), TrackIconsMod::previewLabelGap, TrackIconsMod::setPreviewLabelGap, ANYWHERE);
        percent(m, "ui_colors_plus_notes_strength", "Gradient", 100, 20, TrackIconsMod::noteGradSet, TrackIconsMod::setNoteGradPercent);
        words(m.submenu("ui_colors_plus_notes_dir", "Gradient direction"), "ui_colors_plus_notes_dir",
            TrackIconsMod::noteGradDirection, TrackIconsMod::setNoteGradDirection, ANYWHERE, "Strongest at the bottom (default)", "Strongest at the top");
        list(m.submenu("ui_colors_plus_notes_start", "Gradient starts at"), "ui_colors_plus_notes_start", steps(0, 100),
            v -> v == 100 ? "Solid, no fade" : v + "% down" + (v == 30 ? " (default)" : ""), TrackIconsMod::noteGradStart, TrackIconsMod::setNoteGradStart, ANYWHERE);
    }

    // ---- lists of choices ----

    /** Every 10 percent. */
    private static int[] steps(final int from, final int to) {
        final int[] r = new int[(to - from) / 10 + 1];
        for (int i = 0; i < r.length; i++) r[i] = from + 10 * i;
        return r;
    }

    private static void percent(final Submenu m, final String id, final String label, final int max, final int def, final IntSupplier now, final IntConsumer set) {
        list(m.submenu(id, label), id, steps(0, max), v -> v == 0 ? "Off" : v == 100 ? "Full" : v + "%" + (v == def ? " (default)" : ""), now, set, ANYWHERE);
    }

    /** Choices with names; the value is the place in the list. */
    private static void words(final Submenu m, final String id, final IntSupplier now, final IntConsumer set, final Predicate<ActionContext> where, final String... names) {
        final int[] values = new int[names.length];
        for (int i = 0; i < values.length; i++) values[i] = i;
        list(m, id, values, v -> names[v], () -> now.getAsInt() < names.length ? now.getAsInt() : Integer.MIN_VALUE, set, where);
    }

    private static void onOff(final Submenu m, final String id, final IntSupplier now, final IntConsumer set, final Predicate<ActionContext> where) {
        words(m, id, now, set, where, "Off", "On (default)");
    }

    /**
     * One list with a check mark at the current choice. Each choice is declared twice under one label, so it keeps its
     * place: with the mark while it is the current one, without it otherwise. Asked only when a menu opens.
     */
    private static void list(final Submenu m, final String id, final int[] values, final IntFunction<String> label, final IntSupplier now, final IntConsumer set, final Predicate<ActionContext> where) {
        for (final int v : values) {
            final String name = label.apply(v);
            m.action(id + "_" + v, name).menuOnly().visibleWhen(ctx -> nearest(values, now.getAsInt()) != v && where.test(ctx)).onRun(ctx -> set.accept(v));
            m.action(id + "_" + v + "_now", name).menuOnly().icon("check").visibleWhen(ctx -> nearest(values, now.getAsInt()) == v && where.test(ctx)).onRun(ctx -> set.accept(v));
        }
    }

    /** The choice closest to a value (a slider in Settings can stop between two); Integer.MIN_VALUE is none of them. */
    static int nearest(final int[] values, final int now) {
        int best = Integer.MIN_VALUE;
        if (now == Integer.MIN_VALUE) return best;
        for (final int v : values) if (best == Integer.MIN_VALUE || Math.abs(v - now) < Math.abs(best - now)) best = v;
        return best;
    }

    private static void toggle(final Actions actions, final String id, final int area, final Predicate<ActionContext> where, final Menu... menus) {
        actions.action("ui_colors_plus_toggle_" + id, "Toggle Colors").in(menus).menuOnly().visibleWhen(where).onRun(ctx -> Prefs.toggleColors(area));
    }
}
