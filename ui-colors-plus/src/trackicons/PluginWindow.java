package trackicons;

import bml.api.Bml;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.stream.Stream;

/**
 * Shows or hides the plugin window (e.g. Serum's own window) of the plugin device on a track, the same
 * "toggle plugin window shown" command Bitwig's own little device button runs.
 */
final class PluginWindow {
    private static final Bml.Mod MOD = Bml.mod("ui-colors-plus");
    private static final String TYPE_CLASS = "com.bitwig.flt.document.core.master.device.CyJ";
    private static final String COMMAND_NAME = "toggle_plugin_window_shown";
    private static final String WINDOW_PROPERTY = "is_plugin_window_open";

    private static Object command; // the toggle command, found once
    private static boolean commandSearched;

    private PluginWindow() { }

    /** Toggles the plugin window of the first plugin device on the track. Returns true if one was found and the command ran. */
    static boolean toggle(final Object track) {
        try {
            if (track == null) return false;
            final Object device = findPluginDevice(track);
            if (device == null) { return false; }
            final Object cmd = findCommand(track.getClass().getClassLoader());
            if (cmd == null) { return false; }
            for (final Method m : cmd.getClass().getMethods()) {
                final Class<?>[] p = m.getParameterTypes();
                if (p.length == 2 && p[1] == List.class && p[0].isInstance(device) && m.getReturnType() == Object.class) {
                    m.setAccessible(true);
                    m.invoke(cmd, device, new ArrayList<>());

                    return true;
                }
            }
        } catch (Throwable t) {
            MOD.log("Could not toggle the plugin window", t);
        }
        return false;
    }

    /** The device node with an "is plugin window open" property, found by searching the track's structure. */
    private static Object findPluginDevice(final Object track) {
        final IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
        final ArrayDeque<Object[]> queue = new ArrayDeque<>();
        queue.add(new Object[] {track, 0});
        seen.put(track, true);
        int visited = 0;
        while (!queue.isEmpty() && visited < 500) {
            final Object[] n = queue.poll();
            final Object obj = n[0];
            final int depth = (Integer) n[1];
            visited++;
            if (obj != track && obj.getClass().getName().startsWith("com.bitwig.flt.document.core.master.device.") && hasWindowProperty(obj)) return obj;
            if (depth >= 3) continue;
            for (final Method m : obj.getClass().getMethods()) {
                if (m.getParameterCount() != 0 || Modifier.isStatic(m.getModifiers()) || m.getDeclaringClass() == Object.class) continue;
                final Class<?> r = m.getReturnType();
                if (!(Stream.class.isAssignableFrom(r) || Collection.class.isAssignableFrom(r))) continue;
                try {
                    m.setAccessible(true);
                    final Object v = m.invoke(obj);
                    final List<Object> items = new ArrayList<>();
                    if (v instanceof Stream<?> s) s.limit(12).forEach(items::add);
                    else if (v instanceof Collection<?> c) { int i = 0; for (final Object o : c) { if (i++ >= 12) break; items.add(o); } }
                    for (final Object o : items) {
                        if (o == null || seen.put(o, true) != null) continue;
                        final String cn = o.getClass().getName();
                        if (cn.startsWith("java.") || cn.startsWith("com.bitwig.ramona.core.")) continue;
                        queue.add(new Object[] {o, depth + 1});
                    }
                } catch (Throwable ignored) { }
            }
        }
        return null;
    }

    private static boolean hasWindowProperty(final Object node) {
        try {
            final Object props = TrackIconStore.call(node, "Tuv");
            if (props instanceof Collection<?> c) {
                for (final Object p : c) {
                    if (WINDOW_PROPERTY.equals(String.valueOf(TrackIconStore.call(p, "ymo")))) return true;
                }
            }
        } catch (Throwable ignored) { }
        return false;
    }

    /** The "toggle plugin window shown" command object: the one whose name text matches, among the type's command getters. */
    private static synchronized Object findCommand(final ClassLoader loader) {
        if (commandSearched) return command;
        commandSearched = true;
        try {
            final Class<?> type = Class.forName(TYPE_CLASS, true, loader);
            final Object instance = type.getField("sCA").get(null);
            for (final Method m : type.getMethods()) {
                if (m.getParameterCount() != 0 || Modifier.isStatic(m.getModifiers())) continue;
                final String rn = m.getReturnType().getName();
                if (!rn.equals("dgh") && !rn.equals("dgq")) continue;
                final Object cmd;
                try { m.setAccessible(true); cmd = m.invoke(instance); } catch (Throwable t) { continue; }
                if (cmd == null) continue;
                for (final Method nm : cmd.getClass().getMethods()) {
                    if (nm.getParameterCount() != 0 || nm.getReturnType() != String.class || nm.getDeclaringClass() == Object.class) continue;
                    try {
                        nm.setAccessible(true);
                        if (COMMAND_NAME.equals(nm.invoke(cmd))) {
                            command = cmd;

                            return command;
                        }
                    } catch (Throwable ignored) { }
                }
            }
        } catch (Throwable t) { }
        return command;
    }
}
