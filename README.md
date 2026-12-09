[![](https://jitpack.io/v/AJ-1-code/JArray.svg)](https://jitpack.io/#AJ-1-code/JArray)

# JArray

**Primitive-backed data structures for Java.**

JArray is a flexible Java data structure with primitive storage, mixed data types, and multidimensional array operations. JList is its focused, dynamically growing one-dimensional companion. Both extend JData for shared statistics.

Built to make working with data more flexible without sacrificing performance.

## Why JArray?

Java gives developers two common choices when working with collections:

- **Arrays** are fast and memory-efficient, but have a fixed size and limited flexibility.
- **ArrayList** provides dynamic sizing and convenient manipulation, but stores elements as object references. Primitive values must be boxed.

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

## Performance

JArray was designed with performance and memory efficiency in mind.

Its storage system uses two approaches:

- **Uniform storage:** When all elements share the same type, values are stored directly in a specialized backing array without per-element metadata.
- **Mixed storage:** When different types are present, JArray uses compact metadata to track the type and physical location of each element.

This allows JArray to avoid unnecessary overhead when working with homogeneous primitive data while retaining support for heterogeneous arrays.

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
```

Build the project:

**Windows**
```powershell
.\gradlew.bat build
```

**Linux / macOS**
```bash
./gradlew build
```

## Installation

JArray is available through JitPack, with Maven Central publication planned.

### JitPack

Add JitPack to your repositories:

**Gradle (Groovy)**

```groovy
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.AJ-1-code:JArray:1.0.0'
}
```

**Gradle (Kotlin DSL)**

```kotlin
repositories {
    mavenCentral()
    maven("https://jitpack.io")
}

dependencies {
    implementation("com.github.AJ-1-code:JArray:1.0.0")
}
```

Maven Central publication is planned.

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
```

## Project Status

JArray is preparing for its first public release.

Bug reports, suggestions, and contributions are welcome. If you find an issue or have an idea for improving the library, feel free to open an issue or submit a pull request.

## License

JArray is released under the MIT License. See [LICENSE](LICENSE) for details.

---

**JArray — Flexible data structures, built for Java.**
