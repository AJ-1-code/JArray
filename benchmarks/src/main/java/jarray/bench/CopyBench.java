package jarray.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/** Copy operations. Includes Arrays.copyOf / System.arraycopy / clone as the primitive baselines. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class CopyBench {

    @Param({"1", "8", "32", "128", "1024", "10000", "100000", "1000000"})
    public int n;

    int[] arr, dst;
    ArrayList<Integer> list;
    JArray ja;
    String[] strs;
    ArrayList<String> strList;
    JArray jaStr;
    int side, m;
    int[] flat;
    JArray ja2d;
    int from, to;

    @Setup(Level.Trial)
    public void setup() {
        arr = Data.ints(n);
        dst = new int[n];
        list = Data.boxed(arr);
        ja = Data.jarray(arr);
        strs = Data.strings(n);
        strList = new ArrayList<>(Arrays.asList(strs));
        jaStr = Data.jarray(strs);
        side = Data.side(n);
        m = side * side;
        int[] src = Arrays.copyOf(arr, m);
        flat = src;
        ja2d = Data.jarray2d(src, side);
        from = n / 4;
        to = Math.max(from, n - n / 4);

        long expectedSum = sum(arr);
        Data.agree("fullCopy", sum(full_intArrayCopyOf()), sum(full_intArrayClone()), sum(full_intArrayArraycopy()),
            sum(full_arrayList()), sum(full_jarray()), expectedSum);
        Data.agree("partialCopy", sum(partial_intArray()), sum(partial_arrayList()), sum(partial_jarray()));
        Data.agree("stridedCopy", sum(strided_intArray()), sum(strided_jarray()));
        Data.agree("transposeCopy", sum(transposeCopy_flatIntArray()), sum(transposeCopy_jarray()));
        Data.agree("objectCopy", fullString_stringArray().length, fullString_arrayList().size(), fullString_jarray().getSize());
        if (!fullString_stringArray()[n - 1].equals(fullString_jarray().get(n - 1))) throw new IllegalStateException("object copy mismatch");

        // ---- position-sensitive checks ----
        Data.sameElements("full copy", arr, full_jarray());
        Data.sameElements("partial copy", Arrays.copyOfRange(arr, from, to), partial_jarray());
        Data.sameElements("strided copy", strided_intArray(), strided_jarray());
        JArray tc = transposeCopy_jarray();
        Data.sameElements("transpose copy", transposeCopy_flatIntArray(), tc);
        if (tc.getShape().length != 2) throw new IllegalStateException("transpose copy lost shape");
    }

    private static long sum(int[] a) { long s = 0; for (int v : a) s += v; return s; }
    private static long sum(ArrayList<Integer> l) { long s = 0; for (int v : l) s += v; return s; }
    private static long sum(JArray j) { long s = 0; for (int i = 0; i < j.getSize(); i++) s += j.getFlat(i) instanceof Integer x ? x : 0; return s; }

    // ---- full primitive copies ----
    @Benchmark public int[] full_intArrayCopyOf() { return Arrays.copyOf(arr, n); }
    @Benchmark public int[] full_intArrayClone() { return arr.clone(); }
    @Benchmark public int[] full_intArrayArraycopy() { System.arraycopy(arr, 0, dst, 0, n); return dst; }
    @Benchmark public ArrayList<Integer> full_arrayList() { return new ArrayList<>(list); }
    @Benchmark public JArray full_jarray() { return ja.copy(); }

    // ---- partial (middle half) ----
    @Benchmark public int[] partial_intArray() { return Arrays.copyOfRange(arr, from, to); }
    @Benchmark public ArrayList<Integer> partial_arrayList() { return new ArrayList<>(list.subList(from, to)); }
    @Benchmark public JArray partial_jarray() { return ja.slice(from, to).copy(); }

    // ---- strided copy (every 2nd element) ----
    @Benchmark public int[] strided_intArray() { int[] r = new int[(n + 1) / 2]; for (int i = 0, k = 0; i < n; i += 2) r[k++] = arr[i]; return r; }
    @Benchmark public JArray strided_jarray() { return ja.slice(0, 0, n, 2).copy(); }

    // ---- copying a non-contiguous view (transpose) vs manual transposed copy ----
    @Benchmark public int[] transposeCopy_flatIntArray() {
        int[] r = new int[m];
        for (int row = 0; row < side; row++) for (int c = 0; c < side; c++) r[c * side + row] = flat[row * side + c];
        return r;
    }
    @Benchmark public JArray transposeCopy_jarray() { return ja2d.transpose().copy(); }

    // ---- object (String) copies: equal element type on all three ----
    @Benchmark public String[] fullString_stringArray() { return Arrays.copyOf(strs, n); }
    @Benchmark public ArrayList<String> fullString_arrayList() { return new ArrayList<>(strList); }
    @Benchmark public JArray fullString_jarray() { return jaStr.copy(); }
}
