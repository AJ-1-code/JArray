package jarray;

import java.util.Arrays;
import java.util.List;

final class Storage {

    static final int BYTE = 0;
    static final int SHORT = 1;
    static final int INT = 2;
    static final int LONG = 3;
    static final int FLOAT = 4;
    static final int DOUBLE = 5;
    static final int CHAR = 6;
    static final int BOOLEAN = 7;
    static final int OBJECT = 8;

    private static final int NONE = -1;
    private static final int TYPE_SHIFT = 28;
    private static final int PHYSICAL_MASK = 0x0FFFFFFF;
    private static final int INITIAL_CAPACITY = 10;
    private static final int MINIMUM_ORPHAN_LIMIT = 16;

    private int[] metadata;
    private int uniformCode = NONE;

    private byte[] bytes;

    private short[] shorts;

    private int[] ints;

    private long[] longs;

    private float[] floats;

    private double[] doubles;

    private char[] chars;

    private boolean[] booleans;

    private Object[] objects;

    /**
     * Per-type physical element counts. Only meaningful (and only allocated) in mixed mode, where each
     * element is a (type, physical index) pair; uniform arrays never need it. Allocating it lazily removes
     * nine int fields (36 bytes) from every uniform instance.
     */
    private int[] counts;
    private int size;
    private int orphanCount;
    private int version;
    private int reserved;

    static int codeOf(Object value) {

        if (value instanceof Integer) {
            return INT;
        }
        if (value instanceof Double) {
            return DOUBLE;
        }
        if (value instanceof Long) {
            return LONG;
        }
        if (value instanceof Number) {
            if (value instanceof Float) {
                return FLOAT;
            }
            if (value instanceof Short) {
                return SHORT;
            }
            if (value instanceof Byte) {
                return BYTE;
            }
            return OBJECT;
        }
        if (value instanceof Boolean) {
            return BOOLEAN;
        }
        if (value instanceof Character) {
            return CHAR;
        }

        return OBJECT;
    }

    private static int pack(int code, int physicalIndex) {
        return (code << TYPE_SHIFT) | physicalIndex;
    }

    private static int entryType(int entry) {
        return entry >>> TYPE_SHIFT;
    }

    private static int entryPhysical(int entry) {
        return entry & PHYSICAL_MASK;
    }

    private static void checkPhysicalLimit(int count) {
        if (count > PHYSICAL_MASK) {
            throw new IllegalStateException(
                "Mixed-type arrays support at most " + (PHYSICAL_MASK + 1)
                + " elements per type."
            );
        }
    }

    private static int grown(int length) {
        return Math.max(INITIAL_CAPACITY, length + (length >> 1));
    }

    int size() {
        return size;
    }

    int version() {
        return version;
    }

    int capacity() {

        if (metadata != null) {
            return metadata.length;
        }

        switch (uniformCode) {
            case BYTE:
                return bytes == null ? reserved : bytes.length;
            case SHORT:
                return shorts == null ? reserved : shorts.length;
            case INT:
                return ints == null ? reserved : ints.length;
            case LONG:
                return longs == null ? reserved : longs.length;
            case FLOAT:
                return floats == null ? reserved : floats.length;
            case DOUBLE:
                return doubles == null ? reserved : doubles.length;
            case CHAR:
                return chars == null ? reserved : chars.length;
            case BOOLEAN:
                return booleans == null ? reserved : booleans.length;
            case OBJECT:
                return objects == null ? reserved : objects.length;
            default:
                return reserved;
        }
    }

    void ensureCapacity(int minimum) {

        if (metadata != null) {
            ensureMetadataCapacity(minimum);
        } else if (uniformCode == NONE) {
            reserved = Math.max(reserved, minimum);
        } else {
            ensureUniformCapacity(minimum);
        }
    }

    private void ensureMetadataCapacity(int minimum) {

        int current = metadata.length;

        if (minimum > current) {
            metadata = Arrays.copyOf(metadata, Math.max(grown(current), minimum));
        }
    }

    private int initialLength(int minimum) {
        return Math.max(Math.max(INITIAL_CAPACITY, reserved), minimum);
    }

