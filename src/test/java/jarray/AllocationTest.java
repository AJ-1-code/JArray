package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Allocation guards (exact, GC-independent, via the per-thread allocation counter).
 * They pin the two memory defects found in the audit:
 *  - H11: N-D arrays never preallocated (14.6 B/elem to build a 1000x1000 int grid instead of ~4);
 *  - per-instance footprint (204 B for an empty JArray).
 */
class AllocationTest {

    private static com.sun.management.ThreadMXBean mx;

    @BeforeAll static void init() {
        java.lang.management.ThreadMXBean t = ManagementFactory.getThreadMXBean();
        Assumptions.assumeTrue(t instanceof com.sun.management.ThreadMXBean
            && ((com.sun.management.ThreadMXBean) t).isThreadAllocatedMemorySupported(),
            "thread allocation counter not supported on this JVM");
        mx = (com.sun.management.ThreadMXBean) t;
    }

    private static long allocated(Runnable r) {
        long id = Thread.currentThread().getId();
        for (int i = 0; i < 3; i++) r.run();               // warm up / JIT
        long b = mx.getThreadAllocatedBytes(id);
        r.run();
        return mx.getThreadAllocatedBytes(id) - b;
    }

    @Test void ndConstructorPreallocatesSoFillingDoesNotRegrow() {
        int side = 1000, n = side * side;
        long bytes = allocated(() -> { JArray j = new JArray(side, side); for (int i = 0; i < n; i++) j.add(i); });
        // exact need is 4 bytes/element (+ small fixed overhead); the defect allocated ~14.6 bytes/element
        assertTrue(bytes < 4.3 * n, "allocated " + bytes + " B (" + (bytes / (double) n) + " B/elem)");
    }

    @Test void filledAllocatesOnlyWhatTheGridNeeds() {
        int side = 1000, n = side * side;
        long bytes = allocated(() -> JArray.filled(0, side, side));
        assertTrue(bytes < 4.3 * n, "allocated " + bytes + " B (" + (bytes / (double) n) + " B/elem)");
    }

    @Test void ndAndOneDimensionalPreallocationCostTheSame() {
        int side = 500, n = side * side;
        long nd = allocated(() -> { JArray j = new JArray(side, side); for (int i = 0; i < n; i++) j.add(i); });
        long oneD = allocated(() -> { JArray j = new JArray(n); for (int i = 0; i < n; i++) j.add(i); });
        assertTrue(nd < oneD * 1.05 + 1024, "N-D " + nd + " B vs 1-D " + oneD + " B");
    }

    @Test void concatAllocatesAboutTheResultSize() {
        int side = 500, n = side * side;
        JArray m = JArray.filled(1, side, side);
        long bytes = allocated(() -> m.concat(m));
        assertTrue(bytes < 4.4 * (2 * n), "concat allocated " + bytes + " B for a " + (8L * n) + " B result");
    }

    @Test void transposedCopyAllocatesAboutTheResultSize() {
        int side = 500, n = side * side;
        JArray m = JArray.filled(1, side, side);
        long bytes = allocated(() -> m.transpose().copy());
        assertTrue(bytes < 4.4 * n, "transpose copy allocated " + bytes + " B for a " + (4L * n) + " B result");
    }

    @Test void emptyInstanceFootprintStaysSmall() {
        long bytes = allocated(() -> { for (int i = 0; i < 1000; i++) new JArray(); }) / 1000;
        // Baseline: ~204 B (JArray + Storage + two int[1]). After lazy mixed-mode counters and a shared
        // 1-D stride array: ~144 B (the old constructor also allocated a throwaway int[0]). Guard against growing back.
        assertTrue(bytes <= 152, "empty JArray allocates " + bytes + " B");
    }

    @Test void oneElementInstanceFootprintStaysSmall() {
        long bytes = allocated(() -> { for (int i = 0; i < 1000; i++) { JArray j = new JArray(); j.add(i); } }) / 1000;
        assertTrue(bytes <= 208, "JArray holding one int allocates " + bytes + " B");   // baseline ~256 B, now ~200 B
    }
}
