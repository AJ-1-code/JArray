package jarray.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import jarray.JArray;
import org.openjdk.jmh.annotations.*;

/** The same core operations for double (primitive) and String (object) element types. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(value = 3, jvmArgsAppend = {"-Xms2g", "-Xmx2g"})
public class TypedBench {

    @Param({"8", "1024", "100000", "1000000"})
    public int n;

    double[] d; ArrayList<Double> dl; JArray dj;
    String[] s; ArrayList<String> sl; JArray sj;
    int[] perm;

    @Setup(Level.Trial)
    public void setup() {
        d = Data.doubles(n); dl = Data.boxed(d); dj = Data.jarray(d);
        s = Data.strings(n); sl = new ArrayList<>(Arrays.asList(s)); sj = Data.jarray(s);
        perm = Data.permutation(n);
        Data.agree("doubleSeq", doubleSeqRead_doubleArray() == doubleSeqRead_arrayList() ? 1 : 0, doubleSeqRead_jarray() == doubleSeqRead_arrayList() ? 1 : 0, 1);
        Data.agree("doubleRandom", Double.doubleToLongBits(doubleRandomRead_doubleArray()), Double.doubleToLongBits(doubleRandomRead_arrayList()), Double.doubleToLongBits(doubleRandomRead_jarray()));
        Data.agree("stringRandom", stringRandomRead_stringArray(), stringRandomRead_arrayList(), stringRandomRead_jarray());
        Data.agree("doubleAppend", doubleAppendGrow_doubleArray(), doubleAppendGrow_arrayList(), doubleAppendGrow_jarray());
        Data.agree("stringAppend", stringAppendGrow_stringArray(), stringAppendGrow_arrayList(), stringAppendGrow_jarray());
    }

    // ---- double ----
    @Benchmark public double doubleSeqRead_doubleArray() { double t = 0; for (int i = 0; i < n; i++) t += d[i]; return t; }
    @Benchmark public double doubleSeqRead_arrayList() { double t = 0; for (int i = 0; i < n; i++) t += dl.get(i); return t; }
    @Benchmark public double doubleSeqRead_jarray() { double t = 0; for (int i = 0; i < n; i++) t += dj.getDouble(i); return t; }

    @Benchmark public double doubleRandomRead_doubleArray() { double t = 0; for (int k = 0; k < n; k++) t += d[perm[k]]; return t; }
    @Benchmark public double doubleRandomRead_arrayList() { double t = 0; for (int k = 0; k < n; k++) t += dl.get(perm[k]); return t; }
    @Benchmark public double doubleRandomRead_jarray() { double t = 0; for (int k = 0; k < n; k++) t += dj.getDouble(perm[k]); return t; }

    @Benchmark public long doubleAppendGrow_doubleArray() {
        double[] a = new double[10]; int size = 0;
        for (int i = 0; i < n; i++) { if (size == a.length) a = Arrays.copyOf(a, a.length + (a.length >> 1)); a[size++] = d[i]; }
        return Double.doubleToLongBits(a[size - 1]) + size;
    }
    @Benchmark public long doubleAppendGrow_arrayList() { ArrayList<Double> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(d[i]); return Double.doubleToLongBits(l.get(n - 1)) + l.size(); }
    @Benchmark public long doubleAppendGrow_jarray() { JArray j = new JArray(); for (int i = 0; i < n; i++) j.add(d[i]); return Double.doubleToLongBits(j.getDouble(n - 1)) + j.getSize(); }

    // ---- String ----
    @Benchmark public long stringRandomRead_stringArray() { long t = 0; for (int k = 0; k < n; k++) t += s[perm[k]].length(); return t; }
    @Benchmark public long stringRandomRead_arrayList() { long t = 0; for (int k = 0; k < n; k++) t += sl.get(perm[k]).length(); return t; }
    @Benchmark public long stringRandomRead_jarray() { long t = 0; for (int k = 0; k < n; k++) t += ((String) sj.get(perm[k])).length(); return t; }

    @Benchmark public long stringAppendGrow_stringArray() {
        String[] a = new String[10]; int size = 0;
        for (int i = 0; i < n; i++) { if (size == a.length) a = Arrays.copyOf(a, a.length + (a.length >> 1)); a[size++] = s[i]; }
        return a[size - 1].length() + size;
    }
    @Benchmark public long stringAppendGrow_arrayList() { ArrayList<String> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(s[i]); return l.get(n - 1).length() + l.size(); }
    @Benchmark public long stringAppendGrow_jarray() { JArray j = new JArray(); for (int i = 0; i < n; i++) j.add(s[i]); return ((String) j.get(n - 1)).length() + j.getSize(); }
}
