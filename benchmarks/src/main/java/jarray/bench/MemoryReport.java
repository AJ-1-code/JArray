package jarray.bench;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.function.IntFunction;
import jarray.JArray;

/**
 * Memory report (not a JMH benchmark). Distinguishes three different quantities:
 *
 *  1. ALLOCATED bytes (com.sun.management.ThreadMXBean#getThreadAllocatedBytes): everything allocated on
 *     the thread while building, including garbage from growth. Exact, GC-independent.
 *  2. RETAINED bytes: heap growth, after full GCs, caused by keeping the structure alive. For Integer/Double
 *     lists this includes the boxed element objects (they exist only because of the list), but never the
 *     shared String instances (they exist regardless of container).
 *  3. SHALLOW instance overhead: allocation cost of an empty / 1-element container (see "instance overhead").
 *
 * Run with a fixed serial collector for stable numbers, e.g.:
 *   java -Xms3g -Xmx3g -XX:+UseSerialGC -cp ... jarray.bench.MemoryReport [maxN]
 * Values are approximate (heap accounting is TLAB/GC dependent); compare ratios, not last digits.
 */
public final class MemoryReport {

    private static final com.sun.management.ThreadMXBean MX =
        (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static volatile Object keep;

    private MemoryReport() {}

    // ---------- measurement primitives ----------

    private static long used() {
        Runtime r = Runtime.getRuntime();
        return r.totalMemory() - r.freeMemory();
    }

    private static void settle() {
        for (int i = 0; i < 4; i++) { System.gc(); try { Thread.sleep(15); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
    }

    private static long allocated(Runnable r) {
        long id = Thread.currentThread().getId();
        long b = MX.getThreadAllocatedBytes(id);
        r.run();
        return MX.getThreadAllocatedBytes(id) - b;
    }

    /** Median retained bytes of ONE structure built by f.apply(n). */
    private static double retained(IntFunction<Object> f, int n, int reps) {
        long[] d = new long[reps];
        for (int k = 0; k < reps; k++) {
            keep = null; settle();
            long before = used();
            keep = f.apply(n);
            settle();
            d[k] = used() - before;
        }
        keep = null;
        Arrays.sort(d);
        return d[reps / 2];
    }

    /** Per-instance retained bytes for tiny structures: hold COPIES instances, subtract the holder array. */
    private static double retainedPerInstance(IntFunction<Object> f, int n) {
        final int copies = 20_000;
        keep = null; settle();
        long b0 = used();
        Object[] empty = new Object[copies];
        keep = empty; settle();
        long holder = used() - b0;
        keep = null; settle();
        long b1 = used();
        Object[] h = new Object[copies];
        for (int i = 0; i < copies; i++) h[i] = f.apply(n);
        keep = h; settle();
        long total = used() - b1;
        keep = null;
        return (total - holder) / (double) copies;
    }

    // ---------- builders (identical element data for every implementation) ----------

    private static int[] ints;
    private static double[] dbls;
    private static String[] strs;

    private static Object intArrayFixed(int n) { return Arrays.copyOf(ints, n); }
    private static Object intArrayGrown(int n) { int[] a = new int[10]; int s = 0; for (int i = 0; i < n; i++) { if (s == a.length) a = Arrays.copyOf(a, a.length + (a.length >> 1)); a[s++] = ints[i]; } return a; }
    private static Object listGrown(int n) { ArrayList<Integer> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(ints[i]); return l; }
    private static Object listPrealloc(int n) { ArrayList<Integer> l = new ArrayList<>(n); for (int i = 0; i < n; i++) l.add(ints[i]); return l; }
    private static Object jaGrown(int n) { JArray j = new JArray(); for (int i = 0; i < n; i++) j.add(ints[i]); return j; }
    private static Object jaPrealloc(int n) { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(ints[i]); return j; }

    private static Object dblArrayFixed(int n) { return Arrays.copyOf(dbls, n); }
    private static Object dblList(int n) { ArrayList<Double> l = new ArrayList<>(n); for (int i = 0; i < n; i++) l.add(dbls[i]); return l; }
    private static Object dblJa(int n) { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(dbls[i]); return j; }

    private static Object strArrayFixed(int n) { return Arrays.copyOf(strs, n); }
    private static Object strList(int n) { ArrayList<String> l = new ArrayList<>(n); for (int i = 0; i < n; i++) l.add(strs[i]); return l; }
    private static Object strJa(int n) { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(strs[i]); return j; }

    private static Object ja2dPrealloc(int side) { JArray j = new JArray(side, side); for (int i = 0; i < side * side; i++) j.add(ints[i]); return j; }
    private static Object grid2d(int side) { int[][] g = new int[side][side]; for (int i = 0; i < side * side; i++) g[i / side][i % side] = ints[i]; return g; }

    private record Impl(String name, IntFunction<Object> build) {}

    public static void main(String[] args) {
        int maxN = args.length > 0 ? Integer.parseInt(args[0]) : 1_000_000;
        ints = Data.ints(maxN);
        dbls = Data.doubles(maxN);
        strs = Data.strings(maxN);

        System.out.println("# JArray memory report");
        System.out.println();
        System.out.println("JVM: " + System.getProperty("java.vm.name") + " " + System.getProperty("java.version")
            + " | max heap " + Runtime.getRuntime().maxMemory() / (1 << 20) + " MiB | args: "
            + ManagementFactory.getRuntimeMXBean().getInputArguments());
        System.out.println();

        // 1. per-instance overhead
        System.out.println("## 1. Per-instance overhead (bytes)");
        System.out.println();
        System.out.println("| structure | allocated (empty) | retained (empty) | allocated (1 int) | retained (1 int) | retained (8 ints) |");
        System.out.println("|---|---:|---:|---:|---:|---:|");
        Impl[] small = {
            new Impl("int[] (fixed)", n -> new int[n]),
            new Impl("ArrayList<Integer>", n -> { ArrayList<Integer> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(ints[i]); return l; }),
            new Impl("JArray", n -> { JArray j = new JArray(); for (int i = 0; i < n; i++) j.add(ints[i]); return j; }),
        };
        for (Impl im : small) {
            allocated(() -> { for (int i = 0; i < 50_000; i++) keep = im.build.apply(1); }); // warm
            double a0 = allocated(() -> { for (int i = 0; i < 100_000; i++) keep = im.build.apply(0); }) / 100_000.0;
            double a1 = allocated(() -> { for (int i = 0; i < 100_000; i++) keep = im.build.apply(1); }) / 100_000.0;
            System.out.printf("| %s | %.0f | %.0f | %.0f | %.0f | %.0f |%n", im.name, a0,
                retainedPerInstance(im.build, 0), a1, retainedPerInstance(im.build, 1), retainedPerInstance(im.build, 8));
        }

        // 2. int storage scaling
        System.out.println();
        System.out.println("## 2. int storage: retained bytes per element (and total KiB)");
        System.out.println();
        Impl[] intImpls = {
            new Impl("int[] fixed", MemoryReport::intArrayFixed),
            new Impl("int[] grown x1.5", MemoryReport::intArrayGrown),
            new Impl("ArrayList<Integer> grown", MemoryReport::listGrown),
            new Impl("ArrayList<Integer>(n)", MemoryReport::listPrealloc),
            new Impl("JArray grown", MemoryReport::jaGrown),
            new Impl("JArray(n) prealloc", MemoryReport::jaPrealloc),
        };
        table(intImpls, maxN, new int[]{100, 1_000, 10_000, 100_000, 1_000_000});

        System.out.println();
        System.out.println("## 3. double storage");
        System.out.println();
        table(new Impl[]{ new Impl("double[] fixed", MemoryReport::dblArrayFixed), new Impl("ArrayList<Double>(n)", MemoryReport::dblList), new Impl("JArray(n)", MemoryReport::dblJa) },
            maxN, new int[]{1_000, 100_000, 1_000_000});

        System.out.println();
        System.out.println("## 4. String storage (container only; String instances shared and excluded)");
        System.out.println();
        table(new Impl[]{ new Impl("String[]", MemoryReport::strArrayFixed), new Impl("ArrayList<String>(n)", MemoryReport::strList), new Impl("JArray(n)", MemoryReport::strJa) },
            maxN, new int[]{1_000, 100_000, 1_000_000});

        System.out.println();
        System.out.println("## 5. 2-D (side x side ints), retained bytes per element");
        System.out.println();
        int[] sides = {4, 32, 316, 1000};
        System.out.println("| structure | " + join(sides, s -> s + "x" + s) + " |");
        System.out.println("|---|" + "---:|".repeat(sides.length));
        for (Impl im : new Impl[]{ new Impl("int[][]", MemoryReport::grid2d), new Impl("JArray 2-D", MemoryReport::ja2dPrealloc) }) {
            StringBuilder row = new StringBuilder("| " + im.name + " |");
            for (int s : sides) {
                if (s * s > maxN) { row.append(" n/a |"); continue; }
                double per = s * s < 5_000 ? retainedPerInstance(im.build, s) / (s * s) : retained(im.build, s, 5) / (s * s);
                row.append(String.format(" %.2f |", per));
            }
            System.out.println(row);
        }

        System.out.println();
        System.out.println("## 6. Allocation during build (bytes allocated per element, incl. growth garbage)");
        System.out.println();
        System.out.println("| structure | 1,000 | 100,000 | 1,000,000 |");
        System.out.println("|---|---:|---:|---:|");
        for (Impl im : intImpls) {
            StringBuilder row = new StringBuilder("| " + im.name + " |");
            for (int n : new int[]{1_000, 100_000, 1_000_000}) {
                if (n > maxN) { row.append(" n/a |"); continue; }
                for (int w = 0; w < 3; w++) keep = im.build.apply(n); // warm
                double per = allocated(() -> keep = im.build.apply(n)) / (double) n;
                row.append(String.format(" %.2f |", per));
            }
            System.out.println(row);
        }
        keep = null;
    }

    private static void table(Impl[] impls, int maxN, int[] sizes) {
        System.out.println("| structure | " + join(sizes, n -> String.format("%,d", n)) + " |");
        System.out.println("|---|" + "---:|".repeat(sizes.length));
        for (Impl im : impls) {
            StringBuilder row = new StringBuilder("| " + im.name + " |");
            for (int n : sizes) {
                if (n > maxN) { row.append(" n/a |"); continue; }
                double total = n <= 1_000 ? retainedPerInstance(im.build, n) : retained(im.build, n, 5);
                row.append(String.format(" %.2f B/elem (%,.0f KiB) |", total / n, total / 1024.0));
            }
            System.out.println(row);
        }
    }

    private static String join(int[] a, java.util.function.IntFunction<String> f) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(" | "); sb.append(f.apply(a[i])); }
        return sb.toString();
    }
}
