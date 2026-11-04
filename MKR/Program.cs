using System;
using System.Collections.Generic;
using System.Text;

namespace MKR
{
    public static class FunRand
    {
        private static readonly Random r = new Random();

        public static double Exp(double timeMean)
        {
            double a = 0;
            while (a == 0)
            {
                a = r.NextDouble();
            }
            return -timeMean * Math.Log(a);
        }

        public static double Unif(double timeMin, double timeMax)
        {
            double a = 0;
            while (a == 0)
            {
                a = r.NextDouble();
            }
            return timeMin + a * (timeMax - timeMin);
        }

        public static double Norm(double timeMean, double timeDeviation)
        {
            double u1 = 1.0 - r.NextDouble();
            double u2 = 1.0 - r.NextDouble();
            double randStdNormal = Math.Sqrt(-2.0 * Math.Log(u1)) * Math.Sin(2.0 * Math.PI * u2);
            return timeMean + timeDeviation * randStdNormal;
        }

        public static double GetNextDouble()
        {
            return r.NextDouble();
        }
    }

    public class Client
    {
        private static int nextId = 1;
        public int Id { get; }
        public double ArrivalTime { get; set; }
        public double TotalServiceTime { get; set; }
        public int ReturnCount { get; set; }

        public Client(double arrivalTime)
        {
            Id = nextId++;
            ArrivalTime = arrivalTime;
            TotalServiceTime = 0.0;
            ReturnCount = 0;
        }

        public static void ResetIdCounter()
        {
            nextId = 1;
        }
    }

    public class Element
    {
        private string name;
        private double tnext;
        private double delayMean, delayDev;
        private string distribution;
        private int quantity;
        private double tcurr;
        private int state;
        private Element? nextElement;
        private static int nextId = 0;
        private int id;

        public Element()
        {
            tnext = Double.MaxValue;
            delayMean = 1.0;
            distribution = "exp";
            tcurr = tnext;
            state = 0;
            nextElement = null;
            id = nextId++;
            name = "element" + id;
        }

        public Element(double delay)
        {
            name = "anonymus";
            tnext = 0.0;
            delayMean = delay;
            distribution = "";
            tcurr = tnext;
            state = 0;
            nextElement = null;
            id = nextId++;
            name = "element" + id;
        }

        public static void ResetElementIdCounter()
        {
            nextId = 0;
        }

        public double GetDelay()
        {
            double delay = GetDelayMean();
            if ("exp".Equals(GetDistribution(), StringComparison.OrdinalIgnoreCase))
            {
                delay = FunRand.Exp(GetDelayMean());
            }
            else if ("unif".Equals(GetDistribution(), StringComparison.OrdinalIgnoreCase))
            {
                delay = FunRand.Unif(GetDelayMean(), GetDelayDev());
            }
            else if ("norm".Equals(GetDistribution(), StringComparison.OrdinalIgnoreCase))
            {
                delay = FunRand.Norm(GetDelayMean(), GetDelayDev());
            }
            return delay;
        }

        public virtual double GetDelayForClient(Client? client)
        {
            return GetDelay();
        }

        public double GetDelayDev() => delayDev;
        public void SetDelayDev(double delayDev) => this.delayDev = delayDev;

        public string GetDistribution() => distribution;
        public void SetDistribution(string distribution) => this.distribution = distribution;

        public int GetQuantity() => quantity;
        protected void IncrementQuantity() => quantity++;

        public double GetTcurr() => tcurr;
        public void SetTcurr(double tcurr) => this.tcurr = tcurr;

        public int GetState() => state;
        public void SetState(int state) => this.state = state;

        public double GetTnext() => tnext;
        public void SetTnext(double tnext) => this.tnext = tnext;

        public double GetDelayMean() => delayMean;
        public void SetDelayMean(double delayMean) => this.delayMean = delayMean;

        public int GetId() => id;
        public string GetName() => name;
        public void SetName(string name) => this.name = name;

        public Element? GetNextElement() => nextElement;
        public void SetNextElement(Element? next) => this.nextElement = next;

        public virtual void InAct(Client? client = null) { }

        public virtual void OutAct(Client? client = null)
        {
            quantity++;
        }

