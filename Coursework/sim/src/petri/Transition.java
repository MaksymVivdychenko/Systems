package petri;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

/** Одноканальний перехід з часовою затримкою. */
public class Transition {
    private static final double INF = Double.POSITIVE_INFINITY;

    private final String name;
    private final List<Place> in;
    private final List<Place> out;
    private final DoubleSupplier delay;
    private final double probability;
    private double nextTime = INF;    // INF - перехід вільний
    private final List<DoubleConsumer> onEnter =
            new ArrayList<>();
    private final List<DoubleConsumer> onExit =
            new ArrayList<>();

    public Transition(String name, List<Place> in,
            List<Place> out, DoubleSupplier delay,
            double probability) {
        this.name = name;
        this.in = in;
        this.out = out;
        this.delay = delay;
        this.probability = probability;
    }

    /** Умова запуску переходу. */
    boolean canFire() {
        if (nextTime < INF) return false;
        for (Place p : in)
            if (p.marks() == 0) return false;
        return true;
    }

    /** Вхід маркерів у перехід. */
    void enter(double time) {
        for (Place p : in) p.take();
        nextTime = time + delay.getAsDouble();
        for (DoubleConsumer h : onEnter) h.accept(time);
    }

    /** Вихід маркерів з переходу. */
    void exit(double time) {
        for (Place p : out) p.add();
        nextTime = INF;
        for (DoubleConsumer h : onExit) h.accept(time);
    }

    double nextTime() {
        return nextTime;
    }

    double probability() {
        return probability;
    }

    List<Place> inputs() {
        return in;
    }

    List<Place> outputs() {
        return out;
    }

    public String name() {
        return name;
    }

    public void onEnter(DoubleConsumer handler) {
        onEnter.add(handler);
    }

    public void onExit(DoubleConsumer handler) {
        onExit.add(handler);
    }
}
