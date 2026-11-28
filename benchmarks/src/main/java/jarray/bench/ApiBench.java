package jarray.bench;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.DataType;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/**
 * The Phase 5 interop and construction API, against what a developer would otherwise write:
 *   fromIntArray / toIntArray   int[] <-> JArray without boxing
 *   zerosGrid                   a zero-initialised side x side grid
 *   blit                        copy a (side/2 x side/2) tile into the middle of a side x side map
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class ApiBench {

    @Param({"8", "1024", "100000"})
    public int n;

    int[] data;
    JArray ja;
    IntArrayList fu;
    int side, tile, at;
    int[] flatMap, flatTile;
    int[][] gridMap, gridTile;
    JArray jaMap, jaTile;

    @Setup(Level.Trial)
    public void setup() {
        data = Data.ints(n);
        ja = Data.jarray(data);
        fu = new IntArrayList(data);

        side = Data.side(n);
        tile = Math.max(1, side / 2);
        at = (side - tile) / 2;
        flatMap = new int[side * side];
        flatTile = new int[tile * tile];
        gridMap = new int[side][side];
        gridTile = new int[tile][tile];
        for (int i = 0; i < flatTile.length; i++) { flatTile[i] = 1000 + i; gridTile[i / tile][i % tile] = 1000 + i; }
        jaMap = JArray.zeros(DataType.INT, side, side);
        jaTile = JArray.fromArray(flatTile).reshape(tile, tile).copy();

        Data.sameElements("fromArray", data, fromIntArray_jarray());
        Data.sameElements("toIntArray", data, toIntArray_jarray());
        for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) {
            if (zerosGrid_jarray().getInt(r, c) != 0) throw new IllegalStateException("zeros not zero");
        }
        blit_flatIntArray(); blit_jarray();
        for (int r = 0; r < side; r++) for (int c = 0; c < side; c++) {
            if (jaMap.getInt(r, c) != flatMap[r * side + c]) throw new IllegalStateException("blit mismatch at " + r + "," + c);
        }
    }

    // ---- build from an int[] ----
    @Benchmark public int[] fromIntArray_intArrayClone() { return data.clone(); }
    @Benchmark public IntArrayList fromIntArray_fastutil() { return new IntArrayList(data); }
    @Benchmark public JArray fromIntArray_jarray() { return JArray.fromArray(data); }
    /** What the only previously available route looked like: an add loop. */
    @Benchmark public JArray fromIntArray_jarrayAddLoop() { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(data[i]); return j; }

    // ---- export to int[] ----
    @Benchmark public int[] toIntArray_intArrayClone() { return Arrays.copyOf(data, n); }
    @Benchmark public int[] toIntArray_fastutil() { return fu.toIntArray(); }
    @Benchmark public int[] toIntArray_jarray() { return ja.toIntArray(); }

    // ---- zero-initialised grid ----
    @Benchmark public int[] zerosGrid_flatIntArray() { return new int[side * side]; }
    @Benchmark public int[][] zerosGrid_intArray2d() { return new int[side][side]; }
    @Benchmark public JArray zerosGrid_jarray() { return JArray.zeros(DataType.INT, side, side); }
    @Benchmark public JArray zerosGrid_jarrayFilled() { return JArray.filled(0, side, side); }

    // ---- blit a tile into the middle of a map ----
    @Benchmark public int blit_flatIntArray() {
        for (int r = 0; r < tile; r++) System.arraycopy(flatTile, r * tile, flatMap, (at + r) * side + at, tile);
        return flatMap[(at * side) + at];
    }
    @Benchmark public int blit_intArray2d() {
        for (int r = 0; r < tile; r++) System.arraycopy(gridTile[r], 0, gridMap[at + r], at, tile);
        return gridMap[at][at];
    }
    @Benchmark public int blit_jarray() {
        jaMap.slice(0, at, at + tile).slice(1, at, at + tile).copyFrom(jaTile);
        return jaMap.getInt(at, at);
    }
}
