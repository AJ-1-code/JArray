package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** fromArray / toXArray / zeros / filled / copyFrom, and the shape-overflow exception type (H3, H4, H1). */
class Phase5ApiTest {

    // ------------------------------------------------------------------ fromArray / toXArray

    @Test void intsRoundTripAndAreCopies() {
        int[] src = {Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE};
        JArray a = JArray.fromArray(src);
        assertEquals(DataType.INT, a.getType(0));
        assertEquals(5, a.getSize());
        src[0] = 99;                                   // input mutation must not leak in
        assertEquals(Integer.MIN_VALUE, a.getInt(0));
        int[] out = a.toIntArray();
        assertArrayEquals(new int[]{Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE}, out);
        out[1] = 42;                                   // output mutation must not leak back
        assertEquals(-1, a.getInt(1));
    }

    @Test void everyPrimitiveTypeRoundTripsBitExactly() {
        assertArrayEquals(new byte[]{Byte.MIN_VALUE, 0, Byte.MAX_VALUE}, JArray.fromArray(new byte[]{Byte.MIN_VALUE, 0, Byte.MAX_VALUE}).toByteArray());
        assertArrayEquals(new short[]{Short.MIN_VALUE, 7, Short.MAX_VALUE}, JArray.fromArray(new short[]{Short.MIN_VALUE, 7, Short.MAX_VALUE}).toShortArray());
        assertArrayEquals(new long[]{Long.MIN_VALUE, 0, Long.MAX_VALUE}, JArray.fromArray(new long[]{Long.MIN_VALUE, 0, Long.MAX_VALUE}).toLongArray());
        assertArrayEquals(new char[]{'\0', 'a', '\uffff'}, JArray.fromArray(new char[]{'\0', 'a', '\uffff'}).toCharArray());
        assertArrayEquals(new boolean[]{true, false, true}, JArray.fromArray(new boolean[]{true, false, true}).toBooleanArray());
        float[] f = {Float.NaN, -0.0f, Float.POSITIVE_INFINITY, Float.MIN_VALUE};
        float[] fo = JArray.fromArray(f).toFloatArray();
        for (int i = 0; i < f.length; i++) assertEquals(Float.floatToRawIntBits(f[i]), Float.floatToRawIntBits(fo[i]));
        double[] d = {Double.NaN, -0.0, Double.NEGATIVE_INFINITY, Double.MAX_VALUE};
        double[] dout = JArray.fromArray(d).toDoubleArray();
        for (int i = 0; i < d.length; i++) assertEquals(Double.doubleToRawLongBits(d[i]), Double.doubleToRawLongBits(dout[i]));
    }

    @Test void fromArrayResultIsAnOrdinaryGrowableOwner() {
        JArray a = JArray.fromArray(new int[]{1, 2, 3});
        assertFalse(a.isView());
        a.add(4);
        a.add("x");                                    // may become mixed like any other array
        assertEquals(List.of(1, 2, 3, 4, "x"), a.toList());
    }

    @Test void emptyArraysAreSupportedAndExportAsEmpty() {
        JArray e = JArray.fromArray(new int[0]);
        assertEquals(0, e.getSize());
        e.add(2.5);
        assertEquals(2.5, e.getDouble(0));
        assertEquals(0, new JArray().toIntArray().length);
        assertEquals(0, new JArray().toDoubleArray().length);
    }

    @Test void nullInputIsRejected() {
        assertThrows(NullPointerException.class, () -> JArray.fromArray((int[]) null));
        assertThrows(NullPointerException.class, () -> JArray.fromArray((double[]) null));
    }

    @Test void exportRejectsWrongOrMixedTypesAndLeavesArrayIntact() {
        JArray ints = JArray.of(1, 2, 3);
        assertThrows(IllegalStateException.class, ints::toDoubleArray);
        assertThrows(IllegalStateException.class, ints::toLongArray);
        JArray mixed = JArray.of(1, 2, "x");
        assertThrows(IllegalStateException.class, mixed::toIntArray);
        assertEquals(List.of(1, 2, "x"), mixed.toList());
        // a mixed array whose elements all happen to be ints is NOT exportable by accident:
        JArray was = JArray.of(1, "x", 2); was.removeAt(1);
        assertArrayEquals(new int[]{1, 2}, was.toIntArray());
    }