        protected virtual void RouteToNext(Client? client = null)
        {
            if (nextElement != null)
            {
                nextElement.InAct(client);
            }
        }

        public virtual void DoStatistics(double delta) { }

        public virtual void PrintResult()
        {
            Console.WriteLine($"{GetName()}: кількість = {quantity}");
        }
    }

    public class Process : Element
    {
        protected List<Client> clientQueue = new List<Client>();
        private int maxqueue;
        private int failure;
        private double meanQueue;
        private double meanLoad;

        protected int channels;
        protected double[] tnextChannels = Array.Empty<double>();
        protected Client?[] channelClients = Array.Empty<Client>();

        public Process(double delay, int channels = 1) : base(delay)
        {
            this.maxqueue = int.MaxValue;
            this.meanQueue = 0.0;
            this.meanLoad = 0.0;
            this.channels = channels > 0 ? channels : 1;
            InitChannels();
        }

        private void InitChannels()
        {
            tnextChannels = new double[channels];
            channelClients = new Client?[channels];
            for (int i = 0; i < channels; i++)
            {
                tnextChannels[i] = Double.MaxValue;
                channelClients[i] = null;
            }
            base.SetTnext(Double.MaxValue);
            base.SetState(0);
        }

        public int GetChannels() => channels;

        public int GetBusyChannelsCount()
        {
            int count = 0;
            for (int i = 0; i < channels; i++)
            {
                if (channelClients[i] != null) count++;
            }
            return count;
        }

        public int GetQueue() => clientQueue.Count;
        public int GetMaxqueue() => maxqueue;
        public void SetMaxqueue(int max) => this.maxqueue = max;

        public int GetTotalClients() => GetBusyChannelsCount() + GetQueue();

        protected int GetFreeChannelIndex()
        {
            for (int i = 0; i < channels; i++)
            {
                if (channelClients[i] == null) return i;
            }
            return -1;
        }

        protected int GetEarliestFinishedChannelIndex()
        {
            int minIdx = -1;
            double minT = Double.MaxValue;
            for (int i = 0; i < channels; i++)
            {
                if (channelClients[i] != null && tnextChannels[i] < minT)
                {
                    minT = tnextChannels[i];
                    minIdx = i;
                }
            }
            return minIdx;
        }

        protected void UpdateProcessTnext()
        {
            double minT = Double.MaxValue;
            for (int i = 0; i < channels; i++)
            {
                if (channelClients[i] != null && tnextChannels[i] < minT)
                {
                    minT = tnextChannels[i];
                }
            }
            base.SetTnext(minT);
            base.SetState(GetBusyChannelsCount());
        }

        public override void InAct(Client? client = null)
        {
            Client c = client ?? new Client(base.GetTcurr());
            int freeChannel = GetFreeChannelIndex();

            if (freeChannel != -1)
            {
                channelClients[freeChannel] = c;
                double delay = GetDelayForClient(c);
                c.TotalServiceTime += delay;
                tnextChannels[freeChannel] = base.GetTcurr() + delay;
                UpdateProcessTnext();
            }
            else
            {
                if (GetQueue() < GetMaxqueue())
                {
                    clientQueue.Add(c);
                }
                else
                {
                    failure++;
                }
            }
        }

        public override void OutAct(Client? client = null)
        {
            int finishedChannel = GetEarliestFinishedChannelIndex();
            Client? departingClient = null;

            if (finishedChannel != -1)
            {
                departingClient = channelClients[finishedChannel];
                tnextChannels[finishedChannel] = Double.MaxValue;
                channelClients[finishedChannel] = null;

                if (clientQueue.Count > 0)
                {
                    Client nextClient = clientQueue[0];
                    clientQueue.RemoveAt(0);
                    channelClients[finishedChannel] = nextClient;
                    double delay = GetDelayForClient(nextClient);
                    nextClient.TotalServiceTime += delay;
                    tnextChannels[finishedChannel] = base.GetTcurr() + delay;
                }

                base.OutAct(departingClient);
            }

            UpdateProcessTnext();

            if (departingClient != null)
            {
                RouteToNext(departingClient);
            }
        }

