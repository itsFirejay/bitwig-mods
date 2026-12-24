# Changelog

Versions follow [Semantic Versioning](https://semver.org).

## 0.1.1 (2026-12-24)

New:

- Color brightness for everything or for one area, from deep and rich to soft pastel
- Gradients can go lighter as well as darker
- An eighth color theme: Pastel, for light Bitwig themes
- Scenes in the clip launcher get the same look as clips, and dim while you drag them
- Input and output boxes in the panel of the selected track take the color of the track chosen in them

Changed:

- Simpler right-click menus, all named "... Color Options", with a check mark next to the current choice
- MIDI Note Color Options for the notes inside clips moved into Clip Color Options
- Mixer channels follow the color themes
- New default colors for the mixer, devices and clip names. Choices you made yourself stay as they are

Fixed:

- The strip behind a clip's name now covers the whole clip
- The dark outline is only drawn around the symbols it is meant for, not around symbols added by other mods

## 0.1.0 (2026-12-22)

First public release, for Bitwig Studio 6.1.7 on Windows.

- Track colors on track headers, mixer channels, device tabs and the strip at the left of every device, with seven color themes
- Fades for deleted clips and notes and for the clip selection outline
- Hover highlights, and darkened muted tracks in the arranger, clip launcher, mixer and device panel; a pressed M stays lit
- Piano roll notes with rounded corners and gradients
- Clip launcher clips with the same strip, gradient, name color, notes, hover and fades as arranger clips
- Clearer notes inside clips
- Clip color strength, and themes that also color clips in the arranger and the clip launcher
- Middle-click a track header to show or hide its plug-in window; Ctrl + middle-click to change the track's height
- Drum Machine pads filled with their own color, a softer version of the track's color until you pick one, and a hit lights the pad up in that color
- Toggle Colors on every right-click menu: one area back to Bitwig's own colors, and back again
- A section in Bitwig's Settings > Mods, with switches for the original look, reduced animations and flat colors
