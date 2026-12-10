package drycleaner;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.function.DoubleSupplier;
import petri.PetriModel;
import petri.PetriObject;
import petri.Place;
import petri.Sample;
import petri.Transition;

/** Петрі-об'єктна модель хімчистки. */
public class DryCleaner {
    private final Parameters p;
    private final Random random;
    private final PetriModel model;

    private final Place q1 = new Place(0);
    private final Place q2 = new Place(0);
    private final Place q3 = new Place(0);
    private final Place q4j = new Place(0);    // піджаки
    private final Place q4t = new Place(0);    // брюки
    private final Place q5 = new Place(0);
    private final Place returned = new Place(0);
    private final Place done5 = new Place(0);
    private final Place[] queues =
            {q1, q2, q3, q4j, q4t, q5};
    private final Place[] free = new Place[6];  // free[1..5]

    // моменти надходження костюмів у порядку FIFO
    private final Queue<Double> inWork = new ArrayDeque<>();
    private final Queue<Double> damaged = new ArrayDeque<>();
    private Sample timeOk = new Sample();
    private Sample timeDamaged = new Sample();
    private long arrivals;          // від початку прогону

    public DryCleaner(Parameters p, long seed) {
        this.p = p;
        this.random = new Random(seed);
        for (int k = 1; k <= 5; k++) free[k] = new Place(1);

        PetriObject generator = generator(q1);
        PetriObject operator4 =
                assembler(q4j, q4t, returned, q5);
        PetriObject operator5 =
                operator("Operator5", q5, done5, 5, p.t5);
        model = new PetriModel(random,
                generator,
                separator(q1, q2, q3),
                operator("Operator2", q2, q4j, 2, p.t2),
                operator("Operator3", q3, q4t, 3, p.t3),
                operator4, operator5);

        Transition arrive = generator.transitions().get(0);
        Transition ok = operator4.transitions().get(0);
        Transition dmg = operator4.transitions().get(1);
        Transition work = operator5.transitions().get(0);

        arrive.onExit(t -> {
            inWork.add(t);
            arrivals++;
        });
        ok.onExit(t -> timeOk.add(t - inWork.remove()));
        dmg.onExit(t -> damaged.add(inWork.remove()));
        work.onExit(t -> timeDamaged.add(t - damaged.remove()));
        model.onWarmupEnd(() -> {
            timeOk = new Sample();
            timeDamaged = new Sample();
        });
        if (p.check == 1) model.afterEvent(this::checkInvariants);
    }

    // ---------------------------------- типи Петрі-об'єктів

    private PetriObject generator(Place out) {
        Place ready = new Place(1);
        return new PetriObject("Generator",
                new Transition("Arrive", List.of(ready),
                        List.of(ready, out), exp(p.ta), 1));
    }

    private PetriObject separator(Place queue, Place jackets,
            Place trousers) {
        return new PetriObject("Operator1",
                new Transition("Process",
                        List.of(queue, free[1]),
                        List.of(jackets, trousers, free[1]),
                        exp(p.t1), 1));
    }

    private PetriObject operator(String name, Place queue,
            Place done, int k, double mean) {
        return new PetriObject(name,
                new Transition("Process",
                        List.of(queue, free[k]),
                        List.of(done, free[k]),
                        exp(mean), 1));
    }

    private PetriObject assembler(Place jackets,
            Place trousers, Place ok, Place dmg) {
        List<Place> in = List.of(jackets, trousers, free[4]);
        return new PetriObject("Operator4",
                new Transition("AssembleOK", in,
                        List.of(ok, free[4]),
                        exp(p.t4ok), p.rOk()),
                new Transition("AssembleDamaged", in,
                        List.of(dmg, free[4]),
                        exp(p.t4dm), 1 - p.rOk()));
    }

    /** Експоненційна затримка із середнім a. */
    private DoubleSupplier exp(double a) {
        return () -> -a * Math.log(1 - random.nextDouble());
    }

    // ------------------------------- прогін і характеристики

    public Results run() {
        model.simulate(p.end, p.warm);
        double period = p.end - p.warm;
        Results r = new Results(timeOk, timeDamaged);
        for (int k = 1; k <= 5; k++)
            r.rho[k] = 1 - free[k].mean(period);
        for (int i = 0; i < queues.length; i++) {
            r.meanQueue[i] = queues[i].mean(period);
            r.maxQueue[i] = queues[i].max();
        }
        return r;
    }

    // ------------------------- перевірка інваріантів мережі

    private int busy(int k) {
        return 1 - free[k].marks();
    }

    private void checkInvariants() {
        for (int k = 1; k <= 5; k++)
            require(busy(k) == 0 || busy(k) == 1, "Free" + k);
        int jackets = q2.marks() + busy(2) + q4j.marks();
        int trousers = q3.marks() + busy(3) + q4t.marks();
        require(jackets == trousers, "піджаки і брюки");
        int before = q1.marks() + busy(1) + jackets + busy(4);
        int after = q5.marks() + busy(5);
        require(arrivals == before + after
                + returned.marks() + done5.marks(), "костюми");
        require(inWork.size() == before
                && damaged.size() == after, "черги моментів");
        require(busy(4) == 1 || q4j.marks() == 0
                || q4t.marks() == 0, "оператор 4 простоює");
    }

    private void require(boolean ok, String name) {
        if (!ok) throw new IllegalStateException(
                "інваріант порушено: " + name
                        + ", t = " + model.time());
    }

    PetriModel model() {
        return model;
    }

    /** Довжини черг і зайнятість операторів. */
    String state() {
        StringBuilder s = new StringBuilder();
        for (Place q : queues) s.append(q.marks()).append(' ');
        s.append("|");
        for (int k = 1; k <= 5; k++) s.append(' ').append(busy(k));
        return s.toString();
    }
}
