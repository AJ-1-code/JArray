package jarray.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import jarray.JArray;

/** Seeded, deterministic data builders and equivalence checks shared by all benchmarks. */
final class Data {

    static final long SEED = 42L;

    private Data() {}

    /**
     * Random ints in [1000, 1_001_000). Deliberately outside the Integer cache (-128..127):
     * small values would let ArrayList<Integer> reuse cached boxes and understate its real cost.
     */
    static int[] ints(int n) {
        Random r = new Random(SEED);
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = 1000 + r.nextInt(1_000_000);
        return a;
    }

    static double[] doubles(int n) {
        Random r = new Random(SEED);
        double[] a = new double[n];
        for (int i = 0; i < n; i++) a[i] = 1000.0 + r.nextInt(1_000_000) * 0.5;
        return a;
    }

    static String[] strings(int n) {
        String[] s = new String[n];
        for (int i = 0; i < n; i++) s[i] = "item-" + i;
        return s;
    }

    /** A random permutation of 0..n-1 (every index touched once, in random order). */
    static int[] permutation(int n) {
        int[] p = new int[n];
        for (int i = 0; i < n; i++) p[i] = i;
        Random r = new Random(SEED + 1);
        for (int i = n - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = p[i]; p[i] = p[j]; p[j] = t;
        }
        return p;
    }

    static int[] randomBelow(int count, int bound, long seed) {
        Random r = new Random(seed);
        int[] a = new int[count];
        for (int i = 0; i < count; i++) a[i] = r.nextInt(bound);
        return a;
    }

    static ArrayList<Integer> boxed(int[] a) {
        ArrayList<Integer> l = new ArrayList<>(a.length);
        for (int v : a) l.add(v);
        return l;
    }

    static ArrayList<Double> boxed(double[] a) {
        ArrayList<Double> l = new ArrayList<>(a.length);
        for (double v : a) l.add(v);
        return l;
    }

    /** Preallocated 1-D JArray filled with the typed add(int) path (no boxing). */
    static JArray jarray(int[] a) {
        JArray j = new JArray(a.length);
        for (int v : a) j.add(v);
        return j;
    }

    static JArray jarray(double[] a) {
        JArray j = new JArray(a.length);
        for (double v : a) j.add(v);
        return j;
    }

    static JArray jarray(String[] a) {
        JArray j = new JArray(a.length);
        for (String v : a) j.add(v);
        return j;
    }

    /** side*side 2-D JArray filled row-major from src (append-fill model). */
    static JArray jarray2d(int[] src, int side) {
        JArray j = new JArray(side, side);
        for (int i = 0; i < side * side; i++) j.add(src[i]);
        return j;
    }

    static int side(int n) {
        return Math.max(1, (int) Math.sqrt(n));
    }

    /** Fail fast (in @Setup, outside timing) if competing implementations disagree. */
    static void agree(String what, long... values) {
        for (long v : values) {
            if (v != values[0]) {
                throw new IllegalStateException("Benchmark equivalence check failed for " + what
                    + ": " + Arrays.toString(values));
            }
        }
    }

    /** Position-sensitive check: element i of {@code actual} (flat, logical order) must equal expected[i]. */
    static void sameElements(String what, int[] expected, JArray actual) {
        if (actual.getSize() != expected.length) {
            throw new IllegalStateException(what + ": size " + actual.getSize() + " != " + expected.length);
        }
        for (int i = 0; i < expected.length; i++) {
            if ((Integer) actual.getFlat(i) != expected[i]) {
                throw new IllegalStateException(what + ": element " + i + " differs");
            }
        }
    }

    static void sameElements(String what, int[] expected, int[] actual) {
        if (!Arrays.equals(expected, actual)) throw new IllegalStateException(what + ": arrays differ");
    }
}
