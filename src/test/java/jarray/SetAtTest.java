package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.*;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * setAt / setFlatAt are the index-first replacements for the value-first setters. They must behave exactly like
 * the old methods (values, exception types, messages) while making the argument order impossible to swap silently.
 */
@SuppressWarnings("deprecation")
class SetAtTest {

    private static String outcome(Supplier<Object> s) {
        try { s.get(); return "OK"; } catch (Throwable t) { return t.getClass().getSimpleName() + ":" + t.getMessage(); }
    }

    // ------------------------------------------------------------------ the point of the change

    @Test void indexComesFirstSoSwappedIntsCannotCorruptTheWrongCell() {
        JArray a = JArray.of(10, 20, 30);
        a.setAt(1, 2);                                   // index 1 := 2
        assertEquals(List.of(10, 2, 30), a.toList());
        a.setAt(2, 99);
        assertEquals(List.of(10, 2, 99), a.toList());
        assertThrows(IndexOutOfBoundsException.class, () -> a.setAt(99, 1));   // swapped: fails loudly (index 99)
        assertEquals(List.of(10, 2, 99), a.toList());
    }

    @Test void overloadsResolveToTheExactElementType() {
        JArray a = new JArray(8);
        for (int i = 0; i < 8; i++) a.add(0);            // 8 ints
        a.setAt(0, 'c');            assertEquals(DataType.CHAR, a.getType(0));
        a.setAt(1, 2.5f);           assertEquals(DataType.FLOAT, a.getType(1));
        a.setAt(2, 7L);             assertEquals(DataType.LONG, a.getType(2));
        a.setAt(3, (short) 3);      assertEquals(DataType.SHORT, a.getType(3));
        a.setAt(4, (byte) 4);       assertEquals(DataType.BYTE, a.getType(4));
        a.setAt(5, true);           assertEquals(DataType.BOOLEAN, a.getType(5));
        a.setAt(6, 1.5);            assertEquals(DataType.DOUBLE, a.getType(6));
        a.setAt(7, Integer.valueOf(8)); assertEquals(DataType.INT, a.getType(7));   // boxed -> Object overload -> INT
        assertEquals('c', a.getChar(0));
        assertEquals(2.5f, a.getFloat(1));
        assertEquals(8, a.getInt(7));
        a.setAt(0, (Object) null);  assertNull(a.get(0));
        a.setAt(1, "text");         assertEquals("text", a.get(1));
    }

    // ------------------------------------------------------------------ equivalence with the old methods

    private static JArray typed(DataType t, int n) {
        JArray a = new JArray();
        for (int i = 0; i < n; i++) {
            switch (t) {
                case BYTE -> a.add((byte) i); case SHORT -> a.add((short) i); case INT -> a.add(i); case LONG -> a.add((long) i);
                case FLOAT -> a.add((float) i); case DOUBLE -> a.add((double) i); case CHAR -> a.add((char) ('a' + i));
                case BOOLEAN -> a.add(i % 2 == 0); default -> a.add("s" + i);
            }
        }
        return a;
    }
    private static Object sample(DataType t) {
        return switch (t) {
            case BYTE -> (byte) -7; case SHORT -> (short) 300; case INT -> 123456; case LONG -> -9L;
            case FLOAT -> 2.5f; case DOUBLE -> -0.5; case CHAR -> 'z'; case BOOLEAN -> true; default -> "new";
        };
    }
    private static void newSet(JArray a, DataType t, int index, Object v) {
        switch (t) {
            case BYTE -> a.setAt(index, (byte) (Byte) v); case SHORT -> a.setAt(index, (short) (Short) v);
            case INT -> a.setAt(index, (int) (Integer) v); case LONG -> a.setAt(index, (long) (Long) v);
            case FLOAT -> a.setAt(index, (float) (Float) v); case DOUBLE -> a.setAt(index, (double) (Double) v);
            case CHAR -> a.setAt(index, (char) (Character) v); case BOOLEAN -> a.setAt(index, (boolean) (Boolean) v);
            default -> a.setAt(index, v);
        }
    }
    private static void oldSet(JArray a, DataType t, int index, Object v) {
        switch (t) {
            case BYTE -> a.setByte((Byte) v, index); case SHORT -> a.setShort((Short) v, index);
            case INT -> a.setInt((Integer) v, index); case LONG -> a.setLong((Long) v, index);
            case FLOAT -> a.setFloat((Float) v, index); case DOUBLE -> a.setDouble((Double) v, index);
            case CHAR -> a.setChar((Character) v, index); case BOOLEAN -> a.setBoolean((Boolean) v, index);
            default -> a.set(v, index);
        }
    }

