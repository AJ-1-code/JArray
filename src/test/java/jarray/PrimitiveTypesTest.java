package jarray;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Category B: every primitive type, extremes and defaults. */
class PrimitiveTypesTest {

    @Test void bytes() {
        byte[] v = {Byte.MIN_VALUE, -1, 0, 1, Byte.MAX_VALUE};
        JArray a = new JArray();
        for (byte b : v) a.add(b);
        for (int i = 0; i < v.length; i++) {
            assertEquals(v[i], a.getByte(i));
            assertEquals(DataType.BYTE, a.getType(i));
            assertEquals(Byte.valueOf(v[i]), a.get(i));
        }
    }

    @Test void shorts() {
        short[] v = {Short.MIN_VALUE, -1, 0, 1, Short.MAX_VALUE};
        JArray a = new JArray();
        for (short s : v) a.add(s);
        for (int i = 0; i < v.length; i++) {
            assertEquals(v[i], a.getShort(i));
            assertEquals(DataType.SHORT, a.getType(i));
        }
    }

    @Test void ints() {
        int[] v = {Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE};
        JArray a = new JArray();
        for (int x : v) a.add(x);
        for (int i = 0; i < v.length; i++) {
            assertEquals(v[i], a.getInt(i));
            assertEquals(DataType.INT, a.getType(i));
        }
    }

    @Test void longs() {
        long[] v = {Long.MIN_VALUE, -1L, 0L, 1L, Long.MAX_VALUE};
        JArray a = new JArray();
        for (long x : v) a.add(x);
        for (int i = 0; i < v.length; i++) {
            assertEquals(v[i], a.getLong(i));
            assertEquals(DataType.LONG, a.getType(i));
        }
    }

    @Test void floatsIncludingSpecialValues() {
        float[] v = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -0.0f, 0.0f,
            Float.MIN_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MIN_NORMAL};
        JArray a = new JArray();
        for (float x : v) a.add(x);
        for (int i = 0; i < v.length; i++) {
            // bit-exact round trip (preserves -0.0 and NaN)
            assertEquals(Float.floatToRawIntBits(v[i]), Float.floatToRawIntBits(a.getFloat(i)));
            assertEquals(DataType.FLOAT, a.getType(i));
        }
    }

    @Test void doublesIncludingSpecialValues() {
        double[] v = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.0, 0.0,
            Double.MIN_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, Double.MIN_NORMAL};
        JArray a = new JArray();
        for (double x : v) a.add(x);
        for (int i = 0; i < v.length; i++) {
            assertEquals(Double.doubleToRawLongBits(v[i]), Double.doubleToRawLongBits(a.getDouble(i)));
            assertEquals(DataType.DOUBLE, a.getType(i));
        }
    }

    @Test void chars() {
        char[] v = {Character.MIN_VALUE, 'a', 'Z', '\u00e9', '\uffff'};
        JArray a = new JArray();
        for (char c : v) a.add(c);
        for (int i = 0; i < v.length; i++) {
            assertEquals(v[i], a.getChar(i));
            assertEquals(DataType.CHAR, a.getType(i));
        }
    }

    @Test void booleans() {
        JArray a = new JArray();
        a.add(true);
        a.add(false);
        assertTrue(a.getBoolean(0));
        assertFalse(a.getBoolean(1));
        assertEquals(DataType.BOOLEAN, a.getType(1));
    }

    @Test void typedSettersRoundTripEveryType() {
        JArray a = JArray.filled(0, 1);
        a.setInt(5, 0);          assertEquals(5, a.getInt(0));
        a.setLong(6L, 0);        assertEquals(6L, a.getLong(0));
        a.setDouble(7.5, 0);     assertEquals(7.5, a.getDouble(0));
        a.setFloat(8.5f, 0);     assertEquals(8.5f, a.getFloat(0));
        a.setShort((short) 9, 0);assertEquals((short) 9, a.getShort(0));
        a.setByte((byte) 10, 0); assertEquals((byte) 10, a.getByte(0));
        a.setChar('x', 0);       assertEquals('x', a.getChar(0));
        a.setBoolean(true, 0);   assertTrue(a.getBoolean(0));
        assertEquals(1, a.getSize());
    }

    @Test void typesAreNotImplicitlyWidenedOnRead() {
        JArray a = JArray.of(1);
        assertThrows(IllegalStateException.class, () -> a.getLong(0));
        assertThrows(IllegalStateException.class, () -> a.getDouble(0));
        assertThrows(IllegalStateException.class, () -> a.getByte(0));
    }

    @Test void typedAddOverloadsPickExactType() {
        JArray a = new JArray();
        a.add((byte) 1); a.add((short) 2); a.add(3); a.add(4L); a.add(5f); a.add(6.0);
        a.add('c'); a.add(true);
        DataType[] expected = {DataType.BYTE, DataType.SHORT, DataType.INT, DataType.LONG,
            DataType.FLOAT, DataType.DOUBLE, DataType.CHAR, DataType.BOOLEAN};
        for (int i = 0; i < expected.length; i++) assertEquals(expected[i], a.getType(i), "index " + i);
    }

    @Test void uniformArrayBecomesMixedAndKeepsValues() {
        JArray a = JArray.of(1, 2, 3);
        a.add(4.5);
        assertEquals(DataType.INT, a.getType(2));
        assertEquals(DataType.DOUBLE, a.getType(3));
        assertEquals(3, a.getInt(2));
        assertEquals(4.5, a.getDouble(3));
    }

    @Test void typeChangingSetOnUniformArray() {
        JArray a = JArray.of(1, 2, 3);
        a.set("x", 1);
        assertEquals(1, a.getInt(0));
        assertEquals("x", a.get(1));
        assertEquals(3, a.getInt(2));
    }

    @Test void booleanArrayDefaultsAreFalseWhenFilled() {
        JArray a = JArray.filled(false, 4);
        for (int i = 0; i < 4; i++) assertFalse(a.getBoolean(i));
    }

    @Test void boxedTypesAreClassifiedCorrectly() {
        assertEquals(DataType.INT, DataType.of(1));
        assertEquals(DataType.LONG, DataType.of(1L));
        assertEquals(DataType.OBJECT, DataType.of(new java.math.BigInteger("1")));
        assertEquals(DataType.OBJECT, DataType.of(new java.util.concurrent.atomic.AtomicInteger(1)));
        assertEquals(DataType.OBJECT, DataType.of(null));
        assertTrue(DataType.INT.isPrimitive());
        assertFalse(DataType.OBJECT.isPrimitive());
    }

    @Test void dataTypeOrdinalsMatchStorageCodes() {
        assertEquals(Storage.BYTE, DataType.BYTE.ordinal());
        assertEquals(Storage.OBJECT, DataType.OBJECT.ordinal());
        assertEquals(DataType.values().length, Storage.OBJECT + 1);
    }
}
