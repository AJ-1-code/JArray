package jarray.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/**
 * Mixed-workload patterns over a structure of n ints. Operation streams (index + read/write decision)
 * are pregenerated, so all three implementations execute the identical sequence.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class WorkloadBench {

    @Param({"8", "128", "1024", "10000", "100000", "1000000"})
    public int n;

    static final int OPS = 4096;           // operations per invocation (independent of n)

    int[] arr;
    ArrayList<Integer> list;
    JArray ja;
    int[] idx;
    boolean[] write95, write50, write05;   // P(write) = 95% / 50% / 5%
    int bump;

    @Setup(Level.Trial)
    public void setup() {
        arr = Data.ints(n);
        list = Data.boxed(arr);
        ja = Data.jarray(arr);
        idx = Data.randomBelow(OPS, n, Data.SEED + 7);
        write95 = flags(0.95, 11); write50 = flags(0.50, 12); write05 = flags(0.05, 13);
        // equivalence on a fresh state: same stream must yield the same checksum
        int[] a0 = arr.clone(); ArrayList<Integer> l0 = new ArrayList<>(list); JArray j0 = ja.copy();
        long x = runInt(a0, write50), y = runList(l0, write50), z = runJ(j0, write50);
        Data.agree("workload50", x, y, z);
    }

    private static boolean[] flags(double p, long seed) {
        Random r = new Random(seed);
        boolean[] f = new boolean[OPS];
        for (int i = 0; i < OPS; i++) f[i] = r.nextDouble() < p;
        return f;
    }

    private long runInt(int[] a, boolean[] w) { long s = 0; int v = ++bump; for (int k = 0; k < OPS; k++) { int i = idx[k]; if (w[k]) a[i] = v + k; else s += a[i]; } return s + a[idx[OPS - 1]]; }
    private long runList(ArrayList<Integer> l, boolean[] w) { long s = 0; int v = bump; for (int k = 0; k < OPS; k++) { int i = idx[k]; if (w[k]) l.set(i, v + k); else s += l.get(i); } return s + l.get(idx[OPS - 1]); }
    private long runJ(JArray j, boolean[] w) { long s = 0; int v = bump; for (int k = 0; k < OPS; k++) { int i = idx[k]; if (w[k]) j.setInt(v + k, i); else s += j.getInt(i); } return s + j.getInt(idx[OPS - 1]); }

    // NB: the equivalence run above shares `bump`, so benchmark bodies re-derive v the same way per call.
    @Benchmark public long readHeavy95w5_intArray()  { return runInt(arr, write05); }
    @Benchmark public long readHeavy95w5_arrayList() { return runList(list, write05); }
    @Benchmark public long readHeavy95w5_jarray()    { return runJ(ja, write05); }

    @Benchmark public long balanced50_intArray()  { return runInt(arr, write50); }
    @Benchmark public long balanced50_arrayList() { return runList(list, write50); }
    @Benchmark public long balanced50_jarray()    { return runJ(ja, write50); }

    @Benchmark public long writeHeavy95_intArray()  { return runInt(arr, write95); }
    @Benchmark public long writeHeavy95_arrayList() { return runList(list, write95); }
    @Benchmark public long writeHeavy95_jarray()    { return runJ(ja, write95); }

    /** Temporary structures: build an n-element structure, use it once, discard. Dominated by per-instance cost at small n. */
    @Benchmark public long temporary_intArray() { int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = arr[i]; long s = 0; for (int i = 0; i < n; i++) s += a[i]; return s; }
    @Benchmark public long temporary_arrayList() { ArrayList<Integer> l = new ArrayList<>(n); for (int i = 0; i < n; i++) l.add(arr[i]); long s = 0; for (int i = 0; i < n; i++) s += l.get(i); return s; }
    @Benchmark public long temporary_jarray() { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(arr[i]); long s = 0; for (int i = 0; i < n; i++) s += j.getInt(i); return s; }
}
