package drycleaner;

/** Гамма-розподіл і критерій згоди хі-квадрат. */
public class GammaLaw {
    public static final double WIDTH = 10;  // інтервал, хв

    public final double shape;
    public final double scale;
    public double chi2;         // значення критерію
    public int freedom;         // кількість ступенів свободи
    // частоти та доданки критерію за інтервалами
    public final Table intervals = new Table("інтервал, хв",
            "модель", "теорія", "доданок");

    /** Форма 1 відповідає експоненційному розподілу. */
    public GammaLaw(double shape, double scale) {
        this.shape = shape;
        this.scale = scale;
    }

    /** Функція розподілу. */
    public double cdf(double x) {
        if (x <= 0) return 0;
        double z = x / scale;
        double term = 1 / shape;
        double sum = term;
        for (int i = 1; term > 1e-12 * sum; i++) {
            term *= z / (shape + i);
            sum += term;
        }
        return sum * Math.exp(shape * Math.log(z) - z
                - lnGamma(shape));
    }

    /** Теоретична частота i-го інтервалу з m. */
    public double expected(int i, int m, int size) {
        double right = i == m - 1 ? 1 : cdf((i + 1) * WIDTH);
        return size * (right - cdf(i * WIDTH));
    }

    /** Критерій хі-квадрат, s - кількість параметрів. */
    public void test(double[] x, int s) {
        int[] observed = histogram(x);
        int m = observed.length;
        // теоретичні частоти інтервалів, не менші за 5
        double[] e = new double[m];
        double[] o = new double[m];
        int[] from = new int[m];    // початки інтервалів
        int k = 0;
        for (int i = 0; i < m; i++) {
            if (e[k] >= 5) from[++k] = i;
            e[k] += expected(i, m, x.length);
            o[k] += observed[i];
        }
        if (e[k] < 5) {
            e[k - 1] += e[k];
            o[k - 1] += o[k];
            k--;
        }
        chi2 = 0;
        for (int i = 0; i <= k; i++) {
            double d = (o[i] - e[i]) * (o[i] - e[i]) / e[i];
            chi2 += d;
            int left = (int) (from[i] * WIDTH);
            int right = i < k ? (int) (from[i + 1] * WIDTH) : 0;
            intervals.row(i < k ? left + "–" + right
                            : "понад " + left,
                    Verification.num(0, o[i]),
                    Verification.num(2, e[i]),
                    Verification.num(3, d));
        }
        freedom = k - s;
    }

    /** Критичне значення для рівня значущості 0,05. */
    public double critical() {
        GammaLaw law = new GammaLaw(freedom / 2.0, 2);
        double left = 0;
        double right = 10.0 * freedom + 10;
        while (right - left > 1e-6) {
            double x = (left + right) / 2;
            if (law.cdf(x) < 0.95) left = x;
            else right = x;
        }
        return left;
    }

    public static int[] histogram(double[] x) {
        double max = 0;
        for (double v : x) max = Math.max(max, v);
        int[] count = new int[(int) (max / WIDTH) + 1];
        for (double v : x) count[(int) (v / WIDTH)]++;
        return count;
    }

    /** Логарифм гамма-функції за формулою Стірлінга. */
    private static double lnGamma(double x) {
        double shift = 0;
        while (x < 8) shift -= Math.log(x++);
        return shift + (x - 0.5) * Math.log(x) - x
                + Math.log(2 * Math.PI) / 2
                + 1 / (12 * x) - 1 / (360 * x * x * x);
    }
}
