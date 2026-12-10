package petri;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Петрі-об'єктна модель та алгоритм її імітації. */
public class PetriModel {
    private final List<PetriObject> objects;
    private final Set<Place> places = new LinkedHashSet<>();
    private final Random random;
    private double time;
    private Runnable onWarmupEnd = () -> { };
    private Runnable afterEvent = () -> { };

    public PetriModel(Random random, PetriObject... list) {
        this.random = random;
        this.objects = List.of(list);
        for (PetriObject obj : objects)
            for (Transition t : obj.transitions()) {
                places.addAll(t.inputs());
                places.addAll(t.outputs());
            }
    }

    /** Імітація на [0; end], статистика - на [warm; end]. */
    public void simulate(double end, double warm) {
        boolean warmup = true;
        time = 0;
        inputAll();
        while (true) {
            double next = nextTime();
            double stop = Math.min(next, end);
            if (warmup && stop >= warm) {
                advance(warm);
                for (Place p : places) p.resetStatistics();
                onWarmupEnd.run();
                warmup = false;
            }
            advance(stop);
            if (next > end) break;
            for (PetriObject obj : objects)
                if (obj.nextTime() == time) obj.output(time);
            inputAll();
            afterEvent.run();
        }
    }

    /** Момент найближчої події. */
    private double nextTime() {
        double min = Double.POSITIVE_INFINITY;
        for (PetriObject obj : objects)
            min = Math.min(min, obj.nextTime());
        return min;
    }

    /** Просування часу з накопиченням статистики. */
    private void advance(double newTime) {
        double dt = newTime - time;
        if (dt > 0)
            for (Place p : places) p.accumulate(dt);
        time = newTime;
    }

    /** Вхід маркерів у всіх об'єктах. */
    private void inputAll() {
        boolean fired = true;
        while (fired) {
            fired = false;
            for (PetriObject obj : objects)
                fired |= obj.input(time, random);
        }
    }

    public double time() {
        return time;
    }

    public List<PetriObject> objects() {
        return objects;
    }

    public void onWarmupEnd(Runnable handler) {
        onWarmupEnd = handler;
    }

    public void afterEvent(Runnable handler) {
        afterEvent = handler;
    }
}
