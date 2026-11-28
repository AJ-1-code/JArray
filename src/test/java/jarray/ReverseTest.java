package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** reverse() reverses the logical flat order, for every storage kind and every kind of array or view. */
class ReverseTest {

    private static JArray build(DataType t, int n) {
        JArray a = new JArray();
        for (int i = 0; i < n; i++) {
            switch (t) {
                case BYTE -> a.add((byte) i); case SHORT -> a.add((short) (i * 3)); case INT -> a.add(i * 7); case LONG -> a.add(i * 11L);
                case FLOAT -> a.add(i * 0.5f); case DOUBLE -> a.add(i * 0.25); case CHAR -> a.add((char) ('a' + i)); case BOOLEAN -> a.add(i % 3 == 0);
                default -> a.add("o" + i);
            }
        }
        return a;
    }

    @Test void everyTypeAndSizeMatchesListReversal() {
        for (DataType t : DataType.values()) for (int n = 0; n <= 9; n++) {
            JArray a = build(t, n);
            List<Object> expected = new ArrayList<>(a.toList());
            Collections.reverse(expected);
            a.reverse();
            assertEquals(expected, a.toList(), t + " n=" + n);
        }
    }

    @Test void mixedArraysKeepEveryValueAndItsType() {
        JArray a = JArray.of(1, "b", 2.5, 'c', null, 7L, true);
        List<Object> expected = new ArrayList<>(a.toList());
        Collections.reverse(expected);
        a.reverse();
        assertEquals(expected, a.toList());
        assertEquals(DataType.BOOLEAN, a.getType(0));
        assertEquals(DataType.LONG, a.getType(1));
        assertEquals(DataType.INT, a.getType(6));
        a.add(99);                                    // still a fully working array afterwards
        assertEquals(99, a.getInt(7));
    }

    @Test void reversingAContiguousViewTouchesOnlyItsRegion() {
        for (DataType t : new DataType[]{DataType.INT, DataType.OBJECT}) {
            JArray a = build(t, 10);
            List<Object> expected = new ArrayList<>(a.toList());
            Collections.reverse(expected.subList(3, 8));
            a.slice(3, 8).reverse();
            assertEquals(expected, a.toList(), t.toString());
        }
        JArray mixed = JArray.of(1, "x", 2.0, "y", 3, "z");
        mixed.slice(1, 5).reverse();                  // the region ["x", 2.0, "y", 3] becomes [3, "y", 2.0, "x"]
        assertEquals(Arrays.asList(1, 3, "y", 2.0, "x", "z"), mixed.toList());
    }

    @Test void twoDimensionalArrayReversesFlatWhichIsA180DegreeRotation() {
        JArray m = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3).copy();
        m.reverse();
        assertEquals(6, m.getInt(0, 0));
        assertEquals(1, m.getInt(1, 2));
        assertArrayEquals(new int[]{2, 3}, m.getShape());
    }

    @Test void nonContiguousViewsStillUseTheGenericPathCorrectly() {
        JArray base = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3).copy();
        JArray ref = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3).copy();
        List<Object> logical = new ArrayList<>(ref.transpose().toList());
        Collections.reverse(logical);
        JArray t = ref.transpose();
        t.reverse();
        assertEquals(logical, t.toList());
    }

    @Test void reversingTwiceRestoresTheOriginal() {
        JArray a = build(DataType.DOUBLE, 1001);
        JArray copy = a.copy();
        a.reverse(); a.reverse();
        assertEquals(copy, a);
    }

    @Test void staleViewsAreStillDetected() {
        JArray owner = build(DataType.INT, 6);
        JArray view = owner.view();
        owner.add(1);
        assertThrows(ConcurrentModificationException.class, view::reverse);
    }
}