        public override void DoStatistics(double delta)
        {
            meanQueue += GetQueue() * delta;
            meanLoad += GetBusyChannelsCount() * delta;
        }

        public double GetMeanQueue() => meanQueue;
        public double GetMeanLoad() => meanLoad;
        public int GetFailure() => failure;

        public override void PrintResult()
        {
            base.PrintResult();
            double avgQueue = base.GetTcurr() > 0 ? meanQueue / base.GetTcurr() : 0.0;
            double avgBusy = base.GetTcurr() > 0 ? meanLoad / base.GetTcurr() : 0.0;
            double loadFactor = channels > 0 ? avgBusy / channels : 0.0;
            Console.WriteLine($"  Сер. черга = {avgQueue:F2}, Завантаження = {loadFactor:P1} ({avgBusy:F2} з {channels})");
        }
    }

    public class CashierProcess : Process
    {
        public Element? OperatorProcessRef { get; set; }
        public Element? DisposeRef { get; set; }
        public double ReturnProbability { get; set; } = 0.15;

        public int ReturnCount { get; private set; }
        public int CompletedCount { get; private set; }

        public CashierProcess(double delay, int channels = 2) : base(delay, channels)
        {
        }

        protected override void RouteToNext(Client? client = null)
        {
            if (client == null) return;

            double rnd = FunRand.GetNextDouble();
            if (rnd < ReturnProbability && OperatorProcessRef != null)
            {
                ReturnCount++;
                client.ReturnCount++;
                OperatorProcessRef.InAct(client);
            }
            else if (DisposeRef != null)
            {
                CompletedCount++;
                DisposeRef.InAct(client);
            }
            else
            {
                base.RouteToNext(client);
            }
        }
    }

    public class BankClientCreator : Element
    {
        private readonly Process operatorProcess;
        private readonly Process cashierProcess;

        public int MaxAllowedClientsInBank { get; set; } = 8;
        public int TotalGeneratedClients { get; private set; }
        public int TotalAcceptedClients { get; private set; }
        public int TotalRefusedClients { get; private set; }

        public BankClientCreator(double delayMean, Process operatorProc, Process cashierProc) : base(delayMean)
        {
            this.operatorProcess = operatorProc;
            this.cashierProcess = cashierProc;
            SetDistribution("exp");
            SetTnext(0.0);
        }

        public int GetCurrentClientsInBank()
        {
            return operatorProcess.GetTotalClients() + cashierProcess.GetTotalClients();
        }

        public override void OutAct(Client? client = null)
        {
            base.OutAct(client);
            SetTnext(GetTcurr() + GetDelay());

            TotalGeneratedClients++;
            Client newClient = new Client(GetTcurr());

            if (GetCurrentClientsInBank() >= MaxAllowedClientsInBank)
            {
                TotalRefusedClients++;
            }
            else
            {
                TotalAcceptedClients++;
                RouteToNext(newClient);
            }
        }

        public override void PrintResult()
        {
            base.PrintResult();
            Console.WriteLine($"  Надійшло = {TotalGeneratedClients}, Прийнято = {TotalAcceptedClients}, Відмов = {TotalRefusedClients}");
        }
    }

    public class BankDispose : Element
    {
        private double totalTimeInSystem = 0.0;
        private double totalPureServiceTime = 0.0;
        private int processedCount = 0;
        private int clientsWithReturnCount = 0;
        private int totalReturnsCount = 0;

        public BankDispose() : base()
        {
            SetName("Вихід");
        }

        public override void InAct(Client? client = null)
        {
            base.OutAct(client);

            if (client != null)
            {
                totalTimeInSystem += (GetTcurr() - client.ArrivalTime);
                totalPureServiceTime += client.TotalServiceTime;
                processedCount++;

                if (client.ReturnCount > 0)
                {
                    clientsWithReturnCount++;
                    totalReturnsCount += client.ReturnCount;
                }
            }
        }

        public double GetAverageTimeInSystem() => processedCount > 0 ? totalTimeInSystem / processedCount : 0.0;
        public double GetAveragePureServiceTime() => processedCount > 0 ? totalPureServiceTime / processedCount : 0.0;
        public double GetAverageQueueWaitTime() => processedCount > 0 ? (totalTimeInSystem - totalPureServiceTime) / processedCount : 0.0;
        public int GetProcessedCount() => processedCount;
        public int GetClientsWithReturnCount() => clientsWithReturnCount;
        public int GetTotalReturnsCount() => totalReturnsCount;

