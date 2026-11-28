package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** Category C: object payloads. */
class ObjectTypesTest {

    record Point(int x, int y) {}

    @Test void stringsRoundTrip() {
        JArray a = JArray.of("a", "bb", "");
        assertEquals("bb", a.get(1));
        assertEquals(DataType.OBJECT, a.getType(0));
    }

    @Test void customClassesPreserveIdentity() {
        Point p = new Point(1, 2);
        JArray a = new JArray();
        a.add(p);
        assertSame(p, a.get(0));
    }

    @Test void repeatedReferencesAreAllowed() {
        Object o = new Object();
        JArray a = JArray.of(o, o, o);
        assertSame(a.get(0), a.get(2));
        assertEquals(3, a.count(o));
    }

    @Test void equalsBasedSearchUsesObjectEquals() {
        JArray a = JArray.of(new Point(1, 2), new Point(3, 4));
        assertEquals(1, a.indexOf(new Point(3, 4)));
        assertTrue(a.contains(new Point(1, 2)));
        assertFalse(a.contains(new Point(9, 9)));
    }

    @Test void nullsAreStorableAndSearchable() {
        JArray a = JArray.of("a", null, "b", null);
        assertEquals(1, a.indexOf(null));
        assertEquals(3, a.lastIndexOf(null));
        assertEquals(2, a.count(null));
        assertEquals(2, a.removeAll(null));
        assertEquals(2, a.getSize());
    }

    @Test void nullInPrimitiveArrayConvertsToMixed() {
        JArray a = JArray.of(1, 2);
        a.add((Object) null);
        assertNull(a.get(2));
        assertEquals(2, a.getInt(1));
    }

    private static void gcUntilCleared(java.lang.ref.WeakReference<Object> ref) {
        for (int i = 0; i < 30 && ref.get() != null; i++) {
            System.gc();
            byte[] pressure = new byte[1 << 20]; // nudge the collector
            if (pressure.length == 0) break;
        }
    }

    @Test void removingTheLastObjectDoesNotLeaveItReachable() {
        // A stale slot only exists when the removed element sits in the LAST slot,
        // so that is the case that must be exercised.
        Object o = new Object();
        java.lang.ref.WeakReference<Object> ref = new java.lang.ref.WeakReference<>(o);
        JArray a = new JArray();
        a.add("keep");
        a.add(o);
        o = null;
        a.removeAt(1);
        gcUntilCleared(ref);
        assertNull(ref.get(), "removed element still strongly reachable from JArray");
        assertEquals(1, a.getSize());
    }

    @Test void removingAFirstObjectAlsoReleasesIt() {
        Object o = new Object();
        java.lang.ref.WeakReference<Object> ref = new java.lang.ref.WeakReference<>(o);
        JArray a = new JArray();
        a.add(o);
        a.add("keep");
        a.add("keep2");
        o = null;
        a.removeAt(0);
        gcUntilCleared(ref);
        assertNull(ref.get());
    }

    @Test void clearedObjectsAreNotRetained() {
        Object o = new Object();
        java.lang.ref.WeakReference<Object> ref = new java.lang.ref.WeakReference<>(o);
        JArray a = new JArray();
        a.add(o);
        o = null;
        a.clear();
        gcUntilCleared(ref);
        assertNull(ref.get());
    }

    @Test void removeAllReleasesObjects() {
        Object o = new Object();
        java.lang.ref.WeakReference<Object> ref = new java.lang.ref.WeakReference<>(o);
        JArray a = JArray.of("x", o);
        a.removeAll(o);
        o = null;
        gcUntilCleared(ref);
        assertNull(ref.get());
    }

    @Test void mixedObjectAndPrimitiveRemovalReleasesObject() {
        Object o = new Object();
        java.lang.ref.WeakReference<Object> ref = new java.lang.ref.WeakReference<>(o);
        JArray a = JArray.of(1, o, 2.0);
        o = null;
        a.removeAt(1);
        gcUntilCleared(ref);
        assertNull(ref.get());
    }

    @Test void typedGettersRejectObjects() {
        JArray a = JArray.of("x");
        assertThrows(IllegalStateException.class, () -> a.getInt(0));
    }

    @Test void numbersOutsideTheEightPrimitivesAreObjects() {
        JArray a = JArray.of(new java.math.BigDecimal("1.5"));
        assertEquals(DataType.OBJECT, a.getType(0));
        assertEquals(new java.math.BigDecimal("1.5"), a.get(0));
    }

    @Test void integerAndLongAreDistinctForEquality() {
        JArray a = JArray.of(1, 1L);
        assertEquals(0, a.indexOf(1));
        assertEquals(1, a.indexOf(1L));
        assertEquals(-1, a.indexOf((short) 1));
    }

    @Test void arraysOfPrimitivesAreSingleObjects() {
        // Documented pitfall until fromArray()/ofInts() exist.
        assertEquals(1, JArray.of(new int[]{1, 2, 3}).getSize());
    }
}
