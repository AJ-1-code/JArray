package jarray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.function.*;
import org.junit.jupiter.api.*;

/**
 * Category H: every public mutator/accessor with invalid input must throw a *predictable*
 * exception and must leave the array exactly as it was (no silent corruption).
 */
class InvalidOperationsTest {

    private record Case(String name, Class<? extends Throwable> expected, Supplier<JArray> fixture, Consumer<JArray> action) {}

    private static JArray oneD()   { return JArray.of(1, 2, 3); }
    private static JArray mixed()  { return JArray.of(1, "x", 2.5); }
    private static JArray grid()   { return JArray.of(1, 2, 3, 4, 5, 6).reshape(2, 3).copy(); }
    private static JArray partial(){ JArray p = new JArray(2, 2); p.add(1); return p; }
    private static JArray view()   { return JArray.of(1, 2, 3).view(); }
    private static JArray empty()  { return new JArray(); }

    private static Case c(String n, Class<? extends Throwable> e, Supplier<JArray> f, Consumer<JArray> a) { return new Case(n, e, f, a); }

    private static List<Case> cases() {
        Class<IndexOutOfBoundsException> IOOBE = IndexOutOfBoundsException.class;
        Class<IllegalArgumentException> IAE = IllegalArgumentException.class;
        Class<IllegalStateException> ISE = IllegalStateException.class;
        Class<UnsupportedOperationException> UOE = UnsupportedOperationException.class;
        Class<NullPointerException> NPE = NullPointerException.class;
        return List.of(
            c("get(-1)", IOOBE, InvalidOperationsTest::oneD, a -> a.get(-1)),
            c("get(size)", IOOBE, InvalidOperationsTest::oneD, a -> a.get(3)),
            c("getInt(size)", IOOBE, InvalidOperationsTest::oneD, a -> a.getInt(3)),
            c("get on empty", IOOBE, InvalidOperationsTest::empty, a -> a.get(0)),
            c("get(coords) wrong count", IAE, InvalidOperationsTest::grid, a -> a.get(0)),
            c("get(coords) too many", IAE, InvalidOperationsTest::grid, a -> a.get(0, 0, 0)),
            c("get(coords) out of range", IOOBE, InvalidOperationsTest::grid, a -> a.get(2, 0)),
            c("get(coords) negative", IOOBE, InvalidOperationsTest::grid, a -> a.get(0, -1)),
            c("get unadded element", IOOBE, InvalidOperationsTest::partial, a -> a.get(1, 1)),
            c("getFlat(size)", IOOBE, InvalidOperationsTest::grid, a -> a.getFlat(6)),
            c("getFlat(-1)", IOOBE, InvalidOperationsTest::grid, a -> a.getFlat(-1)),
            c("getInt on object", ISE, InvalidOperationsTest::mixed, a -> a.getInt(1)),
            c("getDouble on int", ISE, InvalidOperationsTest::oneD, a -> a.getDouble(0)),
            c("getType out of range", IOOBE, InvalidOperationsTest::oneD, a -> a.getType(9)),
            c("getFlatType out of range", IOOBE, InvalidOperationsTest::oneD, a -> a.getFlatType(9)),
            c("set(-1)", IOOBE, InvalidOperationsTest::oneD, a -> a.set(1, -1)),
            c("set(size)", IOOBE, InvalidOperationsTest::oneD, a -> a.set(1, 3)),
            c("setInt(size)", IOOBE, InvalidOperationsTest::oneD, a -> a.setInt(1, 3)),
            c("setFlat(size)", IOOBE, InvalidOperationsTest::grid, a -> a.setFlat(1, 6)),
            c("set(coords) wrong count", IAE, InvalidOperationsTest::grid, a -> a.set(1, 0)),
            c("removeAt(-1)", IOOBE, InvalidOperationsTest::oneD, a -> a.removeAt(-1)),
            c("removeAt(size)", IOOBE, InvalidOperationsTest::oneD, a -> a.removeAt(3)),
            c("removeAt on empty", IOOBE, InvalidOperationsTest::empty, a -> a.removeAt(0)),
            c("insert(-1)", IOOBE, InvalidOperationsTest::oneD, a -> a.insert(-1, 5)),
            c("insert(size+1)", IOOBE, InvalidOperationsTest::oneD, a -> a.insert(4, 5)),
            c("insertAll(size+1)", IOOBE, InvalidOperationsTest::oneD, a -> a.insertAll(4, List.of(1))),
            c("insertAll(-1)", IOOBE, InvalidOperationsTest::oneD, a -> a.insertAll(-1, List.of(1))),
            c("addAll(null)", NPE, InvalidOperationsTest::oneD, a -> a.addAll((Iterable<?>) null)),
            c("add to full N-D", ISE, InvalidOperationsTest::grid, a -> a.add(1)),
            c("addAll overflowing N-D", ISE, InvalidOperationsTest::partial, a -> a.addAll(List.of(1, 2, 3, 4))),
            c("insert into full N-D", ISE, InvalidOperationsTest::grid, a -> a.insert(0, 1)),
            c("swapFlat out of range", IOOBE, InvalidOperationsTest::oneD, a -> a.swapFlat(0, 3)),
            c("swap bad coords", IOOBE, InvalidOperationsTest::grid, a -> a.swap(new int[]{0, 0}, new int[]{2, 0})),
            c("swap wrong count", IAE, InvalidOperationsTest::grid, a -> a.swap(new int[]{0}, new int[]{0, 0})),
            c("reshape wrong total", IAE, InvalidOperationsTest::grid, a -> a.reshape(4, 2)),
            c("reshape two inferred", IAE, InvalidOperationsTest::grid, a -> a.reshape(-1, -1)),
            c("reshape negative", IAE, InvalidOperationsTest::grid, a -> a.reshape(-2, 3)),
            c("reshape empty shape", IAE, InvalidOperationsTest::grid, a -> a.reshape()),
            c("reshape null shape", IAE, InvalidOperationsTest::grid, a -> a.reshape((int[]) null)),
            c("reshape zero with inference", IAE, InvalidOperationsTest::grid, a -> a.reshape(0, -1)),
            c("reshape partial array", ISE, InvalidOperationsTest::partial, a -> a.reshape(4)),
            c("view of partial array", ISE, InvalidOperationsTest::partial, JArray::view),
            c("transpose of partial array", ISE, InvalidOperationsTest::partial, JArray::transpose),
            c("slice bad axis", IAE, InvalidOperationsTest::grid, a -> a.slice(2, 0, 1)),
            c("slice negative start", IOOBE, InvalidOperationsTest::grid, a -> a.slice(0, -1, 1)),
            c("slice end too large", IOOBE, InvalidOperationsTest::grid, a -> a.slice(0, 0, 3)),
            c("slice start>end", IOOBE, InvalidOperationsTest::oneD, a -> a.slice(2, 1)),
            c("slice step 0", IAE, InvalidOperationsTest::grid, a -> a.slice(0, 0, 1, 0)),
            c("slice step negative", IAE, InvalidOperationsTest::grid, a -> a.slice(0, 0, 1, -1)),
            c("select bad axis", IAE, InvalidOperationsTest::grid, a -> a.select(2, 0)),
            c("select index too large", IOOBE, InvalidOperationsTest::grid, a -> a.select(0, 2)),
            c("select negative", IOOBE, InvalidOperationsTest::grid, a -> a.select(0, -1)),
            c("squeeze non-unit axis", IAE, InvalidOperationsTest::grid, a -> a.squeeze(0)),
            c("squeeze bad axis", IAE, InvalidOperationsTest::grid, a -> a.squeeze(5)),
            c("expandDims too large", IAE, InvalidOperationsTest::grid, a -> a.expandDims(3)),
            c("expandDims negative", IAE, InvalidOperationsTest::grid, a -> a.expandDims(-1)),
            c("transpose wrong axis count", IAE, InvalidOperationsTest::grid, a -> a.transpose(0)),
            c("transpose duplicate axis", IAE, InvalidOperationsTest::grid, a -> a.transpose(0, 0)),
            c("transpose axis out of range", IAE, InvalidOperationsTest::grid, a -> a.transpose(0, 2)),
            c("transpose null axes", IAE, InvalidOperationsTest::grid, a -> a.transpose((int[]) null)),
            c("concat dimension mismatch", IAE, InvalidOperationsTest::grid, a -> a.concat(JArray.of(1, 2, 3))),
            c("concat shape mismatch", IAE, InvalidOperationsTest::grid, a -> a.concat(JArray.of(1, 2, 3, 4).reshape(2, 2).copy(), 0)),
            c("concat bad axis", IAE, InvalidOperationsTest::grid, a -> a.concat(grid(), 5)),
            c("concat null", NPE, InvalidOperationsTest::grid, a -> a.concat(null)),
            c("concat partial", ISE, InvalidOperationsTest::grid, a -> a.concat(partial())),
            c("setShape empty", IAE, InvalidOperationsTest::oneD, a -> a.setShape()),
            c("setShape negative", IAE, InvalidOperationsTest::oneD, a -> a.setShape(-1, 3)),
            c("setShape too small", IAE, InvalidOperationsTest::grid, a -> a.setShape(2, 2)),
            c("setShape 1D wrong length", IAE, InvalidOperationsTest::oneD, a -> a.setShape(5)),
            c("view.add", UOE, InvalidOperationsTest::view, a -> a.add(1)),
            c("view.insert", UOE, InvalidOperationsTest::view, a -> a.insert(0, 1)),
            c("view.addAll", UOE, InvalidOperationsTest::view, a -> a.addAll(List.of(1))),
            c("view.removeAt", UOE, InvalidOperationsTest::view, a -> a.removeAt(0)),
            c("view.remove(value)", UOE, InvalidOperationsTest::view, a -> a.remove(1)),
            c("view.removeAll", UOE, InvalidOperationsTest::view, a -> a.removeAll(1)),
            c("view.clear", UOE, InvalidOperationsTest::view, JArray::clear),
            c("view.ensureCapacity", UOE, InvalidOperationsTest::view, a -> a.ensureCapacity(10)),
            c("view.setShape", UOE, InvalidOperationsTest::view, a -> a.setShape(3)),
            c("fixture iterator past end", NoSuchElementException.class, InvalidOperationsTest::oneD, a -> { Iterator<Object> it = a.iterator(); while (true) it.next(); })
        );
    }

