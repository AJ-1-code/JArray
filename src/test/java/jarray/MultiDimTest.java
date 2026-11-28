package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** Category F: N-D functionality, views, and their semantics. */
class MultiDimTest {

    private static JArray seq(int n) { JArray a = new JArray(); for (int i = 0; i < n; i++) a.add(i); return a; }

    @Test void oneTwoThreeDimensionalConstructionAndOrder() {
        assertEquals(List.of(0, 1, 2, 3), seq(4).toList());
        assertEquals("[[0, 1], [2, 3]]", seq(4).reshape(2, 2).toString());
        assertEquals("[[[0, 1], [2, 3]], [[4, 5], [6, 7]]]", seq(8).reshape(2, 2, 2).toString());
    }

    @Test void reshapePreservesFlatOrderForManyShapes() {
        int[][] shapes = {{24}, {2, 12}, {12, 2}, {3, 8}, {4, 6}, {2, 3, 4}, {4, 3, 2}, {2, 2, 2, 3}, {1, 24}, {24, 1}, {1, 1, 24}};
        for (int[] s : shapes) {
            JArray r = seq(24).reshape(s);
            assertArrayEquals(s, r.getShape());
            assertEquals(seq(24).toList(), r.toList(), Arrays.toString(s));
        }
    }

    @Test void reshapeInfersOneDimension() {
        assertArrayEquals(new int[]{4, 6}, seq(24).reshape(4, -1).getShape());
        assertArrayEquals(new int[]{2, 3, 4}, seq(24).reshape(2, -1, 4).getShape());
        assertArrayEquals(new int[]{24}, seq(24).reshape(-1).getShape());
    }

    @Test void reshapeOfContiguousArrayIsAWriteThroughView() {
        JArray base = seq(6);
        JArray m = base.reshape(2, 3);
        assertTrue(m.isView());
        m.setInt(99, 1, 1);
        assertEquals(99, base.getInt(4));
        base.setInt(-5, 0);
        assertEquals(-5, m.getInt(0, 0));
    }

    @Test void transposeIsAWriteThroughViewWithSwappedShape() {
        JArray base = seq(6).reshape(2, 3);
        JArray t = base.transpose();
        assertArrayEquals(new int[]{3, 2}, t.getShape());
        assertEquals(base.getInt(1, 2), t.getInt(2, 1));
        t.setInt(77, 0, 1);
        assertEquals(77, base.getInt(1, 0));
    }

    @Test void transposeTwiceRestoresOriginal() {
        JArray base = seq(24).reshape(2, 3, 4);
        assertEquals(base, base.transpose().transpose().copy());
    }

    @Test void transposeWithExplicitAxes() {
        JArray base = seq(24).reshape(2, 3, 4);
        JArray t = base.transpose(1, 0, 2);
        assertArrayEquals(new int[]{3, 2, 4}, t.getShape());
        for (int i = 0; i < 2; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 4; k++)
            assertEquals(base.getInt(i, j, k), t.getInt(j, i, k));
    }

    @Test void flatteningOfTransposedViewFollowsLogicalOrder() {
        JArray t = seq(6).reshape(2, 3).transpose();
        assertEquals(List.of(0, 3, 1, 4, 2, 5), t.flatten().toList());
        assertEquals(List.of(0, 3, 1, 4, 2, 5), t.toList());
    }

    @Test void slicingAxis0And1() {
        JArray m = seq(12).reshape(3, 4);
        JArray rows = m.slice(1, 3);
        assertArrayEquals(new int[]{2, 4}, rows.getShape());
        assertEquals(4, rows.getInt(0, 0));
        JArray cols = m.slice(1, 1, 3);
        assertArrayEquals(new int[]{3, 2}, cols.getShape());
        assertEquals(List.of(1, 2, 5, 6, 9, 10), cols.toList());
    }

    @Test void slicingWithStep() {
        JArray a = seq(10);
        assertEquals(List.of(0, 3, 6, 9), a.slice(0, 0, 10, 3).toList());
        assertEquals(List.of(2, 4, 6), a.slice(0, 2, 7, 2).toList());
        assertEquals(List.of(5), a.slice(0, 5, 10, 5).toList());
    }

    @Test void emptySlicesAreValid() {
        JArray a = seq(5);
        assertEquals(0, a.slice(0, 0).getSize());
        assertEquals(0, a.slice(5, 5).getSize());
        assertEquals(0, a.slice(2, 2).getSize());
    }

    @Test void sliceOfSliceComposes() {
        JArray a = seq(20);
        JArray s2 = a.slice(0, 4, 16, 2).slice(1, 4); // [4,6,8,10,12,14] -> [6,8,10]
        assertEquals(List.of(6, 8, 10), s2.toList());
    }

    @Test void viewsWriteThroughBothDirections() {
        JArray a = seq(10);
        JArray v = a.slice(2, 6);
        v.setInt(100, 0);
        assertEquals(100, a.getInt(2));
        a.setInt(200, 5);
        assertEquals(200, v.getInt(3));
    }

