package trackicons;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/**
 * The mod's options in Bitwig's Settings, on the "Mods" page all Patchbay mods share. The right-click menus change
 * the same values; the fine details (gradient direction, one surface's own colour, ...) are only there.
 */
public final class TrackHeadersSettings implements PreferenceProvider {
    @Override
    public void declare(final Preferences p) {
        final Page mods = p.page("mods", "Mods");
        // Sections are listed by title, so the main switches come first.
        final Section main = p.section(mods, "ui_colors_plus", "UI Colors Plus");
        final Section anim = p.section(mods, "ui_colors_plus_animation", "UI Colors Plus: Animation");
        final Section clips = p.section(mods, "ui_colors_plus_clips", "UI Colors Plus: Clips and Notes");
        final Section colour = p.section(mods, "ui_colors_plus_colour", "UI Colors Plus: Color");
        final Section secret = p.section(mods, "ui_colors_plus_secret", "UI Colors Plus: Secret Settings");

        check(p, main, "original", "Use Bitwig's original look (turns off everything below)", () -> Prefs.original, Prefs::setOriginal);
        check(p, main, "still", "Reduce animations (changes show at once, without fades)", () -> Prefs.still, Prefs::setStill);
        check(p, main, "flat", "Remove gradients (flat colors everywhere)", () -> Prefs.flat, Prefs::setFlat);

        p.dropdown("speed", "Animation speed", "Fast", "Normal", "Slow").in(anim).value(Prefs::speed, Prefs::setSpeed);
        check(p, anim, "del_clips", "Fade out deleted clips", TrackIconsMod::delFadeSet, TrackIconsMod::setDelFade);
        check(p, anim, "del_notes", "Fade out deleted notes", TrackIconsMod::noteDelFadeSet, TrackIconsMod::setNoteDelFade);
        check(p, anim, "sel_clips", "Fade the outline of selected clips", TrackIconsMod::selFadeSet, TrackIconsMod::setSelFade);

        check(p, clips, "mute_dull", "Darken muted tracks", TrackIconsMod::muteDullSet, on -> { Prefs.colorsBackEverywhere(); TrackIconsMod.setMuteDull(on); Prefs.refresh(); });
        p.slider("clip_strength", "Clip color strength (%)", 10, 100).wholeNumbers().in(clips)
            .value(() -> Theme.stored(Theme.CLIP, Theme.S), v -> { if (Math.round(v) != Theme.stored(Theme.CLIP, Theme.S)) Theme.set(Theme.CLIP, Theme.S, (int) Math.round(v)); });
        p.slider("clip_brightness", "Clip color brightness (%, 50 is the color itself)", 0, 100).wholeNumbers().in(clips)
            .value(() -> Theme.stored(Theme.CLIP, Theme.B), v -> { if (Math.round(v) != Theme.stored(Theme.CLIP, Theme.B)) Theme.set(Theme.CLIP, Theme.B, (int) Math.round(v)); });
        p.slider("clip_hover", "Clip hover strength", 0, 50).wholeNumbers().in(clips)
            .value(() -> TrackIconsMod.hoverPercentSet(), v -> { if (Math.round(v) != TrackIconsMod.hoverPercentSet()) TrackIconsMod.setHoverPercent((int) Math.round(v)); });
        p.slider("hdr_hover", "Track header hover strength", 0, 50).wholeNumbers().in(clips)
            .value(() -> TrackIconsMod.hdrHoverPercentSet(), v -> { if (Math.round(v) != TrackIconsMod.hdrHoverPercentSet()) TrackIconsMod.setHdrHoverPercent((int) Math.round(v)); });
        p.dropdown("clip_text", "Clip name color", "Automatic", "White", "Black").in(clips)
            .value(TrackIconsMod::clipTextModeValue, m -> { if (m != TrackIconsMod.clipTextModeValue()) { TrackIconsMod.setClipTextMode(m); Prefs.refresh(); } });
        p.slider("note_corner", "Rounded note corners (px)", 0, 8).wholeNumbers().in(clips)
            .value(() -> TrackIconsMod.noteCornerSet(), v -> { if (Math.round(v) != TrackIconsMod.noteCornerSet()) { TrackIconsMod.setNoteCornerPx((int) Math.round(v)); Prefs.refresh(); } });

        final String[] names = new String[Theme.PRESETS.length + 1];
        for (int i = 0; i < Theme.PRESETS.length; i++) names[i] = (String) Theme.PRESETS[i][1];
        names[Theme.PRESETS.length] = "Custom";
        p.dropdown("theme_preset", "Color theme", names).in(colour).value(Theme::presetNow, i -> { if (i != Theme.presetNow() && i >= 0 && i < Theme.PRESETS.length) Theme.preset(i); });
        p.slider("theme_strength", "Color strength (%)", 10, 100).wholeNumbers().in(colour)
            .value(() -> Theme.themeValue(Theme.S), v -> { if (Math.round(v) != Theme.themeValue(Theme.S)) Theme.set(Theme.THEME, Theme.S, (int) Math.round(v)); });
        p.slider("theme_brightness", "Color brightness (%, 50 is the color itself, lower is deeper, higher is pastel)", 0, 100).wholeNumbers().in(colour)
            .value(() -> Theme.themeValue(Theme.B), v -> { if (Math.round(v) != Theme.themeValue(Theme.B)) Theme.set(Theme.THEME, Theme.B, (int) Math.round(v)); });
        p.dropdown("theme_gradient_color", "Gradient color", "Dark", "Light").in(colour)
            .value(() -> Theme.themeValue(Theme.L), v -> { if (v != Theme.themeValue(Theme.L)) Theme.set(Theme.THEME, Theme.L, v); });
        p.dropdown("theme_text", "Track name color", "Automatic", "Changes with the color", "White", "Black").in(colour)
            .value(() -> Theme.themeValue(Theme.T), t -> { if (t != Theme.themeValue(Theme.T)) Theme.set(Theme.THEME, Theme.T, t); });

        check(p, colour, "symbol_outline", "Dark outline around symbols", TrackIconsMod::outlineOn, on -> { Prefs.colorsBack(Theme.HEADER, Theme.TAB, Theme.DEVICE, Theme.PAD); TrackIconsMod.setOutline(on); });
        p.slider("symbol_outline_px", "Outline thickness (px)", 1, 3).wholeNumbers().in(colour)
            .value(() -> TrackIconsMod.outlinePx(), v -> { if (Math.round(v) != TrackIconsMod.outlinePx()) TrackIconsMod.setOutlinePx((int) Math.round(v)); });

        check(p, secret, "shortcuts", "Middle-click a track header to show its plug-in, Ctrl + middle-click to change its height", () -> Prefs.shortcuts, Prefs::setShortcuts);
    }

    private static void check(final Preferences p, final Section s, final String id, final String label, final BooleanSupplier get, final Consumer<Boolean> set) {
        p.checkbox(id, label).in(s).value(get, on -> { if (on != get.getAsBoolean()) set.accept(on); }); // a real change only: one brings back colors that were toggled off
    }
}
