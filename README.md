# JArray

[![JitPack](https://jitpack.io/v/AJ-1-code/JArray.svg)](https://jitpack.io/#AJ-1-code/JArray)

**A dependency-free, dynamically sized, typed, N-dimensional array for Java.**

> A practical Java container for dynamic primitive storage, mixed values, and N-dimensional views.

## Contents

- [What is JArray?](#what-is-jarray)
- [What problem does it solve?](#what-problem-does-it-solve)
- [Why use it?](#why-use-it-instead-of-javas-built-in-structures)
- [Quick start](#quick-start)
- [Where it reads better](#where-it-reads-better)
- [Features](#features)
- [Things to know](#things-to-know)
- [Performance](#performance)
- [Memory](#memory)
- [Limitations](#limitations-and-when-not-to-use-jarray)
- [Alternatives](#alternatives)
- [Install](#install)
- [Build, test, benchmark](#build-test-benchmark)
- [More documentation](#more-documentation)
- [License](#license)

## What is JArray?

One class that behaves like a list that grows, stores primitives without boxing, can be viewed as a grid
(rows × columns × ...) that you can slice, transpose, reshape and copy in bulk, and can hold values of different types
in the same array.

## What problem does it solve?

Java's built-in structures each cover only part of that:

* **Arrays** (`int[]`, `char[][]`) have a fixed size, and working with a region of a 2-D array means writing nested loops
  and index arithmetic every time.
* **`ArrayList<Integer>`** grows, but boxes every value (about 20 bytes per `int` instead of 4), is one-dimensional, and
  has no region operations.
* A container that holds *different types* means `Object` everywhere.

JArray puts growth, primitive storage, grid views and bulk copies behind one consistent API, so code for the common
"cut out a region, fill it, count something, find something" jobs becomes one line instead of a loop.

## Why use it instead of Java's built-in structures?

**For readability, not for speed.** Be clear about this before you adopt it:

* On numbers it is **much faster than `ArrayList<Integer>`** (1.8× on sequential reads, up to 15× on writes, 2.8× on
  searches) and uses **the same memory as an `int[]`** at scale (4 bytes per `int`, against about 20 for `ArrayList`).
* It **ties a plain `int[]`** on sequential reads, writes, iteration, `indexOf` and copying. It is **never faster** than
  an `int[]`, and it is slower on some operations (random reads, appends, `count`; see [Performance](#performance)).
* Where it earns its place is **how the code reads**. In the two examples in this repository, the JArray version of the
  dungeon is **31% shorter** than the plain-array version, and the JArray version of the data tool is **12% shorter**
  (but, honestly, about 5% *longer* than the version most Java programmers would write with a small class and an
  `ArrayList`). Details [below](#where-it-reads-better).

| You need... | Use |
|---|---|
| A fixed-size array, maximum speed, maximum simplicity | `int[]`, `double[]`, `char[][]` |
| A growing list of objects | `ArrayList<T>` |
| A growing list of primitives with the smallest overhead | fastutil or Eclipse Collections (`IntArrayList`...) |
| Grids, regions, views, bulk copies, mixed types, no dependencies, and readable code matters more than the last factor of two | **JArray** |
| Arithmetic, matrix products, tensors | ND4J, DJL, EJML, Apache Commons Math (JArray has no arithmetic) |

## Quick start

Add the dependency (see [Install](#install)), then:

<!-- run -->
```java
JArray scores = new JArray();            // starts empty and grows by itself
scores.add(90);                          // stored as a primitive int, no boxing
scores.add(72);
scores.add(85);
System.out.println(scores.getInt(1));    // prints: 72
System.out.println(scores.getSize());    // prints: 3

scores.setAt(1, 75);                     // index first, then the value
scores.insert(0, 100);
scores.removeAt(3);
System.out.println(scores);              // prints: [100, 90, 75]
```

## Where it reads better

The repository contains two small, complete programs, each written twice, once with plain Java arrays and once with
JArray, in the plain style a person would write (no tricks, no streams). Both versions print identical output, and tests
prove it. Read the code in [`examples/`](examples/src/main/java/jarray/examples) or run `DungeonExample` and
`RepoStatsExample`.

**1. A dungeon map** ([`DungeonExample.java`](examples/src/main/java/jarray/examples/DungeonExample.java)): carve
rooms, paste a prefab vault, count treasure, find the player, flood-fill what the player can reach, draw the map.
The plain version is 81 lines and the JArray version is **56 (−31%)**. The savings are all in whole-region work. Here is
"carve a room" in plain Java, copied from the example:

<!-- excerpt: DungeonExample.java -->
```java
public void carve(int x, int y, int width, int height) {
    for (int row = y; row < y + height; row++) {
        for (int col = x; col < x + width; col++) {
            map[row][col] = '.';
        }
    }
}
```

and the same job, plus counting and finding, with a JArray:

<!-- run -->
```java
JArray map = JArray.filled('#', 6, 12);                    // 6 rows x 12 columns of wall
map.slice(0, 1, 4).slice(1, 2, 9).fill('.');               // carve a room: rows 1-3, columns 2-8
map.setAt(2, 4, 'T');                                      // a treasure
map.setAt(3, 8, '@');                                      // the player
System.out.println(map.count('T'));                        // prints: 1   (a nested loop in plain Java)
int flat = map.indexOf('@');                               // where is the player? (another nested loop)
System.out.println((flat % 12) + ", " + (flat / 12));      // prints: 8, 3
```

| Dungeon operation | Plain arrays | JArray |
|---|---:|---:|
| create the map filled with walls | 8 lines | 3 |
| carve a room | 7 | 3 |
| paste a prefab | 7 | 4 |
| count the treasure | 11 | 3 |
| find the player | 10 | 4 |
| flood-fill, draw, place one tile | same | same |
| show the 11×7 view around the player | 9 | 10 (plain Java has a one-line `new String(row, left, 11)`) |

**2. A GitHub repository summary** ([`RepoStatsExample.java`](examples/src/main/java/jarray/examples/RepoStatsExample.java)):
reads a snapshot of the 50 most-starred GitHub repositories and reports totals, the most-starred and most-forked
repositories, stars per language, and keyword counts. With plain arrays you must count the lines before you can create
the arrays; a JArray just grows. `indexOf` replaces a search loop and `count` replaces a counter array. The plain version
is 69 lines and the JArray version is **61 (−12%)**. Honest caveats: reading a value is wordier (`stars.getInt(i)` against
`stars[i]`), object values need a cast, and JArray has no `sum` or `sort`. The version most programmers would write, with a
small `Repo` class and an `ArrayList<Repo>`, is **58 lines and reads best** (`r.stars`). JArray is a clear improvement over
bare arrays here, not over that.

## Features

**Typed and mixed storage.** Primitives are stored natively. Different types can live in one array, and every value keeps
its type:

<!-- run -->
```java
JArray mixed = JArray.of(1, "two", 3.0, 'c', null);
System.out.println(mixed.getType(2));       // prints: DOUBLE
System.out.println(mixed.get(1));           // prints: two
mixed.setAt(0, 99L);
System.out.println(mixed.getType(0));       // prints: LONG
```

**Dynamic lists.**

<!-- run -->
```java
JArray letters = JArray.of('a', 'b', 'c', 'b');
System.out.println(letters.indexOf('b'));   // prints: 1
System.out.println(letters.count('b'));     // prints: 2
letters.remove('b');                        // removes the first 'b'
System.out.println(letters);                // prints: [a, c, b]
```

**Grids.** `zeros` and `filled` give a ready-to-use grid. (`new JArray(2, 3)` only *reserves* a 2×3 shape that you fill by
appending, so it has no readable elements yet.)

<!-- run -->
```java
JArray grid = JArray.zeros(DataType.INT, 3, 4);              // 3 rows x 4 columns, all 0
grid.setAt(1, 2, 7);                                          // row 1, column 2 := 7
System.out.println(grid.getInt(1, 2));                        // prints: 7
System.out.println(Arrays.toString(grid.getShape()));         // prints: [3, 4]

JArray reserved = new JArray(2, 3);                           // a reserved shape, not filled
System.out.println(reserved.getSize());                       // prints: 0
```

**Views.** `slice`, `select`, `transpose` and friends share the original's data, so writing through a view changes the
original, and nothing is copied:

<!-- run -->
```java
JArray m = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);
JArray row = m.select(0, 1);                                  // row 1, as a view
JArray t = m.transpose();                                     // a 3 x 2 view
row.setAt(0, 40);                                             // writes through
System.out.println(m.getInt(1, 0));                           // prints: 40
System.out.println(t.getInt(0, 1));                           // prints: 40
System.out.println(Arrays.toString(t.getShape()));            // prints: [3, 2]
```

**Region copies.** `copyFrom` writes one array into a region of another, in place:

<!-- run -->
```java
JArray big = JArray.zeros(DataType.INT, 4, 6);
JArray tile = JArray.fromArray(new int[]{1, 2, 3, 4}).reshape(2, 2);
big.slice(0, 1, 3).slice(1, 2, 4).copyFrom(tile);             // stamp the tile at row 1, column 2
System.out.println(big.getInt(2, 3));                         // prints: 4
System.out.println(big.slice(0, 1, 3).slice(1, 2, 4).copy()); // prints: [[1, 2], [3, 4]]
```

**Primitive arrays in and out, without boxing.**

<!-- run -->
```java
JArray data = JArray.fromArray(new double[]{1.5, 2.5, 3.5});
data.add(4.5);
double[] back = data.toDoubleArray();
System.out.println(back.length);                              // prints: 4
System.out.println(back[3]);                                  // prints: 4.5
```

## Things to know

| Topic | Behaviour |
|---|---|
| **Views** | `view`, `slice`, `select`, `transpose`, `squeeze`, `expandDims` share data and cannot change size. A structural change to the owner (add, insert, remove, clear) invalidates them: using one afterwards throws `ConcurrentModificationException`. Overwriting elements is not structural. |
| **`reshape`** | A view when the data is contiguous. For a non-contiguous source (e.g. a transposed array) it silently returns a **copy** that still reports `isView() == true`. |
| **Typed getters are strict** | `getDouble` on an `int` element throws `IllegalStateException`; there is no widening. |
| **Equality is type-sensitive** | `indexOf`, `count`, `contains`, `remove` and `equals` compare boxed values: `Integer 1` is not `Long 1`; `NaN` equals `NaN`; `-0.0` does not equal `0.0`. |
| **N-D arrays have a fixed shape** | You can append until the shape is full, but not grow it. Removing from an N-D array shifts the flat order and leaves it partially filled. |
| **Setters** | Use `setAt(index, value)`, `setAt(row, col, value)` or `setAt(row, col, depth, value)`. The older value-first `set` / `setInt`... are deprecated: with two `int` arguments a swap compiles and silently writes to the wrong cell. |
| **Errors** | Bad indices throw `IndexOutOfBoundsException`, bad shapes or coordinate counts `IllegalArgumentException`; a failed call leaves the array unchanged. |
| **Thread safety** | None. Synchronise externally. |

<!-- run -->
```java
JArray a = JArray.of(1, 2, 3);
JArray v = a.view();
a.add(4);                                                     // structural change: v is now stale
try { v.getInt(0); } catch (ConcurrentModificationException e) { System.out.println("view invalidated"); }
// prints: view invalidated

System.out.println(JArray.of(1).indexOf(1L));                 // prints: -1   (Integer 1 is not Long 1)
System.out.println(JArray.of(Double.NaN).indexOf(Double.NaN)); // prints: 0

JArray base = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6});
base.reshape(2, 3).setAt(0, 0, 99);                           // contiguous: a real view
System.out.println(base.getInt(0));                           // prints: 99
JArray copy = base.reshape(2, 3).transpose().reshape(6);      // non-contiguous source: a COPY
copy.setAt(0, -1);
System.out.println(base.getInt(0));                           // prints: 99   (unchanged)
```

The full semantics are in the Javadoc, which covers every public method.

## Performance

Measured with [JMH](https://github.com/openjdk/jmh) on an AMD Ryzen 7 5825U laptop (8 cores / 16 threads), Windows 11,
JDK 17.0.20, 2 forks × 5 iterations, fixed 2 GB heap. Every comparison runs identical work, and a setup step verifies that
all implementations produce identical results. **Numbers vary between runs**: identical code differed by up to about 30% on
allocation-heavy loops, so compare the ratios, not the absolute times, and expect your hardware to differ. The suite,
methodology and raw results are in [`benchmarks/`](benchmarks/README.md) and [`docs/BENCHMARKS.md`](docs/BENCHMARKS.md).

**Time relative to a plain `int[]`, 100,000 elements** (1.00× = the same as `int[]`; lower is faster):

| Operation | `int[]` | `ArrayList<Integer>` | JArray |
|---|---:|---:|---:|
| sequential read | 31.8 µs | 1.82× | **1.00×** |
| random read | 63.1 µs | 3.63× | 1.40× |
| sequential write | 28.2 µs | 15.0× | **0.96×** |
| random write | 75.1 µs | 6.97× | 1.09× |
| for-each iteration | 31.6 µs | 1.81× | 1.06× |
| `indexOf` (missing value) | 19.9 µs | 2.82× | **1.01×** |
| `count` | 24.3 µs | 2.92× | 1.24× |
| `lastIndexOf` | 19.8 µs | 2.86× | 1.27× |
| append, growing | 288.2 µs | 1.49× | 1.19× |
| append, capacity known | 55.5 µs | 7.67× | 3.69× |
| push *n*, then pop *n* | 242.9 µs | 2.32× | 1.50× |
| full copy | 46.9 µs | 1.24× | 1.10× |
| partial copy | 26.0 µs | 2.00× | **1.03×** |

The `int[]` "capacity known" loop is vectorised by the JIT, which no list's `add()` can match; against a real primitive
list (below) JArray is only 1.3× behind.

**Against fastutil and Eclipse Collections `IntArrayList`** (same run):

| Operation | `int[]` | fastutil | Eclipse | JArray |
|---|---:|---:|---:|---:|
| append, capacity known, 100,000 | 49.9 µs | 208.3 µs | 224.9 µs | 278.6 µs |
| append, growing, 100,000 | 286.6 µs | 291.5 µs | 298.1 µs | 346.4 µs |
| sequential read, 100,000 | 23.7 µs | 23.5 µs | 23.6 µs | 23.6 µs |
| random read, 1,024 | 293 ns | 676 ns | 681 ns | 523 ns |
| random read, 100,000 | 51.3 µs | 55.7 µs | 56.8 µs | 60.0 µs |

JArray is level with both libraries on reads and 1.2–1.3× behind on appends.

**Grid operations**, against hand-written loops over a flat `int[]` (100,000 elements):

| Operation | By hand | JArray |
|---|---:|---:|
| strided copy (every 2nd element) | 33.9 µs | 39.6 µs (1.17×) |
| copy of a transposed view | 120.1 µs | 85.3 µs (**0.71×**) |
| `concat` | 109.1 µs | 108.3 µs (0.99×) |
| slice, then sum | 12.1 µs | 28.2 µs (2.32×) |
| transpose, then sum | 57.5 µs | 61.3 µs (1.07×) |

**Where it is clearly slower**, so you are not surprised:

* **Reading a grid cell by `getInt(row, col)` in a tight sum loop is 2.4× slower** than indexing a flat `int[]` (66.6 µs vs
  27.9 µs). Part of that is the JIT vectorising the plain loop, which it cannot do with bounds-checked accessors.
* **Mixed-type arrays read about 4× slower** than an `Object[]` (534 µs vs 131 µs), and appending `String`s is 1.7× slower
  than a `String[]` (656 µs vs 386 µs).
* **Many tiny arrays** are costly because of per-instance overhead (below). In a prototype neural network with
  mini-batches of tiny arrays, a JArray version ran several times slower than plain arrays.

## Memory

Exact allocation counts (JDK 21); retained sizes after full GCs:

| | `int[]` | `ArrayList<Integer>` | JArray |
|---|---:|---:|---:|
| empty instance | 16 B | 24 B | 144 B |
| holding one `int` | 24 B | 96 B | 200 B |
| 1,000,000 `int`s, capacity known (per element) | 4.00 B | 20.0 B | **4.00 B** |
| 1,000,000 `int`s, grown (per element) | 4.86 B | 20.86 B | 4.86 B |
| 1,000,000 `double`s (per element) | 8.0 B | 28.0 B | **8.0 B** |

At scale JArray costs exactly what a primitive array costs. A *small* JArray costs 6–9× an empty `int[]` or `ArrayList`,
which only matters if you create very many of them.

## Limitations and when not to use JArray

* **It is not a performance tool.** Use primitive arrays where every nanosecond counts, such as per-frame game loops.
* **No arithmetic.** There is no `sum`, `sort`, `multiply` or elementwise operation. Use a numerics library for that.
* **N-D arrays cannot grow** (no `addRow`), and there is no `flip` (negative-stride) view.
* **Size limits.** Element counts are `int`s (about 2.1 billion), and a *mixed-type* array holds at most 2²⁸ (268,435,456)
  elements of each type.
* **Object elements need casts** when read back, and a mixed table is less type-safe than a small `record`.
* **Not thread-safe**, and arrays are mutable, so do not mutate one while it is a hash key.

## Alternatives

* **Primitive arrays and `ArrayList`**: always the baseline; see the table at the top.
* **fastutil**, **Eclipse Collections**: primitive lists and maps with smaller overhead. The libGDX utility classes
  (`IntArray`, `FloatArray`...) do the same job if you are already using libGDX.
* **TensorFlow's standalone `ndarray`** (`org.tensorflow:ndarray`): typed N-D arrays with slicing, including a `flip()`
  selector that JArray lacks. Per its documentation I did not find dynamic growth or mixed-type storage; I have not
  benchmarked it.
* **ND4J**, **DJL**: full tensor libraries with arithmetic. **EJML**, **Apache Commons Math**: dense linear algebra.

## Install

JArray is published through [JitPack](https://jitpack.io/#AJ-1-code/JArray) and needs **Java 17 or newer**.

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

## Build, test, and benchmark

```bash
./gradlew build                     # compile and run all tests   (Windows: .\gradlew.bat build)
./gradlew :examples:test            # the two examples, checked against independent calculations
./gradlew :benchmarks:jmh -PjmhArgs="-l"    # list the benchmarks; see benchmarks/README.md to run them
```

The library has about 290 tests, including a randomised differential test against `ArrayList` and tests that deliberately
inject bugs to confirm the suite catches them.

## More documentation

* [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md): how the storage, views and growth work.
* [`docs/BENCHMARKS.md`](docs/BENCHMARKS.md): methodology and full results.
* [`docs/CHANGELOG.md`](docs/CHANGELOG.md): what changed and why, including the deprecations.

* (Still working on these, but leaving them for now so I don't forget)

## License

An MIT-based license with an attribution requirement for monetised products. See [`LICENSE`](LICENSE) for the exact terms.
