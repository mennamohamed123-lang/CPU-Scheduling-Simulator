import java.util.*;


public class ACSScheduler {

    /** One block of the Gantt chart: a process, a context switch ("CS") or idle time ("IDLE"). */
    public static class Segment {
        public final String label;
        public final int start;
        public final int end;

        public Segment(String label, int start, int end) {
            this.label = label;
            this.start = start;
            this.end = end;
        }
    }

    private final int quantum;
    private final int contextSwitch;
    private final AgingManager aging;
    private boolean verbose = true;

    private final Queue<Process> tier1 = new ArrayDeque<>();
    private final List<Process> tier2 = new ArrayList<>();
    private final List<Segment> timeline = new ArrayList<>();

    private Process[] original = new Process[0];
    private Process[] processes = new Process[0];   // sorted by arrival time
    private int nextArrival;
    private int finished;
    private int time;
    private int busyTime;
    private Process lastProcess;

    public ACSScheduler(int quantum, int contextSwitch) {
        this(quantum, contextSwitch, 4);
    }

    public ACSScheduler(int quantum, int contextSwitch, int agingInterval) {
        if (quantum <= 0) throw new IllegalArgumentException("Quantum must be > 0");
        if (contextSwitch < 0) throw new IllegalArgumentException("Context switch must be >= 0");
        this.quantum = quantum;
        this.contextSwitch = contextSwitch;
        this.aging = new AgingManager(agingInterval);
    }

    public void setVerbose(boolean verbose) {
        this.verbose = verbose;
    }

    // ------------------------------------------------------------------ run

    public void run(Process[] input) {

        if (input == null || input.length == 0) {
            throw new IllegalArgumentException("No processes to schedule");
        }
        for (Process p : input) {
            if (p.burstTime <= 0) throw new IllegalArgumentException("P" + p.id + ": burst time must be > 0");
            if (p.arrivalTime < 0) throw new IllegalArgumentException("P" + p.id + ": arrival time must be >= 0");
        }

        init(input);

        admitArrivals();
        printStatus(null);

        while (finished < processes.length) {

            admitArrivals();

            // 3) nothing to run -> idle until the next arrival
            if (tier1.isEmpty() && tier2.isEmpty()) {
                int next = processes[nextArrival].arrivalTime;
                log("\nCPU idle from " + time + " to " + next);
                timeline.add(new Segment("IDLE", time, next));
                time = next;
                lastProcess = null;          // no context switch after an idle period
                admitArrivals();
                printStatus(null);
                continue;
            }

            Process current;
            boolean fromTier1;

            if (!tier1.isEmpty()) {                       // 1) Tier 1 always wins
                current = tier1.poll();
                fromTier1 = true;
            } else {                                      // 2) Tier 2 (with aging)
                aging.apply(tier2, time, verbose);
                current = aging.selectBest(tier2);
                tier2.remove(current);
                fromTier1 = false;
            }

            switchTo(current);

            if (fromTier1) {
                runTier1(current);
            } else {
                runTier2(current);
            }

            lastProcess = current;
        }

        printStatus(null);
        computeMetrics();
    }

    private void init(Process[] input) {

        original = input.clone();
        processes = input.clone();
        Arrays.sort(processes, Comparator.comparingInt((Process p) -> p.arrivalTime)); // stable

        tier1.clear();
        tier2.clear();
        timeline.clear();

        nextArrival = 0;
        finished = 0;
        time = 0;
        busyTime = 0;
        lastProcess = null;

        for (Process p : processes) {
            p.remainingTime = p.burstTime;
            p.effectivePriority = p.priority;
            p.tier2EntryTime = -1;
            p.firstStartTime = -1;
            p.finishTime = -1;
            p.waitingTime = 0;
            p.turnaroundTime = 0;
            p.responseTime = 0;
        }
    }

    private void admitArrivals() {
        while (nextArrival < processes.length && processes[nextArrival].arrivalTime <= time) {
            tier1.add(processes[nextArrival]);
            nextArrival++;
        }
    }

    // ------------------------------------------------------- context switch

    private void switchTo(Process next) {

        if (lastProcess == null || lastProcess == next || contextSwitch <= 0) {
            return;
        }

        log("\nContext Switching...");
        timeline.add(new Segment("CS", time, time + contextSwitch));
        time += contextSwitch;

        admitArrivals();
        aging.apply(tier2, time, verbose);
        printStatus(null);
    }

    // --------------------------------------------------------------- Tier 1

