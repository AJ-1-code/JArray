package jarray.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/**
 * Element access. Each @Benchmark does n element operations (m for 2-D), so ns/op / n = ns per element.
 * Naming: {scenario}_{implementation}; implementations: intArray, arrayList, jarray (+ variants).
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class AccessBench {

    @Param({"1", "8", "32", "128", "1024", "10000", "100000", "1000000"})
    public int n;

    int[] arr, perm;
    ArrayList<Integer> list;
    JArray ja;
    int bump;
    int hot;

    int side, m;
    int[][] grid;
    int[] flat, rr, cc;
    JArray ja2d, ja1dFlat;

    @Setup(Level.Trial)
    public void setup() {
        arr = Data.ints(n);
        perm = Data.permutation(n);
        list = Data.boxed(arr);
        ja = Data.jarray(arr);
        hot = n / 2;

        side = Data.side(n);
        m = side * side;
        int[] src = Arrays.copyOf(arr, m);
        grid = new int[side][side];
        flat = new int[m];
        for (int i = 0; i < m; i++) { grid[i / side][i % side] = src[i]; flat[i] = src[i]; }
        ja2d = Data.jarray2d(src, side);
        ja1dFlat = Data.jarray(src);
        rr = Data.randomBelow(m, side, Data.SEED + 2);
        cc = Data.randomBelow(m, side, Data.SEED + 3);

        // ---- equivalence checks (not timed) ----

        for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) {
            if (ja2d.getInt(r, c) != grid[r][c] || ja1dFlat.getInt(r * side + c) != flat[r * side + c]) {
                throw new IllegalStateException("2-D layout mismatch at " + r + "," + c);
            }
        }
        for (int i = 0; i < n; i++) if (ja.getInt(i) != arr[i] || list.get(i) != arr[i]) throw new IllegalStateException("1-D mismatch at " + i);
        Data.agree("seqRead", seqRead_intArray(), seqRead_arrayList(), seqRead_jarray());
        Data.agree("randomRead", randomRead_intArray(), randomRead_arrayList(), randomRead_jarray());
        Data.agree("2dRandomRead", read2dRandom_intArray2d(), read2dRandom_flatIntArray(),
            read2dRandom_jarray2d(), read2dRandom_jarray1dManual());
        Data.agree("2dSeqRead", read2dSeq_intArray2d(), read2dSeq_flatIntArray(),
            read2dSeq_jarray2d(), read2dSeq_jarray1dManual());
    }

    // ---------------- sequential reads ----------------
    @Benchmark public long seqRead_intArray() { long s = 0; for (int i = 0; i < n; i++) s += arr[i]; return s; }
    @Benchmark public long seqRead_arrayList() { long s = 0; for (int i = 0; i < n; i++) s += list.get(i); return s; }
    @Benchmark public long seqRead_jarray()    { long s = 0; for (int i = 0; i < n; i++) s += ja.getInt(i); return s; }
    /** JArray via the untyped get(): shows the cost of the boxing path. */
    @Benchmark public long seqRead_jarrayBoxedGet() { long s = 0; for (int i = 0; i < n; i++) s += (Integer) ja.get(i); return s; }

    // ---------------- random reads ----------------
    @Benchmark public long randomRead_intArray()  { long s = 0; for (int k = 0; k < n; k++) s += arr[perm[k]]; return s; }
    @Benchmark public long randomRead_arrayList() { long s = 0; for (int k = 0; k < n; k++) s += list.get(perm[k]); return s; }
    @Benchmark public long randomRead_jarray()    { long s = 0; for (int k = 0; k < n; k++) s += ja.getInt(perm[k]); return s; }

    // ---------------- sequential writes ----------------
    @Benchmark public int seqWrite_intArray() { int v = ++bump; for (int i = 0; i < n; i++) arr[i] = v + i; return arr[n - 1]; }
    @Benchmark public int seqWrite_arrayList() { int v = ++bump; for (int i = 0; i < n; i++) list.set(i, v + i); return list.get(n - 1); }
    @Benchmark public int seqWrite_jarray()    { int v = ++bump; for (int i = 0; i < n; i++) ja.setInt(v + i, i); return ja.getInt(n - 1); }

    // ---------------- random writes ----------------
    @Benchmark public int randomWrite_intArray() { int v = ++bump; for (int k = 0; k < n; k++) arr[perm[k]] = v + k; return arr[perm[n - 1]]; }
    @Benchmark public int randomWrite_arrayList() { int v = ++bump; for (int k = 0; k < n; k++) list.set(perm[k], v + k); return list.get(perm[n - 1]); }
    @Benchmark public int randomWrite_jarray()    { int v = ++bump; for (int k = 0; k < n; k++) ja.setInt(v + k, perm[k]); return ja.getInt(perm[n - 1]); }

    // ---------------- repeated read-modify-write of one index ----------------
    @Benchmark public int sameIndexRmw_intArray() { int h = hot; for (int k = 0; k < n; k++) arr[h] = arr[h] + k; return arr[h]; }
    @Benchmark public int sameIndexRmw_arrayList() { int h = hot; for (int k = 0; k < n; k++) list.set(h, list.get(h) + k); return list.get(h); }
    @Benchmark public int sameIndexRmw_jarray()    { int h = hot; for (int k = 0; k < n; k++) ja.setInt(ja.getInt(h) + k, h); return ja.getInt(h); }

    // ---------------- 2-D coordinate access (m = floor(sqrt(n))^2 elements) ----------------
    @Benchmark public long read2dSeq_intArray2d() { long s = 0; for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) s += grid[r][c]; return s; }
    @Benchmark public long read2dSeq_flatIntArray() { long s = 0; for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) s += flat[r * side + c]; return s; }
    @Benchmark public long read2dSeq_jarray2d() { long s = 0; for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) s += ja2d.getInt(r, c); return s; }
    @Benchmark public long read2dSeq_jarray1dManual() { long s = 0; for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) s += ja1dFlat.getInt(r * side + c); return s; }

    @Benchmark public long read2dRandom_intArray2d() { long s = 0; for (int k = 0; k < m; k++) s += grid[rr[k]][cc[k]]; return s; }
    @Benchmark public long read2dRandom_flatIntArray() { long s = 0; for (int k = 0; k < m; k++) s += flat[rr[k] * side + cc[k]]; return s; }
    @Benchmark public long read2dRandom_jarray2d() { long s = 0; for (int k = 0; k < m; k++) s += ja2d.getInt(rr[k], cc[k]); return s; }
    @Benchmark public long read2dRandom_jarray1dManual() { long s = 0; for (int k = 0; k < m; k++) s += ja1dFlat.getInt(rr[k] * side + cc[k]); return s; }
}
