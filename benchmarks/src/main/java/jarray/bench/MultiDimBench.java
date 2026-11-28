package jarray.bench;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/**
 * Multidimensional operations. Java arrays have no native reshape/slice/transpose, so the competitor is
 * the idiomatic hand-written equivalent, named in each method:
 *   flatIntArray = one int[] + manual row*side+col arithmetic   (the usual "do it yourself" answer)
 *   intArray2d   = int[][]
 * Note: for a flat int[], "reshape" is free (same data, different index math); JArray.reshape pays to
 * create a view object. That cost is the price of having the shape travel with the data.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class MultiDimBench {

    @Param({"4", "64", "1024", "10000", "100000", "1000000"})
    public int n;

    int side, m, lo, hi;
    int[] flat;
    int[][] grid;
    JArray ja2d, ja1d;

    @Setup(Level.Trial)
    public void setup() {
        side = Data.side(n);
        m = side * side;
        int[] src = Arrays.copyOf(Data.ints(n), m);
        flat = src;
        grid = new int[side][side];
        for (int i = 0; i < m; i++) grid[i / side][i % side] = src[i];
        ja2d = Data.jarray2d(src, side);
        ja1d = Data.jarray(src);
        lo = side / 4;
        hi = Math.max(lo + 1, side - side / 4);
        if (hi > side) hi = side;

        Data.agree("flatten", sum(flatten_intArray2d()), sum(flatten_flatIntArrayClone()), sum(flatten_jarray()));
        Data.agree("reshape", reshapeThenRead_flatIntArray(), reshapeThenRead_jarray());
        Data.agree("sliceSum", sliceSum_intArray2d(), sliceSum_flatIntArray(), sliceSum_jarray());
        Data.agree("transposeSum", transposeSum_intArray2d(), transposeSum_flatIntArray(), transposeSum_jarray());
        Data.agree("selectRowSum", selectRowSum_intArray2d(), selectRowSum_jarray());
        Data.agree("concat", sum(concat_flatIntArray()), sum(concat_jarray()));

        // ---- position-sensitive layout checks (sums are order-insensitive, these are not) ----
        JArray t = ja2d.transpose();
        int[] expT = new int[m];
        for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) expT[r * side + c] = flat[c * side + r];
        Data.sameElements("transpose view", expT, t);
        Data.sameElements("flatten", flat, flatten_jarray());
        Data.sameElements("flatten(int[][])", flat, flatten_intArray2d());
        int[] expSlice = Arrays.copyOfRange(flat, lo * side, hi * side);
        Data.sameElements("slice view", expSlice, ja2d.slice(lo, hi));
        Data.sameElements("select row", Arrays.copyOfRange(flat, (side / 2) * side, (side / 2 + 1) * side), ja2d.select(0, side / 2));
        int[] expCat = new int[2 * m];
        System.arraycopy(flat, 0, expCat, 0, m); System.arraycopy(flat, 0, expCat, m, m);
        Data.sameElements("concat", expCat, concat_jarray());
        for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) {
            if (ja2d.getInt(r, c) != grid[r][c]) throw new IllegalStateException("2-D coordinate mismatch");
        }
        if (ja1d.reshape(side, side).getInt(side / 2, side - 1) != flat[(side / 2) * side + side - 1]) throw new IllegalStateException("reshape mismatch");
    }

    private static long sum(int[] a) { long s = 0; for (int v : a) s += v; return s; }
    private static long sum(JArray j) { long s = 0; for (int i = 0; i < j.getSize(); i++) s += (Integer) j.getFlat(i); return s; }

    // ---- flatten (always a copy for JArray) ----
    @Benchmark public int[] flatten_intArray2d() { int[] r = new int[m]; for (int i = 0; i < side; i++) System.arraycopy(grid[i], 0, r, i * side, side); return r; }
    @Benchmark public int[] flatten_flatIntArrayClone() { return flat.clone(); }
    @Benchmark public JArray flatten_jarray() { return ja2d.flatten(); }

    // ---- reshape 1-D -> 2-D, then one read ----
    @Benchmark public int reshapeThenRead_flatIntArray() { int r = side / 2, c = side - 1; return flat[r * side + c]; }
    @Benchmark public int reshapeThenRead_jarray() { return ja1d.reshape(side, side).getInt(side / 2, side - 1); }

    // ---- slice: sum the middle block of rows ----
    @Benchmark public long sliceSum_intArray2d() { long s = 0; for (int r = lo; r < hi; r++) for (int c = 0; c < side; c++) s += grid[r][c]; return s; }
    @Benchmark public long sliceSum_flatIntArray() { long s = 0; for (int r = lo; r < hi; r++) for (int c = 0; c < side; c++) s += flat[r * side + c]; return s; }
    @Benchmark public long sliceSum_jarray() { JArray v = ja2d.slice(lo, hi); long s = 0; int rows = hi - lo; for (int r = 0; r < rows; r++) for (int c = 0; c < side; c++) s += v.getInt(r, c); return s; }
    /** View creation alone (no manual equivalent: there is nothing to allocate for index math). */
    @Benchmark public JArray sliceCreate_jarray() { return ja2d.slice(lo, hi); }

    // ---- transpose: traverse the transposed matrix ----
    @Benchmark public long transposeSum_intArray2d() { long s = 0; for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) s += grid[c][r]; return s; }
    @Benchmark public long transposeSum_flatIntArray() { long s = 0; for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) s += flat[c * side + r]; return s; }
    @Benchmark public long transposeSum_jarray() { JArray t = ja2d.transpose(); long s = 0; for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) s += t.getInt(r, c); return s; }

    // ---- select one row (axis 0) and sum it ----
    @Benchmark public long selectRowSum_intArray2d() { long s = 0; int[] row = grid[side / 2]; for (int c = 0; c < side; c++) s += row[c]; return s; }
    @Benchmark public long selectRowSum_jarray() { JArray row = ja2d.select(0, side / 2); long s = 0; for (int c = 0; c < side; c++) s += row.getInt(c); return s; }

    // ---- concat two matrices along axis 0 ----
    @Benchmark public int[] concat_flatIntArray() { int[] r = new int[2 * m]; System.arraycopy(flat, 0, r, 0, m); System.arraycopy(flat, 0, r, m, m); return r; }
    @Benchmark public JArray concat_jarray() { return ja2d.concat(ja2d); }
}
