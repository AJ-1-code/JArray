# JArray

**Primitive-backed data structures for Java.**

JArray is a flexible Java data structure with primitive storage, mixed data types, and multidimensional array operations. JList is its focused, dynamically growing one-dimensional companion. Both extend JData for shared statistics.

```java
JArray table = new JArray(3, 3);                      // 3 rows x 3 columns, mixed types
table.add("ada");   table.add(36);  table.add(91.5);  // String | int | double, primitives stay primitive
table.add("linus"); table.add(55);  table.add(88.0);
table.add("grace"); table.add(85);  table.add(99.9);

JArray ages = table.select(1, 1);                     // whole column as a zero-copy view
System.out.println(ages.getInt(2));                   // 85
JArray top2 = table.slice(0, 0, 2).copy();            // first two rows, independent copy
table.slice(0, 0, 1).copyFrom(table.slice(0, 2, 3));  // overwrite row 0 with row 2, in place
System.out.println(Arrays.toString(table.transpose().getShape())); // [3, 3]
```

---

## Why JArray? The Java data gap

Java gives you several ways to handle multidimensional or mixed data. Each has tradeoffs.

| Approach | The cost |
|---|---|
| `List<Object[]>`, `Map<String, Object>`, `ArrayList<Integer>` | **Boxing overhead.** Primitive values stored as objects require additional memory and indirection. |
| A POJO or record per row | **Boilerplate and rigidity.** A class per data shape, no direct way to take an entire column as a view, and fewer bulk operations. |
| `int[][]`, `char[][]`, flat arrays | **Manual management.** Fixed sizes, indexing calculations, and custom loops for different operations. |

The JArray family provides another approach: specialized primitive storage, mixed-type support, and a consistent API for working with data.

### Data structure family

- **`JData`** provides shared counting and numeric reductions: `sum`, `mean`, `median`, `mode`, `min`, `max`, population/sample variance, and standard deviation.
- **`JArray extends JData`** provides shaped, multidimensional data, views, slicing, reshaping, and transposing. Its historical one-dimensional growth methods remain supported for source compatibility.
- **`JList extends JData`** provides a dedicated, dynamically growing one-dimensional data structure.

Axis reductions remove the selected axis and return a `JArray`. For a 2×3 array, `sum(0)` returns a result with shape `[3]`, while `sum(1)` returns a result with shape `[2]`.

Numeric reductions return `double`. Empty or non-numeric input produces an `IllegalStateException`. When multiple values tie for the mode, the smallest value is selected.

### What makes it different?

- **Primitive-first storage:** Integers, floats, doubles, and other primitive types are stored directly in specialized backing arrays.
- **Mixed-type support:** Different data types can coexist in the same JArray.
- **Multidimensional data:** Organize data across multiple dimensions.
- **Views:** Access existing data through alternative shapes and layouts without necessarily copying it.
- **Flexible manipulation:** Slice, reshape, transpose, flatten, search, copy, reverse, and more.
- **Shared functionality:** JArray and JList inherit common operations from JData.

## Features

| Feature | Description |
|---|---|
| Dynamic lists | JList automatically grows as elements are added |
| JData hierarchy | Shared functionality for compatible data structures |
| JList | Dedicated dynamically growing, one-dimensional data structure |
| Primitive storage | Specialized backing arrays for primitive types |
| Mixed types | Combine different data types |
| Multidimensional arrays | Support multiple dimensions |
| Views | Access existing storage without unnecessary copies |
| Slicing | Extract portions of an array |
| Reshaping | Change array dimensions |
| Transposing | Rearrange multidimensional layouts |
| Searching | Find elements and count occurrences |
| Manipulation | Insert, remove, swap, reverse, and fill |
| Iteration | Work with elements using Java iteration |
| Statistics | Sum, mean, median, mode, min/max, population/sample variance, and standard deviation |
| Axis reductions | Reduce an N-D JArray along a selected axis |
| Conversion | Copy between JArray and JList with `toJList()` and `toJArray()` |

---

## Core features

### 1. Primitive and mixed-type storage

```java
JArray repos = new JArray(1_000_000, 5);   // name | stars | forks | score | archived

repos.add("jarray");
repos.add(1200);
repos.add(88);
repos.add(13.6);
repos.add(false);

// ... 999,999 more rows

repos.getType(0, 1);                       // INT
repos.getInt(0, 1);                        // 1200
repos.get(0, 0);                           // "jarray"
```

Uniform arrays use one primitive backing array. Mixed arrays automatically switch to a compact per-element type-and-index layout while preserving each value's type.

Primitive values remain in primitive storage rather than requiring wrapper objects for every element.

