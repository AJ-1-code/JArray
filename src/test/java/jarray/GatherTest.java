package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/**
 * JArray.gather(source, target, from, to) is only ever called with row-aligned ranges by copy() and concat(),
 * but it is written for ANY flat range of a non-contiguous view. This pins that generality: every (from, to)
 * pair must equal the matching slice of the plain row-major coordinate listing.
 */
class GatherTest {

    private static JArray build(DataType t, int... shape) {
        JArray a = new JArray(shape);
        int n = 1; for (int d : shape) n *= d;
        for (int i = 0; i < n; i++) {
            switch (t) {
                case INT -> a.add(i * 5 + 1);
                case DOUBLE -> a.add(i * 0.5);
                case CHAR -> a.add((char) ('a' + i % 26));
                case OBJECT -> a.add("o" + i);
                default -> { if (i % 3 == 0) a.add(i); else if (i % 3 == 1) a.add("s" + i); else a.add(i * 0.25); } // mixed
            }
        }
        return a;
    }

    private static List<Object> listing(JArray v) {
        int[] shape = v.getShape();
        int n = 1; for (int d : shape) n *= d;
        List<Object> out = new ArrayList<>();
        int[] idx = new int[shape.length];
        for (int f = 0; f < n; f++) {
            out.add(v.get(idx));
            for (int a = shape.length - 1; a >= 0; a--) { if (++idx[a] < shape[a]) break; idx[a] = 0; }
        }
        return out;
    }

    private static void checkAllRanges(JArray view, String ctx) {
        List<Object> all = listing(view);
        for (int from = 0; from <= all.size(); from++) for (int to = from; to <= all.size(); to++) {
            Storage target = new Storage();
            JArray.gather(view, target, from, to);
            assertEquals(to - from, target.size(), ctx + " [" + from + "," + to + ")");
            for (int i = 0; i < to - from; i++) {
                assertEquals(all.get(from + i), target.get(i), ctx + " [" + from + "," + to + ") @" + i);
            }
        }
    }

    @Test void everyRangeOfTransposedAndStridedViewsAndEveryStorageKind() {
        for (DataType t : new DataType[]{DataType.INT, DataType.DOUBLE, DataType.CHAR, DataType.OBJECT, DataType.BOOLEAN /* = mixed here */}) {
            JArray m = build(t, 3, 4);
            checkAllRanges(m.transpose(), t + " transpose 3x4");
            checkAllRanges(m.slice(1, 0, 4, 2), t + " strided cols");
            JArray c = build(t, 2, 3, 4);
            checkAllRanges(c.transpose(2, 0, 1), t + " 3d transpose");
            checkAllRanges(c.slice(2, 1, 4, 2).transpose(1, 0, 2), t + " 3d strided+transpose");
        }
    }

    @Test void oneDimensionalStridedAllRanges() {
        checkAllRanges(build(DataType.INT, 17).slice(0, 2, 17, 3), "1d");
    }

    @Test void emptyAndInvertedRangesAppendNothing() {
        JArray v = build(DataType.INT, 3, 4).transpose();
        Storage target = new Storage();
        JArray.gather(v, target, 5, 5);
        JArray.gather(v, target, 7, 3);
        assertEquals(0, target.size());
    }
}
