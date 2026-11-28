package jarray.bench;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/**
 * Dynamic-list peers for int data: fastutil IntArrayList and Eclipse Collections IntArrayList,
 * next to a manually growing int[] and JArray. These are the realistic competitors of a *dynamic
 * primitive list* (the JDK has none), so they define the achievable floor for list-style operations.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class PeerBench {

    @Param({"8", "1024", "100000"})
    public int n;

    int[] data, perm, arr;
    IntArrayList fu;
    org.eclipse.collections.impl.list.mutable.primitive.IntArrayList ec;
    JArray ja;
    int missing = -1;
    int bump;

    @Setup(Level.Trial)
    public void setup() {
        data = Data.ints(n);
        perm = Data.permutation(n);
        arr = data.clone();
        fu = new IntArrayList(data);
        ec = new org.eclipse.collections.impl.list.mutable.primitive.IntArrayList(data.clone());
        ja = Data.jarray(data);
        Data.agree("appendGrow", appendGrow_intArray(), appendGrow_fastutil(), appendGrow_eclipse(), appendGrow_jarray());
        Data.agree("appendPrealloc", appendPrealloc_intArray(), appendPrealloc_fastutil(), appendPrealloc_eclipse(), appendPrealloc_jarray());
        Data.agree("seqRead", seqRead_intArray(), seqRead_fastutil(), seqRead_eclipse(), seqRead_jarray());
        Data.agree("randomRead", randomRead_intArray(), randomRead_fastutil(), randomRead_eclipse(), randomRead_jarray());
        Data.agree("indexOf", indexOfMissing_intArray(), indexOfMissing_fastutil(), indexOfMissing_eclipse(), indexOfMissing_jarray());
    }

    // ---- append, growing from empty ----
    @Benchmark public long appendGrow_intArray() {
        int[] a = new int[10]; int size = 0;
        for (int i = 0; i < n; i++) { if (size == a.length) a = Arrays.copyOf(a, a.length + (a.length >> 1)); a[size++] = data[i]; }
        return a[size - 1] + size;
    }
    @Benchmark public long appendGrow_fastutil() { IntArrayList l = new IntArrayList(); for (int i = 0; i < n; i++) l.add(data[i]); return l.getInt(n - 1) + l.size(); }
    @Benchmark public long appendGrow_eclipse() { var l = new org.eclipse.collections.impl.list.mutable.primitive.IntArrayList(); for (int i = 0; i < n; i++) l.add(data[i]); return l.get(n - 1) + l.size(); }
    @Benchmark public long appendGrow_jarray() { JArray j = new JArray(); for (int i = 0; i < n; i++) j.add(data[i]); return j.getInt(n - 1) + j.getSize(); }

    // ---- append, capacity known ----
    @Benchmark public long appendPrealloc_intArray() { int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = data[i]; return a[n - 1] + n; }
    @Benchmark public long appendPrealloc_fastutil() { IntArrayList l = new IntArrayList(n); for (int i = 0; i < n; i++) l.add(data[i]); return l.getInt(n - 1) + l.size(); }
    @Benchmark public long appendPrealloc_eclipse() { var l = new org.eclipse.collections.impl.list.mutable.primitive.IntArrayList(n); for (int i = 0; i < n; i++) l.add(data[i]); return l.get(n - 1) + l.size(); }
    @Benchmark public long appendPrealloc_jarray() { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(data[i]); return j.getInt(n - 1) + j.getSize(); }

    // ---- reads ----
    @Benchmark public long seqRead_intArray() { long s = 0; for (int i = 0; i < n; i++) s += arr[i]; return s; }
    @Benchmark public long seqRead_fastutil() { long s = 0; for (int i = 0; i < n; i++) s += fu.getInt(i); return s; }
    @Benchmark public long seqRead_eclipse() { long s = 0; for (int i = 0; i < n; i++) s += ec.get(i); return s; }
    @Benchmark public long seqRead_jarray() { long s = 0; for (int i = 0; i < n; i++) s += ja.getInt(i); return s; }

    @Benchmark public long randomRead_intArray() { long s = 0; for (int k = 0; k < n; k++) s += arr[perm[k]]; return s; }
    @Benchmark public long randomRead_fastutil() { long s = 0; for (int k = 0; k < n; k++) s += fu.getInt(perm[k]); return s; }
    @Benchmark public long randomRead_eclipse() { long s = 0; for (int k = 0; k < n; k++) s += ec.get(perm[k]); return s; }
    @Benchmark public long randomRead_jarray() { long s = 0; for (int k = 0; k < n; k++) s += ja.getInt(perm[k]); return s; }

    // ---- writes ----
    @Benchmark public int seqWrite_intArray() { int v = ++bump; for (int i = 0; i < n; i++) arr[i] = v + i; return arr[n - 1]; }
    @Benchmark public int seqWrite_fastutil() { int v = ++bump; for (int i = 0; i < n; i++) fu.set(i, v + i); return fu.getInt(n - 1); }
    @Benchmark public int seqWrite_eclipse() { int v = ++bump; for (int i = 0; i < n; i++) ec.set(i, v + i); return ec.get(n - 1); }
    @Benchmark public int seqWrite_jarray() { int v = ++bump; for (int i = 0; i < n; i++) ja.setInt(v + i, i); return ja.getInt(n - 1); }

    // ---- search ----
    @Benchmark public int indexOfMissing_intArray() { int t = missing; for (int i = 0; i < arr.length; i++) if (arr[i] == t) return i; return -1; }
    @Benchmark public int indexOfMissing_fastutil() { return fu.indexOf(missing); }
    @Benchmark public int indexOfMissing_eclipse() { return ec.indexOf(missing); }
    @Benchmark public int indexOfMissing_jarray() { return ja.indexOf(missing); }

    // ---- insert + remove in the middle (size stays n) ----
    @Benchmark public int insertRemoveMiddle_fastutil() { int v = ++bump, mid = n >> 1; fu.add(mid, v); int r = fu.getInt(mid); fu.removeInt(mid); return r - v; }
    @Benchmark public int insertRemoveMiddle_eclipse() { int v = ++bump, mid = n >> 1; ec.addAtIndex(mid, v); int r = ec.get(mid); ec.removeAtIndex(mid); return r - v; }
    @Benchmark public int insertRemoveMiddle_jarray() { int v = ++bump, mid = n >> 1; ja.insert(mid, v); int r = ja.getInt(mid); ja.removeAt(mid); return r - v; }

    // ---- full copy ----
    @Benchmark public Object copy_fastutil() { return fu.clone(); }
    @Benchmark public Object copy_eclipse() { return new org.eclipse.collections.impl.list.mutable.primitive.IntArrayList(ec.toArray()); }
    @Benchmark public Object copy_jarray() { return ja.copy(); }
    @Benchmark public Object copy_intArray() { return Arrays.copyOf(arr, n); }
}
