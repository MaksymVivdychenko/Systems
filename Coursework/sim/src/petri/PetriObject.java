package petri;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Петрі-об'єкт: мережа Петрі, задана переходами. */
public class PetriObject {
    private final String name;
    private final List<Transition> transitions;

    public PetriObject(String name, Transition... list) {
        this.name = name;
        this.transitions = List.of(list);
    }

    /** Найближчий момент виходу маркерів з переходів. */
    double nextTime() {
        double min = Double.POSITIVE_INFINITY;
        for (Transition t : transitions)
            min = Math.min(min, t.nextTime());
        return min;
    }

    /** Вихід маркерів з переходів у момент time. */
    void output(double time) {
        for (Transition t : transitions)
            if (t.nextTime() == time) t.exit(time);
    }

    /** Вхід маркерів, доки є переходи, що запускаються. */
    boolean input(double time, Random random) {
        boolean fired = false;
        Transition t = choose(random);
        while (t != null) {
            t.enter(time);
            fired = true;
            t = choose(random);
        }
        return fired;
    }

    /** Розв'язання конфлікту за ймовірностями запуску. */
    private Transition choose(Random random) {
        List<Transition> enabled = new ArrayList<>();
        double sum = 0;
        for (Transition t : transitions)
            if (t.canFire()) {
                enabled.add(t);
                sum += t.probability();
            }
        if (enabled.isEmpty()) return null;
        if (enabled.size() == 1) return enabled.get(0);
        double u = random.nextDouble() * sum;
        for (Transition t : enabled) {
            u -= t.probability();
            if (u < 0) return t;
        }
        return enabled.get(enabled.size() - 1);
    }

    public String name() {
        return name;
    }

    public List<Transition> transitions() {
        return transitions;
    }
}
