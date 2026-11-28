package jarray;

/** The element types a {@link JArray} stores natively (the eight primitives) plus {@code OBJECT} for everything else, including {@code null}. */
public enum DataType {

    BYTE,
    SHORT,
    INT,
    LONG,
    FLOAT,
    DOUBLE,
    CHAR,
    BOOLEAN,
    OBJECT;

    private static final DataType[] VALUES = values();

    static {
        if (BYTE.ordinal() != Storage.BYTE
            || SHORT.ordinal() != Storage.SHORT
            || INT.ordinal() != Storage.INT
            || LONG.ordinal() != Storage.LONG
            || FLOAT.ordinal() != Storage.FLOAT
            || DOUBLE.ordinal() != Storage.DOUBLE
            || CHAR.ordinal() != Storage.CHAR
            || BOOLEAN.ordinal() != Storage.BOOLEAN
            || OBJECT.ordinal() != Storage.OBJECT) {
            throw new IllegalStateException(
                "DataType order must match the type codes in Storage."
            );
        }
    }

    static DataType fromCode(int code) {
        return VALUES[code];
    }

    static DataType of(Object value) {
        return VALUES[Storage.codeOf(value)];
    }

    /** Whether this type is one of the eight primitives (everything except {@code OBJECT}). */
    public boolean isPrimitive() {
        return this != OBJECT;
    }
}