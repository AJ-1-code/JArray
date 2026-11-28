package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/**
 * Category I (seeded, deterministic): differential tests against simple reference models.
 * The property-based jqwik variants live in the separate jqwik module.
 */
class ReferenceModelTest {

    // ---------- 1-D structural operations vs ArrayList<Object> ----------

    private static Object value(Random r, boolean uniform, Object base) {
        if (uniform && r.nextInt(12) > 0) return base;
        switch (r.nextInt(9)) {
            case 0: return r.nextInt(6);
            case 1: return (long) r.nextInt(6);
            case 2: return (double) r.nextInt(4);
            case 3: return (float) r.nextInt(4);
            case 4: return (byte) r.nextInt(4);
            case 5: return (short) r.nextInt(4);
            case 6: return (char) ('a' + r.nextInt(4));
            case 7: return r.nextBoolean();
            default: return r.nextInt(7) == 0 ? null : "s" + r.nextInt(4);
        }
    }

    @Test void randomOperationSequencesMatchArrayList() {
        for (int seed = 0; seed < 150; seed++) {
            Random r = new Random(seed);
            boolean uniform = seed % 2 == 0;
            Object base = value(r, false, null);
            JArray j = new JArray();
            List<Object> ref = new ArrayList<>();
            for (int step = 0; step < 1200; step++) {
                Object v = value(r, uniform, base);
                switch (r.nextInt(13)) {
                    case 0, 1, 2 -> { j.add(v); ref.add(v); }
                    case 3 -> { int i = r.nextInt(ref.size() + 1); j.insert(i, v); ref.add(i, v); }
                    case 4 -> { if (!ref.isEmpty()) { int i = r.nextInt(ref.size()); j.set(v, i); ref.set(i, v); } }
                    case 5 -> { if (!ref.isEmpty()) { int i = r.nextInt(ref.size()); j.removeAt(i); ref.remove(i); } }
                    case 6 -> { int a = j.removeAll(v); int b = 0; for (Iterator<Object> it = ref.iterator(); it.hasNext();) if (Objects.equals(it.next(), v)) { it.remove(); b++; } assertEquals(b, a, "seed " + seed); }
                    case 7 -> { assertEquals(ref.indexOf(v), j.indexOf(v)); assertEquals(ref.lastIndexOf(v), j.lastIndexOf(v)); assertEquals(Collections.frequency(ref, v), j.count(v)); assertEquals(ref.contains(v), j.contains(v)); }
                    case 8 -> { if (ref.size() > 1) { int a = r.nextInt(ref.size()), b = r.nextInt(ref.size()); j.swapFlat(a, b); Collections.swap(ref, a, b); } }
                    case 9 -> { if (r.nextInt(6) == 0) { j.reverse(); Collections.reverse(ref); } }
                    case 10 -> { List<Object> l = new ArrayList<>(); for (int q = r.nextInt(4); q > 0; q--) l.add(value(r, false, null)); j.addAll(l); ref.addAll(l); }
                    case 11 -> { if (r.nextInt(8) == 0) j = j.copy(); }
                    default -> { if (r.nextInt(40) == 0) { j.clear(); ref.clear(); } }
                }
                assertEquals(ref.size(), j.getSize(), "seed " + seed + " step " + step);
            }
            assertEquals(ref, j.toList(), "seed " + seed);
            for (int i = 0; i < ref.size(); i++) {
                Object e = ref.get(i);
                assertEquals(DataType.of(e), j.getType(i), "type at " + i + " seed " + seed);
            }
        }
    }

    // ---------- N-D views vs an index-mapping model ----------

