package jarray;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Common base for JArray-family data containers.  Subclasses keep ownership of
 * their storage and layout; this class only supplies numeric reductions.
 * Numeric reductions return {@code double} to avoid integral overflow.
 */
public abstract class JData implements Iterable<Object> {

    protected abstract double numericAtFlat(int index);
    protected abstract int[] statisticalShape();

    /** Number of logical elements. */
    public abstract int getSize();

    /** Alias for {@link #getSize()} suitable for aggregate code. */
    public final int count() { return getSize(); }

    public final double sum() { return reduceAll(Reduction.SUM); }
    public final double mean() { return reduceAll(Reduction.MEAN); }
    public final double median() { return reduceAll(Reduction.MEDIAN); }
    /** Returns the smallest numeric value among tied modes. */
    public final double mode() { return reduceAll(Reduction.MODE); }
    public final double min() { return reduceAll(Reduction.MIN); }
    public final double max() { return reduceAll(Reduction.MAX); }
    public final double variance() { return reduceAll(Reduction.VARIANCE); }
    public final double varianceSample() { return reduceAll(Reduction.VARIANCE_SAMPLE); }
    public final double std() { return Math.sqrt(variance()); }
    public final double stdSample() { return Math.sqrt(varianceSample()); }

    public final JArray sum(int axis) { return reduceAxis(axis, Reduction.SUM); }
    public final JArray mean(int axis) { return reduceAxis(axis, Reduction.MEAN); }
    public final JArray median(int axis) { return reduceAxis(axis, Reduction.MEDIAN); }
    public final JArray mode(int axis) { return reduceAxis(axis, Reduction.MODE); }
    public final JArray min(int axis) { return reduceAxis(axis, Reduction.MIN); }
    public final JArray max(int axis) { return reduceAxis(axis, Reduction.MAX); }
    public final JArray variance(int axis) { return reduceAxis(axis, Reduction.VARIANCE); }
    public final JArray varianceSample(int axis) { return reduceAxis(axis, Reduction.VARIANCE_SAMPLE); }
    public final JArray std(int axis) { return sqrt(reduceAxis(axis, Reduction.VARIANCE)); }
    public final JArray stdSample(int axis) { return sqrt(reduceAxis(axis, Reduction.VARIANCE_SAMPLE)); }

    private enum Reduction { SUM, MEAN, MEDIAN, MODE, MIN, MAX, VARIANCE, VARIANCE_SAMPLE }

    private double reduceAll(Reduction reduction) {
        int size = getSize();
        requireNonEmpty(size);
        double[] values = new double[size];
        for (int i = 0; i < size; i++) values[i] = numericAtFlat(i);
        return reduce(values, size, reduction);
    }

    private JArray reduceAxis(int axis, Reduction reduction) {
        int[] shape = statisticalShape();
        if (axis < 0 || axis >= shape.length) {
            throw new IllegalArgumentException("Axis " + axis + " is out of range for " + shape.length + " dimensions.");
        }
        int total = getSize();
        int expected = 1;
        for (int dimension : shape) expected = Math.multiplyExact(expected, dimension);
        if (expected != total) throw new IllegalStateException("Axis reductions require a completely filled data structure.");

        int groups = expected / shape[axis];
        if (shape[axis] == 0) throw new IllegalStateException("Cannot calculate a statistic of an empty dataset.");
        double[][] values = new double[groups][shape[axis]];
        int[] positions = new int[groups];
        for (int flat = 0; flat < total; flat++) {
            int group = groupFor(flat, shape, axis);
            values[group][positions[group]++] = numericAtFlat(flat);
        }
        double[] result = new double[groups];
        for (int i = 0; i < groups; i++) result[i] = reduce(values[i], positions[i], reduction);
        if (shape.length == 1) return JArray.fromArray(result);
        int[] resultShape = new int[shape.length - 1];
        for (int src = 0, dst = 0; src < shape.length; src++) if (src != axis) resultShape[dst++] = shape[src];
        JArray output = JArray.fromArray(result);
        return resultShape.length == 1 ? output : output.reshape(resultShape);
    }

    private static int groupFor(int flat, int[] shape, int axis) {
        int group = 0;
        for (int dimension = 0; dimension < shape.length; dimension++) {
            int coordinate = flat;
            for (int later = dimension + 1; later < shape.length; later++) coordinate /= shape[later];
            coordinate %= shape[dimension];
            if (dimension != axis) group = group * shape[dimension] + coordinate;
        }
        return group;
    }

    private static double reduce(double[] values, int size, Reduction reduction) {
        requireNonEmpty(size);
        switch (reduction) {
            case SUM: { double sum = 0; for (int i = 0; i < size; i++) sum += values[i]; return sum; }
            case MEAN: { double sum = 0; for (int i = 0; i < size; i++) sum += values[i]; return sum / size; }
            case MIN: { double min = values[0]; for (int i = 1; i < size; i++) min = Math.min(min, values[i]); return min; }
            case MAX: { double max = values[0]; for (int i = 1; i < size; i++) max = Math.max(max, values[i]); return max; }
            case MEDIAN: {
                Arrays.sort(values, 0, size);
                return size % 2 == 0 ? (values[size / 2 - 1] + values[size / 2]) / 2.0 : values[size / 2];
            }
            case MODE: {
                Map<Double, Integer> frequencies = new HashMap<>();
                double result = values[0]; int best = 0;
                for (int i = 0; i < size; i++) {
                    int frequency = frequencies.merge(values[i], 1, Integer::sum);
                    if (frequency > best || (frequency == best && Double.compare(values[i], result) < 0)) { best = frequency; result = values[i]; }
                }
                return result;
            }
            case VARIANCE:
            case VARIANCE_SAMPLE: {
                if (reduction == Reduction.VARIANCE_SAMPLE && size < 2) throw new IllegalStateException("Sample variance requires at least two values.");
                double mean = reduce(values, size, Reduction.MEAN), squared = 0;
                for (int i = 0; i < size; i++) { double delta = values[i] - mean; squared += delta * delta; }
                return squared / (reduction == Reduction.VARIANCE ? size : size - 1);
            }
            default: throw new AssertionError(reduction);
        }
    }

    private static JArray sqrt(JArray values) {
        for (int i = 0; i < values.getSize(); i++) values.setAt(i, Math.sqrt(values.getDouble(i)));
        return values;
    }

    private static void requireNonEmpty(int size) {
        if (size == 0) throw new IllegalStateException("Cannot calculate a statistic of an empty dataset.");
    }
}
