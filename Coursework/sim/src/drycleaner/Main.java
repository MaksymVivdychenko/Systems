package drycleaner;

import java.io.PrintStream;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import petri.PetriObject;
import petri.Transition;

/** Запуск моделі: прогони або протокол подій. */
public class Main {
    private static final Locale UK = Locale.forLanguageTag("uk");

    public static void main(String[] args) {
        Parameters p = Parameters.parse(args);
        if (p.trace > 0) {
            trace(p, System.out);
            return;
        }
        Experiment e = new Experiment(p);
        System.out.printf("%-12s %12s %12s%n", "величина",
                p.runs > 1 ? "середнє" : "значення",
                p.runs > 1 ? "напівширина" : "");
        for (int k = 1; k <= 5; k++) {
            int i = k;
            row("rho" + k, e, r -> r.rho[i]);
        }
        for (int q = 0; q < Results.QUEUES.length; q++) {
            int i = q;
            row("L " + Results.QUEUES[q], e,
                    r -> r.meanQueue[i]);
            row("max " + Results.QUEUES[q], e,
                    r -> r.maxQueue[i]);
        }
        row("N ок", e, r -> r.ok.count());
        row("N пш", e, r -> r.damaged.count());
        row("P пш", e, Results::damagedShare);
        row("T ок", e, r -> r.ok.mean());
        row("max T ок", e, r -> r.ok.max());
        row("sigma ок", e, r -> r.ok.stdDev());
        row("T пш", e, r -> r.damaged.mean());
        row("max T пш", e, r -> r.damaged.max());
        row("sigma пш", e, r -> r.damaged.stdDev());
        row("T", e, Results::meanTime);
    }

    private static void row(String name, Experiment e,
            ToDoubleFunction<Results> f) {
        double h = e.halfWidth(f);
        System.out.printf(UK, "%-12s %12.4f %12s%n", name,
                e.mean(f), Double.isNaN(h) ? ""
                        : String.format(UK, "%.4f", h));
    }

    /** Протокол подій на інтервалі [0; trace]. */
    static void trace(Parameters p, PrintStream out) {
        DryCleaner d = new DryCleaner(p, p.seed);
        out.println("  t, хв  подія  перехід"
                + " ".repeat(20) + "черги       | оператори");
        for (PetriObject obj : d.model().objects())
            for (Transition tr : obj.transitions()) {
                String name = obj.name() + "." + tr.name();
                tr.onExit(t -> line(out, d, t, "вихід", name));
                tr.onEnter(t -> line(out, d, t, "вхід ", name));
            }
        d.model().simulate(p.trace, 0);
    }

    private static void line(PrintStream out, DryCleaner d,
            double t, String event, String name) {
        out.printf(UK, "%7.2f  %s  %-25s  %s%n", t,
                event, name, d.state());
    }
}
