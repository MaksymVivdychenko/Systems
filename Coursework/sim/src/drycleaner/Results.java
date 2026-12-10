package drycleaner;

import petri.Sample;

/** Вихідні характеристики одного прогону. */
public class Results {
    public static final String[] QUEUES =
            {"Q1", "Q2", "Q3", "Q4п", "Q4б", "Q5"};

    public final double[] rho = new double[6];   // rho[1..5]
    public final double[] meanQueue = new double[6];
    public final int[] maxQueue = new int[6];
    public final Sample ok;      // T непошкоджених костюмів
    public final Sample damaged; // T пошкоджених костюмів

    public Results(Sample ok, Sample damaged) {
        this.ok = ok;
        this.damaged = damaged;
    }

    public long count() {
        return ok.count() + damaged.count();
    }

    public double damagedShare() {
        return (double) damaged.count() / count();
    }

    /** Середній час перебування всіх костюмів. */
    public double meanTime() {
        double sum = 0;
        for (Sample s : new Sample[]{ok, damaged})
            if (s.count() > 0) sum += s.mean() * s.count();
        return sum / count();
    }
}
