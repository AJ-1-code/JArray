# JArray

<<<<<<< HEAD
**Primitive-backed data structures for Java.**

JArray is a flexible Java data structure with primitive storage, mixed data types, and multidimensional array operations. JList is its focused, dynamically growing one-dimensional companion. Both extend JData for shared statistics.
=======
**One dependency-free container for primitives, mixed-type tables, and N-dimensional grids.**
Store `int`, `double`, `boolean`, `char` and friends in native primitive arrays (no boxing), grow like a list, and slice, select, transpose and bulk-copy any region with the same API, whatever the dimensionality.

```java
JArray table = new JArray(3, 3);                      // 3 rows x 3 columns, mixed types
table.add("ada");   table.add(36);  table.add(91.5);  // String | int | double, primitives stay primitive
table.add("linus"); table.add(55);  table.add(88.0);
table.add("grace"); table.add(85);  table.add(99.9);
>>>>>>> e94e34233f490f4b40feca5ce89e7b372596c58f

JArray ages = table.select(1, 1);                     // whole column as a zero-copy view
System.out.println(ages.getInt(2));                   // 85
JArray top2 = table.slice(0, 0, 2).copy();            // first two rows, independent copy
table.slice(0, 0, 1).copyFrom(table.slice(0, 2, 3));  // overwrite row 0 with row 2, in place
System.out.println(Arrays.toString(table.transpose().getShape()));  // [3, 3] (a view, no copy)
```

---

## Why JArray? The Java data gap

Java gives you three ways to handle multi-dimensional or mixed data. Each has a cost.

<<<<<<< HEAD
JArray was created to bridge that gap.

It combines the convenience of a dynamically resizable collection with specialized storage for primitive types. It also goes beyond traditional lists by supporting multidimensional arrays, slicing, reshaping, and views.

The goal isn't to replace every Java collection. It's to provide another tool for developers who need more control over how their data is stored and accessed.

### Data structure family

- `JData` provides common counting and numeric reductions: `sum`, `mean`, `median`, `mode`, `min`, `max`, population/sample variance, and standard deviation.
- `JArray extends JData` provides shaped, multidimensional data, views, slicing, reshape, and transpose. Its historical 1-D growth methods remain supported for source compatibility.
- `JList extends JData` provides the dedicated dynamically growing one-dimensional API.

Axis reductions remove the chosen axis and return a `JArray`; for a 2×3 array, `sum(0)` has shape `[3]` and `sum(1)` has shape `[2]`. Numeric reductions return `double`; empty/non-numeric input produces a clear `IllegalStateException`, and `mode` chooses the smallest value when values tie.

### What makes it different?

- **Primitive-first storage:** Store integers, floats, doubles, and other primitive types directly without requiring wrapper objects for every element.
- **Dynamic sizing:** Add, insert, and remove elements without manually managing array capacity.
- **Mixed-type support:** Store different data types in the same JArray.
- **Multidimensional arrays:** Organize data across multiple dimensions.
- **Views:** Access existing data through alternative shapes and layouts without necessarily copying it.
- **Flexible manipulation:** Slice, reshape, transpose, flatten, search, copy, reverse, and more.

## Features

| Feature | Description |
|---|---|
| Dynamic arrays | Automatically resize as elements are added |
| JData hierarchy | Common base for compatible data structures and future extensions |
| JList | Dedicated dynamically growing, one-dimensional primitive-backed data structure |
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
| Axis reductions | Reduce an N-D JArray along a selected axis while preserving the remaining shape |
| Conversion | Copy between JArray and JList with `toJList()` and `toJArray()` |
=======
| Approach | The cost |
|---|---|
| `List<Object[]>`, `Map<String, Object>`, `ArrayList<Integer>` | **Boxing tax.** Every `int` becomes an object: about 20 bytes instead of 4, a pointer chase per read, GC pressure. |
| A POJO / record per row | **Boilerplate and rigidity.** A class per shape, no way to take "all the `stars`" as a column, no bulk operations. |
| `int[][]`, `char[][]`, flat arrays | **Index math.** Fixed size, nested loops for every region, and a different loop for every task. |
>>>>>>> e94e34233f490f4b40feca5ce89e7b372596c58f

