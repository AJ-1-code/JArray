
package jarray;

import java.util.Arrays;
import java.util.Iterator;
import java.util.NoSuchElementException;

/** A growable, one-dimensional JData container backed by the same primitive Storage as JArray. */
public class JList extends JData {
    private final Storage storage;

    public JList() {
        this.storage = new Storage();
    }

    public JList(int initialCapacity) {
        if (initialCapacity < 0) {
            throw new IllegalArgumentException("Initial capacity cannot be negative.");
        }

        this.storage = new Storage();
        storage.ensureCapacity(initialCapacity);
    }

    public static JList of(Object... values) {
        JList list = new JList(values.length);
        list.addAll(values);
        return list;
    }

    public static JList fromArray(int[] values) {
        JList list = new JList(values.length);

        for (int value : values) {
            list.addInt(value);
        }

        return list;
    }

    public static JList fromArray(double[] values) {
        JList list = new JList(values.length);

        for (double value : values) {
            list.addDouble(value);
        }

        return list;
    }

    public void add(byte value) {
        storage.addByte(value);
    }

    public void add(short value) {
        storage.addShort(value);
    }

    public void add(int value) {
        storage.addInt(value);
    }

    public void add(long value) {
        storage.addLong(value);
    }

    public void add(float value) {
        storage.addFloat(value);
    }

    public void add(double value) {
        storage.addDouble(value);
    }

    public void add(char value) {
        storage.addChar(value);
    }

    public void add(boolean value) {
        storage.addBoolean(value);
    }

    public void add(Object value) {
        storage.add(value);
    }

    public void addByte(byte value) {
        add(value);
    }

    public void addShort(short value) {
        add(value);
    }

    public void addInt(int value) {
        add(value);
    }

    public void addLong(long value) {
        add(value);
    }

    public void addFloat(float value) {
        add(value);
    }

    public void addDouble(double value) {
        add(value);
    }

    public void addChar(char value) {
        add(value);
    }

    public void addBoolean(boolean value) {
        add(value);
    }

    public void addAll(Object... values) {
        for (Object value : values) {
            add(value);
        }
    }

    public void insert(int index, Object value) {
        checkInsert(index);
        storage.insert(index, value);
    }

    public void removeAt(int index) {
        check(index);
        storage.removeAt(index);
    }

    public boolean remove(Object value) {
        int index = indexOf(value);

        if (index < 0) {
            return false;
        }

        removeAt(index);
        return true;
    }

    public void clear() {
        storage.clear();
    }

    public void ensureCapacity(int minimumCapacity) {
        storage.ensureCapacity(minimumCapacity);
    }

    public int getCapacity() {
        return storage.capacity();
    }

    public boolean isEmpty() {
        return getSize() == 0;
    }

    public Object get(int index) {
        check(index);
        return storage.get(index);
    }

    public Object getFlat(int index) {
        return get(index);
    }

    public byte getByte(int index) {
        check(index);
        return storage.getByte(index);
    }

    public short getShort(int index) {
        check(index);
        return storage.getShort(index);
    }

    public int getInt(int index) {
        check(index);
        return storage.getInt(index);
    }

    public long getLong(int index) {
        check(index);
        return storage.getLong(index);
    }

    public float getFloat(int index) {
        check(index);
        return storage.getFloat(index);
    }

    public double getDouble(int index) {
        check(index);
        return storage.getDouble(index);
    }

    public char getChar(int index) {
        check(index);
        return storage.getChar(index);
    }

    public boolean getBoolean(int index) {
        check(index);
        return storage.getBoolean(index);
    }

    public void set(Object value, int index) {
        check(index);
        storage.set(index, value);
    }

    public void setAt(int index, Object value) {
        set(value, index);
    }

    public void setByte(byte value, int index) {
        check(index);
        storage.setByte(index, value);
    }

    public void setShort(short value, int index) {
        check(index);
        storage.setShort(index, value);
    }

    public void setInt(int value, int index) {
        check(index);
        storage.setInt(index, value);
    }

    public void setLong(long value, int index) {
        check(index);
        storage.setLong(index, value);
    }

    public void setFloat(float value, int index) {
        check(index);
        storage.setFloat(index, value);
    }

    public void setDouble(double value, int index) {
        check(index);
        storage.setDouble(index, value);
    }

    public void setChar(char value, int index) {
        check(index);
        storage.setChar(index, value);
    }

    public void setBoolean(boolean value, int index) {
        check(index);
        storage.setBoolean(index, value);
    }

    public void setAt(int index, byte value) {
        setByte(value, index);
    }

    public void setAt(int index, short value) {
        setShort(value, index);
    }

    public void setAt(int index, int value) {
        setInt(value, index);
    }

    public void setAt(int index, long value) {
        setLong(value, index);
    }

    public void setAt(int index, float value) {
        setFloat(value, index);
    }

    public void setAt(int index, double value) {
        setDouble(value, index);
    }

    public void setAt(int index, char value) {
        setChar(value, index);
    }

    public void setAt(int index, boolean value) {
        setBoolean(value, index);
    }

    public boolean contains(Object value) {
        return indexOf(value) >= 0;
    }

    public int indexOf(Object value) {
        for (int i = 0; i < getSize(); i++) {
            if (java.util.Objects.equals(get(i), value)) {
                return i;
            }
        }

        return -1;
    }

    public int count(Object value) {
        int count = 0;

        for (int i = 0; i < getSize(); i++) {
            if (java.util.Objects.equals(get(i), value)) {
                count++;
            }
        }

        return count;
    }

    public DataType getType(int index) {
        check(index);
        return storage.typeAt(index);
    }

    public Object[] toArray() {
        Object[] result = new Object[getSize()];

        for (int i = 0; i < result.length; i++) {
            result[i] = get(i);
        }

        return result;
    }

    public int[] toIntArray() {
        int[] result = new int[getSize()];

        for (int i = 0; i < result.length; i++) {
            result[i] = getInt(i);
        }

        return result;
    }

    public double[] toDoubleArray() {
        double[] result = new double[getSize()];

        for (int i = 0; i < result.length; i++) {
            result[i] = getDouble(i);
        }

        return result;
    }

    public JArray toJArray() {
        JArray result = new JArray(getSize());

        for (int i = 0; i < getSize(); i++) {
            result.add(get(i));
        }

        return result;
    }

    @Override
    public int getSize() {
        return storage.size();
    }

    @Override
    protected double numericAtFlat(int index) {
        check(index);
        return storage.numericAt(index);
    }

    @Override
    protected int[] statisticalShape() {
        return new int[]{getSize()};
    }

    @Override
    public Iterator<Object> iterator() {
        final int version = storage.version();

        return new Iterator<>() {
            int cursor;

            public boolean hasNext() {
                return cursor < getSize();
            }

            public Object next() {
                if (version != storage.version()) {
                    throw new java.util.ConcurrentModificationException();
                }

                if (!hasNext()) {
                    throw new NoSuchElementException();
                }

                return get(cursor++);
            }
        };
    }

    @Override
    public String toString() {
        return Arrays.toString(toArray());
    }

    private void check(int index) {
        if (index < 0 || index >= getSize()) {
            throw new IndexOutOfBoundsException("Index " + index + " out of bounds for size " + getSize());
        }
    }

    private void checkInsert(int index) {
        if (index < 0 || index > getSize()) {
            throw new IndexOutOfBoundsException("Index " + index + " out of bounds for size " + getSize());
        }
    }
}
