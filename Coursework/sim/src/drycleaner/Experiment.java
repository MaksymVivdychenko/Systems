package drycleaner;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;
import petri.Sample;

/** Серія прогонів моделі з однаковими вхідними змінними. */
public class Experiment {
    // квантилі Стьюдента для довірчої ймовірності 0,95
    private static final double[] T = {12.706, 4.303, 3.182,
            2.776, 2.571, 2.447, 2.365, 2.306, 2.262, 2.228,
            2.201, 2.179, 2.160, 2.145, 2.131, 2.120, 2.110,
            2.101, 2.093, 2.086, 2.080, 2.074, 2.069, 2.064,
            2.060, 2.056, 2.052, 2.048, 2.045, 2.042};

    // назви граф таблиці з результатами прогонів
    private static final String[] COLUMNS = {
            "експеримент", "прогін",
            "Nок", "Tок", "СКВ Tок", "min Tок", "max Tок",
            "Nпш", "Tпш", "СКВ Tпш", "min Tпш", "max Tпш",
            "Q1", "Q2", "Q3", "Q4п", "Q4б", "Q5",
            "max Q1", "max Q2", "max Q3",
            "max Q4п", "max Q4б", "max Q5",
            "rho1", "rho2", "rho3", "rho4", "rho5"};

    private final List<Results> runs = new ArrayList<>();

    public Experiment(Parameters p) {
        Random seeds = new Random(p.seed);
        for (int i = 0; i < p.runs; i++)
            runs.add(new DryCleaner(p, seeds.nextLong()).run());
    }

    /** Порожня таблиця для результатів прогонів. */
    public static Table runsTable() {
        return new Table(COLUMNS);
    }

    /** Додає в таблицю результати кожного прогону. */
    public void addRuns(Table table, String name) {
        for (int i = 0; i < runs.size(); i++) {
            Results r = runs.get(i);
            List<String> row = new ArrayList<>();
            row.add(name);
            row.add(String.valueOf(i + 1));
            for (Sample s : new Sample[]{r.ok, r.damaged}) {
                row.add(String.valueOf(s.count()));
                for (double x : new double[]{s.mean(),
                        s.stdDev(), s.min(), s.max()})
                    row.add(Verification.num(4, x));
            }
            for (double x : r.meanQueue)
                row.add(Verification.num(4, x));
            for (int x : r.maxQueue)
                row.add(String.valueOf(x));
            for (int k = 1; k <= 5; k++)
                row.add(Verification.num(4, r.rho[k]));
            table.row(row.toArray(new String[0]));
        }
    }

    /** Значення характеристики в усіх прогонах. */
    private Sample sample(ToDoubleFunction<Results> f) {
        Sample s = new Sample();
        for (Results r : runs) s.add(f.applyAsDouble(r));
        return s;
    }

    public double mean(ToDoubleFunction<Results> f) {
        return sample(f).mean();
    }

    public double stdDev(ToDoubleFunction<Results> f) {
        return sample(f).stdDev();
    }

    /** Напівширина довірчого інтервалу середнього. */
    public double halfWidth(ToDoubleFunction<Results> f) {
        int n = runs.size();
        if (n < 2) return Double.NaN;
        double t = n - 1 <= T.length ? T[n - 2] : 1.96;
        return t * sample(f).stdDev() / Math.sqrt(n);
    }
}
