package drycleaner;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Верифікація моделі. Протокол подій і таблиці
 * підрозділу 3.8 зберігаються у файли теки results.
 */
public class Verification {
    static final Locale UK = Locale.forLanguageTag("uk");
    private static final Path DIR = Path.of("results");
    // результати всіх прогонів
    private static final Table RUNS = Experiment.runsTable();

    public static void main(String[] args) throws IOException {
        Files.createDirectories(DIR);
        protocol();
        variation();
    }

    /** Протокол подій. */
    private static void protocol() throws IOException {
        Path file = DIR.resolve("protocol.txt");
        try (PrintStream out = new PrintStream(
                file.toFile(), "UTF-8")) {
            Main.trace(parse("trace=53 seed=2"), out);
        }
        System.out.println("збережено " + file);
    }

    /** Варіювання вхідних змінних. */
    private static void variation() throws IOException {
        String[] sets = {"", "ta=8", "ta=15", "t1=8", "t2=8",
                "t3=8", "t4ok=8", "t4dm=16", "t5=24",
                "p2=0 p3=0", "p2=0.3", "p3=0.4"};
        Table load = new Table("змінено", "rho1", "rho2",
                "rho3", "rho4", "rho5", "Pпш", "Tок",
                "max Tок", "Tпш", "max Tпш");
        Table queues = new Table("змінено", "Q1", "Q2", "Q3",
                "Q4п", "Q4б", "Q5");
        for (String set : sets) {
            Experiment e = run(set);
            String[] a = new String[11];
            a[0] = label(set);
            for (int k = 1; k <= 5; k++) {
                int i = k;
                a[k] = num(3, e.mean(r -> r.rho[i]));
            }
            a[6] = num(3, e.mean(Results::damagedShare));
            a[7] = num(1, e.mean(r -> r.ok.mean()));
            a[8] = num(0, e.mean(r -> r.ok.max()));
            a[9] = num(1, e.mean(r -> r.damaged.mean()));
            a[10] = num(0, e.mean(r -> r.damaged.max()));
            load.row(a);

            String[] b = new String[7];
            b[0] = label(set);
            for (int q = 0; q < 6; q++) {
                int i = q;
                b[q + 1] = num(2, e.mean(r -> r.meanQueue[i]))
                        + " (" + num(1, e.mean(
                                r -> r.maxQueue[i])) + ")";
            }
            queues.row(b);
        }
        load.save(DIR.resolve("variation_load.csv"));
        queues.save(DIR.resolve("variation_queues.csv"));
        RUNS.save(DIR.resolve("variation_runs.csv"));
    }

    // ------------------------------------ допоміжні методи

    static Parameters parse(String set) {
        return Parameters.parse(set.isBlank() ? new String[0]
                : set.trim().split(" +"));
    }

    /** 100 прогонів з перевіркою властивостей мережі. */
    private static Experiment run(String set) {
        Experiment e = new Experiment(
                parse(set + " runs=100 check=1"));
        e.addRuns(RUNS, set.isEmpty() ? "base" : set);
        return e;
    }

    private static String label(String set) {
        return set.isEmpty() ? "–" : set;
    }

    static String num(int digits, double x) {
        return Double.isNaN(x) ? "–"
                : String.format(UK, "%." + digits + "f", x);
    }
}