JArray replaces all three with one class and one consistent API:

- **Unboxed by design.** Primitives live in primitive backing arrays. 4 bytes per `int` at scale, same as `int[]`.
- **Mixed types when you need them.** `String`, `int`, `double`, `boolean` in one array, each value keeping its type.
- **Dimension-agnostic.** `slice`, `select`, `transpose`, `reshape`, `copyFrom`, `fill`, `count` and `indexOf` work the same on a list, a table, or a 3-D grid.
- **Zero dependencies.** One package, Java 17+.

---

## Core superpowers

### 1. Unboxed mixed-type storage

<<<<<<< HEAD
### Current benchmark run

The following results were measured after the JData/JList refactor with the repository's benchmark harness: five warmup rounds and nine measured rounds, Java 25.0.5.1, at 1,000,000 elements.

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

The previous run used Java 25.0.1 and the current run used Java 25.0.5.1. Both use the same custom harness, but patch-level JVM changes and normal machine variance can affect results; treat this as a useful regression screen, not a formal JMH comparison. Negative percentages mean the refactored version was faster.

| Operation | Original JArray | Current JArray | Change |
|---|---:|---:|---:|
| Preallocated append | 1.419 ms | 1.681 ms | +18.5% |
| Automatic-growth append | 4.114 ms | 3.075 ms | -25.2% |
| Random access | 0.668 ms | 0.197 ms | -70.5% |
| Sequential iteration | 0.374 ms | 0.107 ms | -71.4% |
| Set existing elements | 1.673 ms | 1.567 ms | -6.3% |
| Unsuccessful search | 2.325 ms | 1.423 ms | -38.8% |
| Middle insertion + removal | 3.947 ms | 1.690 ms | -57.2% |
| Copy | 12.820 ms | 8.683 ms | -32.3% |
| Mixed-type insertion | 11.251 ms | 10.703 ms | -4.9% |

### Memory usage

Approximate heap measurements from the same benchmark suite:

| Elements | JArray | ArrayList |
|---:|---:|---:|
| 100,000 | 417 KB | 2,008 KB |
| 200,000 | 938 KB | 4,717 KB |
| 1,000,000 | 6,103 KB | 22,570 KB |

At one million elements, JArray used approximately **73% less memory** in this test. The refactor changed retained JArray memory by approximately **0.7%** (6,060 KB to 6,103 KB).

These measurements are approximate heap deltas, not exact object-size measurements. Results can vary with JVM implementation, workload, and runtime conditions.

### Benchmark notes

- Results were collected using a custom benchmark harness with warmup rounds and repeated measurements.
- Reported timings use median measurements.
- Setup is excluded from operation timing.
- Memory measurements are approximate.
- Results are workload- and machine-dependent, not universal performance guarantees.

## Getting Started

### Requirements

- Java Development Kit (JDK 17 or newer)

### Building from Source

Clone the repository:

```bash
git clone https://github.com/AJ-1-code/JArray.git
cd JArray
=======
```java
JArray repos = new JArray(1_000_000, 5);   // name | stars | forks | score | archived
// append row-major with the typed add(...) overloads: no Integer, no Double, no Boolean
repos.add("jarray"); repos.add(1200); repos.add(88); repos.add(13.6); repos.add(false);
// ... 999,999 more rows