    @TestFactory
    Collection<DynamicTest> invalidOperationsFailPredictablyAndLeaveStateUntouched() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Case cs : cases()) {
            tests.add(DynamicTest.dynamicTest(cs.name, () -> {
                JArray target = cs.fixture.get();
                String before = snapshot(target);
                assertThrows(cs.expected, () -> cs.action.accept(target), cs.name);
                if (!target.isView()) assertEquals(before, snapshot(target), "state changed by failed call: " + cs.name);
            }));
        }
        return tests;
    }

    private static String snapshot(JArray a) {
        StringBuilder sb = new StringBuilder();
        sb.append(Arrays.toString(a.getShape())).append(a.getSize()).append(':');
        for (int i = 0; i < a.getSize(); i++) sb.append(a.getFlat(i)).append(a.getFlatType(i)).append(',');
        return sb.toString();
    }

    @Test void staleViewRejectsEveryAccess() {
        JArray owner = JArray.of(1, 2, 3, 4);
        JArray v = owner.view();
        owner.removeAt(0);
        assertThrows(ConcurrentModificationException.class, () -> v.get(0));
        assertThrows(ConcurrentModificationException.class, () -> v.getInt(0));
        assertThrows(ConcurrentModificationException.class, () -> v.set(1, 0));
        assertThrows(ConcurrentModificationException.class, () -> v.getFlat(0));
        assertThrows(ConcurrentModificationException.class, () -> v.indexOf(1));
        assertThrows(ConcurrentModificationException.class, v::iterator);
        assertThrows(ConcurrentModificationException.class, () -> v.slice(0, 1));
    }

    @Test void iteratorDetectsStructuralModification() {
        JArray a = JArray.of(1, 2, 3);
        Iterator<Object> it = a.iterator();
        it.next();
        a.add(4);
        assertThrows(ConcurrentModificationException.class, it::next);
    }

    @Test void equalsHandlesNullAndForeignTypes() {
        JArray a = JArray.of(1);
        assertNotEquals(null, a);
        assertNotEquals("x", a);
        assertEquals(a, a);
    }
}
