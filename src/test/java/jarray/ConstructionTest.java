package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** Category A: construction. */
class ConstructionTest {

    @Test void defaultConstructionIsEmpty1D() {
        JArray a = new JArray();
        assertEquals(0, a.getSize());
        assertTrue(a.isEmpty());
        assertEquals(1, a.getDimensionCount());
        assertArrayEquals(new int[]{0}, a.getShape());
        assertFalse(a.isView());
    }

    @Test void singleDimensionArgIsInitialCapacityNotSize() {
        JArray a = new JArray(16);
        assertEquals(0, a.getSize());
        assertTrue(a.getCapacity() >= 16);
        a.add(1);
        assertEquals(1, a.getSize());
    }

    @Test void zeroCapacityIsAllowed() {
        JArray a = new JArray(0);
        assertEquals(0, a.getSize());
        a.add(1);
        assertEquals(1, a.getSize());
    }

    @Test void multiDimensionShapeIsRecorded() {
        JArray a = new JArray(2, 3, 4);
        assertArrayEquals(new int[]{2, 3, 4}, a.getShape());
        assertEquals(3, a.getDimensionCount());
        assertEquals(24, a.getCapacity());
        assertEquals(0, a.getSize()); // append-fill model
    }

    @Test void zeroSizedDimensionIsSupported() {
        JArray a = new JArray(0, 5);
        assertEquals(0, a.getCapacity());
        assertThrows(IllegalStateException.class, () -> a.add(1)); // full
    }

    @Test void negativeDimensionsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new JArray(-1));
        assertThrows(IllegalArgumentException.class, () -> new JArray(2, -3));
        assertThrows(IllegalArgumentException.class, () -> JArray.filled(0, -1));
        assertThrows(IllegalArgumentException.class, () -> JArray.filled(0, 2, -1));
    }

    @Test void nullAndEmptyShapeMeanEmpty1D() {
        assertEquals(0, new JArray((int[]) null).getSize());
        assertEquals(0, new JArray(new int[0]).getSize());
    }

    @Test void shapeOverflowIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new JArray(100_000, 100_000));
        assertThrows(IllegalArgumentException.class, () -> JArray.filled(0, 100_000, 100_000));
        assertThrows(IllegalArgumentException.class, () -> new JArray(65_536, 65_536));
    }

    @Test void largeButValidShapeCapacity() {
        JArray a = new JArray(1000, 1000);
        assertEquals(1_000_000, a.getCapacity());
    }

    @Test void ofCreatesTypedElements() {
        JArray a = JArray.of(1, 2, 3);
        assertEquals(3, a.getSize());
        assertEquals(DataType.INT, a.getType(0));
        assertEquals(1, a.getInt(0));
    }

    @Test void ofEmptyAndNullElements() {
        assertEquals(0, JArray.of().getSize());
        JArray a = JArray.of((Object) null, null);
        assertEquals(2, a.getSize());
        assertNull(a.get(0));
        assertEquals(DataType.OBJECT, a.getType(1));
    }

    @Test void ofObjectArrayExpandsElements() {
        assertEquals(3, JArray.of((Object[]) new Integer[]{1, 2, 3}).getSize());
        assertEquals(2, JArray.of("a", "b").getSize());
    }

    @Test void filledOneDimension() {
        JArray a = JArray.filled(7, 5);
        assertEquals(5, a.getSize());
        for (int i = 0; i < 5; i++) assertEquals(7, a.getInt(i));
    }

    @Test void filledMultiDimension() {
        JArray a = JArray.filled(1.5, 2, 3);
        assertArrayEquals(new int[]{2, 3}, a.getShape());
        assertEquals(6, a.getSize());
        assertEquals(1.5, a.getDouble(1, 2));
    }

    @Test void filledWithZeroSizeDimension() {
        assertEquals(0, JArray.filled(1, 0).getSize());
        assertEquals(0, JArray.filled(1, 3, 0).getSize());
    }

    @Test void filledWithNullValue() {
        JArray a = JArray.filled(null, 3);
        assertEquals(3, a.getSize());
        assertNull(a.get(2));
    }

    @Test void fromCollectionsViaAddAll() {
        JArray a = new JArray();
        a.addAll(List.of(1, 2, 3));
        a.addAll(new LinkedHashSet<>(List.of(4, 5)));
        assertEquals(5, a.getSize());
        assertEquals(DataType.INT, a.getType(4));
    }

    @Test void addAllNullCollectionThrows() {
        assertThrows(NullPointerException.class, () -> new JArray().addAll((Iterable<?>) null));
    }

    @Test void addAllEmptyCollectionIsNoOp() {
        JArray a = JArray.of(1);
        a.addAll(List.of());
        assertEquals(1, a.getSize());
    }

    @Test void addAllSnapshotsSelf() {
        JArray a = JArray.of(1, 2);
        a.addAll(a);
        assertEquals(List.of(1, 2, 1, 2), a.toList());
    }
}
