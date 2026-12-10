package petri;

/** Позиція мережі Петрі: маркування та його статистика. */
public class Place {
    private int marks;      // поточна кількість маркерів M
    private double area;    // площа під графіком M(t)
    private int max;        // максимальне значення M

    public Place(int marks) {
        this.marks = marks;
    }

    void add() {
        marks++;
    }

    void take() {
        marks--;
    }

    /** Маркування не змінювалося протягом часу dt > 0. */
    void accumulate(double dt) {
        area += marks * dt;
        max = Math.max(max, marks);
    }

    void resetStatistics() {
        area = 0;
        max = marks;
    }

    public int marks() {
        return marks;
    }

    /** Середня кількість маркерів за час спостереження. */
    public double mean(double period) {
        return area / period;
    }

    public int max() {
        return max;
    }
}
