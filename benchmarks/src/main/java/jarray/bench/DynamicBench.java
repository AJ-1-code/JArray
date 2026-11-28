package jarray.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/**
 * Dynamic operations. Comparable pairs are chosen by workload:
 *  - growing append: int[] with manual 1.5x Arrays.copyOf growth vs ArrayList vs JArray (all growing)
 *  - preallocated append: new int[n] vs new ArrayList(n) vs new JArray(n)
 * Operations that need existing state restore it (insert+remove pair) so size stays n.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class DynamicBench {

    @Param({"1", "8", "32", "128", "1024", "10000", "100000", "1000000"})
    public int n;

    int[] data;
    int[] arr2;                 // capacity n+1, n live elements
    ArrayList<Integer> list2;
    JArray ja2;
    int bump;

    @Setup(Level.Trial)
    public void setup() {
        data = Data.ints(n);
        arr2 = Arrays.copyOf(data, n + 1);
        list2 = Data.boxed(data);
        ja2 = Data.jarray(data);
        Data.agree("append", appendGrow_intArray(), appendGrow_arrayList(), appendGrow_jarray(),
            appendPrealloc_intArray(), appendPrealloc_arrayList(), appendPrealloc_jarray());
        Data.agree("stack", pushPop_intArray(), pushPop_arrayList(), pushPop_jarray());
        Data.agree("churn", churn_intArray(), churn_arrayList(), churn_jarray());
        Data.agree("insertRemoveMiddle", insertRemoveMiddle_intArray(), insertRemoveMiddle_arrayList(), insertRemoveMiddle_jarray());
        Data.agree("removeFirstAddLast", removeFirstAddLast_intArray(), removeFirstAddLast_arrayList(), removeFirstAddLast_jarray());
        // state must be unchanged in size after the pair operations
        if (ja2.getSize() != n || list2.size() != n) throw new IllegalStateException("pair ops changed size");
    }

    // ---- append: grow from empty ----
    @Benchmark public long appendGrow_intArray() {
        int[] a = new int[10]; int size = 0;
        for (int i = 0; i < n; i++) { if (size == a.length) a = Arrays.copyOf(a, a.length + (a.length >> 1)); a[size++] = data[i]; }
        return a[size - 1] + size;
    }
    @Benchmark public long appendGrow_arrayList() { ArrayList<Integer> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(data[i]); return l.get(n - 1) + l.size(); }
    @Benchmark public long appendGrow_jarray()    { JArray j = new JArray(); for (int i = 0; i < n; i++) j.add(data[i]); return j.getInt(n - 1) + j.getSize(); }

    // ---- append: capacity known up front ----
    @Benchmark public long appendPrealloc_intArray() { int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = data[i]; return a[n - 1] + n; }
    @Benchmark public long appendPrealloc_arrayList() { ArrayList<Integer> l = new ArrayList<>(n); for (int i = 0; i < n; i++) l.add(data[i]); return l.get(n - 1) + l.size(); }
    @Benchmark public long appendPrealloc_jarray()    { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(data[i]); return j.getInt(n - 1) + j.getSize(); }

    // ---- repeated growth then repeated shrinking: push n, pop n ----
    @Benchmark public long pushPop_intArray() {
        int[] a = new int[10]; int size = 0;
        for (int i = 0; i < n; i++) { if (size == a.length) a = Arrays.copyOf(a, a.length + (a.length >> 1)); a[size++] = data[i]; }
        long s = 0; while (size > 0) s += a[--size];
        return s;
    }
    @Benchmark public long pushPop_arrayList() {
        ArrayList<Integer> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(data[i]);
        long s = 0; while (!l.isEmpty()) s += l.remove(l.size() - 1);
        return s;
    }
    @Benchmark public long pushPop_jarray() {
        JArray j = new JArray(); for (int i = 0; i < n; i++) j.add(data[i]);
        long s = 0; while (j.getSize() > 0) { int last = j.getSize() - 1; s += j.getInt(last); j.removeAt(last); }
        return s;
    }

    // ---- frequent resizing: grow to 2n with (add,add,remove) triples, then back with (remove,remove,add) ----
    @Benchmark public long churn_intArray() {
        int[] a = new int[10]; int size = 0; long s = 0;
        for (int i = 0; i < n; i++) { a = ensure(a, size + 2); a[size++] = data[i]; a[size++] = data[i] + 1; s += a[--size]; }
        for (int i = 0; i < n && size > 1; i++) { s += a[--size]; s += a[--size]; a = ensure(a, size + 1); a[size++] = data[i]; }
        return s + size;
    }
    private static int[] ensure(int[] a, int min) { return min <= a.length ? a : Arrays.copyOf(a, Math.max(min, a.length + (a.length >> 1))); }

    @Benchmark public long churn_arrayList() {
        ArrayList<Integer> l = new ArrayList<>(); long s = 0;
        for (int i = 0; i < n; i++) { l.add(data[i]); l.add(data[i] + 1); s += l.remove(l.size() - 1); }
        for (int i = 0; i < n && l.size() > 1; i++) { s += l.remove(l.size() - 1); s += l.remove(l.size() - 1); l.add(data[i]); }
        return s + l.size();
    }
    @Benchmark public long churn_jarray() {
        JArray j = new JArray(); long s = 0;
        for (int i = 0; i < n; i++) { j.add(data[i]); j.add(data[i] + 1); int last = j.getSize() - 1; s += j.getInt(last); j.removeAt(last); }
        for (int i = 0; i < n && j.getSize() > 1; i++) {
            int last = j.getSize() - 1; s += j.getInt(last); j.removeAt(last);
            last = j.getSize() - 1; s += j.getInt(last); j.removeAt(last);
            j.add(data[i]);
        }
        return s + j.getSize();
    }

    // ---- insert then remove at the middle (size stays n) ----
    @Benchmark public long insertRemoveMiddle_intArray() {
        int v = ++bump, mid = n >> 1;
        System.arraycopy(arr2, mid, arr2, mid + 1, n - mid); arr2[mid] = v; int r = arr2[mid];
        System.arraycopy(arr2, mid + 1, arr2, mid, n - mid);
        return r - v;
    }
    @Benchmark public long insertRemoveMiddle_arrayList() { int v = ++bump, mid = n >> 1; list2.add(mid, v); int r = list2.get(mid); list2.remove(mid); return r - v; }
    @Benchmark public long insertRemoveMiddle_jarray()    { int v = ++bump, mid = n >> 1; ja2.insert(mid, v); int r = ja2.getInt(mid); ja2.removeAt(mid); return r - v; }

    // ---- remove first + append (O(n) shift on all three) ----
    @Benchmark public long removeFirstAddLast_intArray() {
        int v = ++bump; int first = arr2[0];
        System.arraycopy(arr2, 1, arr2, 0, n - 1); arr2[n - 1] = v;
        return arr2[n - 1] - v;
    }
    @Benchmark public long removeFirstAddLast_arrayList() { int v = ++bump; list2.remove(0); list2.add(v); return list2.get(n - 1) - v; }
    @Benchmark public long removeFirstAddLast_jarray()    { int v = ++bump; ja2.removeAt(0); ja2.add(v); return ja2.getInt(n - 1) - v; }

    // ---- capacity expansion of a filled structure to 2n (copy + grow) ----
    @Benchmark public int expandTo2n_intArray() { int[] b = Arrays.copyOf(arr2, 2 * n); return b.length; }
    @Benchmark public int expandTo2n_arrayList() { ArrayList<Integer> c = new ArrayList<>(list2); c.ensureCapacity(2 * n); return c.size(); }
    @Benchmark public int expandTo2n_jarray() { JArray c = ja2.copy(); c.ensureCapacity(2 * n); return c.getCapacity(); }
}
