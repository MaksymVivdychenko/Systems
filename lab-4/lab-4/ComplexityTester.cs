using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Globalization;
using System.IO;

namespace lab_4
{
    public record BenchmarkResult(string Topology, int N, int TargetEvents, int ActualEvents, long ElapsedMs);

    public class ComplexityTester
    {
        private readonly int[] nodeCounts;
        private readonly int[] eventCounts;
        private readonly List<BenchmarkResult> results = new List<BenchmarkResult>();

        public ComplexityTester(int[] nodeCounts, int[] eventCounts)
        {
            this.nodeCounts = nodeCounts;
            this.eventCounts = eventCounts;
        }

        public List<BenchmarkResult> GetResults() => results;

        /// <summary>
        /// Створює лінійну мережу: Create -> Process 1 -> ... -> Process N -> Dispose
        /// Кількість подій у моделі = N + 1 (1 від Create + N від Process).
        /// </summary>
        public static Model BuildLinearNetwork(int n)
        {
            Element.ResetNextId();
            Client.ResetId();

            var create = new Create("Create", 2.0);
            var list = new List<Element> { create };
            Element prev = create;

            for (int i = 1; i <= n; i++)
            {
                var process = new Process($"Process_{i}", 1.0);
                prev.SetNextElement(process);
                list.Add(process);
                prev = process;
            }

            var dispose = new Dispose("Dispose");
            prev.SetNextElement(dispose);
            list.Add(dispose);

            return new Model(list);
        }

        /// <summary>
        /// Створює розгалужену мережу: Create розгалужується на k паралельних гілок,
        /// які в сумі містять N процесів. Усі гілки сходяться в один Dispose.
        /// </summary>
        public static Model BuildBranchedNetwork(int n, int k)
        {
            Element.ResetNextId();
            Client.ResetId();

            int branchCount = Math.Max(1, Math.Min(k, n));
            var create = new Create("Create", 2.0);
            create.SetRouteMode(RouteMode.ByProbability);

            var dispose = new Dispose("Dispose");
            var list = new List<Element> { create };

            // Розподіляємо N процесів між k гілками
            int baseProcsPerBranch = n / branchCount;
            int remainder = n % branchCount;

            double branchProb = 1.0 / branchCount;

            for (int b = 0; b < branchCount; b++)
            {
                int procsInThisBranch = baseProcsPerBranch + (b < remainder ? 1 : 0);
                if (procsInThisBranch == 0) continue;

                Process? firstProcess = null;
                Process? prevProcess = null;

                for (int i = 1; i <= procsInThisBranch; i++)
                {
                    var process = new Process($"Branch_{b + 1}_Proc_{i}", 1.0);
                    list.Add(process);

                    if (firstProcess == null)
                    {
                        firstProcess = process;
                    }
                    else
                    {
                        prevProcess!.SetNextElement(process);
                    }
                    prevProcess = process;
                }

                prevProcess!.SetNextElement(dispose);

                if (firstProcess != null)
                {
                    create.AddNextElement(firstProcess, branchProb);
                }
            }

            list.Add(dispose);

            return new Model(list);
        }

        public void WarmUp()
        {
            Console.WriteLine("JIT Warm-up starting...");
            var modelLinear = BuildLinearNetwork(5);
            modelLinear.MaxEventsLimit = 10_000;
            modelLinear.Simulate(double.MaxValue);

            var modelBranched = BuildBranchedNetwork(6, 3);
            modelBranched.MaxEventsLimit = 10_000;
            modelBranched.Simulate(double.MaxValue);
            Console.WriteLine("JIT Warm-up finished.\n");
        }

        public void RunLinearBenchmark()
        {
            Console.WriteLine("==================================================");
            Console.WriteLine("       LINEAR NETWORK BENCHMARK (Task 1 & 2)      ");
            Console.WriteLine("==================================================");
            Console.WriteLine($"{"N (Nodes)",-10} | {"E (Target)",-12} | {"E (Actual)",-12} | {"Time (ms)",-10}");
            Console.WriteLine(new string('-', 52));

            foreach (int n in nodeCounts)
            {
                foreach (int e in eventCounts)
                {
                    var model = BuildLinearNetwork(n);
                    model.MaxEventsLimit = e;

                    var sw = Stopwatch.StartNew();
                    model.Simulate(double.MaxValue);
                    sw.Stop();

                    var record = new BenchmarkResult("Linear", n, e, model.TotalEventsCount, sw.ElapsedMilliseconds);
                    results.Add(record);

                    Console.WriteLine($"{n,-10} | {e,-12:N0} | {model.TotalEventsCount,-12:N0} | {sw.ElapsedMilliseconds,-10}");
                }
                Console.WriteLine(new string('-', 52));
            }
        }

        public void RunBranchedBenchmark(int k = 5)
        {
            Console.WriteLine("\n==================================================");
            Console.WriteLine($"     BRANCHED NETWORK BENCHMARK (Task 4, k={k})   ");
            Console.WriteLine("==================================================");
            Console.WriteLine($"{"N (Nodes)",-10} | {"E (Target)",-12} | {"E (Actual)",-12} | {"Time (ms)",-10}");
            Console.WriteLine(new string('-', 52));

            foreach (int n in nodeCounts)
            {
                foreach (int e in eventCounts)
                {
                    var model = BuildBranchedNetwork(n, k);
                    model.MaxEventsLimit = e;

                    var sw = Stopwatch.StartNew();
                    model.Simulate(double.MaxValue);
                    sw.Stop();

                    var record = new BenchmarkResult($"Branched_k{k}", n, e, model.TotalEventsCount, sw.ElapsedMilliseconds);
                    results.Add(record);

                    Console.WriteLine($"{n,-10} | {e,-12:N0} | {model.TotalEventsCount,-12:N0} | {sw.ElapsedMilliseconds,-10}");
                }
                Console.WriteLine(new string('-', 52));
            }
        }

        public void ExportToCsv(string filePath)
        {
            using var writer = new StreamWriter(filePath);
            writer.WriteLine("Topology,N,TargetEvents,ActualEvents,ElapsedMs");
            foreach (var r in results)
            {
                writer.WriteLine(string.Format(CultureInfo.InvariantCulture, "{0},{1},{2},{3},{4}",
                    r.Topology, r.N, r.TargetEvents, r.ActualEvents, r.ElapsedMs));
            }
            Console.WriteLine($"\nResults successfully exported to: {filePath}");
        }
    }
}