        public override void PrintResult()
        {
            Console.WriteLine($"{GetName()}: Оброблено = {processedCount}, Сер. час у банку = {GetAverageTimeInSystem():F3} хв");
        }
    }

    public class Model
    {
        private readonly List<Element> list;
        private double tnext, tcurr;
        private int eventId;

        public Model(List<Element> elements)
        {
            this.list = elements;
            this.tnext = 0.0;
            this.eventId = 0;
            this.tcurr = 0.0;
        }

        public void Simulate(double simulationTime)
        {
            while (tcurr < simulationTime)
            {
                tnext = Double.MaxValue;
                foreach (Element e in list)
                {
                    if (e.GetTnext() < tnext)
                    {
                        tnext = e.GetTnext();
                        eventId = e.GetId();
                    }
                }

                if (tnext >= simulationTime)
                {
                    double finalDelta = simulationTime - tcurr;
                    if (finalDelta > 0)
                    {
                        foreach (Element e in list) e.DoStatistics(finalDelta);
                        tcurr = simulationTime;
                        foreach (Element e in list) e.SetTcurr(tcurr);
                    }
                    break;
                }

                int eventIndex = list.FindIndex(e => e.GetId() == eventId);
                if (eventIndex == -1) eventIndex = 0;

                double delta = tnext - tcurr;
                if (delta > 0)
                {
                    foreach (Element e in list)
                    {
                        e.DoStatistics(delta);
                    }
                }

                tcurr = tnext;
                foreach (Element e in list)
                {
                    e.SetTcurr(tcurr);
                }

                list[eventIndex].OutAct();

                foreach (Element e in list)
                {
                    if (e != list[eventIndex] && Math.Abs(e.GetTnext() - tcurr) < 1e-9)
                    {
                        e.OutAct();
                    }
                }
            }
        }
    }

    public class Program
    {
        public static void Main(string[] args)
        {
            Console.OutputEncoding = Encoding.UTF8;

            Process operatorProc = new Process(delay: 1.0, channels: 1);
            operatorProc.SetName("Оператор");
            operatorProc.SetDistribution("unif");
            operatorProc.SetDelayMean(1.0);
            operatorProc.SetDelayDev(3.0);

            CashierProcess cashierProc = new CashierProcess(delay: 2.0, channels: 2);
            cashierProc.SetName("Касири");
            cashierProc.SetDistribution("unif");
            cashierProc.SetDelayMean(2.0);
            cashierProc.SetDelayDev(10.0);

            BankDispose dispose = new BankDispose();

            BankClientCreator creator = new BankClientCreator(3.0, operatorProc, cashierProc);
            creator.SetName("Генератор");
            creator.MaxAllowedClientsInBank = 8;

            creator.SetNextElement(operatorProc);
            operatorProc.SetNextElement(cashierProc);

            cashierProc.OperatorProcessRef = operatorProc;
            cashierProc.DisposeRef = dispose;

            List<Element> elements = new List<Element>
            {
                creator,
                operatorProc,
                cashierProc,
                dispose
            };

            Model model = new Model(elements);
            model.Simulate(10000.0);

            Console.WriteLine("Результати моделювання:");
            Console.WriteLine($"Кількість втрачених через відмови клієнтів: {creator.TotalRefusedClients}");
            Console.WriteLine($"Середній час обслуговування одного клієнта: {dispose.GetAverageTimeInSystem():F3} хв");
            Console.WriteLine($"Чистий час обслуговування: {dispose.GetAveragePureServiceTime():F3} хв");
            Console.WriteLine($"Всього надійшло клієнтів: {creator.TotalGeneratedClients}");
            Console.WriteLine($"Обслуговано клієнтів: {dispose.GetProcessedCount()}");
            Console.WriteLine($"Ймовірність відмови: {(double)creator.TotalRefusedClients / creator.TotalGeneratedClients:P2}");
        }
    }
}