    /** Reference N-D array whose cells hold the *base flat index* they alias. */
    private static final class Ref {
        final int[] shape; final int[] cells;
        Ref(int[] shape, int[] cells) { this.shape = shape; this.cells = cells; }
        static int size(int[] s) { int n = 1; for (int d : s) n *= d; return n; }
        static int[] unravel(int flat, int[] s) { int[] idx = new int[s.length]; for (int a = s.length - 1; a >= 0; a--) { idx[a] = s[a] == 0 ? 0 : flat % s[a]; flat = s[a] == 0 ? 0 : flat / s[a]; } return idx; }
        static int ravel(int[] idx, int[] s) { int f = 0; for (int a = 0; a < s.length; a++) f = f * s[a] + idx[a]; return f; }
        Ref transpose(int[] axes) {
            int[] ns = new int[shape.length]; for (int i = 0; i < ns.length; i++) ns[i] = shape[axes[i]];
            int[] nc = new int[cells.length];
            for (int f = 0; f < nc.length; f++) { int[] ni = unravel(f, ns); int[] oi = new int[ns.length]; for (int i = 0; i < ns.length; i++) oi[axes[i]] = ni[i]; nc[f] = cells[ravel(oi, shape)]; }
            return new Ref(ns, nc);
        }
        Ref slice(int axis, int s, int e, int step) {
            int[] ns = shape.clone(); ns[axis] = (e - s + step - 1) / step;
            int[] nc = new int[size(ns)];
            for (int f = 0; f < nc.length; f++) { int[] ni = unravel(f, ns); int[] oi = ni.clone(); oi[axis] = s + ni[axis] * step; nc[f] = cells[ravel(oi, shape)]; }
            return new Ref(ns, nc);
        }
        Ref select(int axis, int index) {
            int[] ns = new int[shape.length - 1]; for (int i = 0, j = 0; i < shape.length; i++) if (i != axis) ns[j++] = shape[i];
            int[] nc = new int[size(ns)];
            for (int f = 0; f < nc.length; f++) { int[] ni = unravel(f, ns); int[] oi = new int[shape.length]; for (int i = 0, j = 0; i < shape.length; i++) oi[i] = i == axis ? index : ni[j++]; nc[f] = cells[ravel(oi, shape)]; }
            return new Ref(ns, nc);
        }
    }

    private static void assertAliases(JArray leaf, Ref ref, String ctx) {
        assertArrayEquals(ref.shape, leaf.getShape(), ctx);
        assertEquals(ref.cells.length, leaf.getSize(), ctx);
        for (int f = 0; f < ref.cells.length; f++) {
            // base holds its own flat index as the value, so the leaf's value IS the aliased base index
            assertEquals(ref.cells[f], leaf.getFlat(f), ctx + " flat " + f);
            assertEquals(ref.cells[f], leaf.getInt(Ref.unravel(f, ref.shape)), ctx + " coords of " + f);
        }
    }

    @Test void randomViewChainsAliasExactlyTheModelledCells() {
        for (int seed = 0; seed < 300; seed++) {
            Random r = new Random(1000 + seed);
            int rank = 1 + r.nextInt(4);
            int[] shape = new int[rank]; for (int i = 0; i < rank; i++) shape[i] = 1 + r.nextInt(4);
            int n = Ref.size(shape);
            JArray base = new JArray(n); for (int i = 0; i < n; i++) base.add(i);
            JArray cur = rank == 1 ? base.view() : base.reshape(shape);
            int[] ident = new int[n]; for (int i = 0; i < n; i++) ident[i] = i;
            Ref ref = new Ref(shape, ident);
            StringBuilder ctx = new StringBuilder("seed " + seed + " " + Arrays.toString(shape));
            for (int step = 0; step < 5; step++) {
                int dims = ref.shape.length;
                switch (r.nextInt(3)) {
                    case 0 -> { // transpose with random permutation
                        List<Integer> p = new ArrayList<>(); for (int i = 0; i < dims; i++) p.add(i); Collections.shuffle(p, r);
                        int[] axes = p.stream().mapToInt(Integer::intValue).toArray();
                        cur = cur.transpose(axes); ref = ref.transpose(axes); ctx.append(" T").append(Arrays.toString(axes));
                    }
                    case 1 -> { // slice
                        int axis = r.nextInt(dims); int len = ref.shape[axis];
                        int s = r.nextInt(len + 1), e = s + r.nextInt(len - s + 1), step2 = 1 + r.nextInt(3);
                        cur = cur.slice(axis, s, e, step2); ref = ref.slice(axis, s, e, step2); ctx.append(" S(").append(axis).append(',').append(s).append(',').append(e).append(',').append(step2).append(')');
                    }
                    default -> { // select (needs a non-empty axis)
                        int axis = r.nextInt(dims);
                        if (dims > 1 && ref.shape[axis] > 0) { int idx = r.nextInt(ref.shape[axis]); cur = cur.select(axis, idx); ref = ref.select(axis, idx); ctx.append(" sel(").append(axis).append(',').append(idx).append(')'); }
                    }
                }
                assertAliases(cur, ref, ctx.toString());
                if (ref.cells.length > 0) { // write-through must hit exactly the aliased base cell
                    int f = r.nextInt(ref.cells.length);
                    int target = ref.cells[f];
                    int[] coords = Ref.unravel(f, ref.shape);
                    cur.setInt(-1 - seed, coords);
                    assertEquals(-1 - seed, base.getInt(target), ctx.toString());
                    cur.setInt(target, coords); // restore identity so later checks stay valid
                }
            }
            for (int i = 0; i < n; i++) assertEquals(i, base.getInt(i), "base corrupted " + ctx);
        }
    }