    @Test void ndAndViewExportFollowLogicalRowMajorOrder() {
        JArray m = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 6}, m.toIntArray());
        assertArrayEquals(new int[]{1, 4, 2, 5, 3, 6}, m.transpose().toIntArray());
        assertArrayEquals(new int[]{2, 3, 5, 6}, m.slice(1, 1, 3).toIntArray());
        assertArrayEquals(new int[]{1, 3}, m.select(0, 0).slice(0, 0, 3, 2).toIntArray());
    }

    // ------------------------------------------------------------------ zeros / filled

    @Test void zerosIsFullyReadableForEveryTypeAndShape() {
        for (DataType t : DataType.values()) {
            JArray z = JArray.zeros(t, 3, 4);
            assertArrayEquals(new int[]{3, 4}, z.getShape());
            assertEquals(12, z.getSize());
            for (int i = 0; i < 3; i++) for (int j = 0; j < 4; j++) {
                Object v = z.get(i, j);
                switch (t) {
                    case BYTE -> assertEquals((byte) 0, v); case SHORT -> assertEquals((short) 0, v);
                    case INT -> assertEquals(0, v); case LONG -> assertEquals(0L, v);
                    case FLOAT -> assertEquals(0f, v); case DOUBLE -> assertEquals(0.0, v);
                    case CHAR -> assertEquals('\0', v); case BOOLEAN -> assertEquals(false, v);
                    default -> assertNull(v);
                }
            }
            assertEquals(t, z.getType(1, 1));
        }
    }

    @Test void zerosCanBeWrittenAndGrown() {
        JArray z = JArray.zeros(DataType.INT, 2, 2);
        z.setInt(7, 1, 1);
        assertEquals(7, z.getInt(1, 1));
        assertThrows(IllegalStateException.class, () -> z.add(1));        // an N-D shape is full
        JArray row = JArray.zeros(DataType.DOUBLE, 3);
        row.add(1.5);
        assertEquals(4, row.getSize());
    }

    @Test void zerosShapeEdgeCases() {
        assertEquals(0, JArray.zeros(DataType.INT, 0).getSize());
        assertEquals(0, JArray.zeros(DataType.INT, 3, 0).getSize());
        assertThrows(IllegalArgumentException.class, () -> JArray.zeros(DataType.INT, -1));
        assertThrows(NullPointerException.class, () -> JArray.zeros(null, 2));
    }

    @Test void filledMatchesTheOldAppendLoopForEveryValueKind() {
        Object[] values = {7, -3L, 1.5, 2.5f, (short) 9, (byte) -2, 'q', true, false, "s", null,
            0, 0.0, -0.0, Double.NaN, 0f, -0.0f, Float.NaN, '\0', (byte) 0, (short) 0, 0L};
        for (Object v : values) for (int[] shape : new int[][]{{0}, {1}, {7}, {2, 3}, {3, 0}, {2, 2, 2}}) {
            JArray fast = JArray.filled(v, shape);
            JArray reference = new JArray(shape);
            int n = 1; for (int d : shape) n *= d;
            for (int i = 0; i < n; i++) reference.add(v);
            assertEquals(reference, fast, "value " + v + " shape " + Arrays.toString(shape));
            if (n > 0) assertEquals(DataType.of(v), fast.getFlatType(0));
        }
    }

    @Test void filledNegativeZeroKeepsItsSign() {
        assertEquals(Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(JArray.filled(-0.0, 3).getDouble(2)));
        assertEquals(Float.floatToRawIntBits(-0.0f), Float.floatToRawIntBits(JArray.filled(-0.0f, 3).getFloat(2)));
    }

    // ------------------------------------------------------------------ copyFrom

    @Test void copyFromSameTypeContiguous() {
        JArray dst = JArray.zeros(DataType.INT, 2, 3);
        JArray src = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);
        assertSame(dst, dst.copyFrom(src));
        assertEquals(src, dst);
        src.setInt(99, 0, 0);
        assertEquals(1, dst.getInt(0, 0));            // independent copy of the data
    }

    @Test void copyFromWritesAThroughRegionOfALargerArray() {
        JArray map = JArray.zeros(DataType.INT, 6, 6);
        JArray tile = JArray.fromArray(new int[]{1, 2, 3, 4}).reshape(2, 2);
        JArray region = map.slice(0, 2, 4).slice(1, 3, 5);       // rows 2-3, cols 3-4 (non-contiguous)
        region.copyFrom(tile);
        for (int r = 0; r < 6; r++) for (int c = 0; c < 6; c++) {
            boolean inside = r >= 2 && r < 4 && c >= 3 && c < 5;
            assertEquals(inside ? tile.getInt(r - 2, c - 3) : 0, map.getInt(r, c), r + "," + c);
        }
    }

    @Test void copyFromHandlesOverlappingRegionsOfTheSameArray() {
        for (int shift = -3; shift <= 3; shift++) {
            JArray a = JArray.fromArray(new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9});
            int[] expected = a.toIntArray();
            int from = Math.max(0, shift), to = Math.max(0, -shift);      // dst starts at `to`, src at `from`
            int len = 7;
            int[] snapshot = expected.clone();
            System.arraycopy(snapshot, from, expected, to, len);
            a.slice(0, to, to + len).copyFrom(a.slice(0, from, from + len));
            assertArrayEquals(expected, a.toIntArray(), "shift " + shift);
        }
    }

    @Test void copyFromOverlappingNonContiguousViewsOfOneStorage() {
        JArray base = JArray.fromArray(new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11}).reshape(3, 4).copy();
        JArray ref = base.copy();
        // dst: even columns of rows 0-1 ; src: the same cells shifted down by one row
        JArray dst = base.slice(0, 0, 2).slice(1, 0, 4, 2);
        JArray src = base.slice(0, 1, 3).slice(1, 0, 4, 2);
        List<Object> snapshot = new ArrayList<>(src.copy().toList());
        dst.copyFrom(src);
        int k = 0;
        for (int r = 0; r < 2; r++) for (int c = 0; c < 4; c += 2) ref.setInt((Integer) snapshot.get(k++), r, c);
        assertEquals(ref, base);
    }

    @Test void copyFromOverlappingViewsMovingTowardLaterCells() {
        // dst is src shifted DOWN one row: a naive forward copy would read cells it already overwrote.
        JArray base = JArray.fromArray(new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11}).reshape(3, 4).copy();
        JArray ref = base.copy();
        JArray src = base.slice(0, 0, 2).slice(1, 0, 4, 2);     // rows 0-1, even columns (non-contiguous)
        JArray dst = base.slice(0, 1, 3).slice(1, 0, 4, 2);     // rows 1-2, even columns, overlaps src's row 1
        List<Object> snapshot = new ArrayList<>(src.copy().toList());
        dst.copyFrom(src);
        int k = 0;
        for (int r = 1; r < 3; r++) for (int c = 0; c < 4; c += 2) ref.setInt((Integer) snapshot.get(k++), r, c);
        assertEquals(ref, base);
    }

    @Test void copyFromOverlappingMixedTypeRegionsMovingTowardLaterCells() {
        JArray a = JArray.of("a", 1, "b", 2.5, "c", 3);
        List<Object> expected = new ArrayList<>(a.toList());
        List<Object> snapshot = new ArrayList<>(expected.subList(0, 4));
        for (int i = 0; i < 4; i++) expected.set(2 + i, snapshot.get(i));
        a.slice(0, 2, 6).copyFrom(a.slice(0, 0, 4));
        assertEquals(expected, a.toList());
    }

    @Test void copyFromBetweenDifferentlyStridedViewsForEveryUniformType() {
        for (DataType ty : new DataType[]{DataType.BYTE, DataType.SHORT, DataType.INT, DataType.LONG, DataType.FLOAT, DataType.DOUBLE, DataType.CHAR, DataType.BOOLEAN, DataType.OBJECT}) {
            JArray src = JArray.zeros(ty, 4, 5, 6);
            JArray dst = JArray.zeros(ty, 5, 6, 4);
            int n = 4 * 5 * 6;
            JArray fill = new JArray(4, 5, 6);
            for (int i = 0; i < n; i++) {
                switch (ty) {
                    case BYTE -> fill.add((byte) (i - 60)); case SHORT -> fill.add((short) (i * 3)); case INT -> fill.add(i * 7);
                    case LONG -> fill.add(i * 9L); case FLOAT -> fill.add(i * 0.5f); case DOUBLE -> fill.add(i * 0.25);
                    case CHAR -> fill.add((char) ('A' + i % 26)); case BOOLEAN -> fill.add(i % 3 == 0); default -> fill.add("v" + i);
                }
            }
            src.copyFrom(fill);
            // dst viewed as [4,5,6] by transposing [5,6,4] -> axes (2,0,1) gives shape [4,5,6] over strided data
            JArray dview = dst.transpose(2, 0, 1);
            JArray sview = src.slice(2, 0, 6, 1);                      // contiguous source into strided destination
            dview.copyFrom(sview);
            for (int i = 0; i < 4; i++) for (int j = 0; j < 5; j++) for (int k = 0; k < 6; k++) {
                assertEquals(fill.get(i, j, k), dst.get(j, k, i), ty + " (" + i + "," + j + "," + k + ")");
            }
            // strided source into strided destination (different strides on both sides)
            JArray dst2 = JArray.zeros(ty, 8, 5, 6);
            JArray d2 = dst2.slice(0, 0, 8, 2);                         // every 2nd plane
            JArray s2 = dst.transpose(2, 0, 1);                         // non-contiguous view of dst
            d2.copyFrom(s2);
            for (int i = 0; i < 4; i++) for (int j = 0; j < 5; j++) for (int k = 0; k < 6; k++) {
                assertEquals(fill.get(i, j, k), dst2.get(i * 2, j, k), ty + " strided (" + i + "," + j + "," + k + ")");
            }
        }
    }

    @Test void copyFromARowOrColumnOfAMatrix() {
        JArray m = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9}).reshape(3, 3).copy();
        m.select(1, 0).copyFrom(m.select(1, 2));                          // column 0 := column 2
        assertEquals(List.of(3, 2, 3, 6, 5, 6, 9, 8, 9), m.toList());
    }

    @Test void copyFromUniformSourceOfAnotherTypeConvertsLikeSetInsteadOfCopyingRawArrays() {
        JArray ints = JArray.zeros(DataType.INT, 2, 3);
        JArray doubles = JArray.fromArray(new double[]{1.5, 2.5, 3.5, 4.5, 5.5, 6.5}).reshape(2, 3).copy();
        ints.copyFrom(doubles);
        assertEquals(doubles, ints);
        assertEquals(DataType.DOUBLE, ints.getType(1, 1));
        JArray longs = JArray.fromArray(new long[]{1, 2, 3});
        JArray target = JArray.fromArray(new int[]{9, 9, 9});
        target.slice(0, 0, 3).copyFrom(longs);            // strided/typed candidate, different element type
        assertEquals(List.of(1L, 2L, 3L), target.toList());
    }

    @Test void copyFromConvertsTypesLikeSet() {
        JArray dst = JArray.of(1, 2, 3);
        dst.copyFrom(JArray.of(1.5, "x", 3.5));
        assertEquals(List.of(1.5, "x", 3.5), dst.toList());
        JArray mixedSrc = JArray.of(1, "a", 2.0);
        JArray d2 = JArray.of("p", "q", "r");
        d2.copyFrom(mixedSrc);
        assertEquals(mixedSrc, d2);
    }

    @Test void copyFromRejectsBadInputAndLeavesTargetUntouched() {
        JArray dst = JArray.of(1, 2, 3);
        assertThrows(IllegalArgumentException.class, () -> dst.copyFrom(JArray.of(1, 2)));
        assertThrows(IllegalArgumentException.class, () -> dst.copyFrom(JArray.of(1, 2, 3, 4, 5, 6).reshape(2, 3)));
        assertThrows(NullPointerException.class, () -> dst.copyFrom(null));
        JArray partial = new JArray(2, 2); partial.add(1);
        assertThrows(IllegalStateException.class, () -> new JArray(2, 2).copyFrom(partial));
        assertEquals(List.of(1, 2, 3), dst.toList());
    }

    @Test void copyFromEmptyIsANoOp() {
        assertEquals(0, new JArray().copyFrom(new JArray()).getSize());
    }

    // ------------------------------------------------------------------ H4

    @Test void shapeOverflowIsAnIllegalArgumentExceptionWithAUsefulMessage() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new JArray(100_000, 100_000));
        assertTrue(e.getMessage().contains("100000"), e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> JArray.filled(0, 65_536, 65_536));
        assertThrows(IllegalArgumentException.class, () -> JArray.zeros(DataType.INT, 1 << 16, 1 << 16));
        assertThrows(IllegalArgumentException.class, () -> new JArray(1 << 20, 1 << 20, 1 << 20));
        new JArray(46_340, 46_340);                  // largest square that still fits; reserve only, no allocation yet
    }
}
