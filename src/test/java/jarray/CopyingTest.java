package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** Category G: copying semantics. */
class CopyingTest {

    @Test void copyIsIndependentForPrimitives() {
        JArray a = JArray.of(1, 2, 3);
        JArray b = a.copy();
        b.setInt(99, 0);
        a.add(4);
        assertEquals(1, a.getInt(0));
        assertEquals(3, b.getSize());
        assertEquals(99, b.getInt(0));
    }

    @Test void copyIsShallowForObjects() {
        StringBuilder sb = new StringBuilder("x");
        JArray a = JArray.of(sb);
        JArray b = a.copy();
        assertSame(a.get(0), b.get(0));
        sb.append("y");
        assertEquals("xy", b.get(0).toString());
    }

    @Test void copyPreservesMixedTypesAndNulls() {
        JArray a = JArray.of(1, "s", null, 2.5, 'c');
        JArray b = a.copy();
        assertEquals(a, b);
        assertEquals(DataType.CHAR, b.getType(4));
    }

    @Test void copyOfEmpty() {
        JArray b = new JArray().copy();
        assertTrue(b.isEmpty());
        b.add(1);
        assertEquals(1, b.getSize());
    }

    @Test void copyPreservesShape() {
        JArray a = JArray.of(1, 2, 3, 4, 5, 6).reshape(2, 3);
        JArray b = a.copy();
        assertArrayEquals(new int[]{2, 3}, b.getShape());
        assertFalse(b.isView());
        assertEquals(a, b);
    }

    @Test void copyOfOwnerIsNotInvalidatedByLaterGrowth() {
        JArray a = JArray.of(1, 2);
        JArray b = a.copy();
        a.add(3);
        assertEquals(2, b.getSize());
        assertEquals(2, b.getInt(1));
    }

    @Test void copyOfNonContiguousViewMaterializesLogicalOrder() {
        JArray base = JArray.of(1, 2, 3, 4, 5, 6).reshape(2, 3);
        JArray t = base.transpose();             // shape [3,2], non-contiguous
        JArray c = t.copy();
        assertFalse(c.isView());
        assertArrayEquals(new int[]{3, 2}, c.getShape());
        assertEquals(List.of(1, 4, 2, 5, 3, 6), c.toList());
        c.setInt(100, 0, 0);
        assertEquals(1, base.getInt(0, 0)); // independent
    }

    @Test void copyOfSliceIsPartialRegionCopy() {
        JArray a = JArray.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
        JArray s = a.slice(2, 8).copy();
        assertEquals(List.of(2, 3, 4, 5, 6, 7), s.toList());
        s.setInt(-1, 0);
        assertEquals(2, a.getInt(2));
        s.add(100); // copies are owners and can grow
        assertEquals(7, s.getSize());
    }

    @Test void copyOfStridedSlice() {
        JArray a = JArray.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
        assertEquals(List.of(1, 3, 5, 7, 9), a.slice(0, 1, 10, 2).copy().toList());
    }

    @Test void copyOfMixedViewStaysTyped() {
        JArray a = JArray.of(1, "a", 2.0, "b");
        JArray c = a.slice(1, 3).copy();
        assertEquals(List.of("a", 2.0), c.toList());
        assertEquals(DataType.DOUBLE, c.getType(1));
    }

    @Test void flattenCopiesAndIsOwner() {
        JArray a = JArray.of(1, 2, 3, 4).reshape(2, 2);
        JArray f = a.flatten();
        assertFalse(f.isView());
        assertArrayEquals(new int[]{4}, f.getShape());
        f.setInt(9, 0);
        assertEquals(1, a.getInt(0, 0));
    }

    @Test void largeCopyIsCorrect() {
        int n = 300_000;
        JArray a = new JArray(n);
        for (int i = 0; i < n; i++) a.add(i * 3);
        JArray b = a.copy();
        assertEquals(a, b);
        assertEquals((n - 1) * 3, b.getInt(n - 1));
    }
}
