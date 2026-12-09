package jarray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
<<<<<<< HEAD
 * A fixed-shape, typed, N-dimensional array for Java.
 *
 * <p>A {@code JArray} stores primitives natively (no boxing), can hold elements of different types in one array,
 * preserves legacy one-dimensional growth methods, and can be viewed as an N-dimensional grid that you can {@link #slice slice},
 * {@link #transpose() transpose}, {@link #reshape reshape} and copy in bulk.
 *
 * <h2>Storage</h2>
 * <ul>
 *   <li><b>Uniform</b> arrays (all elements of one of the eight primitive types) live in one primitive backing
 *       array. At large sizes the cost per element equals a plain primitive array (4 bytes per {@code int}).</li>
 *   <li><b>Mixed</b> arrays (different types, or objects and {@code null}) additionally keep a compact (type, index)
 *       entry per element. The array switches between the two modes automatically; every value and its type is
 *       preserved. Any non-primitive value is stored as an {@code OBJECT}.</li>
 * </ul>
 *
 * <h2>Shapes</h2>
 * <p>{@code new JArray(n)} is a growable 1-D array with initial <em>capacity</em> n and size 0.
 * {@code new JArray(rows, cols)} reserves a fixed 2-D shape that you fill by appending in row-major order; it has
 * no readable elements until you do. To get a ready-to-use grid, call {@link #zeros} or {@link #filled}.
 * N-D arrays have a fixed shape: they can be appended to until full, but cannot grow.
 *
 * <h2>Views versus copies</h2>
 * <ul>
 *   <li>{@link #view()}, {@link #slice}, {@link #select}, {@link #transpose()}, {@link #squeeze()} and
 *       {@link #expandDims} return <b>views</b>: they share the original's data, so writing through a view
 *       changes the original. Views cannot change size.</li>
 *   <li>A view is invalidated by a structural change to its owner (add, insert, remove, clear...); using it
 *       afterwards throws {@link java.util.ConcurrentModificationException}. Overwriting elements is not
 *       structural.</li>
 *   <li>{@link #reshape} returns a view when the data is contiguous, but <b>silently returns a copy</b> when the
 *       source is a non-contiguous view (for example a transposed array). Both report {@link #isView()} as true;
 *       do not rely on write-through after reshaping a non-contiguous view.</li>
 *   <li>{@link #copy()}, {@link #flatten()} and {@link #concat} return independent owners (object elements are
 *       shared references, i.e. the copy is shallow).</li>
 * </ul>
 *
 * <h2>Semantics worth knowing</h2>
 * <ul>
 *   <li><b>Typed getters are strict.</b> {@code getDouble} on an {@code INT} element throws
 *       {@link IllegalStateException}; there is no widening. Use {@link #get} or {@link #getType} if the type is
 *       not known.</li>
 *   <li><b>Equality is type-sensitive.</b> {@link #indexOf}, {@link #contains}, {@link #count}, {@link #remove}
 *       and {@link #equals} compare boxed values with {@code equals}: {@code Integer 1} is not {@code Long 1};
 *       {@code NaN} equals {@code NaN}; {@code -0.0} does not equal {@code 0.0}.</li>
 *   <li><b>Flat order is row-major.</b> {@link #getFlat}, {@link #iterator()}, {@link #reverse()}, {@link #insert},
 *       {@link #removeAt} and the {@code indexOf} family use the logical row-major order. Inserting into or
 *       removing from an N-D array shifts that flat order but does not change the declared shape, so a removal
 *       leaves the array partially filled.</li>
 *   <li><b>Errors are explicit.</b> Out-of-range indices throw {@link IndexOutOfBoundsException}, a wrong number of
 *       coordinates or an invalid shape throws {@link IllegalArgumentException}, and operations that need a full
 *       array on a partially filled one throw {@link IllegalStateException}. Failed calls leave the array
 *       unchanged.</li>
 *   <li><b>Not thread-safe.</b> Synchronise externally if an array is shared between threads.</li>
 * </ul>
 *
 * <h2>Setters</h2>
 * <p>Both the original value-first {@code set} / {@code setInt} methods and index-first {@code setAt}
 * methods are supported. New code may prefer {@code setAt} for its less ambiguous argument order.
 *
 * <h2>Choosing it</h2>
 * <p>JArray is a convenience container: it is not faster than primitive arrays, and it has no arithmetic. Use
 * primitive arrays when you need maximum speed, {@code ArrayList} for object collections, a primitive-collections
 * library for the smallest list overhead, and a numerics library for linear algebra. See the project README.
=======
 * A dynamically sized, typed, N-dimensional array for Java.
>>>>>>> e94e34233f490f4b40feca5ce89e7b372596c58f
 */
public class JArray extends JData {

    /** Shared, never mutated: the stride array of every 1-D owner. (getStrides() returns a copy.) */
    private static final int[] UNIT_STRIDES = {1};

    /** Shared empty shape for the no-argument constructor (never mutated; the constructor copies what it keeps). */
    private static final int[] NO_SHAPE = new int[0];

    private final Storage storage;
    private final boolean view;
    private final boolean contiguous;
    private final int viewSize;
    private final int expectedVersion;
    private final int offset;

    private int[] dimensions;
    private int[] strides;
    private boolean tracksSize;

    /**
     * Creates an empty, growable 1-D array.
     */
    public JArray() {
        this(NO_SHAPE);
    }

    /**
     * Creates an empty array. One dimension, {@code new JArray(n)}, is a growable 1-D array with initial capacity {@code n}
     * and size 0. Two or more dimensions reserve a fixed shape that is filled by appending in row-major order and has
     * no readable elements until then (see {@link #zeros} and {@link #filled} for ready-to-use grids).
     *
     * @param shape the dimensions (or the capacity, if a single value)
     * @throws IllegalArgumentException if a dimension is negative or the element count exceeds {@code Integer.MAX_VALUE}
     */
    public JArray(int... shape) {

        this.storage = new Storage();
        this.view = false;
        this.contiguous = true;
        this.viewSize = 0;
        this.expectedVersion = 0;
        this.offset = 0;

        if (shape == null || shape.length == 0) {
            this.dimensions = new int[]{0};
            this.strides = UNIT_STRIDES;
            this.tracksSize = true;
        } else {
            validateShape(shape);

            if (shape.length == 1) {
                this.dimensions = new int[]{0};
                this.strides = UNIT_STRIDES;
                this.tracksSize = true;
                this.storage.ensureCapacity(shape[0]);
            } else {
                this.dimensions = Arrays.copyOf(shape, shape.length);
                this.strides = computeStrides(this.dimensions);
                this.tracksSize = false;
                // The shape fixes the final element count, so reserve it up front (exactly like the
                // 1-D constructor does). Without this, filling an N-D array regrew the backing store
                // geometrically: ~3.6x the necessary allocation and ~20% retained slack.
                this.storage.ensureCapacity(computeSize(this.dimensions));
            }
        }
    }

    private JArray(Storage storage, int[] shape) {

        this.storage = storage;
        this.view = false;
        this.contiguous = true;
        this.viewSize = 0;
        this.expectedVersion = 0;
        this.offset = 0;

        if (shape.length == 1) {
            this.dimensions = new int[]{storage.size()};
            this.strides = UNIT_STRIDES;
            this.tracksSize = true;
        } else {
            this.dimensions = Arrays.copyOf(shape, shape.length);
            this.strides = computeStrides(this.dimensions);
            this.tracksSize = false;
        }
    }

    private JArray(Storage storage, int[] shape, int[] strides, int offset) {
        this.storage = storage;
        this.view = true;
        this.dimensions = shape;
        this.strides = strides;
        this.offset = offset;
        this.tracksSize = false;
        this.viewSize = computeSize(shape);
        this.contiguous = isRowMajor(shape, strides);
        this.expectedVersion = storage.version();
    }

    /**
     * Creates a 1-D array holding the given values, each stored with its natural type ({@code Integer} as {@code INT}, any
     * non-primitive value as {@code OBJECT}). A primitive array argument such as an {@code int[]} is stored as <em>one</em>
     * object element; use {@code fromArray} to store its elements.
     */
    public static JArray of(Object... values) {
        JArray result = new JArray();
        result.addAll(Arrays.asList(values));
        return result;
    }

    /**
     * An array of the given shape in which every element is {@code value}. The backing store is allocated
     * once at its exact size and filled directly, so this is as cheap as {@code new int[n]} plus a fill.
     */
    public static JArray filled(Object value, int... shape) {

        JArray result = new JArray(shape);
        int count = shape == null || shape.length == 0 ? 0 : computeSize(shape);

        result.storage.fillNew(value, count);

        return result;
    }

    /**
     * A zero-initialised array of the given shape and element type: {@code 0} for the numeric types,
     * {@code '\0'} for {@code CHAR}, {@code false} for {@code BOOLEAN}, and {@code null} elements for
     * {@code OBJECT}. Unlike {@link #JArray(int...)}, which only reserves room for an N-D shape, the
     * result is already full and every coordinate is readable.
     */
    public static JArray zeros(DataType type, int... shape) {

        Objects.requireNonNull(type, "type");

        Object zero;

        switch (type) {
            case BYTE: zero = (byte) 0; break;
            case SHORT: zero = (short) 0; break;
            case INT: zero = 0; break;
            case LONG: zero = 0L; break;
            case FLOAT: zero = 0f; break;
            case DOUBLE: zero = 0.0; break;
            case CHAR: zero = '\0'; break;
            case BOOLEAN: zero = false; break;
            default: zero = null; break;
        }

        return filled(zero, shape);
    }

    private static void validateShape(int[] shape) {

        long total = 1;

        for (int dimension : shape) {
            if (dimension < 0) {
                throw new IllegalArgumentException(
                    "Shape dimensions cannot be negative."
                );
            }

            total *= dimension;

            if (total > Integer.MAX_VALUE) {
                throw new IllegalArgumentException(
                    "Shape " + Arrays.toString(shape) + " has more than "
                    + Integer.MAX_VALUE + " elements."
                );
            }
        }
    }

    private static int[] computeStrides(int[] shape) {

        int[] strides = new int[shape.length];
        int stride = 1;

        for (int i = shape.length - 1; i >= 0; i--) {
            strides[i] = stride;
            stride = Math.multiplyExact(stride, shape[i]);
        }

        return strides;
    }

    private static int computeSize(int[] shape) {

        int size = 1;

        for (int dimension : shape) {
            size = Math.multiplyExact(size, dimension);
        }

        return size;
    }

    private static boolean isRowMajor(int[] shape, int[] strides) {

        int expected = 1;

        for (int axis = shape.length - 1; axis >= 0; axis--) {

            if (shape[axis] != 1 && strides[axis] != expected) {
                return false;
            }

            expected *= shape[axis];
        }

        return true;
    }

    private static int[] resolveShape(int[] requested, int total) {

        if (requested == null || requested.length == 0) {
            throw new IllegalArgumentException("Shape cannot be empty.");
        }

        int[] resolved = Arrays.copyOf(requested, requested.length);
        int inferredAxis = -1;
        int known = 1;

        for (int i = 0; i < resolved.length; i++) {

            if (resolved[i] == -1) {
                if (inferredAxis != -1) {
                    throw new IllegalArgumentException(
                        "Only one dimension can be inferred."
                    );
                }
                inferredAxis = i;
            } else if (resolved[i] < 0) {
                throw new IllegalArgumentException(
                    "Shape dimensions cannot be negative."
                );
            } else {
                known = Math.multiplyExact(known, resolved[i]);
            }
        }

        if (inferredAxis >= 0) {
            if (known == 0 || total % known != 0) {
                throw new IllegalArgumentException(
                    "Cannot reshape " + total + " elements into "
                    + Arrays.toString(requested)
                );
            }
            resolved[inferredAxis] = total / known;
        } else if (known != total) {
            throw new IllegalArgumentException(
                "Cannot reshape " + total + " elements into "
                + Arrays.toString(requested)
            );
        }

        return resolved;
    }

    private static List<Object> snapshot(Iterable<?> values) {

        List<Object> copy = new ArrayList<>();

        for (Object value : values) {
            copy.add(value);
        }

        return copy;
    }

    private int[] dims() {

        if (tracksSize) {
            dimensions[0] = storage.size();
        }

        return dimensions;
    }

    private void requireOwner() {
        if (view) {
            throw new UnsupportedOperationException(
                "Views cannot change the size of the array."
            );
        }
    }

    private void requireValid() {
        if (view && storage.version() != expectedVersion) {
            throw new ConcurrentModificationException(
                "The underlying array was structurally modified after this view was created."
            );
        }
    }

    private void requireFull() {

        requireValid();

        if (getSize() != computeSize(dims())) {
            throw new IllegalStateException(
                "Array is not completely filled. Shape: " + Arrays.toString(dims())
                + ", size: " + getSize()
            );
        }
    }

    private void checkAxis(int axis) {
        if (axis < 0 || axis >= dimensions.length) {
            throw new IllegalArgumentException(
                "Axis " + axis + " is out of range for " + dimensions.length
                + " dimensions."
            );
        }
    }

    private void prepareToAdd(int count) {

        if (view) {
            throw new UnsupportedOperationException(
                "Views cannot change the size of the array."
            );
        }

        if (!tracksSize && storage.size() + count > computeSize(dimensions)) {
            throw new IllegalStateException(
                "Array is full. Shape: " + Arrays.toString(dimensions)
            );
        }
    }

    private void checkInsertIndex(int index) {
        if (index < 0 || index > storage.size()) {
            throw new IndexOutOfBoundsException(
                "Index " + index + " out of bounds for size " + storage.size()
            );
        }
    }

    private int resolve(int flatIndex) {

        requireValid();

        int size = getSize();

        if (flatIndex < 0 || flatIndex >= size) {
            throw new IndexOutOfBoundsException(
                "Flat index " + flatIndex + " out of bounds for size " + size
            );
        }

        if (contiguous) {
            return offset + flatIndex;
        }

        int position = offset;
        int remaining = flatIndex;

        for (int axis = dimensions.length - 1; axis >= 0; axis--) {
            position += (remaining % dimensions[axis]) * strides[axis];
            remaining /= dimensions[axis];
        }

        return position;
    }

    private int position(int index) {

        requireValid();

        if (dimensions.length != 1) {
            throw new IllegalArgumentException(
                "Expected " + dimensions.length + " indices, but got 1"
            );
        }

        int size = view ? viewSize : storage.size();

        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException(
                "Index " + index + " out of bounds for axis 0 with size " + size
            );
        }

        return view ? offset + index * strides[0] : index;
    }

    private int storageIndex(int... indices) {

        requireValid();

        int[] shape = dims();

        if (indices.length != shape.length) {
            throw new IllegalArgumentException(
                "Expected " + shape.length + " indices, but got " + indices.length
            );
        }

        int position = offset;

        for (int i = 0; i < indices.length; i++) {

            if (indices[i] < 0 || indices[i] >= shape[i]) {
                throw new IndexOutOfBoundsException(
                    "Index " + indices[i] + " out of bounds for axis " + i
                    + " with size " + shape[i]
                );
            }

            position += indices[i] * strides[i];
        }

        if (position >= storage.size()) {
            throw new IndexOutOfBoundsException(
                "Element at flat index " + position + " has not been added yet."
            );
        }

        return position;
    }

    private void appendRange(JArray source, int from, int to) {

        if (source.contiguous) {
            source.requireValid();
            storage.appendRange(source.storage, source.offset + from, source.offset + to);
            return;
        }

        storage.ensureCapacity(storage.size() + (to - from));
        gather(source, storage, from, to);
    }

    /**
     * Appends the elements [from, to) (flat, row-major logical order) of a NON-contiguous array/view
     * to {@code target}.
     *
     * <p>Instead of converting every flat index to a storage position with a division and modulo per
     * axis (what {@link #resolve(int)} does), this walks the multi-index like an odometer and copies
     * each innermost run with a typed strided loop. The result is identical; it is just much cheaper.
     */
    static void gather(JArray source, Storage target, int from, int to) {

        source.requireValid();

        int count = to - from;

        if (count <= 0) {
            return;
        }

        int[] shape = source.dims();
        int[] st = source.strides;
        int inner = shape.length - 1;
        int innerLength = shape[inner];
        int innerStride = st[inner];

        // Decode the starting multi-index once (this is the only division in the whole call).
        int[] idx = new int[shape.length];
        int rest = from;

        for (int axis = inner; axis >= 0; axis--) {
            idx[axis] = rest % shape[axis];
            rest /= shape[axis];
        }

        // Storage position of the start of the current innermost row (inner index = 0).
        int rowStart = source.offset;

        for (int axis = 0; axis < inner; axis++) {
            rowStart += idx[axis] * st[axis];
        }

        int firstInner = idx[inner];
        int remaining = count;

        while (true) {

            int run = Math.min(remaining, innerLength - firstInner);

            target.appendStrided(source.storage, rowStart + firstInner * innerStride, innerStride, run);

            remaining -= run;

            if (remaining == 0) {
                return;
            }

            firstInner = 0;

            // Carry into the outer axes.
            int axis = inner - 1;

            while (axis >= 0) {
                idx[axis]++;
                rowStart += st[axis];

                if (idx[axis] < shape[axis]) {
                    break;
                }

                rowStart -= st[axis] * shape[axis];
                idx[axis] = 0;
                axis--;
            }
        }
    }

    private Storage copyElements() {

        int size = getSize();

        if (contiguous) {
            return storage.copyRange(offset, offset + size);
        }

        Storage result = new Storage();
        result.ensureCapacity(size);
        gather(this, result, 0, size);

        return result;
    }

    private JArray removeAxis(int axis, int index) {

        int[] shape = dims();

        if (shape.length == 1) {
            return new JArray(
                storage,
                new int[]{1},
                new int[]{1},
                offset + index * strides[0]
            );
        }

        int[] newShape = new int[shape.length - 1];
        int[] newStrides = new int[shape.length - 1];

        for (int i = 0, j = 0; i < shape.length; i++) {

            if (i == axis) {
                continue;
            }

            newShape[j] = shape[i];
            newStrides[j] = strides[i];
            j++;
        }

        return new JArray(storage, newShape, newStrides, offset + index * strides[axis]);
    }

    /**
     * Appends a byte natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(byte value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addByte(value);
    }

    /**
     * Appends a short natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(short value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addShort(value);
    }

    /**
     * Appends a int natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(int value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addInt(value);
    }

    /**
     * Appends a long natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(long value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addLong(value);
    }

    /**
     * Appends a float natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(float value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addFloat(value);
    }

    /**
     * Appends a double natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(double value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addDouble(value);
    }

    /**
     * Appends a char natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(char value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addChar(value);
    }

    /**
     * Appends a boolean natively (no boxing). If the array holds elements of another type it becomes a mixed array.
     * Not allowed on views; on an N-D array it fails with {@link IllegalStateException} when the shape is full.
     */
    public void add(boolean value) {
        if (!tracksSize) {
            prepareToAdd(1);   // 1-D owners (tracksSize) can always grow; only views and full N-D shapes need the check
        }
        storage.addBoolean(value);
    }

    /**
     * Appends {@code value} with its natural type. Not allowed on views; on an N-D array it fails with
     * {@link IllegalStateException} when the shape is full.
     */
    public void add(Object value) {
        prepareToAdd(1);
        storage.add(value);
    }

    /**
     * Appends every value of {@code values} (which is copied first, so {@code array.addAll(array)} is safe).
     */
    public void addAll(Iterable<?> values) {

        List<Object> snapshot = snapshot(values);

        prepareToAdd(snapshot.size());
        storage.insertAll(storage.size(), snapshot);
    }

    /**
     * Appends every value of {@code values} (which is copied first, so {@code array.addAll(array)} is safe).
     */
    public void addAll(Object... values) {
        addAll(Arrays.asList(values));
    }

    /**
     * Inserts {@code value} at {@code index} (0 to {@link #getSize()}), shifting later elements. Not allowed on views. On an N-D
     * array this shifts the flat order and fails with {@link IllegalStateException} when the shape is full.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public void insert(int index, Object value) {

        prepareToAdd(1);
        checkInsertIndex(index);

        storage.insert(index, value);
    }

    /**
     * Inserts all of {@code values} at {@code index}, shifting later elements. Not allowed on views.
     */
    public void insertAll(int index, Iterable<?> values) {

        List<Object> snapshot = snapshot(values);

        prepareToAdd(snapshot.size());
        checkInsertIndex(index);

        storage.insertAll(index, snapshot);
    }

    /**
     * Inserts all of {@code values} at {@code index}, shifting later elements. Not allowed on views.
     */
    public void insertAll(int index, Object... values) {
        insertAll(index, Arrays.asList(values));
    }

    /**
     * The (boxed) element at {@code index}.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public Object get(int index) {
        return storage.get(position(index));
    }

    /**
     * The (boxed) element at the given coordinates.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public Object get(int... indices) {
        return storage.get(storageIndex(indices));
    }

    /**
     * The element at the given row-major flat index, boxed.
     *
     * @throws IndexOutOfBoundsException if the index is outside {@code [0, getSize())}
     */
    public Object getFlat(int flatIndex) {
        return storage.get(resolve(flatIndex));
    }

    /**
     * The byte at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a BYTE.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public byte getByte(int index) {
        return storage.getByte(position(index));
    }

    /**
     * The byte at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a BYTE.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public byte getByte(int... indices) {
        return storage.getByte(storageIndex(indices));
    }

    /**
     * The short at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a SHORT.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public short getShort(int index) {
        return storage.getShort(position(index));
    }

    /**
     * The short at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a SHORT.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public short getShort(int... indices) {
        return storage.getShort(storageIndex(indices));
    }

    /**
     * The int at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a INT.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public int getInt(int index) {
        return storage.getInt(position(index));
    }

    /**
     * The int at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a INT.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public int getInt(int... indices) {
        return storage.getInt(storageIndex(indices));
    }

    /**
     * The long at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a LONG.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public long getLong(int index) {
        return storage.getLong(position(index));
    }

    /**
     * The long at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a LONG.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public long getLong(int... indices) {
        return storage.getLong(storageIndex(indices));
    }

    /**
     * The float at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a FLOAT.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public float getFloat(int index) {
        return storage.getFloat(position(index));
    }

    /**
     * The float at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a FLOAT.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public float getFloat(int... indices) {
        return storage.getFloat(storageIndex(indices));
    }

    /**
     * The double at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a DOUBLE.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public double getDouble(int index) {
        return storage.getDouble(position(index));
    }

    /**
     * The double at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a DOUBLE.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public double getDouble(int... indices) {
        return storage.getDouble(storageIndex(indices));
    }

    /**
     * The char at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a CHAR.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public char getChar(int index) {
        return storage.getChar(position(index));
    }

    /**
     * The char at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a CHAR.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public char getChar(int... indices) {
        return storage.getChar(storageIndex(indices));
    }

    /**
     * The boolean at {@code index}. Strict: throws {@link IllegalStateException} if the element is not a BOOLEAN.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public boolean getBoolean(int index) {
        return storage.getBoolean(position(index));
    }

    /**
     * The boolean at the given coordinates. Strict: throws {@link IllegalStateException} if the element is not a BOOLEAN.
     *
     * @throws IllegalArgumentException if the number of coordinates does not match the dimensions
     * @throws IndexOutOfBoundsException if a coordinate is out of range
     */
    public boolean getBoolean(int... indices) {
        return storage.getBoolean(storageIndex(indices));
    }

    /**
     * Legacy value-first form; {@link #setAt(int, Object)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void set(Object value, int index) {
        storage.set(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], Object)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void set(Object value, int... indices) {
        storage.set(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setFlatAt(int, Object)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setFlat(Object value, int flatIndex) {
        storage.set(resolve(flatIndex), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, byte)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setByte(byte value, int index) {
        storage.setByte(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], byte)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setByte(byte value, int... indices) {
        storage.setByte(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, short)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setShort(short value, int index) {
        storage.setShort(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], short)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setShort(short value, int... indices) {
        storage.setShort(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, int)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setInt(int value, int index) {
        storage.setInt(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], int)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setInt(int value, int... indices) {
        storage.setInt(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, long)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setLong(long value, int index) {
        storage.setLong(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], long)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setLong(long value, int... indices) {
        storage.setLong(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, float)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setFloat(float value, int index) {
        storage.setFloat(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], float)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setFloat(float value, int... indices) {
        storage.setFloat(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, double)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setDouble(double value, int index) {
        storage.setDouble(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], double)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setDouble(double value, int... indices) {
        storage.setDouble(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, char)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setChar(char value, int index) {
        storage.setChar(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], char)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setChar(char value, int... indices) {
        storage.setChar(storageIndex(indices), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int, boolean)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setBoolean(boolean value, int index) {
        storage.setBoolean(position(index), value);
    }

    /**
     * Legacy value-first form; {@link #setAt(int[], boolean)} is the index-first alternative. The argument order is easy to swap when both
     *             arguments are ints (<code>set(1, 2)</code> silently writes 1 at index 2).
     */
    public void setBoolean(boolean value, int... indices) {
        storage.setBoolean(storageIndex(indices), value);
    }

    /**
     * Removes the element at {@code index}, shifting later elements. Not allowed on views. On an N-D array the shape is
     * unchanged, so the array becomes partially filled.
     *
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public void removeAt(int index) {

        requireOwner();

        if (index < 0 || index >= storage.size()) {
            throw new IndexOutOfBoundsException(
                "Index " + index + " out of bounds for size " + storage.size()
            );
        }

        storage.removeAt(index);
    }

    /**
     * Removes the first element equal to {@code value}; returns whether one was removed. Not allowed on views.
     */
    public boolean remove(Object value) {

        requireOwner();

        int index = indexOf(value);

        if (index < 0) {
            return false;
        }

        storage.removeAt(index);
        return true;
    }

    /**
     * Removes every element equal to {@code value}; returns how many were removed. Not allowed on views.
     */
    public int removeAll(Object value) {
        requireOwner();
        return storage.removeEqual(value);
    }

    /**
     * Removes every element. An N-D array keeps its shape but becomes empty. Not allowed on views.
     */
    public void clear() {
        requireOwner();
        storage.clear();
    }

    /**
     * Reserves room for at least {@code minimumCapacity} elements without changing the size or content. Not allowed on views.
     */
    public void ensureCapacity(int minimumCapacity) {
        requireOwner();
        storage.ensureCapacity(minimumCapacity);
    }

    /**
     * Returns whether {@link #indexOf} would find {@code value}.
     */
    public boolean contains(Object value) {
        return indexOf(value) >= 0;
    }

    /**
     * The flat index of the first element equal to {@code value}, or -1. Equality is type-sensitive; {@code NaN} equals
     * {@code NaN} and {@code -0.0} does not equal {@code 0.0}.
     */
    public int indexOf(Object value) {

        requireValid();

        int size = getSize();

        if (contiguous) {
            int found = storage.indexOf(value, offset, offset + size);
            return found < 0 ? -1 : found - offset;
        }

        for (int i = 0; i < size; i++) {
            if (storage.equalsAt(resolve(i), value)) {
                return i;
            }
        }

        return -1;
    }

    /**
     * The flat index of the last element equal to {@code value}, or -1 (same equality as {@link #indexOf}).
     */
    public int lastIndexOf(Object value) {

        requireValid();

        int size = getSize();

        if (contiguous) {
            int found = storage.lastIndexOf(value, offset, offset + size);
            return found < 0 ? -1 : found - offset;
        }

        for (int i = size - 1; i >= 0; i--) {
            if (storage.equalsAt(resolve(i), value)) {
                return i;
            }
        }

        return -1;
    }

    /**
     * Counts the elements equal to {@code value} (type-sensitive equality; see the class documentation).
     */
    public int count(Object value) {

        requireValid();

        int size = getSize();

        if (contiguous) {
            return storage.count(value, offset, offset + size);
        }

        int count = 0;

        for (int i = 0; i < size; i++) {
            if (storage.equalsAt(resolve(i), value)) {
                count++;
            }
        }

        return count;
    }

    /**
     * Whether the array has no elements.
     */
    public boolean isEmpty() {
        return getSize() == 0;
    }

    /**
     * The {@link DataType} of the element at the given index or coordinates.
     */
    public DataType getType(int... indices) {
        return storage.typeAt(storageIndex(indices));
    }

    /**
     * The {@link DataType} of the element at the given flat index.
     */
    public DataType getFlatType(int flatIndex) {
        return storage.typeAt(resolve(flatIndex));
    }

    /**
     * The number of elements the backing store can hold before it must grow (for an N-D array, the element count of its shape).
     */
    public int getCapacity() {

        if (view) {
            return viewSize;
        }

        if (tracksSize) {
            return storage.capacity();
        }

        return computeSize(dimensions);
    }

    /**
     * Returns an independent copy that is an owner (not a view), with the same shape. Object elements are shared
     * references. A view is copied in its logical order.
     */
    public JArray copy() {
        requireValid();
        return new JArray(copyElements(), dims());
    }

    /**
     * Returns a new 1-D owner with the elements in row-major order.
     */
    public JArray flatten() {
        requireValid();
        return new JArray(copyElements(), new int[]{getSize()});
    }

    /**
     * Returns an array with the same elements in a new shape; one dimension may be {@code -1} and is inferred. The array must be
     * full. The result is a view sharing this array's data when the data is contiguous; <b>for a non-contiguous source (for example a
     * transposed view) it is a copy</b>, although {@link #isView()} still reports true.
     *
     * @throws IllegalArgumentException if the element count does not match, or more than one {@code -1} is given
     */
    public JArray reshape(int... newShape) {

        requireFull();

        int[] resolved = resolveShape(newShape, getSize());

        if (!contiguous) {
            return copy().reshape(resolved);
        }

        return new JArray(storage, resolved, computeStrides(resolved), offset);
    }

    /**
     * Reverses the flat (row-major) order in place. For a 2-D array this is a 180-degree rotation. Contiguous data is reversed in
     * one typed loop; works on views (write-through).
     */
    public void reverse() {

        requireValid();

        int size = getSize();

        if (contiguous) {
            // The logical order IS the storage order: reverse that range in one typed loop.
            storage.reverseRange(offset, offset + size);
            return;
        }

        for (int i = 0, j = size - 1; i < j; i++, j--) {
            swapFlat(i, j);
        }
    }

    /**
     * Concatenates with {@code other} along axis 0 into a new owner. All other dimensions must match.
     *
     * @throws IllegalArgumentException if the shapes are incompatible
     */
    public JArray concat(JArray other) {
        return concat(other, 0);
    }

    /**
     * Concatenates with {@code other} along {@code axis} into a new owner. All other dimensions must match.
     *
     * @throws IllegalArgumentException if the shapes are incompatible
     */
    public JArray concat(JArray other, int axis) {

        requireFull();
        other.requireFull();
        checkAxis(axis);

        int[] shape = dims();
        int[] otherShape = other.dims();

        if (otherShape.length != shape.length) {
            throw new IllegalArgumentException(
                "Arrays must have the same number of dimensions."
            );
        }

        for (int i = 0; i < shape.length; i++) {
            if (i != axis && shape[i] != otherShape[i]) {
                throw new IllegalArgumentException(
                    "Shapes " + Arrays.toString(shape) + " and "
                    + Arrays.toString(otherShape)
                    + " are not compatible along axis " + axis + "."
                );
            }
        }

        int[] resultShape = Arrays.copyOf(shape, shape.length);
        resultShape[axis] = shape[axis] + otherShape[axis];

        int outer = 1;
        for (int i = 0; i < axis; i++) {
            outer *= shape[i];
        }

        int inner = 1;
        for (int i = axis + 1; i < shape.length; i++) {
            inner *= shape[i];
        }

        int firstBlock = shape[axis] * inner;
        int secondBlock = otherShape[axis] * inner;

        JArray result = new JArray(resultShape);

        for (int i = 0; i < outer; i++) {
            result.appendRange(this, i * firstBlock, (i + 1) * firstBlock);
            result.appendRange(other, i * secondBlock, (i + 1) * secondBlock);
        }

        return result;
    }

    /**
     * Sets every element to {@code value}. On a view only the viewed elements change.
     */
    public void fill(Object value) {

        requireValid();

        int size = getSize();

        if (contiguous) {
            storage.fill(offset, offset + size, value);
            return;
        }

        for (int i = 0; i < size; i++) {
            setFlat(value, i);
        }
    }

    /**
     * Swaps the elements at two coordinate positions.
     */
    public void swap(int[] first, int[] second) {
        storage.swap(storageIndex(first), storageIndex(second));
    }

    /**
     * Swaps the elements at two flat indices.
     */
    public void swapFlat(int firstIndex, int secondIndex) {
        storage.swap(resolve(firstIndex), resolve(secondIndex));
    }

    /**
     * Iterates the boxed elements in row-major order. Fail-fast: a structural change during iteration throws
     * {@link java.util.ConcurrentModificationException}.
     */
    @Override
    public Iterator<Object> iterator() {

        requireValid();

        final int expected = storage.version();
        final int size = getSize();

        return new Iterator<Object>() {

            private int cursor = 0;

            @Override
            public boolean hasNext() {
                return cursor < size;
            }

            @Override
            public Object next() {

                if (storage.version() != expected) {
                    throw new ConcurrentModificationException();
                }

                if (cursor >= size) {
                    throw new NoSuchElementException();
                }

                int index = cursor++;

                return storage.get(contiguous ? offset + index : resolve(index));
            }
        };
    }

    /**
     * A new {@code Object[]} with the boxed elements in row-major order.
     */
    public Object[] toArray() {

        int size = getSize();
        Object[] result = new Object[size];

        for (int i = 0; i < size; i++) {
            result[i] = getFlat(i);
        }

        return result;
    }

    /**
     * A new {@code List} with the boxed elements in row-major order.
     */
    public List<Object> toList() {
        return new ArrayList<>(Arrays.asList(toArray()));
    }

    /**
     * Two arrays are equal when they have the same shape and equal elements of the same types, in the same order.
     * A view equals an owner with the same contents.
     */
    @Override
    public boolean equals(Object other) {

        if (this == other) {
            return true;
        }

        if (!(other instanceof JArray)) {
            return false;
        }

        JArray that = (JArray) other;
        int size = getSize();

        if (!Arrays.equals(dims(), that.dims()) || size != that.getSize()) {
            return false;
        }

        for (int i = 0; i < size; i++) {
            if (!Objects.equals(getFlat(i), that.getFlat(i))) {
                return false;
            }
        }

        return true;
    }

    /**
     * Consistent with {@link #equals}. Arrays are mutable: do not mutate one while it is a key in a hash-based collection.
     */
    @Override
    public int hashCode() {

        int result = Arrays.hashCode(dims());
        int size = getSize();

        for (int i = 0; i < size; i++) {
            result = 31 * result + Objects.hashCode(getFlat(i));
        }

        return result;
    }

    /**
     * Nested bracket form, e.g. {@code [[1, 2], [3, 4]]}.
     */
    @Override
    public String toString() {

        StringBuilder builder = new StringBuilder();

        if (getSize() != computeSize(dims())) {
            builder.append("JArray(shape=")
                   .append(Arrays.toString(dims()))
                   .append(", size=")
                   .append(getSize())
                   .append(") ")
                   .append(Arrays.toString(toArray()));
        } else {
            appendNested(builder, dims(), 0, 0);
        }

        return builder.toString();
    }

    private void appendNested(StringBuilder builder, int[] shape, int axis, int start) {

        int block = 1;
        for (int i = axis + 1; i < shape.length; i++) {
            block *= shape[i];
        }

        builder.append('[');

        for (int i = 0; i < shape[axis]; i++) {

            if (i > 0) {
                builder.append(", ");
            }

            int position = start + i * block;

            if (axis == shape.length - 1) {
                builder.append(getFlat(position));
            } else {
                appendNested(builder, shape, axis + 1, position);
            }
        }

        builder.append(']');
    }

    /**
     * A view of the whole array. See the class documentation for view semantics.
     */
    public JArray view() {
        requireFull();
        return new JArray(
            storage,
            Arrays.copyOf(dims(), dimensions.length),
            Arrays.copyOf(strides, strides.length),
            offset
        );
    }

    /**
     * Whether this array shares another array's data (see the class documentation; note that {@link #reshape} may return a copy that
     * still reports true).
     */
    public boolean isView() {
        return view;
    }

    /**
     * A view with the axes reversed.
     */
    public JArray transpose() {

        int[] axes = new int[dimensions.length];

        for (int i = 0; i < axes.length; i++) {
            axes[i] = axes.length - 1 - i;
        }

        return transpose(axes);
    }

    /**
     * A view with the axes permuted: {@code axes} must be a permutation of {@code 0..n-1}.
     */
    public JArray transpose(int... axes) {

        requireFull();

        int[] shape = dims();

        if (axes == null || axes.length != shape.length) {
            throw new IllegalArgumentException(
                "Expected " + shape.length + " axes."
            );
        }

        boolean[] seen = new boolean[shape.length];
        int[] newShape = new int[shape.length];
        int[] newStrides = new int[shape.length];

        for (int i = 0; i < axes.length; i++) {

            checkAxis(axes[i]);

            if (seen[axes[i]]) {
                throw new IllegalArgumentException("Duplicate axis " + axes[i] + ".");
            }

            seen[axes[i]] = true;
            newShape[i] = shape[axes[i]];
            newStrides[i] = strides[axes[i]];
        }

        return new JArray(storage, newShape, newStrides, offset);
    }

    /**
     * A view of {@code [start, end)} along axis 0 (the first dimension).
     *
     * @throws IndexOutOfBoundsException if the range is out of bounds
     */
    public JArray slice(int start, int end) {
        return slice(0, start, end, 1);
    }

    /**
     * A view of {@code [start, end)} along {@code axis}.
     *
     * @throws IndexOutOfBoundsException if the range is out of bounds
     */
    public JArray slice(int axis, int start, int end) {
        return slice(axis, start, end, 1);
    }

    /**
     * A view of {@code [start, end)} along {@code axis}, taking every {@code step}-th element ({@code step > 0}).
     *
     * @throws IndexOutOfBoundsException if the range is out of bounds
     * @throws IllegalArgumentException if the axis or step is invalid
     */
    public JArray slice(int axis, int start, int end, int step) {

        requireFull();
        checkAxis(axis);

        int[] shape = dims();

        if (step < 1) {
            throw new IllegalArgumentException("Step must be positive.");
        }

        if (start < 0 || end > shape[axis] || start > end) {
            throw new IndexOutOfBoundsException(
                "Slice [" + start + ", " + end + ") out of bounds for axis " + axis
                + " with size " + shape[axis]
            );
        }

        int[] newShape = Arrays.copyOf(shape, shape.length);
        int[] newStrides = Arrays.copyOf(strides, strides.length);

        newShape[axis] = (end - start + step - 1) / step;
        newStrides[axis] = strides[axis] * step;

        return new JArray(storage, newShape, newStrides, offset + start * strides[axis]);
    }

    /**
     * Returns a view with {@code axis} removed, fixed at {@code index} (for example one row or one column of a matrix).
     *
     * @throws IllegalArgumentException if the axis is invalid
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JArray select(int axis, int index) {

        requireFull();
        checkAxis(axis);

        int size = dims()[axis];

        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException(
                "Index " + index + " out of bounds for axis " + axis
                + " with size " + size
            );
        }

        return removeAxis(axis, index);
    }

    /**
     * A view without the length-1 axes (all of them).
     */
    public JArray squeeze() {

        requireFull();

        int[] shape = dims();
        int kept = 0;

        for (int dimension : shape) {
            if (dimension != 1) {
                kept++;
            }
        }

        if (kept == 0) {
            return new JArray(storage, new int[]{1}, new int[]{1}, offset);
        }

        int[] newShape = new int[kept];
        int[] newStrides = new int[kept];

        for (int i = 0, j = 0; i < shape.length; i++) {
            if (shape[i] != 1) {
                newShape[j] = shape[i];
                newStrides[j] = strides[i];
                j++;
            }
        }

        return new JArray(storage, newShape, newStrides, offset);
    }

    /**
     * A view without the length-1 axes: removes {@code axis}, which must have length 1.
     */
    public JArray squeeze(int axis) {

        requireFull();
        checkAxis(axis);

        int size = dims()[axis];

        if (size != 1) {
            throw new IllegalArgumentException(
                "Cannot squeeze axis " + axis + " with size " + size + "."
            );
        }

        return removeAxis(axis, 0);
    }

    /**
     * Returns a view with an extra axis of length 1 inserted at {@code axis} (0 to the current number of dimensions).
     *
     * @throws IllegalArgumentException if {@code axis} is out of range
     */
    public JArray expandDims(int axis) {

        requireFull();

        int[] shape = dims();

        if (axis < 0 || axis > shape.length) {
            throw new IllegalArgumentException(
                "Axis " + axis + " is out of range for " + (shape.length + 1)
                + " dimensions."
            );
        }

        int[] newShape = new int[shape.length + 1];
        int[] newStrides = new int[shape.length + 1];

        for (int i = 0, j = 0; i < newShape.length; i++) {

            if (i == axis) {
                newShape[i] = 1;
                newStrides[i] = axis < shape.length ? shape[axis] * strides[axis] : 1;
            } else {
                newShape[i] = shape[j];
                newStrides[i] = strides[j];
                j++;
            }
        }

        return new JArray(storage, newShape, newStrides, offset);
    }

    /**
     * The number of elements currently stored.
     */
    public int getSize() {
        return view ? viewSize : storage.size();
    }

    @Override
    protected double numericAtFlat(int flatIndex) {
        return storage.numericAt(resolve(flatIndex));
    }

    @Override
    protected int[] statisticalShape() {
        requireValid();
        int[] shape = dims();
        return Arrays.copyOf(shape, shape.length);
    }

    /**
     * The number of dimensions (1 for a 1-D array).
     */
    public int getDimensionCount() {
        return dimensions.length;
    }

    /**
     * A copy of the shape. A 1-D array of size n has shape {@code [n]}.
     */
    public int[] getShape() {
        int[] shape = dims();
        return Arrays.copyOf(shape, shape.length);
    }

    /**
     * Changes this owner's shape in place; the element count must stay the same. Not allowed on views.
     *
     * @throws IllegalArgumentException if the new shape has a different element count
     */
    public void setShape(int... newShape) {

        requireOwner();

        if (newShape == null || newShape.length == 0) {
            throw new IllegalArgumentException("Shape cannot be empty.");
        }

        validateShape(newShape);

        int capacity = computeSize(newShape);

        if (capacity < storage.size()) {
            throw new IllegalArgumentException(
                "New shape cannot contain fewer elements than current size."
            );
        }

        if (newShape.length == 1 && newShape[0] != storage.size()) {
            throw new IllegalArgumentException(
                "One-dimensional arrays always match their size."
            );
        }

        this.dimensions = Arrays.copyOf(newShape, newShape.length);
        this.strides = computeStrides(this.dimensions);
        this.tracksSize = newShape.length == 1;
    }

    /**
     * A copy of the strides (in elements) used to map coordinates to storage positions.
     */
    public int[] getStrides() {
        return Arrays.copyOf(strides, strides.length);
    }

    /** Copies the logical row-major contents to a dynamically growing one-dimensional list. */
    public JList toJList() {
        JList result = new JList(getSize());
        for (int i = 0; i < getSize(); i++) {
            result.add(getFlat(i));
        }
        return result;
    }


    // Primitive-array interop: build from / export to int[], double[], ... without boxing.

    /** A new 1-D array holding a copy of {@code values} in BYTE storage (no boxing). */
    public static JArray fromArray(byte[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptBytes(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new byte[]. Every element must be of type BYTE
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty byte[].
     */
    public byte[] toByteArray() {
        requireValid();
        return copyElements().bytesExact();
    }

    /** A new 1-D array holding a copy of {@code values} in SHORT storage (no boxing). */
    public static JArray fromArray(short[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptShorts(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new short[]. Every element must be of type SHORT
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty short[].
     */
    public short[] toShortArray() {
        requireValid();
        return copyElements().shortsExact();
    }

    /** A new 1-D array holding a copy of {@code values} in INT storage (no boxing). */
    public static JArray fromArray(int[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptInts(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new int[]. Every element must be of type INT
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty int[].
     */
    public int[] toIntArray() {
        requireValid();
        return copyElements().intsExact();
    }

    /** A new 1-D array holding a copy of {@code values} in LONG storage (no boxing). */
    public static JArray fromArray(long[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptLongs(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new long[]. Every element must be of type LONG
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty long[].
     */
    public long[] toLongArray() {
        requireValid();
        return copyElements().longsExact();
    }

    /** A new 1-D array holding a copy of {@code values} in FLOAT storage (no boxing). */
    public static JArray fromArray(float[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptFloats(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new float[]. Every element must be of type FLOAT
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty float[].
     */
    public float[] toFloatArray() {
        requireValid();
        return copyElements().floatsExact();
    }

    /** A new 1-D array holding a copy of {@code values} in DOUBLE storage (no boxing). */
    public static JArray fromArray(double[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptDoubles(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new double[]. Every element must be of type DOUBLE
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty double[].
     */
    public double[] toDoubleArray() {
        requireValid();
        return copyElements().doublesExact();
    }

    /** A new 1-D array holding a copy of {@code values} in CHAR storage (no boxing). */
    public static JArray fromArray(char[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptChars(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new char[]. Every element must be of type CHAR
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty char[].
     */
    public char[] toCharArray() {
        requireValid();
        return copyElements().charsExact();
    }

    /** A new 1-D array holding a copy of {@code values} in BOOLEAN storage (no boxing). */
    public static JArray fromArray(boolean[] values) {
        Objects.requireNonNull(values, "values");
        return new JArray(Storage.adoptBooleans(values.clone()), new int[]{values.length});
    }

    /**
     * The elements, in row-major order, as a new boolean[]. Every element must be of type BOOLEAN
     * ({@link IllegalStateException} otherwise); an empty array exports as an empty boolean[].
     */
    public boolean[] toBooleanArray() {
        requireValid();
        return copyElements().booleansExact();
    }

    /**
     * Overwrites every element of this array with the corresponding element of {@code source}. Both
     * arrays must be full and have equal shapes. This array may be a view, so a region of a larger array
     * can be written in place, e.g. {@code map.slice(0, 4, 12).copyFrom(tileBlock)}. Same-typed contiguous
     * data is moved with a single {@code System.arraycopy} and nothing is allocated.
     *
     * @return this array
     */
    public JArray copyFrom(JArray source) {

        Objects.requireNonNull(source, "source");
        requireValid();
        source.requireValid();

        int[] shape = dims();
        int[] otherShape = source.dims();

        if (!Arrays.equals(shape, otherShape)) {
            throw new IllegalArgumentException(
                "Shape mismatch: " + Arrays.toString(shape) + " vs " + Arrays.toString(otherShape));
        }

        requireFull();
        source.requireFull();

        int size = getSize();

        if (size == 0) {
            return this;
        }

        if (contiguous && source.contiguous
                && storage.copyUniformRange(source.storage, source.offset, offset, size)) {
            return this;
        }

        // If both arrays share a backing store, snapshot the source first so overlapping regions cannot
        // read data that was already overwritten.
        JArray from = source.storage == storage ? source.copy() : source;

        // Typed path: same uniform element type, any strides (e.g. a tile into a region of a map).
        // One typed loop per innermost run instead of a boxed get/set per element.
        if (storage.sameUniformType(from.storage)) {
            copyRuns(this, from, shape, size);
            return this;
        }

        // Generic path (mixed or differently typed data): element by element, with set() semantics.
        for (int i = 0; i < size; i++) {
            storage.set(resolve(i), from.storage.get(from.resolve(i)));
        }

        return this;
    }

    /** Copies equally shaped arrays run by run along the innermost axis; both may be arbitrary strided views. */
    private static void copyRuns(JArray target, JArray source, int[] shape, int size) {

        int inner = shape.length - 1;
        int innerLength = shape[inner];
        int targetStride = target.strides[inner];
        int sourceStride = source.strides[inner];
        int[] idx = new int[shape.length];
        int targetRow = target.offset;
        int sourceRow = source.offset;

        for (int row = size / innerLength; row > 0; row--) {

            target.storage.copyStrided(source.storage, sourceRow, sourceStride, targetRow, targetStride, innerLength);

            for (int axis = inner - 1; axis >= 0; axis--) {
                idx[axis]++;
                targetRow += target.strides[axis];
                sourceRow += source.strides[axis];

                if (idx[axis] < shape[axis]) {
                    break;
                }

                targetRow -= target.strides[axis] * shape[axis];
                sourceRow -= source.strides[axis] * shape[axis];
                idx[axis] = 0;
            }
        }
    }

    // Index-first setters. Same behaviour as the value-first set*(value, index) methods, but the argument
    // order matches java.util.List#set(int, E), so a swapped pair of ints can no longer silently corrupt data:
    // setAt(1, 2) always means "index 1 := 2".

    /** Sets the element at {@code index} (any type; the array becomes mixed if necessary). */
    public void setAt(int index, Object value) { set(value, index); }

    /** Sets the element at the given N-D coordinates (any type). */
    public void setAt(int[] indices, Object value) { set(value, indices); }

    /** Sets the element at a flat (row-major) index. */
    public void setFlatAt(int flatIndex, Object value) { setFlat(value, flatIndex); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, byte value) { setByte(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, byte value) { setByte(value, indices); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, short value) { setShort(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, short value) { setShort(value, indices); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, int value) { setInt(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, int value) { setInt(value, indices); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, long value) { setLong(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, long value) { setLong(value, indices); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, float value) { setFloat(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, float value) { setFloat(value, indices); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, double value) { setDouble(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, double value) { setDouble(value, indices); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, char value) { setChar(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, char value) { setChar(value, indices); }

    /**
     * Sets the element at {@code index} (index first, like {@link java.util.List#set}).
     */
    public void setAt(int index, boolean value) { setBoolean(value, index); }

    /**
     * Sets the element at the given coordinates (index first, value last).
     */
    public void setAt(int[] indices, boolean value) { setBoolean(value, indices); }

    // Index-first setters for 2-D and 3-D arrays: setAt(row, col, value), setAt(plane, row, col, value).
    // Coordinates first, value last, no varargs array. (Found necessary while writing the use-case examples:
    // setAt(new int[]{r, c}, v) is clumsy and easy to get wrong in grid code.)

    /** Sets the element at (i, j) of a 2-D array. */
    public void setAt(int i, int j, Object value) { set(value, i, j); }

    /** Sets the element at (i, j, k) of a 3-D array. */
    public void setAt(int i, int j, int k, Object value) { set(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, byte value) { setByte(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, byte value) { setByte(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, short value) { setShort(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, short value) { setShort(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int value) { setInt(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, int value) { setInt(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, long value) { setLong(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, long value) { setLong(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, float value) { setFloat(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, float value) { setFloat(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, double value) { setDouble(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, double value) { setDouble(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, char value) { setChar(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, char value) { setChar(value, i, j, k); }

    /**
     * Sets the element at (i, j) of a 2-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, boolean value) { setBoolean(value, i, j); }

    /**
     * Sets the element at (i, j, k) of a 3-D array (coordinates first, value last).
     */
    public void setAt(int i, int j, int k, boolean value) { setBoolean(value, i, j, k); }
}
