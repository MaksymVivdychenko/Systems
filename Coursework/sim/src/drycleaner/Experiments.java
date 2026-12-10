package drycleaner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.function.ToDoubleFunction;
import petri.Sample;

/**
 * Експериментальне дослідження. Таблиці розділів 4 і 5
 * зберігаються у файли теки results.
 */
public class Experiments {
    private static final Path DIR = Path.of("results");
    private static final int PILOTS = 10;   // пробні прогони
    // окремі значення для тексту розділу
    private static final Table VALUES =
            new Table("назва", "значення");
    // результати всіх прогонів
    private static final Table RUNS = Experiment.runsTable();

    public static void main(String[] args) throws IOException {
        Files.createDirectories(DIR);
        transientPeriod();
        warmup();
        Experiment base = run("");
        pilot();
        times(base);
        queues(base);
        loads(base);
        law();
        arrival();
        regression();
        proposals(base);
        VALUES.save(DIR.resolve("exp_values.csv"));
        RUNS.save(DIR.resolve("exp_runs.csv"));
    }

    /** Середній час на [0; t] у пробних прогонах. */
    private static void transientPeriod() throws IOException {
        String[] header = new String[PILOTS + 1];
        header[0] = "t";
        for (int i = 1; i <= PILOTS; i++)
            header[i] = "прогін " + i;
        Table table = new Table(header);
        Random random = new Random(1);
        long[] seeds = random.longs(PILOTS).toArray();
        double eps = 2;
        int step = 2000;
        int moment = step;      // звідси виконується умова
        for (int t = step; t <= 300_000; t += step) {
            Parameters p = parse("warm=0 end=" + t);
            String[] row = new String[PILOTS + 1];
            row[0] = String.valueOf(t);
            double min = Double.POSITIVE_INFINITY;
            double max = 0;
            for (int i = 0; i < PILOTS; i++) {
                // прогін з меншим end є початком довшого
                double y = new DryCleaner(p, seeds[i])
                        .run().ok.mean();
                row[i + 1] = num(3, y);
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
            if (max - min >= eps) moment = t + step;
            table.row(row);
        }
        table.save(DIR.resolve("exp_transient.csv"));
        VALUES.row("T", num(0, moment));
    }

    /** Вплив тривалості перехідного періоду. */
    private static void warmup() throws IOException {
        Table table = new Table("перехідний період", "Tок",
                "Tпш", "rho1");
        for (int warm : new int[]{0, 2000, 20_000}) {
            Experiment e = run("warm=" + warm + " end="
                    + (warm + 248_000));
            table.row(String.format(Verification.UK, "%,d", warm),
                    ci(2, e, r -> r.ok.mean()),
                    ci(2, e, r -> r.damaged.mean()),
                    ci(4, e, r -> r.rho[1]));
        }
        table.save(DIR.resolve("exp_warmup.csv"));
    }

    /** Пробна серія та необхідна кількість прогонів. */
    private static void pilot() throws IOException {
        Table table = new Table("відгук", "середнє", "СКВ",
                "точність", "прогонів");
        Experiment e = new Experiment(parse("runs=20"));
        e.addRuns(RUNS, "пробна серія");
        int n = Math.max(
                pilotRow(table, "T_{ок}, хв", 2, e,
                        r -> r.ok.mean(), 0.02),
                pilotRow(table, "T_{пш}, хв", 2, e,
                        r -> r.damaged.mean(), 0.02));
        for (int k = 1; k <= 5; k++) {
            int i = k;
            n = Math.max(n, pilotRow(table,
                    "ρ_{" + k + "}", 4, e, r -> r.rho[i], 0));
        }
        VALUES.row("n", String.valueOf(n));
        table.save(DIR.resolve("exp_pilot.csv"));
    }

    /** Точність: частка середнього або 0,01, якщо share = 0. */
    private static int pilotRow(Table table, String name,
            int digits, Experiment e,
            ToDoubleFunction<Results> f, double share) {
        double eps = share > 0 ? share * e.mean(f) : 0.01;
        double s = e.stdDev(f);
        int n = (int) Math.ceil(20 * s * s / (eps * eps));
        table.row(name, num(digits, e.mean(f)),
                num(digits, s), num(2, eps),
                String.valueOf(n));
        return n;
    }

    // ------------------------- характеристики хімчистки

    private static void times(Experiment e) throws IOException {
        Table table = new Table("костюми", "середній", "СКВ",
                "мінімальний", "максимальний");
        table.row("непошкоджені", ci(2, e, r -> r.ok.mean()),
                ci(2, e, r -> r.ok.stdDev()),
                ci(1, e, r -> r.ok.min()),
                ci(0, e, r -> r.ok.max()));
        table.row("пошкоджені",
                ci(2, e, r -> r.damaged.mean()),
                ci(2, e, r -> r.damaged.stdDev()),
                ci(1, e, r -> r.damaged.min()),
                ci(0, e, r -> r.damaged.max()));
        table.save(DIR.resolve("exp_times.csv"));
        double ok = e.mean(r -> r.ok.mean());
        double dm = e.mean(r -> r.damaged.mean());
        VALUES.row("T_ok", num(2, ok));
        VALUES.row("T_ok_1", num(1, ok));
        VALUES.row("T_dm", num(2, dm));
        VALUES.row("T_diff", num(1, dm - ok));
        // очікування: час без обробки операторами 1, 2 і 4
        VALUES.row("wait_ok", num(0, ok - 16));
        VALUES.row("max_ok", num(0, e.mean(r -> r.ok.max())));
        VALUES.row("max_dm",
                num(0, e.mean(r -> r.damaged.max())));
        VALUES.row("h_T", num(1, 100 * Math.max(
                e.halfWidth(r -> r.ok.mean()) / ok,
                e.halfWidth(r -> r.damaged.mean()) / dm)));
    }

    private static void queues(Experiment e)
            throws IOException {
        Table table = new Table("черга", "середня",
                "максимальна");
        double max = 0;
        for (int q = 0; q < Results.QUEUES.length; q++) {
            int i = q;
            table.row(Results.QUEUES[q],
                    ci(3, e, r -> r.meanQueue[i]),
                    ci(1, e, r -> r.maxQueue[i]));
            max = Math.max(max, e.mean(r -> r.meanQueue[i]));
        }
        VALUES.row("q_max", num(2, max));
        table.save(DIR.resolve("exp_queues.csv"));
    }

    private static void loads(Experiment e) throws IOException {
        Table table = new Table("оператор", "завантаження");
        double max = 0;
        double h = 0;
        for (int k = 1; k <= 5; k++) {
            int i = k;
            table.row("Оператор " + k,
                    ci(4, e, r -> r.rho[i]));
            VALUES.row("rho" + k,
                    num(3, e.mean(r -> r.rho[i])));
            max = Math.max(max, e.mean(r -> r.rho[i]));
            h = Math.max(h, e.halfWidth(r -> r.rho[i]));
        }
        VALUES.row("rho_max", num(2, max));
        VALUES.row("h_rho", num(4, h));
        table.save(DIR.resolve("exp_loads.csv"));
    }

    // ------------------------- закон розподілу часу

    /** Одне значення з кожного з 1000 прогонів. */
    private static void law() throws IOException {
        int size = 1000;
        double[] ok = new double[size];
        double[] damaged = new double[size];
        Random seeds = new Random(1);
        Parameters p = parse("end=5000");
        for (int i = 0; i < size; i++) {
            Results r = new DryCleaner(p, seeds.nextLong())
                    .run();
            ok[i] = r.ok.get(99);
            damaged[i] = r.damaged.get(9);
        }
        Table sample = new Table("прогін", "Tок", "Tпш");
        for (int i = 0; i < size; i++)
            sample.row(String.valueOf(i + 1), num(4, ok[i]),
                    num(4, damaged[i]));
        sample.save(DIR.resolve("exp_sample.csv"));
        Table table = new Table("костюми", "гіпотеза",
                "хі-квадрат", "ступенів свободи",
                "критичне значення", "висновок");
        lawRows(table, "непошкоджені", "ok", ok);
        lawRows(table, "пошкоджені", "dm", damaged);
        table.save(DIR.resolve("exp_law.csv"));
    }

    private static void lawRows(Table table, String name,
            String key, double[] x) throws IOException {
        Sample s = new Sample();
        for (double v : x) s.add(v);
        double m = s.mean();
        double var = s.stdDev() * s.stdDev();
        GammaLaw gamma = new GammaLaw(m * m / var, var / m);
        GammaLaw exp = new GammaLaw(1, m);
        exp.test(x, 1);
        gamma.test(x, 2);
        gamma.intervals.save(
                DIR.resolve("exp_chi2_" + key + ".csv"));
        lawRow(table, name, "експоненційний", exp);
        lawRow(table, name, "гамма", gamma);
        VALUES.row("m_" + key, num(2, m));
        VALUES.row("s_" + key, num(2, s.stdDev()));
        VALUES.row("a_" + key, num(2, gamma.shape));
        VALUES.row("b_" + key, num(2, gamma.scale));

        int[] observed = GammaLaw.histogram(x);
        Table hist = new Table("інтервал", "частота",
                "гамма");
        for (int i = 0; i < observed.length; i++)
            hist.row(num(0, i * GammaLaw.WIDTH),
                    String.valueOf(observed[i]),
                    num(2, gamma.expected(i,
                            observed.length, x.length)));
        hist.save(DIR.resolve("exp_hist_" + key + ".csv"));
    }

    private static void lawRow(Table table, String name,
            String law, GammaLaw g) {
        table.row(name, law, num(1, g.chi2),
                String.valueOf(g.freedom),
                num(1, g.critical()),
                g.chi2 < g.critical() ? "приймається"
                        : "відхиляється");
    }

    // ------------------------- вплив вхідних змінних

    private static void arrival() throws IOException {
        Table table = new Table("Ta", "rho1", "Tок", "Tпш");
        for (int ta = 7; ta <= 15; ta++) {
            Experiment e = run("ta=" + ta);
            table.row(String.valueOf(ta),
                    ci(3, e, r -> r.rho[1]),
                    ci(2, e, r -> r.ok.mean()),
                    ci(2, e, r -> r.damaged.mean()));
            if (ta == 7) {
                VALUES.row("T_ok_7",
                        num(1, e.mean(r -> r.ok.mean())));
                VALUES.row("rho1_7",
                        num(0, 100 * e.mean(r -> r.rho[1])));
            }
        }
        table.save(DIR.resolve("exp_arrival.csv"));
    }

    /** Повний факторний експеримент і рівняння регресії. */
    private static void regression() throws IOException {
        String[] factors = {"t1", "t2", "t3", "t4ok"};
        int[] center = {6, 5, 4, 5};
        int n = 16;
        int[][] x = new int[n][4];      // -1 або 1
        double[] y = new double[n];
        double[] h = new double[n];     // напівширини
        double[] b = new double[5];     // коефіцієнти
        double error = 0;
        for (int j = 0; j < n; j++) {
            StringBuilder set = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                x[j][i] = (j >> i & 1) == 1 ? 1 : -1;
                set.append(factors[i]).append('=')
                        .append(center[i] + x[j][i])
                        .append(' ');
            }
            Experiment e = run(set.toString());
            y[j] = e.mean(r -> r.ok.mean());
            h[j] = e.halfWidth(r -> r.ok.mean());
            b[0] += y[j] / n;
            for (int i = 0; i < 4; i++)
                b[i + 1] += x[j][i] * y[j] / n;
            error += h[j] * h[j];
        }
        Table table = new Table("номер", "x1", "x2", "x3",
                "x4", "модель", "рівняння");
        double rest = 0;
        double total = 0;
        for (int j = 0; j < n; j++) {
            double f = b[0];
            for (int i = 0; i < 4; i++)
                f += b[i + 1] * x[j][i];
            rest += (y[j] - f) * (y[j] - f);
            total += (y[j] - b[0]) * (y[j] - b[0]);
            table.row(String.valueOf(j + 1),
                    String.valueOf(x[j][0]),
                    String.valueOf(x[j][1]),
                    String.valueOf(x[j][2]),
                    String.valueOf(x[j][3]),
                    num(2, y[j]) + " ± " + num(2, h[j]),
                    num(2, f));
        }
        table.save(DIR.resolve("exp_regression.csv"));
        for (int i = 0; i <= 4; i++)
            VALUES.row("b" + i, num(2, b[i]));
        VALUES.row("R", num(3, Math.sqrt(1 - rest / total)));
        VALUES.row("h_b", num(2, Math.sqrt(error) / n));
    }