    @Test void copyMaterializesTheLogicalOrderOfAnyViewChain() {
        Random r = new Random(5);
        for (int t = 0; t < 100; t++) {
            int[] shape = {1 + r.nextInt(4), 1 + r.nextInt(4), 1 + r.nextInt(4)};
            int n = Ref.size(shape);
            JArray base = new JArray(n); for (int i = 0; i < n; i++) base.add(i);
            JArray v = base.reshape(shape).transpose(2, 0, 1);
            Ref ref = new Ref(shape, java.util.stream.IntStream.range(0, n).toArray()).transpose(new int[]{2, 0, 1});
            JArray c = v.copy();
            assertFalse(c.isView());
            for (int f = 0; f < n; f++) assertEquals(ref.cells[f], c.getFlat(f));
            assertEquals(v, c);
        }
    }

    @Test void flattenThenReshapeRoundTrips() {
        Random r = new Random(9);
        for (int t = 0; t < 100; t++) {
            int[] shape = {1 + r.nextInt(5), 1 + r.nextInt(5), 1 + r.nextInt(5)};
            int n = Ref.size(shape);
            JArray a = new JArray(n); for (int i = 0; i < n; i++) a.add(r.nextInt());
            assertEquals(a.copy().reshape(shape).flatten(), a);
        }
    }

    @Test void concatMatchesNaiveConcatenation() {
        Random r = new Random(11);
        for (int t = 0; t < 100; t++) {
            int axis = r.nextInt(3);
            int[] s1 = {1 + r.nextInt(3), 1 + r.nextInt(3), 1 + r.nextInt(3)};
            int[] s2 = s1.clone(); s2[axis] = 1 + r.nextInt(3);
            JArray a = filled(s1, 0), b = filled(s2, 1000);
            JArray c = a.concat(b, axis);
            int[] rs = s1.clone(); rs[axis] = s1[axis] + s2[axis];
            assertArrayEquals(rs, c.getShape());
            for (int f = 0; f < c.getSize(); f++) {
                int[] idx = Ref.unravel(f, rs);
                Object expected = idx[axis] < s1[axis] ? a.get(idx) : b.get(withAxis(idx, axis, idx[axis] - s1[axis]));
                assertEquals(expected, c.get(idx));
            }
        }
    }

    private static int[] withAxis(int[] idx, int axis, int v) { int[] c = idx.clone(); c[axis] = v; return c; }
    private static JArray filled(int[] shape, int offset) { JArray a = new JArray(shape); for (int i = 0; i < Ref.size(shape); i++) a.add(offset + i); return a; }
}