### 2. Dynamic one-dimensional growth

JList is the dedicated dynamically growing one-dimensional data structure.

```java
JList scores = new JList();

scores.addInt(90);
scores.addInt(72);
scores.addInt(85);

scores.insert(0, 100);
scores.setAt(2, 75);
scores.removeAt(3);

JList letters = JList.of('a', 'b', 'c', 'b');

letters.indexOf('b');  // 1
letters.count('b');    // 2
```

JArray's historical one-dimensional growth methods remain available for compatibility.

### 3. Zero-copy N-D views

Views share the original data. Writing through a view changes the original.

```java
JArray m = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);

JArray row = m.select(0, 1);  // row 1: [4, 5, 6]
JArray t = m.transpose();     // 3 x 2 view

row.setAt(0, 40);

m.getInt(1, 0);  // 40
t.getInt(0, 1);  // 40

JArray grid = JArray.zeros(DataType.INT, 4, 5, 3);
grid.select(2, 0).fill(7);
grid.select(2, 0).count(7);   // 20
```

| Method | Result |
|---|---|
| `slice(axis, start, end[, step])` | Sub-range along one axis |
| `select(axis, index)` | One row, column, or layer; selected axis is removed |
| `transpose()` / `transpose(axes...)` | Permute axes |
| `reshape(shape...)` | Change shape; returns a view when contiguous |
| `squeeze()` / `expandDims(axis)` | Remove or add length-one axes |

### 4. Bulk region operations

```java
JArray map = JArray.filled('#', 6, 12);

map.slice(0, 1, 4).slice(1, 2, 9).fill('.');
map.count('.');      // 21
map.indexOf('.');    // 14, row-major flat index

JArray prefab = JArray.fromArray(new int[]{1, 2, 3, 4}).reshape(2, 2);
JArray big = JArray.zeros(DataType.INT, 4, 6);

big.slice(0, 1, 3).slice(1, 2, 4).copyFrom(prefab);
```

Same-typed contiguous regions can be copied using a single `System.arraycopy`.

---

## Performance and memory

### Current benchmark run

The following results were measured after the JData/JList refactor using the repository's benchmark harness.

- JVM: OpenJDK 25.0.5.1
- Warmup rounds: 5
- Measured rounds: 9
- Largest tested collection: 1,000,000 elements

| Operation | JArray | ArrayList | Result |
|---|---:|---:|---:|
| Preallocated append | 1.681 ms | 7.034 ms | JArray 4.19× faster |
| Automatic-growth append | 3.075 ms | 5.005 ms | JArray 1.63× faster |
| Random access | 0.197 ms | 1.368 ms | JArray 6.94× faster |
| Sequential iteration | 0.107 ms | 1.481 ms | JArray 13.82× faster |
| Set existing elements | 1.567 ms | 2.543 ms | JArray 1.62× faster |
| Unsuccessful search | 1.423 ms | 10.123 ms | JArray 7.12× faster |
| Middle insertion + removal | 1.690 ms | 1.472 ms | ArrayList 1.15× faster |
| Copy | 8.683 ms | 26.408 ms | JArray 3.04× faster |
| Mixed-type insertion | 10.703 ms | 4.672 ms | ArrayList 2.29× faster |

### Before and after the refactor

The previous run used Java 25.0.1, while the current run used Java 25.0.5.1. Both used the same custom harness. JVM patch-level changes and normal machine variance can affect results, so treat this as a regression comparison rather than a formal JMH comparison.

Negative percentages indicate that the refactored version was faster.

| Operation | Original JArray | Current JArray | Change |
|---|---:|---:|---:|
| Preallocated append | 1.419 ms | 1.681 ms | +18.5% |
| Growing append | 4.114 ms | 3.075 ms | -25.2% |
| Random access | 0.668 ms | 0.197 ms | -70.5% |
| Sequential iteration | 0.374 ms | 0.107 ms | -71.4% |
| Set existing elements | 1.673 ms | 1.567 ms | -6.3% |
| Missing `indexOf` | 2.325 ms | 1.423 ms | -38.8% |
| Middle insert/remove | 3.947 ms | 1.690 ms | -57.2% |
| Copy | 12.820 ms | 8.683 ms | -32.3% |
| Mixed insertion | 11.251 ms | 10.703 ms | -4.9% |

The refactored implementation improved eight of the nine measured operations. Preallocated append was the only measured regression.

Retained memory at one million elements changed from 6,059.82 KB to 6,102.83 KB, an increase of approximately 0.7%.

### Memory usage

Approximate heap measurements from the current benchmark suite:

