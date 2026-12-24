package trackicons;

import bitwig.obf.dwF;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** A widget's parent and children. */
final class WidgetTree {
    /** The widget that contains this one or null. */
    static Object parentOf(final Object cur) {
        try {
            final Object p = cur instanceof dwF w ? w.oRH() : null; // Bitwig's own plain look-up: nothing else is asked or built
            return p != null && p != cur && p.getClass().getName().length() < 40 && inside(p).contains(cur) ? p : null;
        } catch (Throwable t) { return null; }
    }

    /** Adds every widget of this class name found at most `depth` levels below `w` to `out`. */
    static void findAllBelow(final Object w, final String className, final int depth, final List<Object> out) {
        if (w.getClass().getName().equals(className)) { out.add(w); return; }
        if (depth <= 0) return;
        for (final Object ch : children(w)) findAllBelow(ch, className, depth - 1, out);
    }

    /** Adds every widget at most `depth` levels below `w` (and `w`) that has a background style. */
    static void collectStyled(final Object w, final int depth, final List<Object> out) {
        if (TrackIconStore.call(w, "lcJ") != null) out.add(w);
        if (depth <= 0) return;
        for (final Object ch : children(w)) collectStyled(ch, depth - 1, out);
    }

    /** Finds a widget of this class name at most `depth` levels below `w`. */
    static Object findBelow(final Object w, final String className, final int depth) {
        if (w.getClass().getName().equals(className)) return w;
        if (depth <= 0) return null;
        for (final Object ch : children(w)) {
            final Object f = findBelow(ch, className, depth - 1);
            if (f != null) return f;
        }
        return null;
    }

    private static final class Kids {
        static final java.lang.invoke.MethodHandle OF;
        static {
            java.lang.invoke.MethodHandle h = null;
            for (Class<?> c = dwF.class; c != null && h == null; c = c.getSuperclass()) {
                try {
                    final Field f = c.getDeclaredField("jnK");
                    f.setAccessible(true);
                    h = java.lang.invoke.MethodHandles.lookup().unreflectGetter(f).asType(java.lang.invoke.MethodType.methodType(List.class, dwF.class));
                } catch (NoSuchFieldException | IllegalAccessException ignored) { /* further up */ }
            }
            OF = h;
        }
    }

    /** The widgets inside this one, as Bitwig keeps them: only to look through at once, while nothing can change them (painting, a mouse question). */
    static List<?> inside(final Object w) {
        try {
            if (w instanceof dwF d && (List<?>) (List) Kids.OF.invokeExact(d) instanceof List<?> l) return l;
        } catch (Throwable t) { /* none */ }
        return List.of();
    }

    /** The same, as a list of our own. */
    static List<Object> children(final Object w) { return new ArrayList<>(inside(w)); }

    private WidgetTree() { }
}
