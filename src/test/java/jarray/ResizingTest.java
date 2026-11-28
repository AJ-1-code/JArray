package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** Category D: dynamic resizing; values verified after every structural change. */
class ResizingTest {

    private static void assertMatches(JArray a, List<Integer> ref) {
        assertEquals(ref.size(), a.getSize());
        for (int i = 0; i < ref.size(); i++) assertEquals(ref.get(i), a.get(i), "index " + i);
    }

    @Test void growOneAtATimeAcrossManyCapacityBoundaries() {
        JArray a = new JArray();
        List<Integer> ref = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            a.add(i);
            ref.add(i);
            if (i < 40 || i % 997 == 0) assertMatches(a, ref);
        }
        assertMatches(a, ref);
    }

    @Test void growByLargeBulkAmounts() {
        JArray a = new JArray();
        List<Integer> bulk = new ArrayList<>();
        for (int i = 0; i < 100_000; i++) bulk.add(i);
        a.addAll(bulk);
        assertMatches(a, bulk);
        a.addAll(bulk);
        assertEquals(200_000, a.getSize());
        assertEquals(99_999, a.getInt(199_999));
    }

    @Test void ensureCapacityDoesNotChangeSizeOrContent() {
        JArray a = JArray.of(1, 2, 3);
        a.ensureCapacity(1000);
        assertEquals(3, a.getSize());
        assertTrue(a.getCapacity() >= 1000);
        assertEquals(List.of(1, 2, 3), a.toList());
        a.ensureCapacity(1); // no shrink
        assertTrue(a.getCapacity() >= 1000);
    }

    @Test void ensureCapacityOnEmptyUntypedArrayIsHonoredByFirstAdd() {
        JArray a = new JArray();
        a.ensureCapacity(500);
        a.add(1.5);
        assertTrue(a.getCapacity() >= 500);
    }

    @Test void ensureCapacityNegativeOrZeroIsNoOp() {
        JArray a = JArray.of(1);
        a.ensureCapacity(0);
        a.ensureCapacity(-10);
        assertEquals(1, a.getSize());
    }

    @Test void removeFirstMiddleLast() {
        JArray a = JArray.of(0, 1, 2, 3, 4, 5, 6);
        a.removeAt(0);
        assertEquals(List.of(1, 2, 3, 4, 5, 6), a.toList());
        a.removeAt(2);
        assertEquals(List.of(1, 2, 4, 5, 6), a.toList());
        a.removeAt(a.getSize() - 1);
        assertEquals(List.of(1, 2, 4, 5), a.toList());
    }

    @Test void removeDownToEmptyThenReuseWithDifferentType() {
        JArray a = JArray.of(1, 2, 3);
        a.removeAt(2); a.removeAt(1); a.removeAt(0);
        assertTrue(a.isEmpty());
        a.add("now strings");
        a.add("again");
        assertEquals(DataType.OBJECT, a.getType(0));
        assertEquals(2, a.getSize());
    }

    @Test void clearThenReuse() {
        JArray a = JArray.of(1, "x", 2.0);
        a.clear();
        assertEquals(0, a.getSize());
        a.add(5L);
        assertEquals(5L, a.getLong(0));
    }

    @Test void clearOnEmptyIsHarmless() {
        JArray a = new JArray();
        a.clear();
        a.clear();
        assertTrue(a.isEmpty());
    }

    @Test void insertAtAllPositions() {
        for (int pos = 0; pos <= 5; pos++) {
            JArray a = JArray.of(0, 1, 2, 3, 4);
            List<Integer> ref = new ArrayList<>(List.of(0, 1, 2, 3, 4));
            a.insert(pos, 99);
            ref.add(pos, 99);
            assertMatches(a, ref);
        }
    }

    @Test void insertDifferentTypeIntoMiddle() {
        JArray a = JArray.of(1, 2, 3);
        a.insert(1, "mid");
        assertEquals(List.of(1, "mid", 2, 3), a.toList());
        assertEquals(DataType.OBJECT, a.getType(1));
        assertEquals(DataType.INT, a.getType(2));
    }

    @Test void insertAllBulkSameAndMixedTypes() {
        JArray a = JArray.of(1, 2);
        a.insertAll(1, List.of(10, 11, 12));
        assertEquals(List.of(1, 10, 11, 12, 2), a.toList());
        a.insertAll(0, List.of("a", 2.5));
        assertEquals(List.of("a", 2.5, 1, 10, 11, 12, 2), a.toList());
    }

    @Test void removeByValueRemovesFirstOnly() {
        JArray a = JArray.of(5, 6, 5, 7);
        assertTrue(a.remove(5));
        assertEquals(List.of(6, 5, 7), a.toList());
        assertFalse(a.remove(42));
        assertFalse(a.remove("nope"));
    }

    @Test void removeAllByValueCounts() {
        JArray a = JArray.of(1, 2, 1, 3, 1);
        assertEquals(3, a.removeAll(1));
        assertEquals(List.of(2, 3), a.toList());
        assertEquals(0, a.removeAll(99));
    }

    @Test void growShrinkCyclesKeepData() {
        JArray a = new JArray();
        Deque<Integer> ref = new ArrayDeque<>();
        Random r = new Random(7);
        for (int round = 0; round < 50; round++) {
            int grow = r.nextInt(500);
            for (int i = 0; i < grow; i++) { int v = r.nextInt(); a.add(v); ref.addLast(v); }
            int shrink = Math.min(ref.size(), r.nextInt(500));
            for (int i = 0; i < shrink; i++) { a.removeAt(a.getSize() - 1); ref.removeLast(); }
            assertEquals(ref.size(), a.getSize());
            int idx = 0;
            for (int v : ref) assertEquals(v, a.getInt(idx++));
        }
    }

    @Test void orphanHeavyMixedWorkloadStaysCorrect() {
        // Repeated type-changing sets create orphans internally; compaction must not corrupt data.
        JArray a = JArray.of(0, 1, 2, 3, 4, 5, 6, 7);
        Object[] ref = {0, 1, 2, 3, 4, 5, 6, 7};
        for (int round = 0; round < 2000; round++) {
            int i = round % 8;
            Object v = (round % 3 == 0) ? (Object) ("s" + round) : (round % 3 == 1) ? (Object) (double) round : (Object) round;
            a.set(v, i);
            ref[i] = v;
        }
        assertArrayEquals(ref, a.toArray());
    }

    @Test void manyRemovalsOnMixedArrayTriggerCompactionSafely() {
        JArray a = new JArray();
        List<Object> ref = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            Object v = (i % 2 == 0) ? (Object) i : (Object) ("x" + i);
            a.add(v); ref.add(v);
        }
        Random r = new Random(3);
        while (ref.size() > 5) {
            int i = r.nextInt(ref.size());
            a.removeAt(i); ref.remove(i);
        }
        assertEquals(ref, a.toList());
    }

    @Test void appendGrowthIsAmortized() {
        // Behavioural guard against O(n^2) append: capacity may change only O(log n) times.
        JArray a = new JArray();
        int changes = 0, last = a.getCapacity();
        for (int i = 0; i < 200_000; i++) {
            a.add(i);
            int cap = a.getCapacity();
            if (cap != last) { changes++; last = cap; }
        }
        assertTrue(changes <= 45, "capacity changed " + changes + " times for 200k appends");
    }

    @Test void mixedTypeAppendGrowthIsAmortized() {
        JArray a = new JArray();
        int changes = 0, last = a.getCapacity();
        for (int i = 0; i < 100_000; i++) {
            if ((i & 1) == 0) a.add(i); else a.add("s");
            int cap = a.getCapacity();
            if (cap != last) { changes++; last = cap; }
        }
        assertTrue(changes <= 45, "capacity changed " + changes + " times for 100k mixed appends");
    }

    @Test void preallocatedCapacityAvoidsRegrowth() {
        JArray a = new JArray(50_000);
        int cap = a.getCapacity();
        for (int i = 0; i < 50_000; i++) a.add(i);
        assertEquals(cap, a.getCapacity());
    }
}