| Elements | JArray | ArrayList |
|---:|---:|---:|
| 100,000 | 417 KB | 2,008 KB |
| 200,000 | 938 KB | 4,717 KB |
| 1,000,000 | 6,103 KB | 22,570 KB |

At one million elements, JArray used approximately **73% less memory** than ArrayList in this test.

These measurements are approximate heap deltas, not exact object-size measurements. Results can vary with JVM implementation, workload, and runtime conditions.

### Benchmark notes

- Results were collected using a custom benchmark harness with warmup rounds and repeated measurements.
- Reported timings use median measurements.
- Setup is excluded from operation timing.
- Memory measurements are approximate.
- Results are workload- and machine-dependent, not universal performance guarantees.

### Historical primitive-storage benchmarks

The following benchmarks compare the original JArray implementation against primitive arrays, ArrayList, and primitive-list libraries. These are separate historical measurements and should not be directly compared with the current benchmark suite.

#### Versus `int[]` and `ArrayList<Integer>`

100,000 elements. `1.00x` means the same speed as `int[]`; lower is faster.

| Operation | `int[]` | `ArrayList<Integer>` | JArray |
|---|---:|---:|---:|
| Sequential read | 31.8 µs | 1.82x | **1.00x** |
| Random read | 63.1 µs | 3.63x | 1.40x |
| Sequential write | 28.2 µs | 15.0x | **0.96x** |
| Random write | 75.1 µs | 6.97x | 1.09x |
| For-each iteration | 31.6 µs | 1.81x | 1.06x |
| `indexOf` (missing value) | 19.9 µs | 2.82x | **1.01x** |
| Count | 24.3 µs | 2.92x | 1.24x |
| `lastIndexOf` | 19.8 µs | 2.86x | 1.27x |
| Append, growing | 288.2 µs | 1.49x | 1.19x |
| Append, capacity known | 55.5 µs | 7.67x | 3.69x |
| Push n, then pop n | 242.9 µs | 2.32x | 1.50x |
| Full copy | 46.9 µs | 1.24x | 1.10x |
| Partial copy | 26.0 µs | 2.00x | **1.03x** |

JArray matched `int[]` on sequential reads, writes, and `indexOf`, and outperformed ArrayList on every listed operation.

The `int[]` capacity-known append loop benefits from JIT vectorization, which a list's `add()` cannot match. Against primitive-list libraries, JArray was approximately 1.3× slower on capacity-known appends.

#### Versus primitive-list libraries

| Operation | `int[]` | fastutil | Eclipse | JArray |
|---|---:|---:|---:|---:|
| Append, capacity known, 100,000 | 49.9 µs | 208.3 µs | 224.9 µs | 278.6 µs |
| Append, growing, 100,000 | 286.6 µs | 291.5 µs | 298.1 µs | 346.4 µs |
| Sequential read, 100,000 | 23.7 µs | 23.5 µs | 23.6 µs | 23.6 µs |
| Random read, 1,024 | 293 ns | 676 ns | 681 ns | **523 ns** |
| Random read, 100,000 | 51.3 µs | 55.7 µs | 56.8 µs | 60.0 µs |

JArray matched both libraries on sequential reads and was faster on small random reads. It was approximately 1.2–1.3× slower on appends.

Those libraries focus on one-dimensional collections; JArray additionally provides grids, views, and mixed-type storage.

#### Grid operations versus hand-written loops

100,000 elements.

| Operation | By hand | JArray |
|---|---:|---:|
| Strided copy (every second element) | 33.9 µs | 39.6 µs (1.17×) |
| Copy of a transposed view | 120.1 µs | **85.3 µs (0.71×)** |
| Concatenation | 109.1 µs | 108.3 µs (0.99×) |
| Slice, then sum | 12.1 µs | 28.2 µs (2.32×) |
| Transpose, then sum | 57.5 µs | 61.3 µs (1.07×) |

#### Historical memory measurements

Exact allocation counts on JDK 21; retained sizes measured after full garbage collections.

| | `int[]` | `ArrayList<Integer>` | JArray |
|---|---:|---:|---:|
| Empty instance | 16 B | 24 B | 144 B |
| Holding one int | 24 B | 96 B | 200 B |
| 1,000,000 ints, capacity known (per element) | 4.00 B | 20.0 B | **4.00 B** |
| 1,000,000 ints, grown (per element) | 4.86 B | 20.86 B | **4.86 B** |
| 1,000,000 doubles (per element) | 8.0 B | 28.0 B | **8.0 B** |

At scale, JArray uses the same per-element storage as a primitive array: approximately **5× less memory than ArrayList<Integer>** for integers and 3.5× less for doubles.

---

## Examples

Both examples are complete programs in `examples/` and are covered by tests.

