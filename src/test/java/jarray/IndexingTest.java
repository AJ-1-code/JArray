package jarray;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Category E: indexing, 1-D and N-D. */
class IndexingTest {

    private final JArray one = JArray.of(10, 20, 30, 40);
    private JArray grid() { return JArray.of(1, 2, 3, 4, 5, 6).reshape(2, 3); }

    @Test void firstMiddleLast() {
        assertEquals(10, one.getInt(0));
        assertEquals(30, one.getInt(2));
        assertEquals(40, one.getInt(3));
    }

    @Test void outOfRange1D() {
        assertThrows(IndexOutOfBoundsException.class, () -> one.get(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> one.get(4));
        assertThrows(IndexOutOfBoundsException.class, () -> one.get(Integer.MAX_VALUE));
        assertThrows(IndexOutOfBoundsException.class, () -> one.get(Integer.MIN_VALUE));
        assertThrows(IndexOutOfBoundsException.class, () -> one.getInt(4));
        assertThrows(IndexOutOfBoundsException.class, () -> one.setInt(1, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> one.set(1, -1));
    }

    @Test void emptyArrayHasNoValidIndex() {
        assertThrows(IndexOutOfBoundsException.class, () -> new JArray().get(0));
    }

    @Test void ndCoordinates() {
        JArray g = grid();
        assertEquals(1, g.getInt(0, 0));
        assertEquals(3, g.getInt(0, 2));
        assertEquals(4, g.getInt(1, 0));
        assertEquals(6, g.getInt(1, 2));
        g.setInt(60, 1, 2);
        assertEquals(60, g.getInt(1, 2));
        assertEquals(60, g.getFlat(5));
    }

    @Test void ndBoundaryViolations() {
        JArray g = grid();
        assertThrows(IndexOutOfBoundsException.class, () -> g.get(2, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> g.get(0, 3));
        assertThrows(IndexOutOfBoundsException.class, () -> g.get(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> g.get(0, -1));
    }

    @Test void wrongNumberOfCoordinates() {
        JArray g = grid();
        assertThrows(IllegalArgumentException.class, () -> g.get(0));
        assertThrows(IllegalArgumentException.class, () -> g.get(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> one.get(0, 0));
        assertThrows(IllegalArgumentException.class, () -> g.getInt(1));
        assertThrows(IllegalArgumentException.class, () -> g.setInt(1, 1));
    }

    @Test void flatIndexBounds() {
        JArray g = grid();
        assertEquals(1, g.getFlat(0));
        assertEquals(6, g.getFlat(5));
        assertThrows(IndexOutOfBoundsException.class, () -> g.getFlat(6));
        assertThrows(IndexOutOfBoundsException.class, () -> g.getFlat(-1));
    }

    @Test void threeDimensionalRowMajorOrder() {
        JArray a = new JArray(2, 3, 4);
        for (int i = 0; i < 24; i++) a.add(i);
        for (int i = 0; i < 2; i++)
            for (int j = 0; j < 3; j++)
                for (int k = 0; k < 4; k++)
                    assertEquals(i * 12 + j * 4 + k, a.getInt(i, j, k));
        assertArrayEquals(new int[]{12, 4, 1}, a.getStrides());
    }

    @Test void fiveDimensionalIndexing() {
        JArray a = new JArray(2, 2, 2, 2, 2);
        for (int i = 0; i < 32; i++) a.add(i);
        assertEquals(31, a.getInt(1, 1, 1, 1, 1));
        assertEquals(21, a.getInt(1, 0, 1, 0, 1));
        assertEquals(5, a.getDimensionCount());
    }

    @Test void unequalDimensionSizes() {
        JArray a = new JArray(1, 7, 2);
        for (int i = 0; i < 14; i++) a.add(i);
        assertEquals(13, a.getInt(0, 6, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> a.get(1, 0, 0));
    }

    @Test void partiallyFilledNdArrayRejectsUnaddedElements() {
        JArray a = new JArray(2, 2);
        a.add(1);
        assertEquals(1, a.getInt(0, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> a.get(0, 1));
    }

    @Test void typedAccessOnNdUsesCoordinates() {
        JArray a = new JArray(2, 2);
        a.add(1.5); a.add(2.5); a.add(3.5); a.add(4.5);
        assertEquals(4.5, a.getDouble(1, 1));
        assertEquals(DataType.DOUBLE, a.getType(1, 1));
        assertEquals(DataType.DOUBLE, a.getFlatType(3));
    }

    @Test void swapByCoordinatesAndFlat() {
        JArray g = grid();
        g.swap(new int[]{0, 0}, new int[]{1, 2});
        assertEquals(6, g.getInt(0, 0));
        assertEquals(1, g.getInt(1, 2));
        g.swapFlat(0, 5);
        assertEquals(1, g.getInt(0, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> g.swapFlat(0, 6));
        assertThrows(IndexOutOfBoundsException.class, () -> g.swap(new int[]{0, 0}, new int[]{2, 0}));
    }
}