    // ------------------------- пропозиції (розділ 5)

    /** Перевірка пропозицій за T_a = 10 і 8 хв. */
    private static void proposals(Experiment base)
            throws IOException {
        String[][] variants = {
                {"поточний стан", ""},
                {"пропозиція 1", "t1=5"},
                {"пропозиція 2", "t4ok=4 t4dm=7"},
                {"пропозиція 3", "p2=0.025 p3=0.05"},
                {"усі пропозиції", "t1=5 t4ok=4 t4dm=7 "
                        + "p2=0.025 p3=0.05"}};
        Table now = new Table("варіант", "Tок", "зміна, %",
                "Tпш", "зміна, %", "Pпш, %");
        Table flow = new Table("варіант", "Tок", "зміна, %",
                "Tпш", "зміна, %", "rho1");
        Experiment base8 = null;
        for (int i = 0; i < variants.length; i++) {
            String name = variants[i][0];
            String set = variants[i][1];
            Experiment e = i == 0 ? base : run(set);
            Experiment e8 = run(("ta=8 " + set).trim());
            if (i == 0) base8 = e8;
            now.row(name, ci(2, e, r -> r.ok.mean()),
                    change(e, base, r -> r.ok.mean()),
                    ci(2, e, r -> r.damaged.mean()),
                    change(e, base, r -> r.damaged.mean()),
                    num(1, 100 * e.mean(
                            Results::damagedShare)));
            flow.row(name, ci(2, e8, r -> r.ok.mean()),
                    change(e8, base8, r -> r.ok.mean()),
                    ci(2, e8, r -> r.damaged.mean()),
                    change(e8, base8, r -> r.damaged.mean()),
                    num(3, e8.mean(r -> r.rho[1])));

            double ok = e.mean(r -> r.ok.mean());
            double ok8 = e8.mean(r -> r.ok.mean());
            double all = base.mean(r -> r.ok.mean());
            double all8 = base8.mean(r -> r.ok.mean());
            VALUES.row("ok_p" + i, num(1, ok));
            VALUES.row("ok8_p" + i, num(2, ok8));
            VALUES.row("d_p" + i, num(1, all - ok));
            VALUES.row("d8_p" + i, num(1, all8 - ok8));
            VALUES.row("c_p" + i,
                    num(0, 100 * (all - ok) / all));
            VALUES.row("dm_p" + i, num(1,
                    e.mean(r -> r.damaged.mean())));
            VALUES.row("P_p" + i, num(1,
                    100 * e.mean(Results::damagedShare)));
            for (int k : new int[]{1, 4, 5})
                VALUES.row("rho" + k + "_p" + i, num(0,
                        100 * e.mean(r -> r.rho[k])));
        }
        now.save(DIR.resolve("exp_proposals.csv"));
        flow.save(DIR.resolve("exp_proposals_flow.csv"));
    }

    /** Зміна характеристики відносно поточного стану, %. */
    private static String change(Experiment e,
            Experiment base, ToDoubleFunction<Results> f) {
        return e == base ? "–" : num(1, 100
                * (e.mean(f) / base.mean(f) - 1));
    }

    // ------------------------- допоміжні методи

    /** Серія зі 100 прогонів із заданими змінними. */
    private static Experiment run(String set) {
        Experiment e = new Experiment(
                parse(set + " runs=100"));
        e.addRuns(RUNS, set.isEmpty() ? "base" : set.trim());
        return e;
    }

    private static Parameters parse(String set) {
        return Verification.parse(set);
    }

    private static String num(int digits, double x) {
        return Verification.num(digits, x);
    }

    private static String ci(int digits, Experiment e,
            ToDoubleFunction<Results> f) {
        return num(digits, e.mean(f)) + " ± "
                + num(digits, e.halfWidth(f));
    }
}
