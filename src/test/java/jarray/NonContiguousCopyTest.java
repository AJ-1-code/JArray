package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/**
 * copy(), flatten() and concat() on non-contiguous views must equal plain coordinate access.
 * The oracle (get(int...) per coordinate, row-major) does not share code with the copy path.
 */
class NonContiguousCopyTest {

    private static Object value(DataType t, int i) {
        return switch (t) {
            case BYTE -> (byte) (i % 100 - 50); case SHORT -> (short) (i * 3 % 1000);
            case INT -> i * 7 - 300; case LONG -> i * 11L - 5000; case FLOAT -> i * 0.5f;
            case DOUBLE -> i * 0.125; case CHAR -> (char) ('a' + i % 26); case BOOLEAN -> i % 2 == 0;
            default -> "o" + i;
        };
    }

    private static JArray build(DataType t, int... shape) {
        JArray a = new JArray(shape);
        int n = 1; for (int d : shape) n *= d;
        for (int i = 0; i < n; i++) a.add(value(t, i));
        return a;
    }

    private static JArray buildMixed(int... shape) {
        JArray a = new JArray(shape);
        int n = 1; for (int d : shape) n *= d;
        for (int i = 0; i < n; i++) a.add(value(DataType.values()[i % DataType.values().length], i));
        return a;
    }

    /** Row-major listing of a view using only coordinate access. */
    private static List<Object> byCoordinates(JArray v) {
        int[] shape = v.getShape();
        int n = 1; for (int d : shape) n *= d;
        List<Object> out = new ArrayList<>(n);
        int[] idx = new int[shape.length];
        for (int f = 0; f < n; f++) {
            out.add(v.get(idx));
            for (int a = shape.length - 1; a >= 0; a--) { if (++idx[a] < shape[a]) break; idx[a] = 0; }
        }
        return out;
    }

    private static void checkCopy(JArray view, String ctx) {
        List<Object> expected = byCoordinates(view);
        JArray c = view.copy();
        assertFalse(c.isView(), ctx);
        assertArrayEquals(view.getShape(), c.getShape(), ctx);
        assertEquals(expected, c.toList(), ctx + " copy");
        assertEquals(expected, view.flatten().toList(), ctx + " flatten");
        assertEquals(expected, view.toList(), ctx + " toList");
        for (int i = 0; i < expected.size(); i++) {
            Object e = expected.get(i), g = c.getFlat(i);
            assertEquals(e, g, ctx + " @" + i);
            if (e != null) assertEquals(e.getClass(), g.getClass(), ctx + " type @" + i);
        }
    }

    @Test void everyTypeTransposedAndStrided() {
        for (DataType t : DataType.values()) {
            JArray m = build(t, 7, 5);
            checkCopy(m.transpose(), t + " transpose");
            checkCopy(m.slice(1, 0, 5, 2), t + " strided cols");
            checkCopy(m.slice(0, 1, 7, 3), t + " strided rows");
            checkCopy(m.transpose().slice(0, 1, 5, 2), t + " transpose+stride");
            JArray c = build(t, 3, 4, 5);
            checkCopy(c.transpose(2, 0, 1), t + " 3d transpose");
            checkCopy(c.slice(2, 1, 5, 2).slice(0, 1, 3), t + " 3d slice chain");
        }
    }

    @Test void mixedTypeSourceFallsBackCorrectly() {
        JArray m = buildMixed(6, 4);
        checkCopy(m.transpose(), "mixed transpose");
        checkCopy(m.slice(1, 0, 4, 2), "mixed strided");
    }

    @Test void oneDimensionalStridedViews() {
        JArray a = build(DataType.INT, 50);
        for (int step = 1; step <= 7; step++) for (int s = 0; s < 6; s++) {
            checkCopy(a.slice(0, s, 50, step), "1d s=" + s + " step=" + step);
        }
        checkCopy(a.slice(0, 49, 50, 3), "single element");
    }

    @Test void randomizedViewChainsOfRankOneToFive() {
        Random r = new Random(2024);
        DataType[] types = DataType.values();
        for (int trial = 0; trial < 400; trial++) {
            int rank = 1 + r.nextInt(5);
            int[] shape = new int[rank];
            for (int i = 0; i < rank; i++) shape[i] = 1 + r.nextInt(4);
            DataType t = types[r.nextInt(types.length)];
            JArray v = (trial % 5 == 0) ? buildMixed(shape) : build(t, shape);
            for (int step = 0; step < 4; step++) {
                int dims = v.getShape().length;
                switch (r.nextInt(3)) {
                    case 0 -> { List<Integer> p = new ArrayList<>(); for (int i = 0; i < dims; i++) p.add(i); Collections.shuffle(p, r); v = v.transpose(p.stream().mapToInt(Integer::intValue).toArray()); }
                    case 1 -> { int axis = r.nextInt(dims), len = v.getShape()[axis], s = r.nextInt(len), e = s + 1 + r.nextInt(len - s); v = v.slice(axis, s, e, 1 + r.nextInt(3)); }
                    default -> { if (dims > 1) { int axis = r.nextInt(dims); v = v.select(axis, r.nextInt(v.getShape()[axis])); } }
                }
            }
            checkCopy(v, "trial " + trial + " shape " + Arrays.toString(shape));
        }
    }

    @Test void concatOfNonContiguousViewsAlongEveryAxis() {
        for (int axis = 0; axis < 3; axis++) {
            // genuinely non-contiguous operands (shape [3,4,5] over data laid out as [5,4,3]), with DIFFERENT contents
            JArray a = build(DataType.INT, 5, 4, 3).transpose(2, 1, 0);
            JArray raw = new JArray(5, 4, 3);
            for (int i = 0; i < 60; i++) raw.add(1000 + i * 3);
            JArray b = raw.transpose(2, 1, 0);
            assertFalse(a.isView() && a.copy().isView());
            JArray c = a.concat(b, axis);
            int[] shape = a.getShape(); shape[axis] *= 2;
            assertArrayEquals(shape, c.getShape());
            List<Object> expected = new ArrayList<>();
            int[] idx = new int[3];
            int n = shape[0] * shape[1] * shape[2];
            for (int f = 0; f < n; f++) {
                int[] src = idx.clone();
                JArray from = idx[axis] < a.getShape()[axis] ? a : b;
                if (from == b) src[axis] -= a.getShape()[axis];
                expected.add(from.get(src));
                for (int ax = 2; ax >= 0; ax--) { if (++idx[ax] < shape[ax]) break; idx[ax] = 0; }
            }
            assertEquals(expected, c.toList(), "axis " + axis);
        }
    }

    @Test void concatWithTransposedOperandsAndMixedTypes() {
        JArray a = buildMixed(3, 4).transpose();      // 4x3
        JArray b = build(DataType.OBJECT, 4, 3);
        for (int axis = 0; axis < 2; axis++) {
            JArray c = a.concat(b, axis);
            int[] s = c.getShape();
            assertEquals(a.getShape()[axis] + b.getShape()[axis], s[axis]);
            assertEquals(a.getSize() + b.getSize(), c.getSize());
        }
    }

    @Test void emptyAndSingleElementViews() {
        JArray m = build(DataType.INT, 3, 4);
        checkCopy(m.slice(0, 1, 1), "empty slice");
        checkCopy(m.slice(0, 2, 3).slice(1, 3, 4), "1x1");
        checkCopy(build(DataType.INT, 1, 1).transpose(), "1x1 transpose");
    }
}
