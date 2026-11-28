package jarray.bench;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/** Traversal styles. JArray's Iterable yields Object (boxed), which is its only for-each form. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class IterationBench {

    @Param({"1", "8", "32", "128", "1024", "10000", "100000", "1000000"})
    public int n;

    int[] arr;
    ArrayList<Integer> list;
    JArray ja;

    @Setup(Level.Trial)
    public void setup() {
        arr = Data.ints(n);
        list = Data.boxed(arr);
        ja = Data.jarray(arr);
        Data.agree("iteration",
            indexed_intArray(), enhanced_intArray(), indexed_arrayList(), enhanced_arrayList(),
            iterator_arrayList(), indexed_jarray(), enhanced_jarray(), iterator_jarray());
    }

    @Benchmark public long indexed_intArray() { long s = 0; for (int i = 0; i < arr.length; i++) s += arr[i]; return s; }
    @Benchmark public long enhanced_intArray() { long s = 0; for (int v : arr) s += v; return s; }

    @Benchmark public long indexed_arrayList() { long s = 0; for (int i = 0; i < list.size(); i++) s += list.get(i); return s; }
    @Benchmark public long enhanced_arrayList() { long s = 0; for (int v : list) s += v; return s; }
    @Benchmark public long iterator_arrayList() { long s = 0; Iterator<Integer> it = list.iterator(); while (it.hasNext()) s += it.next(); return s; }

    @Benchmark public long indexed_jarray() { long s = 0; for (int i = 0; i < ja.getSize(); i++) s += ja.getInt(i); return s; }
    @Benchmark public long enhanced_jarray() { long s = 0; for (Object o : ja) s += (Integer) o; return s; }
    @Benchmark public long iterator_jarray() { long s = 0; Iterator<Object> it = ja.iterator(); while (it.hasNext()) s += (Integer) it.next(); return s; }
}
