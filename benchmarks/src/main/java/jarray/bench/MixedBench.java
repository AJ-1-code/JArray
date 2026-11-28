package jarray.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.DataType;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/**
 * Mixed-type storage (Integer / Double / String cycling). Competitors are Object[] and ArrayList<Object>;
 * a primitive-only array is NOT a valid competitor here and is deliberately absent.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class MixedBench {

    @Param({"3", "30", "300", "3000", "30000", "300000"})
    public int n;   // multiples of 3 so each type appears equally often

    int[] ints;
    double[] dbls;
    String[] strs;
    Object[] objArr;
    ArrayList<Object> objList;
    JArray ja;

    @Setup(Level.Trial)
    public void setup() {
        ints = Data.ints(n);
        dbls = Data.doubles(n);
        strs = Data.strings(n);
        objArr = build_objectArray();
        objList = build_arrayListOfObject();
        ja = build_jarray();
        Data.agree("mixedBuild", objArr.length, objList.size(), ja.getSize());
        Data.agree("mixedRead", read_objectArray(), read_arrayListOfObject(), read_jarrayTyped(), read_jarrayBoxed());
    }

    private static long score(Object o) {
        if (o instanceof Integer i) return i;
        if (o instanceof Double d) return (long) (double) d;
        return ((String) o).length();
    }

    // ---- append n mixed elements (growing) ----
    @Benchmark public Object[] build_objectArray() {
        Object[] a = new Object[10]; int size = 0;
        for (int i = 0; i < n; i++) {
            if (size == a.length) a = Arrays.copyOf(a, a.length + (a.length >> 1));
            switch (i % 3) { case 0: a[size++] = ints[i]; break; case 1: a[size++] = dbls[i]; break; default: a[size++] = strs[i]; }
        }
        return Arrays.copyOf(a, size);
    }
    @Benchmark public ArrayList<Object> build_arrayListOfObject() {
        ArrayList<Object> l = new ArrayList<>();
        for (int i = 0; i < n; i++) { switch (i % 3) { case 0: l.add(ints[i]); break; case 1: l.add(dbls[i]); break; default: l.add(strs[i]); } }
        return l;
    }
    /** Uses the typed add(int)/add(double) overloads, i.e. how a JArray user would write it. */
    @Benchmark public JArray build_jarray() {
        JArray j = new JArray();
        for (int i = 0; i < n; i++) { switch (i % 3) { case 0: j.add(ints[i]); break; case 1: j.add(dbls[i]); break; default: j.add(strs[i]); } }
        return j;
    }

    // ---- read every element and fold into a checksum ----
    @Benchmark public long read_objectArray() { long s = 0; for (int i = 0; i < objArr.length; i++) s += score(objArr[i]); return s; }
    @Benchmark public long read_arrayListOfObject() { long s = 0; for (int i = 0; i < objList.size(); i++) s += score(objList.get(i)); return s; }
    /** Dispatch on getType and use typed getters: no boxing for the primitive elements. */
    @Benchmark public long read_jarrayTyped() {
        long s = 0;
        for (int i = 0; i < ja.getSize(); i++) {
            DataType t = ja.getType(i);
            if (t == DataType.INT) s += ja.getInt(i);
            else if (t == DataType.DOUBLE) s += (long) ja.getDouble(i);
            else s += ((String) ja.get(i)).length();
        }
        return s;
    }
    /** Same dispatch the other two use (get + instanceof): isolates JArray's boxing-on-read cost. */
    @Benchmark public long read_jarrayBoxed() { long s = 0; for (int i = 0; i < ja.getSize(); i++) s += score(ja.get(i)); return s; }
}