    @Test void oneDimensionalSettersMatchTheOldOnesForEveryTypeAndIndexIncludingBadOnes() {
        for (DataType t : DataType.values()) {
            for (int index = -2; index <= 5; index++) {
                JArray fresh = typed(t, 4), old = typed(t, 4);
                final int idx = index;
                String a = outcome(() -> { newSet(fresh, t, idx, sample(t)); return null; });
                String b = outcome(() -> { oldSet(old, t, idx, sample(t)); return null; });
                assertEquals(b, a, t + " index " + index);
                assertEquals(old, fresh, t + " index " + index + " resulting array");
            }
        }
    }

    @Test void ndSettersMatchTheOldVarargsOnes() {
        for (DataType t : DataType.values()) {
            for (int[] coords : new int[][]{{0, 0}, {2, 3}, {1, 2}, {3, 0}, {0, 4}, {-1, 1}, {1}, {1, 1, 1}}) {
                JArray fresh = JArray.filled(sample(t), 3, 4), old = JArray.filled(sample(t), 3, 4);
                Object v = t == DataType.OBJECT ? "other" : (t == DataType.BOOLEAN ? false : sample(t));
                String a = outcome(() -> { ndNew(fresh, t, coords, v); return null; });
                String b = outcome(() -> { ndOld(old, t, coords, v); return null; });
                assertEquals(b, a, t + " " + Arrays.toString(coords));
                assertEquals(old, fresh);
            }
        }
    }
    private static void ndNew(JArray a, DataType t, int[] c, Object v) {
        switch (t) {
            case BYTE -> a.setAt(c, (byte) (Byte) v); case SHORT -> a.setAt(c, (short) (Short) v); case INT -> a.setAt(c, (int) (Integer) v);
            case LONG -> a.setAt(c, (long) (Long) v); case FLOAT -> a.setAt(c, (float) (Float) v); case DOUBLE -> a.setAt(c, (double) (Double) v);
            case CHAR -> a.setAt(c, (char) (Character) v); case BOOLEAN -> a.setAt(c, (boolean) (Boolean) v); default -> a.setAt(c, v);
        }
    }
    private static void ndOld(JArray a, DataType t, int[] c, Object v) {
        switch (t) {
            case BYTE -> a.setByte((Byte) v, c); case SHORT -> a.setShort((Short) v, c); case INT -> a.setInt((Integer) v, c);
            case LONG -> a.setLong((Long) v, c); case FLOAT -> a.setFloat((Float) v, c); case DOUBLE -> a.setDouble((Double) v, c);
            case CHAR -> a.setChar((Character) v, c); case BOOLEAN -> a.setBoolean((Boolean) v, c); default -> a.set(v, c);
        }
    }

    @Test void setFlatAtMatchesSetFlat() {
        for (int i = -1; i <= 6; i++) {
            JArray a = JArray.of(1, 2, 3, 4, 5, 6).reshape(2, 3).copy(), b = a.copy();
            final int idx = i;
            assertEquals(outcome(() -> { b.setFlat("x", idx); return null; }), outcome(() -> { a.setFlatAt(idx, "x"); return null; }), "flat " + i);
            assertEquals(b, a);
        }
    }

    @Test void settersWriteThroughViews() {
        JArray base = JArray.of(1, 2, 3, 4, 5, 6).reshape(2, 3).copy();
        JArray t = base.transpose();
        t.setAt(new int[]{2, 1}, 77);
        assertEquals(77, base.getInt(1, 2));
        base.select(0, 0).setAt(1, 55);
        assertEquals(55, base.getInt(0, 1));
    }