    private byte[] ensure(byte[] array, int minimum) {
        if (array == null) {
            return new byte[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private short[] ensure(short[] array, int minimum) {
        if (array == null) {
            return new short[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private int[] ensure(int[] array, int minimum) {
        if (array == null) {
            return new int[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private long[] ensure(long[] array, int minimum) {
        if (array == null) {
            return new long[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private float[] ensure(float[] array, int minimum) {
        if (array == null) {
            return new float[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private double[] ensure(double[] array, int minimum) {
        if (array == null) {
            return new double[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private char[] ensure(char[] array, int minimum) {
        if (array == null) {
            return new char[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private boolean[] ensure(boolean[] array, int minimum) {
        if (array == null) {
            return new boolean[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private Object[] ensure(Object[] array, int minimum) {
        if (array == null) {
            return new Object[initialLength(minimum)];
        }
        return minimum <= array.length
            ? array
            : Arrays.copyOf(array, Math.max(grown(array.length), minimum));
    }

    private void ensureUniformCapacity(int minimum) {

        switch (uniformCode) {
            case BYTE:
                bytes = ensure(bytes, minimum);
                break;
            case SHORT:
                shorts = ensure(shorts, minimum);
                break;
            case INT:
                ints = ensure(ints, minimum);
                break;
            case LONG:
                longs = ensure(longs, minimum);
                break;
            case FLOAT:
                floats = ensure(floats, minimum);
                break;
            case DOUBLE:
                doubles = ensure(doubles, minimum);
                break;
            case CHAR:
                chars = ensure(chars, minimum);
                break;
            case BOOLEAN:
                booleans = ensure(booleans, minimum);
                break;
            default:
                objects = ensure(objects, minimum);
        }
    }

    private Object uniformArray() {

        switch (uniformCode) {
            case BYTE:
                return bytes;
            case SHORT:
                return shorts;
            case INT:
                return ints;
            case LONG:
                return longs;
            case FLOAT:
                return floats;
            case DOUBLE:
                return doubles;
            case CHAR:
                return chars;
            case BOOLEAN:
                return booleans;
            default:
                return objects;
        }
    }

    private boolean stayUniform(int code) {

        if (metadata != null) {
            return false;
        }

        if (uniformCode == code) {
            return true;
        }

        if (size == 0) {
            resetPhysical();
            uniformCode = code;
            return true;
        }

        convertToMixed();
        return false;
    }

    private void convertToMixed() {

        checkPhysicalLimit(size - 1);

        int[] converted = new int[grown(size)];
        int base = uniformCode << TYPE_SHIFT;

        for (int i = 0; i < size; i++) {
            converted[i] = base | i;
        }

        metadata = converted;
        counts = new int[OBJECT + 1];
        setCount(uniformCode, size);
        uniformCode = NONE;
        orphanCount = 0;
    }

    private void setCount(int code, int count) {
        // NONE (an empty, untyped storage) has no physical array and therefore no count.
        if (code != NONE) {
            counts[code] = count;
        }
    }

    private void resetPhysical() {
        bytes = null;
        shorts = null;
        ints = null;
        longs = null;
        floats = null;
        doubles = null;
        chars = null;
        booleans = null;
        objects = null;
        counts = null;
    }

    void addByte(byte value) {
        // Fast path: uniform BYTE storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == BYTE && bytes != null && size < bytes.length) {
            bytes[size++] = value;
            version++;
            return;
        }
        if (stayUniform(BYTE)) {
            bytes = ensure(bytes, size + 1);
            bytes[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(BYTE, pushByte(value));
    }

    void addShort(short value) {
        // Fast path: uniform SHORT storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == SHORT && shorts != null && size < shorts.length) {
            shorts[size++] = value;
            version++;
            return;
        }
        if (stayUniform(SHORT)) {
            shorts = ensure(shorts, size + 1);
            shorts[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(SHORT, pushShort(value));
    }

    void addInt(int value) {
        // Fast path: uniform INT storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == INT && ints != null && size < ints.length) {
            ints[size++] = value;
            version++;
            return;
        }
        if (stayUniform(INT)) {
            ints = ensure(ints, size + 1);
            ints[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(INT, pushInt(value));
    }

    void addLong(long value) {
        // Fast path: uniform LONG storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == LONG && longs != null && size < longs.length) {
            longs[size++] = value;
            version++;
            return;
        }
        if (stayUniform(LONG)) {
            longs = ensure(longs, size + 1);
            longs[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(LONG, pushLong(value));
    }

    void addFloat(float value) {
        // Fast path: uniform FLOAT storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == FLOAT && floats != null && size < floats.length) {
            floats[size++] = value;
            version++;
            return;
        }
        if (stayUniform(FLOAT)) {
            floats = ensure(floats, size + 1);
            floats[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(FLOAT, pushFloat(value));
    }

    void addDouble(double value) {
        // Fast path: uniform DOUBLE storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == DOUBLE && doubles != null && size < doubles.length) {
            doubles[size++] = value;
            version++;
            return;
        }
        if (stayUniform(DOUBLE)) {
            doubles = ensure(doubles, size + 1);
            doubles[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(DOUBLE, pushDouble(value));
    }

    void addChar(char value) {
        // Fast path: uniform CHAR storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == CHAR && chars != null && size < chars.length) {
            chars[size++] = value;
            version++;
            return;
        }
        if (stayUniform(CHAR)) {
            chars = ensure(chars, size + 1);
            chars[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(CHAR, pushChar(value));
    }

    void addBoolean(boolean value) {
        // Fast path: uniform BOOLEAN storage with spare room. uniformCode != NONE implies metadata == null,
        // so one compare replaces the generic checks (measured: ~9-16% faster appends).
        if (uniformCode == BOOLEAN && booleans != null && size < booleans.length) {
            booleans[size++] = value;
            version++;
            return;
        }
        if (stayUniform(BOOLEAN)) {
            booleans = ensure(booleans, size + 1);
            booleans[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(BOOLEAN, pushBoolean(value));
    }

    private void addObject(Object value) {
        if (stayUniform(OBJECT)) {
            objects = ensure(objects, size + 1);
            objects[size++] = value;
            version++;
            return;
        }
        ensureMetadataCapacity(size + 1);
        commit(OBJECT, pushObject(value));
    }

    void add(Object value) {

        int code = codeOf(value);

        if (code == OBJECT) {
            addObject(value);
            return;
        }

        if (stayUniform(code)) {
            ensureUniformCapacity(size + 1);
            store(code, size, value);
            size++;
            version++;
            return;
        }

        ensureMetadataCapacity(size + 1);
        commit(code, push(code, value));
    }

    void appendFrom(Storage source, int logicalIndex) {

        int code;
        int physical;

        if (source.metadata == null) {
            code = source.uniformCode;
            physical = logicalIndex;
        } else {
            int entry = source.metadata[logicalIndex];
            code = entryType(entry);
            physical = entryPhysical(entry);
        }

        switch (code) {
            case BYTE:
                addByte(source.bytes[physical]);
                break;
            case SHORT:
                addShort(source.shorts[physical]);
                break;
            case INT:
                addInt(source.ints[physical]);
                break;
            case LONG:
                addLong(source.longs[physical]);
                break;
            case FLOAT:
                addFloat(source.floats[physical]);
                break;
            case DOUBLE:
                addDouble(source.doubles[physical]);
                break;
            case CHAR:
                addChar(source.chars[physical]);
                break;
            case BOOLEAN:
                addBoolean(source.booleans[physical]);
                break;
            default:
                addObject(source.objects[physical]);
        }
    }

    /**
     * Appends {@code count} elements {@code source[start + k * stride]} (k = 0..count-1), in order.
     * Uniform sources take a typed loop (one type dispatch per call, none per element); mixed sources
     * fall back to per-element {@link #appendFrom}. Used to copy non-contiguous views run by run.
     */
    void appendStrided(Storage source, int start, int stride, int count) {

        if (count <= 0) {
            return;
        }

        if (source.metadata == null && stayUniform(source.uniformCode)) {

            ensureUniformCapacity(size + count);
            int d = size;

            switch (source.uniformCode) {
                case BYTE: {
                    byte[] from = source.bytes, to = bytes;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                case SHORT: {
                    short[] from = source.shorts, to = shorts;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                case INT: {
                    int[] from = source.ints, to = ints;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                case LONG: {
                    long[] from = source.longs, to = longs;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                case FLOAT: {
                    float[] from = source.floats, to = floats;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                case DOUBLE: {
                    double[] from = source.doubles, to = doubles;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                case CHAR: {
                    char[] from = source.chars, to = chars;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                case BOOLEAN: {
                    boolean[] from = source.booleans, to = booleans;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
                default: {
                    Object[] from = source.objects, to = objects;
                    for (int k = 0, p = start; k < count; k++, p += stride) to[d + k] = from[p];
                    break;
                }
            }

            size += count;
            version++;
            return;
        }

        for (int k = 0, p = start; k < count; k++, p += stride) {
            appendFrom(source, p);
        }
    }

    void appendRange(Storage source, int from, int to) {

        int count = to - from;

        if (count <= 0) {
            return;
        }

        if (source.metadata == null && stayUniform(source.uniformCode)) {
            ensureUniformCapacity(size + count);
            System.arraycopy(source.uniformArray(), from, uniformArray(), size, count);
            size += count;
            version++;
            return;
        }

        for (int i = from; i < to; i++) {
            appendFrom(source, i);
        }
    }

    void insert(int logicalIndex, Object value) {

        int code = codeOf(value);

        if (stayUniform(code)) {
            ensureUniformCapacity(size + 1);
            Object array = uniformArray();
            System.arraycopy(array, logicalIndex, array, logicalIndex + 1, size - logicalIndex);
            store(code, logicalIndex, value);
            size++;
            version++;
            return;
        }

        ensureMetadataCapacity(size + 1);
        System.arraycopy(metadata, logicalIndex, metadata, logicalIndex + 1, size - logicalIndex);
        metadata[logicalIndex] = pack(code, push(code, value));
        size++;
        version++;
    }

    void insertAll(int logicalIndex, List<?> values) {

        int count = values.size();

        if (count == 0) {
            return;
        }

        int code = codeOf(values.get(0));
        boolean sameType = true;

        for (int i = 1; i < count && sameType; i++) {
            sameType = codeOf(values.get(i)) == code;
        }

        if (sameType && stayUniform(code)) {
            ensureUniformCapacity(size + count);
            Object array = uniformArray();
            System.arraycopy(array, logicalIndex, array, logicalIndex + count, size - logicalIndex);

            for (int i = 0; i < count; i++) {
                store(code, logicalIndex + i, values.get(i));
            }

            size += count;
            version++;
            return;
        }

        if (metadata == null) {
            convertToMixed();
        }

        ensureMetadataCapacity(size + count);
        System.arraycopy(metadata, logicalIndex, metadata, logicalIndex + count, size - logicalIndex);

        for (int i = 0; i < count; i++) {
            Object value = values.get(i);
            int valueCode = codeOf(value);
            metadata[logicalIndex + i] = pack(valueCode, push(valueCode, value));
        }

        size += count;
        version++;
    }

    Object get(int logicalIndex) {

        if (metadata == null) {
            return getPhysical(uniformCode, logicalIndex);
        }

        int entry = metadata[logicalIndex];
        return getPhysical(entryType(entry), entryPhysical(entry));
    }

    /** Reads a numeric element without allocating a wrapper. */
    double numericAt(int logicalIndex) {
        int code = metadata == null ? uniformCode : entryType(metadata[logicalIndex]);
        int physical = metadata == null ? logicalIndex : entryPhysical(metadata[logicalIndex]);
        switch (code) {
            case BYTE: return bytes[physical];
            case SHORT: return shorts[physical];
            case INT: return ints[physical];
            case LONG: return longs[physical];
            case FLOAT: return floats[physical];
            case DOUBLE: return doubles[physical];
            default: throw new IllegalStateException("Numeric operations require BYTE, SHORT, INT, LONG, FLOAT, or DOUBLE values.");
        }
    }

    private Object getPhysical(int code, int physical) {

        switch (code) {
            case BYTE:
                return bytes[physical];
            case SHORT:
                return shorts[physical];
            case INT:
                return ints[physical];
            case LONG:
                return longs[physical];
            case FLOAT:
                return floats[physical];
            case DOUBLE:
                return doubles[physical];
            case CHAR:
                return chars[physical];
            case BOOLEAN:
                return booleans[physical];
            default:
                return objects[physical];
        }
    }

    DataType typeAt(int logicalIndex) {
        return DataType.fromCode(
            metadata == null ? uniformCode : entryType(metadata[logicalIndex])
        );
    }

    private int matchingPhysical(int logicalIndex, int code) {

        if (metadata == null) {
            return uniformCode == code ? logicalIndex : -1;
        }

        int entry = metadata[logicalIndex];
        return entryType(entry) == code ? entryPhysical(entry) : -1;
    }

    private int physicalFor(int logicalIndex, int code) {

        int physical = matchingPhysical(logicalIndex, code);

        if (physical < 0) {
            throw new IllegalStateException(
                "Element at index " + logicalIndex + " is " + typeAt(logicalIndex)
                + ", not " + DataType.fromCode(code) + "."
            );
        }

        return physical;
    }

    byte getByte(int logicalIndex) {
        return bytes[physicalFor(logicalIndex, BYTE)];
    }

    short getShort(int logicalIndex) {
        return shorts[physicalFor(logicalIndex, SHORT)];
    }

    int getInt(int logicalIndex) {
        return ints[physicalFor(logicalIndex, INT)];
    }

    long getLong(int logicalIndex) {
        return longs[physicalFor(logicalIndex, LONG)];
    }

    float getFloat(int logicalIndex) {
        return floats[physicalFor(logicalIndex, FLOAT)];
    }

    double getDouble(int logicalIndex) {
        return doubles[physicalFor(logicalIndex, DOUBLE)];
    }

    char getChar(int logicalIndex) {
        return chars[physicalFor(logicalIndex, CHAR)];
    }

    boolean getBoolean(int logicalIndex) {
        return booleans[physicalFor(logicalIndex, BOOLEAN)];
    }

    void setByte(int logicalIndex, byte value) {
        int physical = matchingPhysical(logicalIndex, BYTE);
        if (physical >= 0) {
            bytes[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void setShort(int logicalIndex, short value) {
        int physical = matchingPhysical(logicalIndex, SHORT);
        if (physical >= 0) {
            shorts[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void setInt(int logicalIndex, int value) {
        int physical = matchingPhysical(logicalIndex, INT);
        if (physical >= 0) {
            ints[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void setLong(int logicalIndex, long value) {
        int physical = matchingPhysical(logicalIndex, LONG);
        if (physical >= 0) {
            longs[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void setFloat(int logicalIndex, float value) {
        int physical = matchingPhysical(logicalIndex, FLOAT);
        if (physical >= 0) {
            floats[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void setDouble(int logicalIndex, double value) {
        int physical = matchingPhysical(logicalIndex, DOUBLE);
        if (physical >= 0) {
            doubles[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void setChar(int logicalIndex, char value) {
        int physical = matchingPhysical(logicalIndex, CHAR);
        if (physical >= 0) {
            chars[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void setBoolean(int logicalIndex, boolean value) {
        int physical = matchingPhysical(logicalIndex, BOOLEAN);
        if (physical >= 0) {
            booleans[physical] = value;
        } else {
            set(logicalIndex, value);
        }
    }

    void set(int logicalIndex, Object value) {

        int code = codeOf(value);
        int physical = matchingPhysical(logicalIndex, code);

        if (physical >= 0) {
            store(code, physical, value);
            return;
        }

        if (metadata == null) {
            convertToMixed();
        }

        int entry = metadata[logicalIndex];
        release(entryType(entry), entryPhysical(entry));
        metadata[logicalIndex] = pack(code, push(code, value));
        compactIfNeeded();
    }

    void fill(int from, int to, Object value) {

        int code = codeOf(value);

        if (metadata != null || uniformCode != code) {

            if (from != 0 || to != size || size == 0) {
                for (int i = from; i < to; i++) {
                    set(i, value);
                }
                return;
            }

            resetPhysical();
            metadata = null;
            uniformCode = code;
            orphanCount = 0;
            ensureUniformCapacity(size);
        }

        for (int i = from; i < to; i++) {
            store(code, i, value);
        }
    }

    void removeAt(int logicalIndex) {

        if (metadata == null) {
            Object array = uniformArray();
            System.arraycopy(array, logicalIndex + 1, array, logicalIndex, size - logicalIndex - 1);
            size--;

            if (uniformCode == OBJECT) {
                objects[size] = null;
            }

            version++;
            return;
        }

        int entry = metadata[logicalIndex];
        release(entryType(entry), entryPhysical(entry));
        System.arraycopy(metadata, logicalIndex + 1, metadata, logicalIndex, size - logicalIndex - 1);

        size--;
        version++;

        compactIfNeeded();
    }

    int removeEqual(Object value) {

        int code = codeOf(value);

        if (metadata == null) {
            return removeEqualUniform(code, value);
        }

        int write = 0;

        for (int read = 0; read < size; read++) {

            int entry = metadata[read];

            if (entryType(entry) == code && equalsPhysical(code, entryPhysical(entry), value)) {
                release(code, entryPhysical(entry));
            } else {
                metadata[write++] = entry;
            }
        }

        int removed = size - write;
        size = write;

        if (removed > 0) {
            version++;
            compactIfNeeded();
        }

        return removed;
    }

    private int removeEqualUniform(int code, Object value) {

        if (code != uniformCode) {
            return 0;
        }

        Object array = uniformArray();
        int write = 0;

        for (int read = 0; read < size; read++) {

            if (!equalsPhysical(code, read, value)) {

                if (write != read) {
                    System.arraycopy(array, read, array, write, 1);
                }

                write++;
            }
        }

        int removed = size - write;

        if (uniformCode == OBJECT) {
            Arrays.fill(objects, write, size, null);
        }

        size = write;

        if (removed > 0) {
            version++;
        }

        return removed;
    }

    int indexOf(Object value, int from, int to) {

        int code = codeOf(value);

        if (metadata == null) {
            return code == uniformCode ? indexOfUniform(code, value, from, to) : -1;
        }

        for (int i = from; i < to; i++) {
            if (matches(i, code, value)) {
                return i;
            }
        }

        return -1;
    }

    private int indexOfUniform(int code, Object value, int from, int to) {

        switch (code) {
            case BYTE: {
                byte target = (Byte) value;
                for (int i = from; i < to; i++) {
                    if (bytes[i] == target) {
                        return i;
                    }
                }
                return -1;
            }
            case SHORT: {
                short target = (Short) value;
                for (int i = from; i < to; i++) {
                    if (shorts[i] == target) {
                        return i;
                    }
                }
                return -1;
            }
            case INT: {
                int target = (Integer) value;
                for (int i = from; i < to; i++) {
                    if (ints[i] == target) {
                        return i;
                    }
                }
                return -1;
            }
            case LONG: {
                long target = (Long) value;
                for (int i = from; i < to; i++) {
                    if (longs[i] == target) {
                        return i;
                    }
                }
                return -1;
            }
            case FLOAT: {
                int target = Float.floatToIntBits((Float) value);
                for (int i = from; i < to; i++) {
                    if (Float.floatToIntBits(floats[i]) == target) {
                        return i;
                    }
                }
                return -1;
            }
            case DOUBLE: {
                long target = Double.doubleToLongBits((Double) value);
                for (int i = from; i < to; i++) {
                    if (Double.doubleToLongBits(doubles[i]) == target) {
                        return i;
                    }
                }
                return -1;
            }
            case CHAR: {
                char target = (Character) value;
                for (int i = from; i < to; i++) {
                    if (chars[i] == target) {
                        return i;
                    }
                }
                return -1;
            }
            case BOOLEAN: {
                boolean target = (Boolean) value;
                for (int i = from; i < to; i++) {
                    if (booleans[i] == target) {
                        return i;
                    }
                }
                return -1;
            }
            default: {
                for (int i = from; i < to; i++) {
                    if (value == null ? objects[i] == null : value.equals(objects[i])) {
                        return i;
                    }
                }
                return -1;
            }
        }
    }

    int lastIndexOf(Object value, int from, int to) {

        int code = codeOf(value);

        for (int i = to - 1; i >= from; i--) {
            if (matches(i, code, value)) {
                return i;
            }
        }

        return -1;
    }

    int count(Object value, int from, int to) {

        int code = codeOf(value);
        int count = 0;

        for (int i = from; i < to; i++) {
            if (matches(i, code, value)) {
                count++;
            }
        }

        return count;
    }

    boolean equalsAt(int logicalIndex, Object value) {
        return matches(logicalIndex, codeOf(value), value);
    }

    private boolean matches(int logicalIndex, int code, Object value) {
        int physical = matchingPhysical(logicalIndex, code);
        return physical >= 0 && equalsPhysical(code, physical, value);
    }

    private boolean equalsPhysical(int code, int physical, Object value) {

        switch (code) {
            case BYTE:
                return bytes[physical] == (Byte) value;
            case SHORT:
                return shorts[physical] == (Short) value;
            case INT:
                return ints[physical] == (Integer) value;
            case LONG:
                return longs[physical] == (Long) value;
            case FLOAT:
                return Float.floatToIntBits(floats[physical])
                    == Float.floatToIntBits((Float) value);
            case DOUBLE:
                return Double.doubleToLongBits(doubles[physical])
                    == Double.doubleToLongBits((Double) value);
            case CHAR:
                return chars[physical] == (Character) value;
            case BOOLEAN:
                return booleans[physical] == (Boolean) value;
            default:
                return value == null
                    ? objects[physical] == null
                    : value.equals(objects[physical]);
        }
    }

    Storage copyRange(int from, int to) {

        Storage copy = new Storage();
        int count = to - from;

        if (count <= 0) {
            return copy;
        }

        if (metadata == null) {

            copy.uniformCode = uniformCode;
            copy.size = count;

            switch (uniformCode) {
                case BYTE:
                    copy.bytes = Arrays.copyOfRange(bytes, from, to);
                    break;
                case SHORT:
                    copy.shorts = Arrays.copyOfRange(shorts, from, to);
                    break;
                case INT:
                    copy.ints = Arrays.copyOfRange(ints, from, to);
                    break;
                case LONG:
                    copy.longs = Arrays.copyOfRange(longs, from, to);
                    break;
                case FLOAT:
                    copy.floats = Arrays.copyOfRange(floats, from, to);
                    break;
                case DOUBLE:
                    copy.doubles = Arrays.copyOfRange(doubles, from, to);
                    break;
                case CHAR:
                    copy.chars = Arrays.copyOfRange(chars, from, to);
                    break;
                case BOOLEAN:
                    copy.booleans = Arrays.copyOfRange(booleans, from, to);
                    break;
                default:
                    copy.objects = Arrays.copyOfRange(objects, from, to);
            }

            return copy;
        }

        copy.ensureCapacity(count);

        for (int i = from; i < to; i++) {
            copy.appendFrom(this, i);
        }

        return copy;
    }

    void swap(int first, int second) {

        if (metadata != null) {
            int entry = metadata[first];
            metadata[first] = metadata[second];
            metadata[second] = entry;
            return;
        }

        switch (uniformCode) {
            case BYTE: {
                byte temp = bytes[first];
                bytes[first] = bytes[second];
                bytes[second] = temp;
                break;
            }
            case SHORT: {
                short temp = shorts[first];
                shorts[first] = shorts[second];
                shorts[second] = temp;
                break;
            }
            case INT: {
                int temp = ints[first];
                ints[first] = ints[second];
                ints[second] = temp;
                break;
            }
            case LONG: {
                long temp = longs[first];
                longs[first] = longs[second];
                longs[second] = temp;
                break;
            }
            case FLOAT: {
                float temp = floats[first];
                floats[first] = floats[second];
                floats[second] = temp;
                break;
            }
            case DOUBLE: {
                double temp = doubles[first];
                doubles[first] = doubles[second];
                doubles[second] = temp;
                break;
            }
            case CHAR: {
                char temp = chars[first];
                chars[first] = chars[second];
                chars[second] = temp;
                break;
            }
            case BOOLEAN: {
                boolean temp = booleans[first];
                booleans[first] = booleans[second];
                booleans[second] = temp;
                break;
            }
            default: {
                Object temp = objects[first];
                objects[first] = objects[second];
                objects[second] = temp;
            }
        }
    }

    void clear() {
        resetPhysical();
        metadata = null;
        uniformCode = NONE;
        size = 0;
        orphanCount = 0;
        reserved = 0;
        version++;
    }

    private void commit(int code, int physical) {
        metadata[size] = pack(code, physical);
        size++;
        version++;
    }

    private int push(int code, Object value) {

        switch (code) {
            case BYTE:
                return pushByte((Byte) value);
            case SHORT:
                return pushShort((Short) value);
            case INT:
                return pushInt((Integer) value);
            case LONG:
                return pushLong((Long) value);
            case FLOAT:
                return pushFloat((Float) value);
            case DOUBLE:
                return pushDouble((Double) value);
            case CHAR:
                return pushChar((Character) value);
            case BOOLEAN:
                return pushBoolean((Boolean) value);
            default:
                return pushObject(value);
        }
    }

    private void store(int code, int index, Object value) {

        switch (code) {
            case BYTE:
                bytes[index] = (Byte) value;
                break;
            case SHORT:
                shorts[index] = (Short) value;
                break;
            case INT:
                ints[index] = (Integer) value;
                break;
            case LONG:
                longs[index] = (Long) value;
                break;
            case FLOAT:
                floats[index] = (Float) value;
                break;
            case DOUBLE:
                doubles[index] = (Double) value;
                break;
            case CHAR:
                chars[index] = (Character) value;
                break;
            case BOOLEAN:
                booleans[index] = (Boolean) value;
                break;
            default:
                objects[index] = value;
        }
    }

    private void release(int code, int physical) {

        if (code == OBJECT) {
            objects[physical] = null;
        }

        orphanCount++;
    }

    private void compactIfNeeded() {

        if (metadata != null && orphanCount > Math.max(MINIMUM_ORPHAN_LIMIT, size)) {
            compact();
        }
    }

    private void compact() {

        Storage compacted = new Storage();
        compacted.ensureCapacity(size);

        for (int i = 0; i < size; i++) {
            compacted.appendFrom(this, i);
        }

        bytes = compacted.bytes;
        shorts = compacted.shorts;
        ints = compacted.ints;
        longs = compacted.longs;
        floats = compacted.floats;
        doubles = compacted.doubles;
        chars = compacted.chars;
        booleans = compacted.booleans;
        objects = compacted.objects;

        counts = compacted.counts;
        metadata = compacted.metadata;
        uniformCode = compacted.uniformCode;
        orphanCount = 0;
    }

    private int pushByte(byte value) {
        checkPhysicalLimit(counts[BYTE]);
        bytes = ensure(bytes, counts[BYTE] + 1);
        bytes[counts[BYTE]] = value;
        return counts[BYTE]++;
    }

    private int pushShort(short value) {
        checkPhysicalLimit(counts[SHORT]);
        shorts = ensure(shorts, counts[SHORT] + 1);
        shorts[counts[SHORT]] = value;
        return counts[SHORT]++;
    }

    private int pushInt(int value) {
        checkPhysicalLimit(counts[INT]);
        ints = ensure(ints, counts[INT] + 1);
        ints[counts[INT]] = value;
        return counts[INT]++;
    }

    private int pushLong(long value) {
        checkPhysicalLimit(counts[LONG]);
        longs = ensure(longs, counts[LONG] + 1);
        longs[counts[LONG]] = value;
        return counts[LONG]++;
    }

    private int pushFloat(float value) {
        checkPhysicalLimit(counts[FLOAT]);
        floats = ensure(floats, counts[FLOAT] + 1);
        floats[counts[FLOAT]] = value;
        return counts[FLOAT]++;
    }

    private int pushDouble(double value) {
        checkPhysicalLimit(counts[DOUBLE]);
        doubles = ensure(doubles, counts[DOUBLE] + 1);
        doubles[counts[DOUBLE]] = value;
        return counts[DOUBLE]++;
    }

    private int pushChar(char value) {
        checkPhysicalLimit(counts[CHAR]);
        chars = ensure(chars, counts[CHAR] + 1);
        chars[counts[CHAR]] = value;
        return counts[CHAR]++;
    }

    private int pushBoolean(boolean value) {
        checkPhysicalLimit(counts[BOOLEAN]);
        booleans = ensure(booleans, counts[BOOLEAN] + 1);
        booleans[counts[BOOLEAN]] = value;
        return counts[BOOLEAN]++;
    }

    private int pushObject(Object value) {
        checkPhysicalLimit(counts[OBJECT]);
        objects = ensure(objects, counts[OBJECT] + 1);
        objects[counts[OBJECT]] = value;
        return counts[OBJECT]++;
    }

    // Bulk construction / export / region copy (used by JArray.fromArray, toXArray, zeros,
    // filled and copyFrom). Everything here works on whole backing arrays.

    /** A uniform BYTE storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptBytes(byte[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.bytes = owned;
            s.size = owned.length;
            s.uniformCode = BYTE;
        }
        return s;
    }

    /** The elements as an exact-length byte[]; only valid on a private (freshly copied) storage. */
    byte[] bytesExact() {
        if (size == 0) {
            return new byte[0];
        }
        if (metadata != null || uniformCode != BYTE) {
            throw new IllegalStateException(
                "Cannot export to byte[]: the array holds elements that are not all of type BYTE.");
        }
        return bytes.length == size ? bytes : Arrays.copyOf(bytes, size);
    }

    /** A uniform SHORT storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptShorts(short[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.shorts = owned;
            s.size = owned.length;
            s.uniformCode = SHORT;
        }
        return s;
    }

    /** The elements as an exact-length short[]; only valid on a private (freshly copied) storage. */
    short[] shortsExact() {
        if (size == 0) {
            return new short[0];
        }
        if (metadata != null || uniformCode != SHORT) {
            throw new IllegalStateException(
                "Cannot export to short[]: the array holds elements that are not all of type SHORT.");
        }
        return shorts.length == size ? shorts : Arrays.copyOf(shorts, size);
    }

    /** A uniform INT storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptInts(int[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.ints = owned;
            s.size = owned.length;
            s.uniformCode = INT;
        }
        return s;
    }

    /** The elements as an exact-length int[]; only valid on a private (freshly copied) storage. */
    int[] intsExact() {
        if (size == 0) {
            return new int[0];
        }
        if (metadata != null || uniformCode != INT) {
            throw new IllegalStateException(
                "Cannot export to int[]: the array holds elements that are not all of type INT.");
        }
        return ints.length == size ? ints : Arrays.copyOf(ints, size);
    }

    /** A uniform LONG storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptLongs(long[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.longs = owned;
            s.size = owned.length;
            s.uniformCode = LONG;
        }
        return s;
    }

    /** The elements as an exact-length long[]; only valid on a private (freshly copied) storage. */
    long[] longsExact() {
        if (size == 0) {
            return new long[0];
        }
        if (metadata != null || uniformCode != LONG) {
            throw new IllegalStateException(
                "Cannot export to long[]: the array holds elements that are not all of type LONG.");
        }
        return longs.length == size ? longs : Arrays.copyOf(longs, size);
    }

    /** A uniform FLOAT storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptFloats(float[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.floats = owned;
            s.size = owned.length;
            s.uniformCode = FLOAT;
        }
        return s;
    }

    /** The elements as an exact-length float[]; only valid on a private (freshly copied) storage. */
    float[] floatsExact() {
        if (size == 0) {
            return new float[0];
        }
        if (metadata != null || uniformCode != FLOAT) {
            throw new IllegalStateException(
                "Cannot export to float[]: the array holds elements that are not all of type FLOAT.");
        }
        return floats.length == size ? floats : Arrays.copyOf(floats, size);
    }

    /** A uniform DOUBLE storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptDoubles(double[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.doubles = owned;
            s.size = owned.length;
            s.uniformCode = DOUBLE;
        }
        return s;
    }

    /** The elements as an exact-length double[]; only valid on a private (freshly copied) storage. */
    double[] doublesExact() {
        if (size == 0) {
            return new double[0];
        }
        if (metadata != null || uniformCode != DOUBLE) {
            throw new IllegalStateException(
                "Cannot export to double[]: the array holds elements that are not all of type DOUBLE.");
        }
        return doubles.length == size ? doubles : Arrays.copyOf(doubles, size);
    }

    /** A uniform CHAR storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptChars(char[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.chars = owned;
            s.size = owned.length;
            s.uniformCode = CHAR;
        }
        return s;
    }

    /** The elements as an exact-length char[]; only valid on a private (freshly copied) storage. */
    char[] charsExact() {
        if (size == 0) {
            return new char[0];
        }
        if (metadata != null || uniformCode != CHAR) {
            throw new IllegalStateException(
                "Cannot export to char[]: the array holds elements that are not all of type CHAR.");
        }
        return chars.length == size ? chars : Arrays.copyOf(chars, size);
    }

    /** A uniform BOOLEAN storage that takes ownership of {@code owned} (the caller must pass a private copy). */
    static Storage adoptBooleans(boolean[] owned) {
        Storage s = new Storage();
        if (owned.length > 0) {
            s.booleans = owned;
            s.size = owned.length;
            s.uniformCode = BOOLEAN;
        }
        return s;
    }

    /** The elements as an exact-length boolean[]; only valid on a private (freshly copied) storage. */
    boolean[] booleansExact() {
        if (size == 0) {
            return new boolean[0];
        }
        if (metadata != null || uniformCode != BOOLEAN) {
            throw new IllegalStateException(
                "Cannot export to boolean[]: the array holds elements that are not all of type BOOLEAN.");
        }
        return booleans.length == size ? booleans : Arrays.copyOf(booleans, size);
    }

    /**
     * Makes this (empty, unshared) storage hold {@code count} copies of {@code value} using one exact
     * typed allocation: no per-element add, no growth. Zero values cost nothing beyond the allocation.
     */
    void fillNew(Object value, int count) {

        if (count <= 0) {
            return;
        }

        int code = codeOf(value);

        resetPhysical();
        metadata = null;
        orphanCount = 0;

        switch (code) {
            case BYTE: {
                byte v = (Byte) value;
                bytes = new byte[count];
                if (v != 0) {
                    Arrays.fill(bytes, v);
                }
                break;
            }
            case SHORT: {
                short v = (Short) value;
                shorts = new short[count];
                if (v != 0) {
                    Arrays.fill(shorts, v);
                }
                break;
            }
            case INT: {
                int v = (Integer) value;
                ints = new int[count];
                if (v != 0) {
                    Arrays.fill(ints, v);
                }
                break;
            }
            case LONG: {
                long v = (Long) value;
                longs = new long[count];
                if (v != 0) {
                    Arrays.fill(longs, v);
                }
                break;
            }
            case FLOAT: {
                float v = (Float) value;
                floats = new float[count];
                if (Float.floatToRawIntBits(v) != 0) {
                    Arrays.fill(floats, v);
                }
                break;
            }
            case DOUBLE: {
                double v = (Double) value;
                doubles = new double[count];
                if (Double.doubleToRawLongBits(v) != 0L) {
                    Arrays.fill(doubles, v);
                }
                break;
            }
            case CHAR: {
                char v = (Character) value;
                chars = new char[count];
                if (v != 0) {
                    Arrays.fill(chars, v);
                }
                break;
            }
            case BOOLEAN: {
                boolean v = (Boolean) value;
                booleans = new boolean[count];
                if (v) {
                    Arrays.fill(booleans, v);
                }
                break;
            }
            default: {
                objects = new Object[count];
                if (value != null) {
                    Arrays.fill(objects, value);
                }
                break;
            }
        }

        uniformCode = code;
        size = count;
        version++;
    }

    /**
     * Overwrites {@code count} elements starting at {@code dstPos} with the elements of {@code src} starting
     * at {@code srcPos}, with one System.arraycopy, when both storages are uniform and of the same type.
     * Returns false (and does nothing) otherwise, so the caller can fall back to the generic path.
     * Overlapping ranges within one storage are handled correctly by System.arraycopy.
     */
    boolean copyUniformRange(Storage src, int srcPos, int dstPos, int count) {

        if (metadata != null || src.metadata != null || uniformCode == NONE || uniformCode != src.uniformCode) {
            return false;
        }

        switch (uniformCode) {
            case BYTE: System.arraycopy(src.bytes, srcPos, bytes, dstPos, count); break;
            case SHORT: System.arraycopy(src.shorts, srcPos, shorts, dstPos, count); break;
            case INT: System.arraycopy(src.ints, srcPos, ints, dstPos, count); break;
            case LONG: System.arraycopy(src.longs, srcPos, longs, dstPos, count); break;
            case FLOAT: System.arraycopy(src.floats, srcPos, floats, dstPos, count); break;
            case DOUBLE: System.arraycopy(src.doubles, srcPos, doubles, dstPos, count); break;
            case CHAR: System.arraycopy(src.chars, srcPos, chars, dstPos, count); break;
            case BOOLEAN: System.arraycopy(src.booleans, srcPos, booleans, dstPos, count); break;
            default: System.arraycopy(src.objects, srcPos, objects, dstPos, count); break;
        }

        return true;
    }

    /** True when both storages are uniform with the same element type, so typed bulk copies are possible. */
    boolean sameUniformType(Storage other) {
        return metadata == null && other.metadata == null && uniformCode != NONE && uniformCode == other.uniformCode;
    }

    /**
     * Copies {@code count} elements {@code src[srcStart + k * srcStride]} to {@code this[dstStart + k * dstStride]}.
     * Precondition: {@link #sameUniformType}. The caller must not pass overlapping ranges of one storage.
     */
    void copyStrided(Storage src, int srcStart, int srcStride, int dstStart, int dstStride, int count) {
        switch (uniformCode) {
            case BYTE: {
                byte[] from = src.bytes, to = bytes;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            case SHORT: {
                short[] from = src.shorts, to = shorts;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            case INT: {
                int[] from = src.ints, to = ints;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            case LONG: {
                long[] from = src.longs, to = longs;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            case FLOAT: {
                float[] from = src.floats, to = floats;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            case DOUBLE: {
                double[] from = src.doubles, to = doubles;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            case CHAR: {
                char[] from = src.chars, to = chars;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            case BOOLEAN: {
                boolean[] from = src.booleans, to = booleans;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
            default: {
                Object[] from = src.objects, to = objects;
                for (int k = 0, sp = srcStart, dp = dstStart; k < count; k++, sp += srcStride, dp += dstStride) to[dp] = from[sp];
                break;
            }
        }
    }

    /**
     * Reverses the logical order of the elements in [from, to) in place. Uniform storages swap typed values in
     * one tight loop; mixed storages reverse their (type, index) entries, so no element data moves at all.
     */
    void reverseRange(int from, int to) {

        if (to - from < 2) {
            return;
        }

        if (metadata != null) {
            for (int i = from, j = to - 1; i < j; i++, j--) {
                int entry = metadata[i];
                metadata[i] = metadata[j];
                metadata[j] = entry;
            }
            return;
        }

        switch (uniformCode) {
            case BYTE: {
                byte[] a = bytes;
                for (int i = from, j = to - 1; i < j; i++, j--) { byte temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            case SHORT: {
                short[] a = shorts;
                for (int i = from, j = to - 1; i < j; i++, j--) { short temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            case INT: {
                int[] a = ints;
                for (int i = from, j = to - 1; i < j; i++, j--) { int temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            case LONG: {
                long[] a = longs;
                for (int i = from, j = to - 1; i < j; i++, j--) { long temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            case FLOAT: {
                float[] a = floats;
                for (int i = from, j = to - 1; i < j; i++, j--) { float temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            case DOUBLE: {
                double[] a = doubles;
                for (int i = from, j = to - 1; i < j; i++, j--) { double temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            case CHAR: {
                char[] a = chars;
                for (int i = from, j = to - 1; i < j; i++, j--) { char temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            case BOOLEAN: {
                boolean[] a = booleans;
                for (int i = from, j = to - 1; i < j; i++, j--) { boolean temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
            default: {
                Object[] a = objects;
                for (int i = from, j = to - 1; i < j; i++, j--) { Object temp = a[i]; a[i] = a[j]; a[j] = temp; }
                break;
            }
        }
    }
}
