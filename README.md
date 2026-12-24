# UI Colors Plus

* **Built for:** Bitwig Studio 6.1.7 on Windows
* **Needs:** Patchbay 0.36.0-dev.17 or later, with **Framework: Actions and Menus** and **Framework: Settings**
* **Mod ID:** ui-colors-plus

A cleaner, more colorful Bitwig. UI Colors Plus carries your colors through the arranger, the clip launcher, the mixer, the device panel and the Drum Machine, adds soft gradients to clips and notes, and smooths out changes that Bitwig makes in a single frame.

It only changes how Bitwig looks, plus two mouse shortcuts. Nothing is saved in your projects.

![Deleted clips fading out, and dragged clips leaving a dimmed copy behind](ui-colors-plus/images/showcase.gif)

## What does this do?

**Track colors**

* Track headers, mixer channels and device tabs take their track's color.
* So does the strip at the left of every device, with its power button and name.
* Scenes with a color get the same look in the clip launcher.
* In the panel of the selected track, the input and output boxes take the color of the track you choose in them.
* A thin dark outline keeps symbols easy to see on any color, on track headers, device tabs, devices and drum pads.
* Eight color themes: Default, Header look, Soft, Vivid, Rich, Bold, Flat, and Pastel for light Bitwig themes.
* **Color brightness** takes every color toward a deep, rich version or a soft pastel. 50% is the color itself.
* Gradients can go darker or lighter.
* Color strength, brightness, gradient and text color can be adjusted for everything at once, or for one area.
* Themes and color strength also apply to clips, in the arranger and the clip launcher.

![The arranger with colored track headers and clips](ui-colors-plus/images/arranger.png)

![The mixer with channels in their track colors](ui-colors-plus/images/mixer.png)

**Drum Machine**

* Pads with a sound on them are filled with their own color, with rounded corners. Until you pick one, a pad has a lighter, softer version of its track's color.
* When a pad plays, it lights up in its own color. White and Bitwig's yellow are there too.
* The small overview at the left shows every pad's color.

![Drum Machine pads filled with color, and devices with the track's color on their left strip](ui-colors-plus/images/device-panel.png)

**Clips**

* A darker strip behind the name and a soft gradient, on clips in the arranger and the clip launcher.
* Deleted clips fade out, also when a time selection in the arranger cuts out part of a clip.
* The outline of a selected arranger clip fades in and out.
* Clips and headers highlight softly under the mouse.
* Muted tracks are darkened, in the arranger, the mixer and the device panel. Solo a track, and all the others darken.
* Mute a group, and everything in it darkens. The group itself stays bright, so you can see where the mute is.
* A pressed M button stays lit while the rest of its track darkens.
* While you drag a clip, the copy left at its old place is dimmed. In the clip launcher, scenes do the same.

![Tracks darkening in the arranger and mixer while muting and soloing](ui-colors-plus/images/mute-solo.gif)

**Notes**

* Rounded corners and a soft gradient in the piano roll.
* Deleted notes fade out.
* The pencil preview shows the name of the note you are about to draw.
* Thicker, clearer notes inside clips. They are black, or pick a darker or lighter version of the clip's color.

![Piano roll notes with rounded corners, and the pencil preview at A#1](ui-colors-plus/images/piano-roll.png)

**Secret settings: mouse shortcuts on a track header**

* **Middle-click** an empty part of the header to show or hide the window of the track's plug-in.
* **Ctrl + middle-click** to switch the track between small and medium height.

They are on when you install the mod. One switch in Settings turns both off.

## Install

You need [Patchbay](https://github.com/shaboogen-dev/Patchbay), set up for your Bitwig.

**With a link, in Patchbay Launcher**

1. Open **Sources > Mods** and click **+ Add**.
2. Paste this link and click **Check**. It should say that one mod was found:

   ```
   https://github.com/itsFirejay/bitwig-mods
   ```

3. Add the source, then install **Interface: UI Colors Plus** from the list of mods. The two frameworks it needs come with it.
4. Start Patchbay, tick the mod and click **Load**.

New versions then show up in the launcher.

**With the ZIP, in Patchbay**

1. Download the newest `ui-colors-plus` ZIP from this mod's **Releases** page on GitHub. Don't unpack it.
2. In Patchbay, open **Mods**, click **Add Mod…** and choose the ZIP.
3. Tick **Interface: UI Colors Plus** and click **Load**.

To update, add the newer ZIP the same way. To uninstall, untick or remove the mod in Patchbay. Patchbay never changes Bitwig's own files.

## How do you use it?

The main options are in Bitwig's **Settings > Mods**:

* **Use Bitwig's original look**: Turns off all of this mod's visuals
* **Reduce animations**: Changes show at once, without fades
* **Remove gradients**: Flat colors everywhere
* **Animation**: Speed, and which things fade
* **Clips and Notes**: Clip color strength and brightness, darkened muted tracks, hover strength, clip name color, note corners
* **Color**: Color theme, strength, brightness, gradient color, track name color, and the outline around symbols (on or off, 1 to 3 pixels)
* **Secret Settings**: The two mouse shortcuts, on or off

![The UI Colors Plus sections in Settings](ui-colors-plus/images/settings.png)

The first three never erase your choices: turn one off and your own settings are back.

The finer options are in the right-click menus. Right-click:

* A track header: **Track Header Color Options**, with a color theme for everything
* A mixer channel: **Mixer Channel Color Options**
* A track's tab in the device panel: **Device Tab Color Options**
* A device: **Device Color Options**
* A pad of the Drum Machine: **Drum Pad Color Options**
* A clip in the arranger or the clip launcher: **Clip Color Options**, with **MIDI Note Color Options** for the notes inside clips
* A scene in the clip launcher: **Scene Color Options**
* A note in the piano roll: **MIDI Note Color Options**

A check mark shows the current choice in every list.

Each of these right-click menus also has **Toggle Colors**: one click puts that area back to Bitwig's own colors, another brings yours back. Changing any of the area's settings brings them back too.

Choosing a color theme sets every area at once and replaces colors you gave a single area.

## Things to note

* This is an early version. It has only been tested on Bitwig Studio 6.1.7 on Windows.
* Use one mod that colors track headers at a time. Turn off **Arranger: Coloured Track Headers** while you use this one.
* Tracks without a color keep Bitwig's grey headers.
* Track icons are a separate mod, Track Icons.

## Something wrong?

First turn on **Use Bitwig's original look** in Settings. If the problem stays, untick the mod in Patchbay and try again: if it's still there, it isn't this mod.

Otherwise, open an issue on this mod's GitHub page with your Bitwig and Patchbay versions, what you did, and what happened. A short screen recording helps a lot, because most of this mod is about things that last a fraction of a second.

## Build it yourself

You need JDK 25, Bitwig Studio 6.1.7 and a Patchbay install. In PowerShell, in the mod's folder (`ui-colors-plus`):

```powershell
.\build.ps1 -Patchbay 'C:\path\to\BML-0.36.0-dev.17-windows'
```

The ZIP is written to `dist\`. Bitwig's files are only read, and nothing from Bitwig is part of this repository or the ZIP.

## License

MIT, see the `LICENSE` file.

UI Colors Plus is a fan-made mod. It is not made, endorsed or supported by Bitwig GmbH. Bitwig Studio is a trademark of Bitwig GmbH.
