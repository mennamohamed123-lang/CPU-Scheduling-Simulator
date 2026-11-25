import java.util.*;

public class Tier2Priority {

    private List<Process> tier2;

    private int currentTime;
    private int contextSwitch;
    private Process lastProcess;

    private Map<Process, Integer> waitStartTime = new HashMap<>();

    private int agingInterval;

    public Tier2Priority(ArrayList<Process> processes, int startTime,
                         int contextSwitch, int agingInterval) {

        this.currentTime = startTime;
        this.contextSwitch = contextSwitch;
        this.agingInterval = agingInterval;
        this.tier2 = new ArrayList<>(processes);
        this.lastProcess = null;

        for (Process p : processes) {
            waitStartTime.put(p, p.tier2EntryTime >= 0 ? p.tier2EntryTime : startTime);
        }
    }

    // Tells Tier 2 which process was last on the CPU (from Tier 1) so the first context switch is counted
    public void setLastProcess(Process p) {
        this.lastProcess = p;
    }

    public void markEnteredTier2(Process p, int time) {
        waitStartTime.put(p, time);
    }

    public int getWaitTime(Process p, int atTime) {
        Integer start = waitStartTime.get(p);
        if (start == null) return 0;
        return atTime - start;
    }

    public int getCurrentTime() {
        return currentTime;
    }

    public boolean isFinished() {
        return tier2.isEmpty();
    }

    private Process selectNext() {
        if (tier2.isEmpty()) return null;

        Process best = tier2.get(0);
        for (Process p : tier2) {
            if (p.effectivePriority < best.effectivePriority) {
                best = p;
            } else if (p.effectivePriority == best.effectivePriority
                    && p.arrivalTime < best.arrivalTime) {
                best = p;
            } else if (p.effectivePriority == best.effectivePriority
                    && p.arrivalTime == best.arrivalTime
                    && p.id < best.id) {
                best = p;
            }
        }
        tier2.remove(best);
        waitStartTime.remove(best);
        return best;
    }

    private void applyAging() {
        for (Process p : tier2) {
            int waited = getWaitTime(p, currentTime);
            int improvement = waited / agingInterval;
            int newEffective = Math.max(1, p.priority - improvement);

            if (newEffective != p.effectivePriority) {
                p.effectivePriority = newEffective;
                System.out.println("t=" + currentTime + " aging: P" + p.id +
                        " waited " + waited + " -> effectivePriority=" + p.effectivePriority);
            }
        }
    }

    public void printStatus(Process running) {

        System.out.println();
        System.out.println("Time: " + currentTime);

        if (running == null) {
            System.out.println("Running: None");
        } else {
            System.out.println("Running: P" + running.id);
        }

        System.out.println("Tier 1: [Empty]");

        System.out.print("Tier 2: ");

        if (tier2.isEmpty()) {
            System.out.println("[Empty]");
            return;
        }

        List<Process> sorted = new ArrayList<>(tier2);
        sorted.sort(Comparator.comparingInt((Process p) -> p.effectivePriority)
                .thenComparingInt(p -> p.arrivalTime)
                .thenComparingInt(p -> p.id));

        System.out.print("[");
        boolean first = true;
        for (Process p : sorted) {
            if (!first) System.out.print(", ");
            first = false;
            System.out.print("P" + p.id +
                    " (remaining: " + p.remainingTime +
                    ", Priority: " + p.effectivePriority + ")");
        }
        System.out.println("]");
    }

    public void performContextSwitch() {

        if (contextSwitch <= 0) return;

        System.out.println();
        System.out.println("Context Switching...");

        currentTime += contextSwitch;

        applyAging();

        printStatus(null);
    }

    private void executeProcess(Process current) {

        if (current.firstStartTime == -1) {
            current.firstStartTime = currentTime;
        }

        printStatus(current);

        while (current.remainingTime > 0) {
            current.remainingTime--;
            currentTime++;
            printStatus(current);
        }

        current.finishTime = currentTime;

        System.out.println();
        System.out.println("P" + current.id + " finished at time " + current.finishTime);
    }

    public void run() {

        while (!tier2.isEmpty()) {

            applyAging();

            Process current = selectNext();

            if (lastProcess != null && lastProcess != current) {
                performContextSwitch();
            }

            executeProcess(current);

            lastProcess = current;
        }

        printStatus(null);
    }

    public void calculateMetrics(ArrayList<Process> processes) {
        for (Process p : processes) {
            if (p.finishTime == -1) continue;
            p.turnaroundTime = p.finishTime - p.arrivalTime;
            p.waitingTime = p.turnaroundTime - p.burstTime;
            p.responseTime = p.firstStartTime - p.arrivalTime;
        }
    }

    public void printMetrics(ArrayList<Process> processes) {

        double totalWaiting = 0;
        double totalTurnaround = 0;

        System.out.println();
        System.out.println("=================================");
        System.out.println("Process Statistics");
        System.out.println("=================================");

        for (Process p : processes) {
            System.out.println("P" + p.id +
                    " | Finish = " + p.finishTime +
                    " | Waiting = " + p.waitingTime +
                    " | Turnaround = " + p.turnaroundTime +
                    " | Response = " + p.responseTime);

            totalWaiting += p.waitingTime;
            totalTurnaround += p.turnaroundTime;
        }

        System.out.println();
        System.out.printf("Average Waiting Time = %.2f\n", totalWaiting / processes.size());
        System.out.printf("Average Turnaround Time = %.2f\n", totalTurnaround / processes.size());
    }
}
