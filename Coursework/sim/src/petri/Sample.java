package petri;

import java.util.Arrays;

/** Вибіркова статистика за формулами Велфорда. */
public class Sample {
    private double[] values = new double[16];
    private int n;
    private double mean;
    private double sumSq;    // сума квадратів відхилень
    private double min = Double.POSITIVE_INFINITY;
    private double max = Double.NEGATIVE_INFINITY;

    public void add(double x) {
        if (n == values.length)
            values = Arrays.copyOf(values, 2 * n);
        values[n] = x;
        n++;
        double d = x - mean;
        mean += d / n;
        sumSq += d * (x - mean);
        min = Math.min(min, x);
        max = Math.max(max, x);
    }

    public long count() {
        return n;
    }

    /** Значення з номером i, починаючи з нуля. */
    public double get(int i) {
        return values[i];
    }

    public double mean() {
        return n > 0 ? mean : Double.NaN;
    }

    public double stdDev() {
        return n > 1 ? Math.sqrt(sumSq / (n - 1)) : Double.NaN;
    }

    public double min() {
        return n > 0 ? min : Double.NaN;
    }

    public double max() {
        return n > 0 ? max : Double.NaN;
    }
}
