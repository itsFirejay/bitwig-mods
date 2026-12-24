package trackicons;

import bml.api.Bml;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Small helpers for reading a track's name, properties and height. */
final class TrackIconStore {
    private static final Bml.Mod MOD = Bml.mod("ui-colors-plus");

    private TrackIconStore() { }

    /** The track's current height (clip_lane_height), or -1. */
    static int heightOf(final Object track) {
        try {
            final Object settings = call(findProperty(track, "display_settings"), "Bqk");
            final Object height = findProperty(settings, "clip_lane_height");
            final Object now = height == null ? null : call(height, "getIntegerValue");
            return now instanceof Integer i ? i : -1;
        } catch (Throwable t) { return -1; }
    }

    /** Sets the track's height exactly. */
    static void setHeight(final Object track, final int px) {
        try {
            final Object settings = call(findProperty(track, "display_settings"), "Bqk");
            final Object height = findProperty(settings, "clip_lane_height");
            if (height == null) { MOD.log("clip_lane_height not found for \"" + nameOf(track) + "\""); return; }
            for (final Method m : height.getClass().getMethods()) {
                if (m.getName().equals("setIntegerValue") && m.getParameterCount() == 1) { m.setAccessible(true); m.invoke(height, px); return; }
            }
        } catch (Throwable t) { MOD.log("Could not set the track height", t); }
    }

    /** The property with this member name in an object's property list (Tuv), or null. */
    static Object findProperty(final Object owner, final String member) {
        final Object props = call(owner, "Tuv");
        if (props instanceof Collection<?> c) {
            for (final Object p : c) if (member.equals(String.valueOf(call(p, "ymo")))) return p;
        }
        return null;
    }

    static String nameOf(final Object track) {
        return String.valueOf(call(track, "iVK"));
    }

    private static final java.util.Map<Class<?>, java.util.Map<String, java.util.Optional<Method>>> METHODS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Calls a no-argument method by name, looking through the class and its parents. Returns null on any failure. The search is done once per class and name. */
    static Object call(final Object target, final String name) {
        if (target == null) return null;
        try {
            final java.util.Map<String, java.util.Optional<Method>> of = METHODS.computeIfAbsent(target.getClass(), k -> new java.util.concurrent.ConcurrentHashMap<>());
            java.util.Optional<Method> m = of.get(name);
            if (m == null) of.put(name, m = java.util.Optional.ofNullable(find(target.getClass(), name)));
            return m.isEmpty() ? null : m.get().invoke(target);
        } catch (Throwable t) { return null; }
    }

    private static Method find(final Class<?> of, final String name) {
        final List<Class<?>> all = new ArrayList<>();
        for (Class<?> c = of; c != null && c != Object.class; c = c.getSuperclass()) all.add(c);
        all.addAll(allInterfaces(of, new ArrayList<>()));
        for (final Class<?> c : all) {
            for (final Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 0) { m.setAccessible(true); return m; }
            }
        }
        return null;
    }

    private static List<Class<?>> allInterfaces(final Class<?> c, final List<Class<?>> out) {
        if (c == null) return out;
        for (final Class<?> i : c.getInterfaces()) { if (!out.contains(i)) { out.add(i); allInterfaces(i, out); } }
        return allInterfaces(c.getSuperclass(), out);
    }
}