repos.getType(0, 1);                       // INT
repos.getInt(0, 1);                        // 1200  (strict, typed getter)
repos.get(0, 0);                           // "jarray" (objects are returned as Object)
```

Uniform arrays use one primitive backing array. Mixed arrays switch to a compact per-element (type, index) layout automatically and keep every value's type.

### 2. Dynamic 1D growth

```java
JArray scores = new JArray();       // grows on demand
scores.add(90); scores.add(72); scores.add(85);
scores.insert(0, 100);
scores.setAt(2, 75);                // index first, then value
scores.removeAt(3);                 // [100, 90, 75]

JArray letters = JArray.of('a', 'b', 'c', 'b');
letters.indexOf('b');               // 1
letters.count('b');                 // 2
>>>>>>> e94e34233f490f4b40feca5ce89e7b372596c58f
```

### 3. Zero-copy N-D views

Views share the original's data. Writing through a view changes the original.

```java
JArray m = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);
JArray row = m.select(0, 1);        // row 1: [4, 5, 6]
JArray t   = m.transpose();         // 3 x 2 view
row.setAt(0, 40);
m.getInt(1, 0);                     // 40
t.getInt(0, 1);                     // 40

JArray grid = JArray.zeros(DataType.INT, 4, 5, 3);   // a 3-D grid
grid.select(2, 0).fill(7);          // channel 0 of every cell, one call
grid.select(2, 0).count(7);         // 20
```

| Method | Result |
|---|---|
| `slice(axis, start, end[, step])` | sub-range along one axis |
| `select(axis, index)` | one row / column / layer (axis removed) |
| `transpose()` / `transpose(axes...)` | permuted axes |
| `reshape(shape...)` | new shape (view when contiguous) |
| `squeeze()` / `expandDims(axis)` | drop / add length-1 axes |

### 4. Bulk region operations

```java
JArray map = JArray.filled('#', 6, 12);                  // 6 x 12 of walls
map.slice(0, 1, 4).slice(1, 2, 9).fill('.');             // carve rows 1-3, columns 2-8
map.count('.');                                          // 21
map.indexOf('.');                                        // 14 (row-major flat index)