    @Test void fixedArityTwoAndThreeDimensionalSettersMatchTheVarargsOnes() {
        for (DataType ty : DataType.values()) {
            Object v = sample(ty);
            JArray a = JArray.filled(ty == DataType.OBJECT ? "z" : (ty == DataType.BOOLEAN ? false : (Object) zero(ty)), 3, 4);
            JArray b = a.copy();
            for (int i = -1; i <= 3; i++) for (int j = -1; j <= 4; j++) {
                final int fi = i, fj = j;
                String x = outcome(() -> { two(a, ty, fi, fj, v); return null; });
                String y = outcome(() -> { ndOld(b, ty, new int[]{fi, fj}, v); return null; });
                assertEquals(y, x, ty + " (" + i + "," + j + ")");
            }
            assertEquals(b, a, ty + " 2-D result");
            JArray c = JArray.filled(ty == DataType.OBJECT ? "z" : (ty == DataType.BOOLEAN ? false : (Object) zero(ty)), 2, 3, 4);
            JArray d = c.copy();
            for (int i = -1; i <= 2; i++) for (int j = -1; j <= 3; j++) for (int k = -1; k <= 4; k++) {
                final int fi = i, fj = j, fk = k;
                String x = outcome(() -> { three(c, ty, fi, fj, fk, v); return null; });
                String y = outcome(() -> { ndOld(d, ty, new int[]{fi, fj, fk}, v); return null; });
                assertEquals(y, x, ty + " (" + i + "," + j + "," + k + ")");
            }
            assertEquals(d, c, ty + " 3-D result");
        }
    }

    @Test void twoDimensionalSetAtReadsNaturallyAndWritesThroughViews() {
        JArray grid = JArray.zeros(DataType.INT, 3, 4);
        grid.setAt(1, 2, 7);                              // row 1, column 2 := 7
        assertEquals(7, grid.getInt(1, 2));
        grid.transpose().setAt(3, 0, 9);                  // transposed (3,0) is original (0,3)
        assertEquals(9, grid.getInt(0, 3));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.setAt(3, 0, 1));
    }

    private static Object zero(DataType t) {
        return switch (t) {
            case BYTE -> (byte) 0; case SHORT -> (short) 0; case INT -> 0; case LONG -> 0L; case FLOAT -> 0f;
            case DOUBLE -> 0.0; case CHAR -> '\0'; case BOOLEAN -> false; default -> null;
        };
    }
    private static void two(JArray a, DataType t, int i, int j, Object v) {
        switch (t) {
            case BYTE -> a.setAt(i, j, (byte) (Byte) v); case SHORT -> a.setAt(i, j, (short) (Short) v); case INT -> a.setAt(i, j, (int) (Integer) v);
            case LONG -> a.setAt(i, j, (long) (Long) v); case FLOAT -> a.setAt(i, j, (float) (Float) v); case DOUBLE -> a.setAt(i, j, (double) (Double) v);
            case CHAR -> a.setAt(i, j, (char) (Character) v); case BOOLEAN -> a.setAt(i, j, (boolean) (Boolean) v); default -> a.setAt(i, j, v);
        }
    }
    private static void three(JArray a, DataType t, int i, int j, int k, Object v) {
        switch (t) {
            case BYTE -> a.setAt(i, j, k, (byte) (Byte) v); case SHORT -> a.setAt(i, j, k, (short) (Short) v); case INT -> a.setAt(i, j, k, (int) (Integer) v);
            case LONG -> a.setAt(i, j, k, (long) (Long) v); case FLOAT -> a.setAt(i, j, k, (float) (Float) v); case DOUBLE -> a.setAt(i, j, k, (double) (Double) v);
            case CHAR -> a.setAt(i, j, k, (char) (Character) v); case BOOLEAN -> a.setAt(i, j, k, (boolean) (Boolean) v); default -> a.setAt(i, j, k, v);
        }
    }

    // ------------------------------------------------------------------ the old API still works, and is deprecated

    @Test void valueFirstMethodsStillWork() {
        JArray a = JArray.of(10, 20, 30);
        a.set(5, 1); a.setInt(6, 2);
        assertEquals(List.of(10, 5, 6), a.toList());
    }

    @Test void everyValueFirstSetterIsDeprecatedAndEverySetAtIsNot() {
        int deprecated = 0, setAt = 0;
        for (Method m : JArray.class.getDeclaredMethods()) {
            if (!java.lang.reflect.Modifier.isPublic(m.getModifiers())) continue;
            String n = m.getName();
            boolean valueFirstSetter = (n.equals("set") || n.equals("setFlat") || (n.startsWith("set") && !n.equals("setShape")
                && !n.equals("setAt") && !n.equals("setFlatAt")));
            if (valueFirstSetter) {
                assertTrue(m.isAnnotationPresent(Deprecated.class), "value-first setter must be @Deprecated: " + m);
                deprecated++;
            }
            if (n.equals("setAt") || n.equals("setFlatAt")) {
                assertFalse(m.isAnnotationPresent(Deprecated.class), m.toString());
                setAt++;
            }
        }
        assertEquals(19, deprecated, "value-first setters");
        assertEquals(19 + 18, setAt, "index-first setters (1-D, N-D array, flat, plus 2-D and 3-D fixed arity)");
    }
}
