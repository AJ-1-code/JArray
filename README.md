diff --git a/README.md b/README.md
index 5c680b6..9066956 100644
--- a/README.md
+++ b/README.md
@@ -1,156 +1,332 @@
+# JArray
+
 [![](https://jitpack.io/v/AJ-1-code/JArray.svg)](https://jitpack.io/#AJ-1-code/JArray)
 
-# JArray
+**A dependency-free, dynamically sized, typed, N-dimensional array for Java.**
 
-**More than an array. More than a list.**
+## What is JArray?
 
-JArray is a flexible Java data structure that brings together dynamic arrays, primitive storage, mixed data types, and multidimensional array operations.
+One class that behaves like a list that grows, stores primitives without boxing, can be viewed as a grid
+(rows × columns × ...) that you can slice, transpose, reshape and copy in bulk, and can hold values of different types
+in the same array.
 
-Built to make working with data more flexible without sacrificing performance.
+## What problem does it solve?
 
-## Why JArray?
+Java's built-in structures each cover only part of that:
 
-Java gives developers two common choices when working with collections:
+* **Arrays** (`int[]`, `char[][]`) have a fixed size, and working with a region of a 2-D array means writing nested loops
+  and index arithmetic every time.
+* **`ArrayList<Integer>`** grows, but boxes every value (about 20 bytes per `int` instead of 4), is one-dimensional, and
+  has no region operations.
+* A container that holds *different types* means `Object` everywhere.
 
-- **Arrays** are fast and memory-efficient, but have a fixed size and limited flexibility.
-- **ArrayList** provides dynamic sizing and convenient manipulation, but stores elements as object references. Primitive values must be boxed.
+JArray puts growth, primitive storage, grid views and bulk copies behind one consistent API, so code for the common
+"cut out a region, fill it, count something, find something" jobs becomes one line instead of a loop.
 
-JArray was created to bridge that gap.
+## Why use it instead of Java's built-in structures?
 
-It combines the convenience of a dynamically resizable collection with specialized storage for primitive types. It also goes beyond traditional lists by supporting multidimensional arrays, slicing, reshaping, and views.
+**For readability, not for speed.** Be clear about this before you adopt it:
 
-The goal isn't to replace every Java collection. It's to provide another tool for developers who need more control over how their data is stored and accessed.
+* On numbers it is **much faster than `ArrayList<Integer>`** (1.8× on sequential reads, up to 15× on writes, 2.8× on
+  searches) and uses **the same memory as an `int[]`** at scale (4 bytes per `int`, against about 20 for `ArrayList`).
+* It **ties a plain `int[]`** on sequential reads, writes, iteration, `indexOf` and copying. It is **never faster** than
+  an `int[]`, and it is slower on some operations (random reads, appends, `count`; see [Performance](#performance)).
+* Where it earns its place is **how the code reads**. In the two examples in this repository, the JArray version of the
+  dungeon is **31% shorter** than the plain-array version, and the JArray version of the data tool is **12% shorter**
+  (but, honestly, about 5% *longer* than the version most Java programmers would write with a small class and an
+  `ArrayList`). Details [below](#where-it-reads-better).
 
-### What makes it different?
+| You need... | Use |
+|---|---|
+| A fixed-size array, maximum speed, maximum simplicity | `int[]`, `double[]`, `char[][]` |
+| A growing list of objects | `ArrayList<T>` |
+| A growing list of primitives with the smallest overhead | fastutil or Eclipse Collections (`IntArrayList`...) |
+| Grids, regions, views, bulk copies, mixed types, no dependencies, and readable code matters more than the last factor of two | **JArray** |
+| Arithmetic, matrix products, tensors | ND4J, DJL, EJML, Apache Commons Math (JArray has no arithmetic) |
 
-- **Primitive-first storage:** Store integers, floats, doubles, and other primitive types directly without requiring wrapper objects for every element.
-- **Dynamic sizing:** Add, insert, and remove elements without manually managing array capacity.
-- **Mixed-type support:** Store different data types in the same JArray.
-- **Multidimensional arrays:** Organize data across multiple dimensions.
-- **Views:** Access existing data through alternative shapes and layouts without necessarily copying it.
-- **Flexible manipulation:** Slice, reshape, transpose, flatten, search, copy, reverse, and more.
+## Quick start
 
-## Features
+Add the dependency (see [Install](#install)), then:
 
-| Feature | Description |
-|---|---|
-| Dynamic arrays | Automatically resize as elements are added |
-| Primitive storage | Specialized backing arrays for primitive types |
-| Mixed types | Combine different data types |
-| Multidimensional arrays | Support multiple dimensions |
-| Views | Access existing storage without unnecessary copies |
-| Slicing | Extract portions of an array |
-| Reshaping | Change array dimensions |
-| Transposing | Rearrange multidimensional layouts |
-| Searching | Find elements and count occurrences |
-| Manipulation | Insert, remove, swap, reverse, and fill |
-| Iteration | Work with elements using Java iteration |
+<!-- run -->
+```java
+JArray scores = new JArray();            // starts empty and grows by itself
+scores.add(90);                          // stored as a primitive int, no boxing
+scores.add(72);
+scores.add(85);
+System.out.println(scores.getInt(1));    // prints: 72
+System.out.println(scores.getSize());    // prints: 3
+
+scores.setAt(1, 75);                     // index first, then the value
+scores.insert(0, 100);
+scores.removeAt(3);
+System.out.println(scores);              // prints: [100, 90, 75]
+```
 
-## Performance
+## Where it reads better
 
-JArray was designed with performance and memory efficiency in mind.
+The repository contains two small, complete programs, each written twice, once with plain Java arrays and once with
+JArray, in the plain style a person would write (no tricks, no streams). Both versions print identical output, and tests
+prove it. Read the code in [`examples/`](examples/src/main/java/jarray/examples) or run `DungeonExample` and
+`RepoStatsExample`.
 
-Its storage system uses two approaches:
+**1. A dungeon map** ([`DungeonExample.java`](examples/src/main/java/jarray/examples/DungeonExample.java)): carve
+rooms, paste a prefab vault, count treasure, find the player, flood-fill what the player can reach, draw the map.
+The plain version is 81 lines and the JArray version is **56 (−31%)**. The savings are all in whole-region work. Here is
+"carve a room" in plain Java, copied from the example:
 
-- **Uniform storage:** When all elements share the same type, values are stored directly in a specialized backing array without per-element metadata.
-- **Mixed storage:** When different types are present, JArray uses compact metadata to track the type and physical location of each element.
+<!-- excerpt: DungeonExample.java -->
+```java
+public void carve(int x, int y, int width, int height) {
+    for (int row = y; row < y + height; row++) {
+        for (int col = x; col < x + width; col++) {
+            map[row][col] = '.';
+        }
+    }
+}
+```
 
-This allows JArray to avoid unnecessary overhead when working with homogeneous primitive data while retaining support for heterogeneous arrays.
+and the same job, plus counting and finding, with a JArray:
 
-### JArray vs. ArrayList
+<!-- run -->
+```java
+JArray map = JArray.filled('#', 6, 12);                    // 6 rows x 12 columns of wall
+map.slice(0, 1, 4).slice(1, 2, 9).fill('.');               // carve a room: rows 1-3, columns 2-8
+map.setAt(2, 4, 'T');                                      // a treasure
+map.setAt(3, 8, '@');                                      // the player
+System.out.println(map.count('T'));                        // prints: 1   (a nested loop in plain Java)
+int flat = map.indexOf('@');                               // where is the player? (another nested loop)
+System.out.println((flat % 12) + ", " + (flat / 12));      // prints: 8, 3
+```
 
-The following results come from JArray's benchmark suite, comparing it against Java's standard `ArrayList`.
+| Dungeon operation | Plain arrays | JArray |
+|---|---:|---:|
+| create the map filled with walls | 8 lines | 3 |
+| carve a room | 7 | 3 |
+| paste a prefab | 7 | 4 |
+| count the treasure | 11 | 3 |
+| find the player | 10 | 4 |
+| flood-fill, draw, place one tile | same | same |
+| show the 11×7 view around the player | 9 | 10 (plain Java has a one-line `new String(row, left, 11)`) |
+
+**2. A GitHub repository summary** ([`RepoStatsExample.java`](examples/src/main/java/jarray/examples/RepoStatsExample.java)):
+reads a snapshot of the 50 most-starred GitHub repositories and reports totals, the most-starred and most-forked
+repositories, stars per language, and keyword counts. With plain arrays you must count the lines before you can create
+the arrays; a JArray just grows. `indexOf` replaces a search loop and `count` replaces a counter array. The plain version
+is 69 lines and the JArray version is **61 (−12%)**. Honest caveats: reading a value is wordier (`stars.getInt(i)` against
+`stars[i]`), object values need a cast, and JArray has no `sum` or `sort`. The version most programmers would write, with a
+small `Repo` class and an `ArrayList<Repo>`, is **58 lines and reads best** (`r.stars`). JArray is a clear improvement over
+bare arrays here, not over that.
 
-**Test size: 1,000,000 elements**
+## Features
 
-The chart shows relative performance. A value above 1.0 means JArray was faster; below 1.0 means ArrayList was faster.
+**Typed and mixed storage.** Primitives are stored natively. Different types can live in one array, and every value keeps
+its type:
 
-```mermaid
-xychart-beta
-    title "JArray speedup compared to ArrayList"
-    x-axis ["Prealloc", "Growth", "Random", "Set", "Search", "Copy", "Insert", "Mixed"]
-    y-axis "Speedup (x)" 0 --> 6.5
-    bar [1.83, 1.56, 3.06, 1.26, 5.97, 1.16, 0.93, 0.71]
+<!-- run -->
+```java
+JArray mixed = JArray.of(1, "two", 3.0, 'c', null);
+System.out.println(mixed.getType(2));       // prints: DOUBLE
+System.out.println(mixed.get(1));           // prints: two
+mixed.setAt(0, 99L);
+System.out.println(mixed.getType(0));       // prints: LONG
 ```
 
-**Actual benchmark timings**
+**Dynamic lists.**
 
-| Operation | JArray | ArrayList | Result |
-|---|---:|---:|---:|
-| Preallocated append | 2.501 ms | 4.573 ms | JArray 1.83× faster |
-| Automatic-growth append | 4.703 ms | 7.336 ms | JArray 1.56× faster |
-| Random access | 0.482 ms | 1.475 ms | JArray 3.06× faster |
-| Sequential iteration | 0.243 ms | 1.389 ms | JArray 5.72× faster* |
-| Set existing elements | 2.223 ms | 2.812 ms | JArray 1.26× faster |
-| Unsuccessful search | 1.427 ms | 8.515 ms | JArray 5.97× faster |
-| Middle insertion + removal | 1.801 ms | 1.666 ms | ArrayList 1.08× faster |
-| Copy | 6.915 ms | 8.035 ms | JArray 1.16× faster |
-| Mixed-type insertion | 8.730 ms | 6.238 ms | ArrayList 1.40× faster |
+<!-- run -->
+```java
+JArray letters = JArray.of('a', 'b', 'c', 'b');
+System.out.println(letters.indexOf('b'));   // prints: 1
+System.out.println(letters.count('b'));     // prints: 2
+letters.remove('b');                        // removes the first 'b'
+System.out.println(letters);                // prints: [a, c, b]
+```
 
-*The iteration result is included as reported by the benchmark, but its normalized per-element timing needs further validation.*
+**Grids.** `zeros` and `filled` give a ready-to-use grid. (`new JArray(2, 3)` only *reserves* a 2×3 shape that you fill by
+appending, so it has no readable elements yet.)
 
-JArray isn't faster at everything. ArrayList currently has an advantage in mixed-type insertion and middle insertion/removal in this test.
+<!-- run -->
+```java
+JArray grid = JArray.zeros(DataType.INT, 3, 4);              // 3 rows x 4 columns, all 0
+grid.setAt(1, 2, 7);                                          // row 1, column 2 := 7
+System.out.println(grid.getInt(1, 2));                        // prints: 7
+System.out.println(Arrays.toString(grid.getShape()));         // prints: [3, 4]
 
-The important takeaway is that JArray can offer substantial advantages for certain workloads, especially when working with homogeneous primitive data.
+JArray reserved = new JArray(2, 3);                           // a reserved shape, not filled
+System.out.println(reserved.getSize());                       // prints: 0
+```
 
-### Memory usage
+**Views.** `slice`, `select`, `transpose` and friends share the original's data, so writing through a view changes the
+original, and nothing is copied:
 
-Approximate heap measurements from the same benchmark suite:
+<!-- run -->
+```java
+JArray m = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);
+JArray row = m.select(0, 1);                                  // row 1, as a view
+JArray t = m.transpose();                                     // a 3 x 2 view
+row.setAt(0, 40);                                             // writes through
+System.out.println(m.getInt(1, 0));                           // prints: 40
+System.out.println(t.getInt(0, 1));                           // prints: 40
+System.out.println(Arrays.toString(t.getShape()));            // prints: [3, 2]
+```
 
-| Elements | JArray | ArrayList |
-|---:|---:|---:|
-| 100,000 | 417 KB | 1,979 KB |
-| 200,000 | 938 KB | 4,119 KB |
-| 1,000,000 | 6,144 KB | 21,857 KB |
+**Region copies.** `copyFrom` writes one array into a region of another, in place:
 
-At one million elements, JArray used approximately **72% less memory** in this test.
+<!-- run -->
+```java
+JArray big = JArray.zeros(DataType.INT, 4, 6);
+JArray tile = JArray.fromArray(new int[]{1, 2, 3, 4}).reshape(2, 2);
+big.slice(0, 1, 3).slice(1, 2, 4).copyFrom(tile);             // stamp the tile at row 1, column 2
+System.out.println(big.getInt(2, 3));                         // prints: 4
+System.out.println(big.slice(0, 1, 3).slice(1, 2, 4).copy()); // prints: [[1, 2], [3, 4]]
+```
 
-These measurements are approximate heap deltas, not exact object-size measurements. Results can vary with JVM implementation, workload, and runtime conditions.
+**Primitive arrays in and out, without boxing.**
 
-### Benchmark notes
+<!-- run -->
+```java
+JArray data = JArray.fromArray(new double[]{1.5, 2.5, 3.5});
+data.add(4.5);
+double[] back = data.toDoubleArray();
+System.out.println(back.length);                              // prints: 4
+System.out.println(back[3]);                                  // prints: 4.5
+```
 
-- Results were collected using a custom benchmark harness with warmup rounds and repeated measurements.
-- Reported timings use median measurements.
-- Setup is excluded from operation timing.
-- Memory measurements are approximate.
-- Results are workload- and machine-dependent, not universal performance guarantees.
+## Things to know
 
-## Getting Started
+| Topic | Behaviour |
+|---|---|
+| **Views** | `view`, `slice`, `select`, `transpose`, `squeeze`, `expandDims` share data and cannot change size. A structural change to the owner (add, insert, remove, clear) invalidates them: using one afterwards throws `ConcurrentModificationException`. Overwriting elements is not structural. |
+| **`reshape`** | A view when the data is contiguous. For a non-contiguous source (e.g. a transposed array) it silently returns a **copy** that still reports `isView() == true`. |
+| **Typed getters are strict** | `getDouble` on an `int` element throws `IllegalStateException`; there is no widening. |
+| **Equality is type-sensitive** | `indexOf`, `count`, `contains`, `remove` and `equals` compare boxed values: `Integer 1` is not `Long 1`; `NaN` equals `NaN`; `-0.0` does not equal `0.0`. |
+| **N-D arrays have a fixed shape** | You can append until the shape is full, but not grow it. Removing from an N-D array shifts the flat order and leaves it partially filled. |
+| **Setters** | Use `setAt(index, value)`, `setAt(row, col, value)` or `setAt(row, col, depth, value)`. The older value-first `set` / `setInt`... are deprecated: with two `int` arguments a swap compiles and silently writes to the wrong cell. |
+| **Errors** | Bad indices throw `IndexOutOfBoundsException`, bad shapes or coordinate counts `IllegalArgumentException`; a failed call leaves the array unchanged. |
+| **Thread safety** | None. Synchronise externally. |
+
+<!-- run -->
+```java
+JArray a = JArray.of(1, 2, 3);
+JArray v = a.view();
+a.add(4);                                                     // structural change: v is now stale
+try { v.getInt(0); } catch (ConcurrentModificationException e) { System.out.println("view invalidated"); }
+// prints: view invalidated
+
+System.out.println(JArray.of(1).indexOf(1L));                 // prints: -1   (Integer 1 is not Long 1)
+System.out.println(JArray.of(Double.NaN).indexOf(Double.NaN)); // prints: 0
+
+JArray base = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6});
+base.reshape(2, 3).setAt(0, 0, 99);                           // contiguous: a real view
+System.out.println(base.getInt(0));                           // prints: 99
+JArray copy = base.reshape(2, 3).transpose().reshape(6);      // non-contiguous source: a COPY
+copy.setAt(0, -1);
+System.out.println(base.getInt(0));                           // prints: 99   (unchanged)
+```
 
-### Requirements
+The full semantics are in the Javadoc, which covers every public method.
 
-- Java Development Kit (JDK 17 or newer)
+## Performance
 
-### Building from Source
+Measured with [JMH](https://github.com/openjdk/jmh) on an AMD Ryzen 7 5825U laptop (8 cores / 16 threads), Windows 11,
+JDK 17.0.20, 2 forks × 5 iterations, fixed 2 GB heap. Every comparison runs identical work, and a setup step verifies that
+all implementations produce identical results. **Numbers vary between runs**: identical code differed by up to about 30% on
+allocation-heavy loops, so compare the ratios, not the absolute times, and expect your hardware to differ. The suite,
+methodology and raw results are in [`benchmarks/`](benchmarks/README.md) and [`docs/BENCHMARKS.md`](docs/BENCHMARKS.md).
 
-Clone the repository:
+**Time relative to a plain `int[]`, 100,000 elements** (1.00× = the same as `int[]`; lower is faster):
 
-```bash
-git clone https://github.com/AJ-1-code/JArray.git
-cd JArray
-```
+| Operation | `int[]` | `ArrayList<Integer>` | JArray |
+|---|---:|---:|---:|
+| sequential read | 31.8 µs | 1.82× | **1.00×** |
+| random read | 63.1 µs | 3.63× | 1.40× |
+| sequential write | 28.2 µs | 15.0× | **0.96×** |
+| random write | 75.1 µs | 6.97× | 1.09× |
+| for-each iteration | 31.6 µs | 1.81× | 1.06× |
+| `indexOf` (missing value) | 19.9 µs | 2.82× | **1.01×** |
+| `count` | 24.3 µs | 2.92× | 1.24× |
+| `lastIndexOf` | 19.8 µs | 2.86× | 1.27× |
+| append, growing | 288.2 µs | 1.49× | 1.19× |
+| append, capacity known | 55.5 µs | 7.67× | 3.69× |
+| push *n*, then pop *n* | 242.9 µs | 2.32× | 1.50× |
+| full copy | 46.9 µs | 1.24× | 1.10× |
+| partial copy | 26.0 µs | 2.00× | **1.03×** |
+
+The `int[]` "capacity known" loop is vectorised by the JIT, which no list's `add()` can match; against a real primitive
+list (below) JArray is only 1.3× behind.
+
+**Against fastutil and Eclipse Collections `IntArrayList`** (same run):
+
+| Operation | `int[]` | fastutil | Eclipse | JArray |
+|---|---:|---:|---:|---:|
+| append, capacity known, 100,000 | 49.9 µs | 208.3 µs | 224.9 µs | 278.6 µs |
+| append, growing, 100,000 | 286.6 µs | 291.5 µs | 298.1 µs | 346.4 µs |
+| sequential read, 100,000 | 23.7 µs | 23.5 µs | 23.6 µs | 23.6 µs |
+| random read, 1,024 | 293 ns | 676 ns | 681 ns | 523 ns |
+| random read, 100,000 | 51.3 µs | 55.7 µs | 56.8 µs | 60.0 µs |
+
+JArray is level with both libraries on reads and 1.2–1.3× behind on appends.
+
+**Grid operations**, against hand-written loops over a flat `int[]` (100,000 elements):
+
+| Operation | By hand | JArray |
+|---|---:|---:|
+| strided copy (every 2nd element) | 33.9 µs | 39.6 µs (1.17×) |
+| copy of a transposed view | 120.1 µs | 85.3 µs (**0.71×**) |
+| `concat` | 109.1 µs | 108.3 µs (0.99×) |
+| slice, then sum | 12.1 µs | 28.2 µs (2.32×) |
+| transpose, then sum | 57.5 µs | 61.3 µs (1.07×) |
+
+**Where it is clearly slower**, so you are not surprised:
+
+* **Reading a grid cell by `getInt(row, col)` in a tight sum loop is 2.4× slower** than indexing a flat `int[]` (66.6 µs vs
+  27.9 µs). Part of that is the JIT vectorising the plain loop, which it cannot do with bounds-checked accessors.
+* **Mixed-type arrays read about 4× slower** than an `Object[]` (534 µs vs 131 µs), and appending `String`s is 1.7× slower
+  than a `String[]` (656 µs vs 386 µs).
+* **Many tiny arrays** are costly because of per-instance overhead (below). In a prototype neural network with
+  mini-batches of tiny arrays, a JArray version ran several times slower than plain arrays.
+
+## Memory
+
+Exact allocation counts (JDK 21); retained sizes after full GCs:
+
+| | `int[]` | `ArrayList<Integer>` | JArray |
+|---|---:|---:|---:|
+| empty instance | 16 B | 24 B | 144 B |
+| holding one `int` | 24 B | 96 B | 200 B |
+| 1,000,000 `int`s, capacity known (per element) | 4.00 B | 20.0 B | **4.00 B** |
+| 1,000,000 `int`s, grown (per element) | 4.86 B | 20.86 B | 4.86 B |
+| 1,000,000 `double`s (per element) | 8.0 B | 28.0 B | **8.0 B** |
 
-Build the project:
+At scale JArray costs exactly what a primitive array costs. A *small* JArray costs 6–9× an empty `int[]` or `ArrayList`,
+which only matters if you create very many of them.
 
-**Windows**
-```powershell
-.\gradlew.bat build
-```
+## Limitations, and when not to use JArray
 
-**Linux / macOS**
-```bash
-./gradlew build
-```
+* **It is not a performance tool.** Use primitive arrays where every nanosecond counts, such as per-frame game loops.
+* **No arithmetic.** There is no `sum`, `sort`, `multiply` or elementwise operation. Use a numerics library for that.
+* **N-D arrays cannot grow** (no `addRow`), and there is no `flip` (negative-stride) view.
+* **Size limits.** Element counts are `int`s (about 2.1 billion), and a *mixed-type* array holds at most 2²⁸ (268,435,456)
+  elements of each type.
+* **Object elements need casts** when read back, and a mixed table is less type-safe than a small `record`.
+* **Not thread-safe**, and arrays are mutable, so do not mutate one while it is a hash key.
 
-## Installation
+## Alternatives
 
-JArray is available through JitPack, with Maven Central publication planned.
+* **Primitive arrays and `ArrayList`**: always the baseline; see the table at the top.
+* **fastutil**, **Eclipse Collections**: primitive lists and maps with smaller overhead. The libGDX utility classes
+  (`IntArray`, `FloatArray`...) do the same job if you are already using libGDX.
+* **TensorFlow's standalone `ndarray`** (`org.tensorflow:ndarray`): typed N-D arrays with slicing, including a `flip()`
+  selector that JArray lacks. Per its documentation I did not find dynamic growth or mixed-type storage; I have not
+  benchmarked it.
+* **ND4J**, **DJL**: full tensor libraries with arithmetic. **EJML**, **Apache Commons Math**: dense linear algebra.
 
-### JitPack
+## Install
 
-Add JitPack to your repositories:
+JArray is published through [JitPack](https://jitpack.io/#AJ-1-code/JArray) and needs **Java 17 or newer**.
 
-**Gradle (Groovy)**
+**Gradle**
 
 ```groovy
 repositories {
@@ -163,68 +339,42 @@ dependencies {
 }
 ```
 
-**Gradle (Kotlin DSL)**
-
-```kotlin
-repositories {
-    mavenCentral()
-    maven("https://jitpack.io")
-}
-
-dependencies {
-    implementation("com.github.AJ-1-code:JArray:1.0.0")
-}
+**Maven**
+
+```xml
+<repositories>
+  <repository>
+    <id>jitpack.io</id>
+    <url>https://jitpack.io</url>
+  </repository>
+</repositories>
+
+<dependencies>
+  <dependency>
+    <groupId>com.github.AJ-1-code</groupId>
+    <artifactId>JArray</artifactId>
+    <version>1.0.0</version>
+  </dependency>
+</dependencies>
 ```
 
-Maven Central publication is planned.
-
-Once the first artifact is published, JArray will be available through the standard Maven Central repository.
-
-The official group ID and dependency coordinates will be listed here when publication is complete.
+## Build, test, benchmark
 
-## Basic Usage
-
-```java
-import jarray.JArray;
-
-public class Example {
-    public static void main(String[] args) {
-
-        // Create a dynamic array
-        JArray numbers = new JArray();
-
-        // Add elements
-        numbers.add(10);
-        numbers.add(20);
-        numbers.add(30);
-
-        // Retrieve an element
-        System.out.println(numbers.get(1));
-
-        // Change an element
-        numbers.set(99, 1);
-
-        // Insert an element
-        numbers.insert(1, 15);
-
-        // Remove an element
-        numbers.removeAt(0);
-
-        System.out.println(numbers);
-    }
-}
+```bash
+./gradlew build                     # compile and run all tests   (Windows: .\gradlew.bat build)
+./gradlew :examples:test            # the two examples, checked against independent calculations
+./gradlew :benchmarks:jmh -PjmhArgs="-l"    # list the benchmarks; see benchmarks/README.md to run them
 ```
 
-## Project Status
+The library has about 290 tests, including a randomised differential test against `ArrayList` and tests that deliberately
+inject bugs to confirm the suite catches them.
 
-JArray is preparing for its first public release.
+## More documentation
 
-Bug reports, suggestions, and contributions are welcome. If you find an issue or have an idea for improving the library, feel free to open an issue or submit a pull request.
+* [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md): how the storage, views and growth work.
+* [`docs/BENCHMARKS.md`](docs/BENCHMARKS.md): methodology and full results.
+* [`docs/CHANGELOG.md`](docs/CHANGELOG.md): what changed and why, including the deprecations.
 
 ## License
 
-JArray is released under the MIT License. See [LICENSE](LICENSE) for details.
-
----
-
-**JArray — Flexible data structures, built for Java.**
+An MIT-based license with an attribution requirement for monetised products. See [`LICENSE`](LICENSE) for the exact terms.
