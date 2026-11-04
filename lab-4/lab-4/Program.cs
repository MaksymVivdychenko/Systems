using System;
using System.IO;

namespace lab_4
{
    internal class Program
    {
        static void Main(string[] args)
        {
            Console.OutputEncoding = System.Text.Encoding.UTF8;
            Console.WriteLine("=========================================================");
            Console.WriteLine("  КОМП'ЮТЕРНИЙ ПРАКТИКУМ №4");
            Console.WriteLine("  ОЦІНКА СКЛАДНОСТІ АЛГОРИТМУ ІМІТАЦІЇ МАСОВОГО ОБСЛУГОВУВАННЯ");
            Console.WriteLine("=========================================================\n");

            // Демонстрація коректності роботи базової моделі (N = 3)
            Console.WriteLine("--- Демонстраційний запуск лінійної моделі (N = 3, час = 100) ---");
            var demoModel = ComplexityTester.BuildLinearNetwork(3);
            demoModel.Simulate(100.0, printEvents: false, printResult: true);

            // Параметри для експериментальної оцінки складності
            int[] nodeCounts = { 1, 5, 10, 20, 50, 100 };
            int[] eventCounts = { 10_000, 50_000, 100_000, 250_000, 500_000, 1_000_000 };

            var tester = new ComplexityTester(nodeCounts, eventCounts);

            // JIT warm-up для усунення спотворення перших замірів
            tester.WarmUp();

            // 1 & 2. Лінійна мережа
            tester.RunLinearBenchmark();

            // 4. Розгалужена мережа (k = 5 гілок)
            tester.RunBranchedBenchmark(k: 5);

            // Експорт даних у CSV для побудови графіків у Python
            string csvPath = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "benchmark_results.csv");
            tester.ExportToCsv(csvPath);

            // Також копіюємо CSV у кореневу директорію проєкту для зручності
            string projectRootCsv = Path.GetFullPath(Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "..", "..", "..", "benchmark_results.csv"));
            tester.ExportToCsv(projectRootCsv);

            Console.WriteLine("\nБенчмарк успішно завершено!");
        }
    }
}