JArray prefab = JArray.fromArray(new int[]{1, 2, 3, 4}).reshape(2, 2);
JArray big = JArray.zeros(DataType.INT, 4, 6);
big.slice(0, 1, 3).slice(1, 2, 4).copyFrom(prefab);      // stamp at row 1, column 2
```

Same-typed contiguous regions move with a single `System.arraycopy`.

---

## Examples

Both are complete programs in `examples/` and are covered by tests.

- **`RepoTableExample`**: a 1,000,000 x 5 table (`String | int | int | double | boolean`) with no `Row` class and no `Object[]`. Columns come out as `select()` views, row ranges as `slice()` views, `transpose()` flips records to columns, `copyFrom()` stamps rows between regions, and `fill()` resets a column region without a loop. Results are checked against an independently computed total.
- **`DungeonExample`**: carve rooms, paste prefab vaults with `slice` + `copyFrom`, count treasure, find the player, flood-fill reachable tiles. All whole-region work collapses to one-liners (the JArray version is 31% shorter than the plain-array version).

---

## Performance and memory

Unification does not cost you primitive speed at scale. Measured with JMH on an AMD Ryzen 7 5825U (8 cores / 16 threads), Windows 11, JDK 17.0.20, 2 forks x 5 iterations, fixed 2 GB heap. Every comparison runs identical work and a setup step verifies all implementations produce identical results. Allocation-heavy loops varied by up to about 30% between runs, so compare ratios, not absolute times. Suite, methodology and raw results: `benchmarks/` and `docs/BENCHMARKS.md`.

### Versus `int[]` and `ArrayList<Integer>` (100,000 elements; 1.00x = same as `int[]`, lower is faster)

| Operation | `int[]` | `ArrayList<Integer>` | JArray |
|---|---|---|---|
| sequential read | 31.8 µs | 1.82x | **1.00x** |
| random read | 63.1 µs | 3.63x | 1.40x |
| sequential write | 28.2 µs | 15.0x | **0.96x** |
| random write | 75.1 µs | 6.97x | 1.09x |
| for-each iteration | 31.6 µs | 1.81x | 1.06x |
| indexOf (missing value) | 19.9 µs | 2.82x | **1.01x** |
| count | 24.3 µs | 2.92x | 1.24x |
| lastIndexOf | 19.8 µs | 2.86x | 1.27x |
| append, growing | 288.2 µs | 1.49x | 1.19x |
| append, capacity known | 55.5 µs | 7.67x | 3.69x |
| push n, then pop n | 242.9 µs | 2.32x | 1.50x |
| full copy | 46.9 µs | 1.24x | 1.10x |
| partial copy | 26.0 µs | 2.00x | **1.03x** |

JArray matches `int[]` on sequential reads, writes and `indexOf`, and beats `ArrayList<Integer>` on every row, by up to 15x. The `int[]` "capacity known" loop is vectorised by the JIT, which no list's `add()` can match; against a real primitive list (next table) JArray is about 1.3x behind.

### Versus primitive-list libraries (same run)

| Operation | `int[]` | fastutil | Eclipse | JArray |
|---|---|---|---|---|
| append, capacity known, 100,000 | 49.9 µs | 208.3 µs | 224.9 µs | 278.6 µs |
| append, growing, 100,000 | 286.6 µs | 291.5 µs | 298.1 µs | 346.4 µs |
| sequential read, 100,000 | 23.7 µs | 23.5 µs | 23.6 µs | 23.6 µs |
| random read, 1,024 | 293 ns | 676 ns | 681 ns | **523 ns** |
| random read, 100,000 | 51.3 µs | 55.7 µs | 56.8 µs | 60.0 µs |

Level with both libraries on sequential reads, faster on small random reads, 1.2-1.3x behind on appends. Those libraries are 1-D only; JArray gives you the same primitive storage plus grids, views and mixed types in one class.

### Grid operations versus hand-written loops over a flat `int[]` (100,000 elements)

| Operation | By hand | JArray |
|---|---|---|
| strided copy (every 2nd element) | 33.9 µs | 39.6 µs (1.17x) |
| copy of a transposed view | 120.1 µs | **85.3 µs (0.71x)** |
| concat | 109.1 µs | 108.3 µs (0.99x) |
| slice, then sum | 12.1 µs | 28.2 µs (2.32x) |
| transpose, then sum | 57.5 µs | 61.3 µs (1.07x) |

### Memory

Exact allocation counts (JDK 21); retained sizes after full GCs.

| | `int[]` | `ArrayList<Integer>` | JArray |
|---|---|---|---|
| empty instance | 16 B | 24 B | 144 B |
| holding one int | 24 B | 96 B | 200 B |
| 1,000,000 ints, capacity known (per element) | 4.00 B | 20.0 B | **4.00 B** |
| 1,000,000 ints, grown (per element) | 4.86 B | 20.86 B | **4.86 B** |
| 1,000,000 doubles (per element) | 8.0 B | 28.0 B | **8.0 B** |

At scale JArray costs exactly what a primitive array costs: **5x less than `ArrayList<Integer>`** for ints and 3.5x less for doubles.

---

## Semantics and limitations

| Topic | Behaviour |
|---|---|
| **View invalidation** | `view`, `slice`, `select`, `transpose`, `squeeze`, `expandDims` share data and cannot change size. A structural change to the owner (`add`, `insert`, `remove`, `clear`) invalidates them; using one afterwards throws `ConcurrentModificationException`. Overwriting elements is not structural. |
| **`reshape`** | A view when the data is contiguous. On a non-contiguous source (e.g. a transposed array) it returns a copy that still reports `isView() == true`. |
| **Strict getters** | `getDouble` on an `INT` element throws `IllegalStateException`; there is no widening. Use `get` or `getType` when the type is unknown. |
| **Type-sensitive equality** | `indexOf`, `count`, `contains`, `remove`, `equals` compare boxed values: `Integer 1` is not `Long 1`; `NaN` equals `NaN`; `-0.0` does not equal `0.0`. |
| **Fixed N-D shape** | N-D arrays can be appended to until full, not grown. Removing shifts the flat order and leaves the array partially filled. |
| **Objects** | Strings and other objects are stored as references and come back as `Object`, so they need a cast. Mixed-type reads are slower than `Object[]` (about 4x in the benchmark) and a mixed table is less type-safe than a record. |
| **Setters** | Use `setAt(index, v)`, `setAt(row, col, v)`, `setAt(row, col, depth, v)`. The older value-first `set` / `setInt`... are deprecated: with two `int` arguments a swap compiles and writes to the wrong cell. |
| **Errors** | Bad indices throw `IndexOutOfBoundsException`; bad shapes or coordinate counts throw `IllegalArgumentException`; a failed call leaves the array unchanged. |
| **Threads** | Not thread-safe. Synchronise externally. Do not mutate an array while it is a hash key. |
| **Size** | Element counts are `int` (about 2.1 billion). A mixed array holds at most 2^28 (268,435,456) elements per type. |

**Choose something else when:**

- You need arithmetic, sort, matrix products or tensors. JArray stores and rearranges data; it does not compute on it. Use ND4J, DJL, EJML or Commons Math, and move data across with `toDoubleArray()` and friends.
- You create very large numbers of tiny arrays. Per-instance overhead is 144 B empty, and a prototype with mini-batches of tiny arrays ran several times slower than plain arrays.
- A hot loop needs raw `int[]` speed. Tight `getInt(row, col)` sum loops are 2.4x slower than a flat `int[]` (66.6 µs vs 27.9 µs) because the JIT cannot vectorise through bounds-checked accessors. Take a slice or `toIntArray()` for that stretch.
- There is no `flip` (negative-stride) view and no `addRow`.

---

## Install

JArray is published through JitPack and needs Java 17 or newer.

**Gradle**

```groovy
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}
dependencies {
    implementation 'com.github.AJ-1-code:JArray:1.0.0'
}
```

**Maven**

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

## Build, test, benchmark

<<<<<<< HEAD
Once the first artifact is published, JArray will be available through the standard Maven Central repository.

The official group ID and dependency coordinates will be listed here when publication is complete.

## Basic Usage

```java
import jarray.JArray;
import jarray.JList;