    @Test void viewReflectsTypeChangingSetOnOwner() {
        JArray a = seq(4);
        JArray v = a.view();
        a.set("s", 1);
        assertEquals("s", v.get(1));
        v.set(2.5, 2);
        assertEquals(2.5, a.getDouble(2));
    }

    @Test void viewIsInvalidatedByStructuralChange() {
        JArray a = seq(4);
        JArray v = a.view();
        a.add(4);
        assertThrows(ConcurrentModificationException.class, () -> v.get(0));
        assertThrows(ConcurrentModificationException.class, () -> v.toList());
        assertThrows(ConcurrentModificationException.class, () -> v.copy());
        assertThrows(ConcurrentModificationException.class, () -> v.reshape(2, 2));
    }

    @Test void viewsCannotChangeSize() {
        JArray v = seq(4).view();
        assertThrows(UnsupportedOperationException.class, () -> v.add(1));
        assertThrows(UnsupportedOperationException.class, () -> v.removeAt(0));
        assertThrows(UnsupportedOperationException.class, v::clear);
    }

    @Test void selectReducesDimensionAndWritesThrough() {
        JArray m = seq(12).reshape(3, 4);
        JArray row = m.select(0, 1);
        assertArrayEquals(new int[]{4}, row.getShape());
        assertEquals(List.of(4, 5, 6, 7), row.toList());
        JArray col = m.select(1, 2);
        assertEquals(List.of(2, 6, 10), col.toList());
        col.setInt(-1, 1);
        assertEquals(-1, m.getInt(1, 2));
    }

    @Test void squeezeAndExpandDims() {
        JArray m = seq(6).reshape(1, 6, 1);
        assertArrayEquals(new int[]{6}, m.squeeze().getShape());
        assertArrayEquals(new int[]{6, 1}, m.squeeze(0).getShape());
        JArray e = seq(6).reshape(2, 3).expandDims(1);
        assertArrayEquals(new int[]{2, 1, 3}, e.getShape());
        assertEquals(5, e.getInt(1, 0, 2));
        assertArrayEquals(new int[]{2, 3, 1}, seq(6).reshape(2, 3).expandDims(2).getShape());
    }

    @Test void squeezeAllOnesYieldsSingleElement() {
        assertArrayEquals(new int[]{1}, seq(1).reshape(1, 1, 1).squeeze().getShape());
    }

    @Test void concatAlongEachAxis() {
        JArray a = seq(4).reshape(2, 2);
        JArray b = JArray.of(10, 11, 12, 13).reshape(2, 2);
        assertEquals("[[0, 1], [2, 3], [10, 11], [12, 13]]", a.concat(b).toString());
        assertEquals("[[0, 1, 10, 11], [2, 3, 12, 13]]", a.concat(b, 1).toString());
    }

    @Test void concatOfViewsAndMixedTypes() {
        JArray a = seq(6).reshape(2, 3).transpose();               // 3x2 non-contiguous
        JArray b = JArray.of("a", "b", "c", "d", "e", "f").reshape(3, 2);
        JArray c = a.concat(b, 1);
        assertArrayEquals(new int[]{3, 4}, c.getShape());
        assertEquals("[[0, 3, a, b], [1, 4, c, d], [2, 5, e, f]]", c.toString());
        assertFalse(c.isView());
    }

    @Test void concatIsACopy() {
        JArray a = seq(2); JArray b = seq(2);
        JArray c = a.concat(b);
        c.setInt(9, 0);
        assertEquals(0, a.getInt(0));
    }

    @Test void viewsOfViewsOfHigherDimensions() {
        JArray base = seq(120).reshape(2, 3, 4, 5);
        JArray v = base.transpose(3, 1, 0, 2).slice(1, 1, 3).select(2, 1);
        for (int i = 0; i < 5; i++) for (int j = 0; j < 2; j++) for (int k = 0; k < 4; k++)
            assertEquals(base.getInt(1, j + 1, k, i), v.getInt(i, j, k));
    }

    @Test void equalsHashCodeAcrossOwnerAndView() {
        JArray a = seq(6).reshape(2, 3);
        JArray b = seq(6).reshape(2, 3).copy();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, seq(6)); // different shape
    }

    @Test void reverseOnNonContiguousView() {
        JArray base = seq(6);
        JArray t = base.reshape(2, 3).transpose();
        t.reverse();
        assertEquals(List.of(5, 4, 3, 2, 1, 0), base.toList());
    }

    @Test void setShapeReshapesOwnerInPlaceWhenFull() {
        JArray a = seq(6);
        a.setShape(2, 3);
        assertEquals(5, a.getInt(1, 2));
        a.setShape(6);
        assertEquals(5, a.getInt(5));
    }

    @Test void fillOnViewOnlyTouchesViewRegion() {
        JArray base = seq(8);
        base.slice(2, 5).fill(-1);
        assertEquals(List.of(0, 1, -1, -1, -1, 5, 6, 7), base.toList());
    }

    @Test void fillOnStridedViewTouchesOnlyStridedElements() {
        JArray base = seq(8);
        base.slice(0, 0, 8, 2).fill(9);
        assertEquals(List.of(9, 1, 9, 3, 9, 5, 9, 7), base.toList());
    }
}
