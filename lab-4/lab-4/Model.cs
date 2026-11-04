using System;
using System.Collections.Generic;

namespace lab_4
{
    public class Model
    {
        private List<Element> list = new List<Element>();
        private double tnext, tcurr;
        public int TotalEventsCount { get; private set; } = 0;
        public int? MaxEventsLimit { get; set; } = null;
        public double SimulationTime => tcurr;

        public Model(List<Element> elements)
        {
            list = elements;
            tnext = 0.0;
            tcurr = 0.0;
            TotalEventsCount = 0;
        }

        public void Simulate(double time, bool printEvents = false, bool printResult = false)
        {
            while (tcurr < time)
            {
                if (MaxEventsLimit.HasValue && TotalEventsCount >= MaxEventsLimit.Value)
                {
                    break;
                }

                // 1. Пошук найближчої події серед усіх елементів моделі: O(N)
                tnext = Double.MaxValue;
                int eventIndex = -1;

                for (int i = 0; i < list.Count; i++)
                {
                    double eTnext = list[i].GetTnext();
                    if (eTnext < tnext)
                    {
                        tnext = eTnext;
                        eventIndex = i;
                    }
                }

                // Якщо немає запланованих подій або досягнуто нескінченність
                if (eventIndex == -1 || tnext == Double.MaxValue)
                {
                    break;
                }

                if (printEvents)
                {
                    Console.WriteLine($"\nEvent in {list[eventIndex].GetName()}, time = {tnext}");
                }

                // 2. Збір статистики та оновлення tcurr: O(N)
                double delta = tnext - tcurr;
                for (int i = 0; i < list.Count; i++)
                {
                    list[i].DoStatistics(delta);
                    list[i].SetTcurr(tnext);
                }
                tcurr = tnext;

                // 3. Виконання насталої події: O(1)
                list[eventIndex].OutAct();
                TotalEventsCount++;

                if (MaxEventsLimit.HasValue && TotalEventsCount >= MaxEventsLimit.Value)
                {
                    break;
                }

                // Обробка одночасних подій у поточний момент часу
                for (int i = 0; i < list.Count; i++)
                {
                    if (list[i].GetTnext() == tcurr)
                    {
                        list[i].OutAct();
                        TotalEventsCount++;
                        if (MaxEventsLimit.HasValue && TotalEventsCount >= MaxEventsLimit.Value)
                        {
                            break;
                        }
                    }
                }

                if (printEvents)
                {
                    PrintInfo();
                }
            }

            if (printResult)
            {
                PrintResult();
            }
        }

        public void PrintInfo()
        {
            foreach (Element e in list)
            {
                e.PrintInfo();
            }
        }

        public void PrintResult()
        {
            Console.WriteLine("\n-------------RESULTS-------------");
            Console.WriteLine($"Total simulated events: {TotalEventsCount}");
            Console.WriteLine($"Final simulation time: {tcurr:F4}");
            foreach (Element e in list)
            {
                e.PrintResult();
                if (e is Process p)
                {
                    double failProb = (p.GetQuantity() + p.GetFailure()) > 0
                        ? p.GetFailure() / (double)(p.GetQuantity() + p.GetFailure())
                        : 0.0;

                    Console.WriteLine($"  mean length of queue = {(tcurr > 0 ? p.GetMeanQueue() / tcurr : 0):F4}");
                    Console.WriteLine($"  failure probability  = {failProb:F4}");
                    Console.WriteLine($"  average device load  = {(tcurr > 0 ? (p.GetMeanLoad() / tcurr) / p.GetChannels() : 0):F4}");
                }
                e.PrintRoutes();
            }
        }
    }
}
