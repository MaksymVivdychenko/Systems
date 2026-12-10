package drycleaner;

import java.lang.reflect.Field;

/** Вхідні змінні моделі та умови прогону. */
public class Parameters {
    public double ta = 10;      // інтервал надходження, хв
    public double t1 = 6;       // обробка костюма, хв
    public double t2 = 5;       // обробка піджака, хв
    public double t3 = 4;       // обробка брюк, хв
    public double t4ok = 5;     // збирання непошкодженого, хв
    public double t4dm = 8;     // збирання пошкодженого, хв
    public double t5 = 12;      // робота з клієнтом, хв
    public double p2 = 0.05;    // пошкодження піджака
    public double p3 = 0.1;     // пошкодження брюк

    public double end = 250_000;    // час моделювання, хв
    public double warm = 2_000;     // перехідний період, хв
    public int seed = 1;            // початкове значення
    public int runs = 1;            // кількість прогонів
    public int check = 0;           // 1 - перевіряти інваріанти
    public double trace = 0;        // протокол до моменту, хв

    /** Ймовірність отримати непошкоджений костюм. */
    public double rOk() {
        return (1 - p2) * (1 - p3);
    }

    /** Аргументи виду ім'я=значення. */
    public static Parameters parse(String... args) {
        Parameters p = new Parameters();
        for (String arg : args) {
            String[] kv = arg.split("=", 2);
            try {
                Field f = Parameters.class.getField(kv[0]);
                if (f.getType() == int.class)
                    f.setInt(p, Integer.parseInt(kv[1]));
                else
                    f.setDouble(p, Double.parseDouble(kv[1]));
            } catch (ReflectiveOperationException
                    | RuntimeException e) {
                throw new IllegalArgumentException(
                        "неправильний аргумент: " + arg);
            }
        }
        p.validate();
        return p;
    }

    private void validate() {
        require(ta > 0, "ta має бути більше нуля");
        for (double t : new double[]{t1, t2, t3, t4ok,
                t4dm, t5})
            require(t >= 0, "час не може бути від'ємним");
        for (double b : new double[]{p2, p3})
            require(b >= 0 && b <= 1,
                    "ймовірність має бути від 0 до 1");
        require(warm >= 0 && warm < end && runs >= 1,
                "неправильні умови прогону");
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }
}