public class Example {
    public static void main(String[] args) {

        // Create a dynamic primitive-backed list
        JList numbers = new JList();

        // Add elements
        numbers.addInt(10);
        numbers.addInt(20);
        numbers.addInt(30);

        // Retrieve an element
        System.out.println(numbers.getInt(1));

        // Change an element
        numbers.setAt(1, 99);

        // Insert an element
        numbers.insert(1, 15);

        // Remove an element
        numbers.removeAt(0);

        System.out.println(numbers.mean());

        JArray grid = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);
        System.out.println(grid.sum(0)); // [5.0, 7.0, 9.0]
    }
}
=======
```bash
./gradlew build                              # compile and run all tests (Windows: .\gradlew.bat build)
./gradlew :examples:test                     # examples, checked against independent calculations
./gradlew :benchmarks:jmh -PjmhArgs="-l"     # list benchmarks; see benchmarks/README.md
>>>>>>> e94e34233f490f4b40feca5ce89e7b372596c58f
```

About 290 tests, including a randomised differential test against `ArrayList` and tests that deliberately inject bugs to confirm the suite catches them.

## Quick links

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md): storage, views and growth
- [`docs/BENCHMARKS.md`](docs/BENCHMARKS.md): methodology and full results
- [`docs/CHANGELOG.md`](docs/CHANGELOG.md): changes and deprecations
- Javadoc: full semantics for every public method

## License

An MIT-based license with an attribution requirement for monetised products. See `LICENSE` for the exact terms.
