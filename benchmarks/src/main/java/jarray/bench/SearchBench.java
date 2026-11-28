package jarray.bench;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/** Linear search family. The README's biggest claimed win (unsuccessful search) lives here. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class SearchBench {

    @Param({"8", "128", "1024", "10000", "100000", "1000000"})
    public int n;

    int[] arr;
    ArrayList<Integer> list;
    JArray ja;
    int missing = -1;   // never present (data values are >= 1000)
    int present;        // value stored at index n-1 (and possibly earlier)

    @Setup(Level.Trial)
    public void setup() {
        arr = Data.ints(n);
        list = Data.boxed(arr);
        ja = Data.jarray(arr);
        present = arr[n - 1];
        Data.agree("indexOfMissing", indexOfMissing_intArray(), indexOfMissing_arrayList(), indexOfMissing_jarray());
        Data.agree("indexOfPresent", indexOfPresent_intArray(), indexOfPresent_arrayList(), indexOfPresent_jarray());
        Data.agree("lastIndexOf", lastIndexOf_intArray(), lastIndexOf_arrayList(), lastIndexOf_jarray());
        Data.agree("count", count_intArray(), count_arrayList(), count_jarray());
        Data.agree("contains", contains_intArray() ? 1 : 0, contains_arrayList() ? 1 : 0, contains_jarray() ? 1 : 0);
    }

    @Benchmark public int indexOfMissing_intArray() { int t = missing; for (int i = 0; i < arr.length; i++) if (arr[i] == t) return i; return -1; }
    @Benchmark public int indexOfMissing_arrayList() { return list.indexOf(missing); }
    @Benchmark public int indexOfMissing_jarray()    { return ja.indexOf(missing); }

    @Benchmark public int indexOfPresent_intArray() { int t = present; for (int i = 0; i < arr.length; i++) if (arr[i] == t) return i; return -1; }
    @Benchmark public int indexOfPresent_arrayList() { return list.indexOf(present); }
    @Benchmark public int indexOfPresent_jarray()    { return ja.indexOf(present); }

    @Benchmark public int lastIndexOf_intArray() { int t = missing; for (int i = arr.length - 1; i >= 0; i--) if (arr[i] == t) return i; return -1; }
    @Benchmark public int lastIndexOf_arrayList() { return list.lastIndexOf(missing); }
    @Benchmark public int lastIndexOf_jarray()    { return ja.lastIndexOf(missing); }

    @Benchmark public int count_intArray() { int t = present; int c = 0; for (int i = 0; i < arr.length; i++) if (arr[i] == t) c++; return c; }
    @Benchmark public int count_arrayList() { int t = present; int c = 0; for (int i = 0; i < list.size(); i++) if (list.get(i) == t) c++; return c; }
    @Benchmark public int count_jarray()    { return ja.count(present); }

    @Benchmark public boolean contains_intArray() { int t = missing; for (int v : arr) if (v == t) return true; return false; }
    @Benchmark public boolean contains_arrayList() { return list.contains(missing); }
    @Benchmark public boolean contains_jarray()    { return ja.contains(missing); }
}
