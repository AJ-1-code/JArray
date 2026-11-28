# JArray benchmarks

A standalone [JMH](https://github.com/openjdk/jmh) suite that compares JArray with the structures Java
developers would otherwise use: **primitive arrays** (`int[]`, `double[]`, `String[]`, `int[][]`),
**`ArrayList`**, and hand-written equivalents where Java has no native operation (reshape, slice,
transpose, concat).

The goal is not to make JArray look good. Every implementation in a scenario is reported, including the
ones where JArray loses.

## Running

```bash
# from the repository root (needs JDK 17+ and network access to Maven Central)
benchmarks/run-benchmarks.sh quick       # minutes; sanity check only, do NOT publish these numbers
benchmarks/run-benchmarks.sh standard    # 2 forks, sizes 8 / 1,024 / 100,000
benchmarks/run-benchmarks.sh full        # 3 forks, all sizes; many hours

python3 benchmarks/scripts/summarize.py benchmarks/results/standard-*.json --out report.md
./gradlew :benchmarks:memoryReport       # allocated vs retained memory, per-instance overhead
```

Run a subset directly:

```bash
./gradlew :benchmarks:jmh -PjmhArgs="AccessBench.randomRead -p n=100000 -f 2 -prof gc"
./gradlew :benchmarks:jmh -PjmhArgs="-l"          # list all benchmarks
```

Each run writes `results/<profile>-<UTC time>.json` plus an `.environment.txt` (git revision, OS, CPU,
memory, Java version, exact JMH arguments). **Always publish both files together.**

> **Dependencies:** `PeerBench` and `ApiBench` need fastutil and Eclipse Collections; `build.gradle` declares them
> (versions 8.5.15 and 11.1.0). They were compiled and run against the Debian packages (8.5.12 and 11.0.0) in the
> authoring environment, so a version bump on your side is the one thing that could need a trivial fix.
>
> **Status of this tooling:** the benchmark sources, the JMH annotation processing, the setup equivalence
> checks, `MemoryReport` and `summarize.py` were compiled and executed against JMH 1.37 on JDK 21. The Gradle
> wiring (`benchmarks/build.gradle`, `run-benchmarks.sh`) was written but could **not** be executed in the
> authoring environment (no access to Maven Central), so run `./gradlew :benchmarks:jmh -PjmhArgs="-l"` once
> before relying on it.

## Methodology

| Setting | Value |
|---|---|
| Harness | JMH 1.37, `Mode.AverageTime`, results in ns/op |
| Forks | 3 (`full`), 2 (`standard`), 1 (`quick`); each fork is a fresh JVM |
| Warm-up / measurement | 5 × 1 s / 8 × 1 s (`full`); see `run-benchmarks.sh` for the others |
| JVM arguments | `-Xms2g -Xmx2g` (fixed heap); default JDK collector, so GC behaviour matches what most users run |
| Allocation | `-prof gc` reports `gc.alloc.rate.norm` (bytes allocated per invocation) |
| Sizes | 1, 8, 32, 128, 1,024, 10,000, 100,000, 1,000,000 elements (some classes use a subset) |
| Seeds | all data comes from fixed seeds (`Data.SEED`), so every run sees identical inputs |

**Unit of work.** One invocation performs the whole scenario loop (for example, `n` reads). Divide by `n` for
a per-element figure. Competitors within a scenario always do identical work.

### Fairness rules the suite follows

1. **Equal work, equal data.** Every `@Setup` runs all implementations of a scenario once and throws if
   their results differ (`Data.agree`). Layout-sensitive operations (transpose, slice, select, flatten,
   concat, copy) are additionally compared **element by element**, because a plain sum is blind to ordering.
   These checks run outside the timed region.
2. **Primitive data is compared with the primitive array.** `int[]`/`double[]` are always present. A
   result against `ArrayList` alone is never presented as the whole story.
3. **Growing vs growing, fixed vs fixed.** `appendGrow_*` compares a manually growing `int[]` (1.5×
   `Arrays.copyOf`) with `ArrayList` and `JArray`. `appendPrealloc_*` compares `new int[n]`,
   `new ArrayList<>(n)`, `new JArray(n)`.
4. **Boxed values avoid the Integer cache.** Data values are ≥ 1000, so `ArrayList<Integer>` pays for real
   boxing.
5. **No dead-code elimination.** Every benchmark returns a value that depends on the work. Mutated state
   uses a changing operand (`++bump`) so writes cannot be hoisted.
6. **Mixed-type storage** is compared with `Object[]` and `ArrayList<Object>` only.
7. **N-D operations** have no native Java equivalent, so the competitor is the idiomatic hand-written one,
   named in the method (`flatIntArray` = one `int[]` plus manual `row * side + col`; `intArray2d` = `int[][]`).
   For a flat `int[]`, reshape is free (same data, new index math); JArray pays to create a view object.
   That cost is the price of the shape travelling with the data, and the report presents it that way.

### Naming

`<scenario>_<implementation>`. Implementations: `intArray`, `doubleArray`, `stringArray`, `flatIntArray`,
`intArray2d`, `arrayList`, `jarray`, plus variants such as `jarrayBoxedGet`, `jarray1dManual`,
`intArrayCopyOf`/`Clone`/`Arraycopy`.

### Classes

| Class | Covers |
|---|---|
| `AccessBench` | sequential/random read and write, same-index read-modify-write, 2-D coordinate access |
| `IterationBench` | indexed loop, enhanced for, explicit iterator |
| `SearchBench` | `indexOf` (missing/present), `lastIndexOf`, `count`, `contains` |
| `DynamicBench` | append (growing/preallocated), push+pop, churn, insert/remove middle, remove first, expand to 2n |
| `CopyBench` | full/partial/strided copy, object copy, copying a transposed (non-contiguous) view |
| `MultiDimBench` | flatten, reshape, slice, transpose, select, concat |
| `MixedBench` | mixed Integer/Double/String storage vs `Object[]` / `ArrayList<Object>` |
| `WorkloadBench` | 95/5, 50/50, 5/95 read/write mixes, temporary structures |
| `TypedBench` | the core operations for `double` and `String` element types |
| `PeerBench` | JArray against **fastutil `IntArrayList`** and **Eclipse Collections `IntArrayList`**, the realistic peers of a dynamic primitive list (append, reads, writes, `indexOf`, insert/remove, copy) |
| `ApiBench` | the Phase 5 API: `fromArray` / `toIntArray`, `zeros`, and `copyFrom` (blitting a tile into a region of a map) against what you would otherwise write |
| `UseCaseBench` | the ten use-case examples in `examples/` at realistic sizes: plain Java vs JArray (and Commons Math for the matrix product). `run-usecases.ps1`, about 10 minutes |
| `MemoryReport` | allocated vs retained vs per-instance memory (not a JMH benchmark) |

## Memory: three different quantities

`MemoryReport` keeps these separate on purpose:

* **Allocated bytes**: everything allocated while building, including growth garbage. Exact
  (`ThreadMXBean.getThreadAllocatedBytes`), independent of the collector.
* **Retained bytes**: heap growth, after settling GC, caused by keeping the structure alive. For
  `ArrayList<Integer>` this includes the boxed `Integer`s because they exist only because of the list. Shared
  `String` instances are excluded.
* **Per-instance overhead**: cost of an empty / 1-element container. Matters when you create many small
  arrays; irrelevant for one large array.

Heap accounting is approximate (it depends on the collector and TLAB behaviour), so compare ratios, not the
last digit. JOL (Java Object Layout) is not used because it was unavailable in the authoring environment; if
you have it, `GraphLayout.parseInstance(x).totalSize()` is a good cross-check.

## Verifying a change (about 45 minutes)

After changing the library you do not need the full multi-hour run. `run-verify.ps1` (Windows PowerShell) re-runs only
the scenarios the Phase 5 changes touch, plus a regression guard on plain reads, plus the peer libraries:

```powershell
powershell -ExecutionPolicy Bypass -File benchmarks\run-verify.ps1     # resumable; ~45 min
```

Then compare against an earlier result set. The comparison divides out machine drift using the benchmarks that do not
involve JArray (`int[]`, `ArrayList`, fastutil, ...), and only calls a change faster/slower when it exceeds the noise:

```bash
python3 benchmarks/scripts/compare.py --before results/standard-*.json --after results/verify-*.json --out compare.md
```

Method names changed in one place between suite versions (`Mixed.build*` and `Copy.full_string*` gained a proper
`scenario_impl` form); `compare.py` maps the old names automatically.

## Comparing JArray versions (before / after an optimization)

The benchmark module depends on `project(':')`, so it measures whatever JArray source is checked out.

```bash
git checkout baseline-pre-release          # or any commit
git checkout audit-and-tests -- benchmarks # bring the benchmark module along
benchmarks/run-benchmarks.sh standard      # -> results/standard-<time>.json   (baseline)
git checkout <your-branch>
benchmarks/run-benchmarks.sh standard      # -> second file
python3 benchmarks/scripts/summarize.py results/<baseline>.json results/<new>.json
```

Benchmarks use only API that exists in the baseline, so they run unchanged against both.

## Reproducibility checklist

* Close other applications; plug in power; avoid thermal throttling.
* Prefer a machine with ≥ 4 physical cores. Results from a 1-vCPU container (as used while writing this
  suite) are only good for checking the harness works, because background threads (GC, JIT compiler)
  compete with the benchmark thread.
* Keep the `.environment.txt` next to the JSON.
* Treat differences smaller than the reported error (±%) as noise.

## Known limitations

* `concat_*` concatenates a matrix with itself, so it cannot detect a bug where the two blocks are
  computed with the wrong size (the unit tests cover that).
* `WorkloadBench` runs a fixed number of pre-generated operations (4,096) regardless of `n`.
* `expandTo2n_*` compares "copy then grow" because the three structures have no identical capacity-only
  primitive; it is noted as such in the report.
* Microbenchmarks cannot capture application-level effects (cache pressure from the rest of a game loop,
  GC pauses under a real heap). They answer "what does this operation cost", not "will my program be faster".