    private void runTier1(Process p) {

        if (p.firstStartTime == -1) {
            p.firstStartTime = time;
        }

        int start = time;
        int used = 0;

        while (used < quantum && p.remainingTime > 0) {
            p.remainingTime--;
            time++;
            used++;
            busyTime++;
            admitArrivals();
            printStatus(p);
        }

        timeline.add(new Segment("P" + p.id, start, time));

        if (p.remainingTime == 0) {
            finish(p);
        } else {
            // used the whole quantum and not finished -> CPU-bound batch job -> Tier 2
            p.tier2EntryTime = time;
            tier2.add(p);
            log("\nP" + p.id + " moved to Tier 2");
            printStatus(null);
        }
    }

    // --------------------------------------------------------------- Tier 2

    private void runTier2(Process p) {

        if (p.firstStartTime == -1) {
            p.firstStartTime = time;
        }

        int start = time;

        while (p.remainingTime > 0) {          // non-preemptive: runs to completion
            p.remainingTime--;
            time++;
            busyTime++;
            admitArrivals();                   // new arrivals wait in Tier 1
            printStatus(p);
        }

        timeline.add(new Segment("P" + p.id, start, time));
        finish(p);
    }

    private void finish(Process p) {
        p.finishTime = time;
        finished++;
        log("\nP" + p.id + " finished at time " + p.finishTime);
    }

    // -------------------------------------------------------------- metrics

    private void computeMetrics() {
        for (Process p : processes) {
            p.turnaroundTime = p.finishTime - p.arrivalTime;
            p.waitingTime = p.turnaroundTime - p.burstTime;
            p.responseTime = p.firstStartTime - p.arrivalTime;
        }
    }

    public double getAvgWaitingTime() {
        double s = 0;
        for (Process p : processes) s += p.waitingTime;
        return s / processes.length;
    }

    public double getAvgTurnaroundTime() {
        double s = 0;
        for (Process p : processes) s += p.turnaroundTime;
        return s / processes.length;
    }

    public double getAvgResponseTime() {
        double s = 0;
        for (Process p : processes) s += p.responseTime;
        return s / processes.length;
    }

    /** Fraction of the total time during which the CPU executed a process (CS and idle are not useful work). */
    public double getCpuUtilization() {
        return time == 0 ? 0 : (double) busyTime / time;
    }

    public int getEndTime() {
        return time;
    }

    public List<Segment> getTimeline() {
        return Collections.unmodifiableList(timeline);
    }

    // ---------------------------------------------------------------- output

    public void printResults() {

        System.out.println();
        System.out.println("--------------- Results ---------------");

        for (Process p : original) {
            System.out.println("P" + p.id
                    + "  Finish: " + p.finishTime
                    + "  Waiting: " + p.waitingTime
                    + "  Turnaround: " + p.turnaroundTime
                    + "  Response: " + p.responseTime);
        }

        System.out.println();
        System.out.printf("Average Waiting Time = %.2f%n", getAvgWaitingTime());
        System.out.printf("Average Turnaround Time = %.2f%n", getAvgTurnaroundTime());
        System.out.printf("Average Response Time = %.2f%n", getAvgResponseTime());
        System.out.printf("CPU Utilization = %.2f%%%n", getCpuUtilization() * 100);
        System.out.println();
    }

    public void printGantt() {

        StringBuilder sb = new StringBuilder("Gantt: ");
        for (Segment s : timeline) {
            sb.append("| ").append(s.label).append(" [").append(s.start).append("-").append(s.end).append("] ");
        }
        sb.append("|");
        System.out.println(sb);
    }

    private void log(String msg) {
        if (verbose) System.out.println(msg);
    }

    private void printStatus(Process running) {

        if (!verbose) return;

        System.out.println("\nTime: " + time);
        System.out.println(running == null ? "Running: None" : "Running: P" + running.id);

        System.out.print("Tier 1: ");
        if (tier1.isEmpty()) {
            System.out.println("[Empty]");
        } else {
            System.out.println(format(new ArrayList<>(tier1)));
        }

        System.out.print("Tier 2: ");
        if (tier2.isEmpty()) {
            System.out.println("[Empty]");
        } else {
            List<Process> sorted = new ArrayList<>(tier2);
            sorted.sort(Comparator.comparingInt((Process p) -> p.effectivePriority)
                    .thenComparingInt(p -> p.arrivalTime)
                    .thenComparingInt(p -> p.id));
            System.out.println(format(sorted));
        }
    }

    private String format(List<Process> list) {

        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Process p : list) {
            if (!first) sb.append(", ");
            first = false;
            sb.append("P").append(p.id)
              .append(" (remaining: ").append(p.remainingTime)
              .append(", Priority: ").append(p.effectivePriority)
              .append(")");
        }
        return sb.append("]").toString();
    }
}
