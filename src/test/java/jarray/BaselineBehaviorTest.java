package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * CHARACTERIZATION tests: they pin down today's behaviour of the known API hazards (H1-H9 in the
 * audit). They are NOT endorsements. When a hazard is fixed deliberately, the matching test here
 * must be changed in the same commit, which makes every behavioural change visible in review.
 */
@Tag("baseline-behavior")
class BaselineBehaviorTest {

    @Test void h1_ndConstructorCreatesShapeWithZeroElements() {
        JArray a = new JArray(3, 4);
        assertEquals(0, a.getSize());
        assertThrows(IndexOutOfBoundsException.class, () -> a.get(0, 0));
    }

    @Test void h1_oneDimensionalArgumentIsCapacityNotSize() {
        assertEquals(0, new JArray(5).getSize());
    }

    @Test void h2_setTakesValueFirstSoSwappedIntArgumentsSilentlyCorrupt() {
        JArray a = JArray.of(10, 20, 30);
        a.set(1, 2);                        // author meant "index 1 := 2"; this writes 1 at index 2
        assertEquals(List.of(10, 20, 1), a.toList());
    }

    @Test void h3_ofStillTreatsAPrimitiveArrayAsOneElement_useFromArrayInstead() {
        assertEquals(1, JArray.of(new int[]{1, 2, 3}).getSize());          // unchanged, by design (any Object is storable)
        assertEquals(3, JArray.fromArray(new int[]{1, 2, 3}).getSize());   // the Phase 5 answer
        assertEquals(Object[].class, JArray.of(1, 2).toArray().getClass());
    }

    @Test void h4_shapeOverflowThrowsIllegalArgumentException() {   // was ArithmeticException before Phase 5
        assertThrows(IllegalArgumentException.class, () -> new JArray(100_000, 100_000));
    }

    @Test void h5_removeAtOnNdArrayLeavesShapeWithFewerElements() {
        JArray a = JArray.of(1, 2, 3, 4).reshape(2, 2).copy();
        a.removeAt(0);
        assertArrayEquals(new int[]{2, 2}, a.getShape());
        assertEquals(3, a.getSize());
    }

    @Test void h6_floatingPointEqualityUsesBitwiseDoubleEqualsSemantics() {
        assertEquals(1, JArray.of(1.0, Double.NaN).indexOf(Double.NaN));  // NaN found
        assertEquals(-1, JArray.of(0.0).indexOf(-0.0));                   // -0.0 != 0.0
        assertEquals(-1, JArray.of(1.0f).indexOf(1.0));                   // Float vs Double
    }

    @Test void h7_noWideningOnTypedReads() {
        assertThrows(IllegalStateException.class, () -> JArray.of(1).getDouble(0));
    }

    @Test void h9_reshapeOfNonContiguousViewSilentlyCopies() {
        JArray base = JArray.of(1, 2, 3, 4, 5, 6);
        JArray t = base.reshape(2, 3).transpose();       // non-contiguous
        JArray r = t.reshape(6);                          // copy, despite isView()==true
        assertTrue(r.isView());
        r.setInt(99, 0);
        assertEquals(1, base.getInt(0));                  // write did NOT reach the base
        JArray shared = base.reshape(3, 2);               // contiguous -> real view
        shared.setInt(99, 0, 0);
        assertEquals(99, base.getInt(0));
    }

    @Test void h10_emptyNdArrayIsPrintedWithShapeAndSize() {
        assertEquals("JArray(shape=[2, 2], size=0) []", new JArray(2, 2).toString());
    }
}