- **`RepoTableExample`**: A 1,000,000 × 5 table (`String | int | int | double | boolean`) without a custom row class or `Object[]`. Columns are accessed through `select()` views, row ranges through `slice()` views, and `transpose()` rearranges records into columns. `copyFrom()` copies rows between regions, while `fill()` resets a column region without a manual loop. Results are checked against an independently calculated total.
- **`DungeonExample`**: Carves rooms, pastes prefab vaults using `slice()` and `copyFrom()`, counts treasure, finds the player, and flood-fills reachable tiles. The JArray version is 31% shorter than the plain-array version.

---

## Semantics and limitations

| Topic | Behaviour |
|---|---|
| **View invalidation** | `view`, `slice`, `select`, `transpose`, `squeeze`, and `expandDims` share data and cannot change size. A structural change to the owner (`add`, `insert`, `remove`, `clear`) invalidates them. Using an invalidated view throws `ConcurrentModificationException`. Overwriting elements is not structural. |
| **`reshape`** | Returns a view when the data is contiguous. On a non-contiguous source, such as a transposed array, it returns a copy that still reports `isView() == true`. |
| **Strict getters** | `getDouble` on an `INT` element throws `IllegalStateException`; there is no widening. Use `get` or `getType` when the type is unknown. |
| **Type-sensitive equality** | `indexOf`, `count`, `contains`, `remove`, and `equals` compare boxed values. `Integer 1` is not equal to `Long 1`; `NaN` equals `NaN`; `-0.0` does not equal `0.0`. |
| **N-D shape** | N-D arrays can be appended to until full, but cannot grow beyond their defined capacity. Removing shifts the flat order and leaves the array partially filled. |
| **Objects** | Strings and other objects are stored as references and returned as `Object`, so they need a cast. Mixed-type reads are slower than `Object[]` (about 4× in the benchmark), and a mixed table is less type-safe than a record. |
| **Setters** | Use `setAt(index, value)`, `setAt(row, col, value)`, or `setAt(row, col, depth, value)`. Older value-first `set` and `setInt` methods are deprecated because calls with two integer arguments can compile while writing to the wrong cell. |
| **Errors** | Bad indices throw `IndexOutOfBoundsException`; bad shapes or coordinate counts throw `IllegalArgumentException`. A failed call leaves the array unchanged. |
| **Threads** | Not thread-safe. Synchronize externally. Do not mutate an array while it is being used as a hash key. |
| **Size** | Element counts use `int` (about 2.1 billion). A mixed array holds at most 2²⁸ (268,435,456) elements per type. |

### When to choose something else

- **You need arithmetic, sorting, matrix products, or tensors.** JArray stores and rearranges data; it is not a numerical computing library. Consider ND4J, DJL, EJML, or Commons Math, and transfer data using `toDoubleArray()` and related methods.
- **You create very large numbers of tiny arrays.** An empty JArray uses 144 B, and a prototype using mini-batches of tiny arrays ran several times slower than plain arrays.
- **A hot loop needs raw `int[]` speed.** Tight `getInt(row, col)` sum loops are 2.4× slower than a flat `int[]` (66.6 µs vs. 27.9 µs) because the JIT cannot vectorize through bounds-checked accessors. Use a slice or `toIntArray()` for that stretch.
- **You need negative-stride views or `addRow`.** These operations are not currently supported.

---

## Install

JArray is published through JitPack and requires Java 17 or newer.

### Gradle

```groovy
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.AJ-1-code:JArray:1.0.0'
}
```

### Maven

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.AJ-1-code</groupId>
        <artifactId>JArray</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

---

## Build, test, and benchmark

Clone the repository:

```bash
git clone https://github.com/AJ-1-code/JArray.git
cd JArray
```

Build and run the tests:

```bash
./gradlew build
```

On Windows:

```powershell
.\gradlew.bat build
```

Run the example tests:

```bash
./gradlew :examples:test
```

List available JMH benchmarks:

```bash
./gradlew :benchmarks:jmh -PjmhArgs="-l"
```

See `benchmarks/README.md` for benchmark instructions.

The test suite includes approximately 290 tests, including randomized differential tests against `ArrayList` and tests designed to verify that the suite catches deliberately introduced bugs.

---

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md): Storage, views, and growth.
- [`docs/BENCHMARKS.md`](docs/BENCHMARKS.md): Benchmark methodology and full results.
- [`docs/CHANGELOG.md`](docs/CHANGELOG.md): Changes and deprecations.
- **Javadoc:** Detailed semantics for every public method.

## License

An MIT-based license with an attribution requirement for monetized products. See `LICENSE` for the exact terms.
