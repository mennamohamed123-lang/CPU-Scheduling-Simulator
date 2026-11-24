
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.Queue;

public class ACS_Tier1 {

    Queue<Process> tier1 = new LinkedList<>();
    ArrayList<Process> tier2 = new ArrayList<>();

    int quantum;
    int currentTime = 0;
    int contextSwitch;

    Process lastProcess = null;

    Process[] processes;
    boolean[] added;

    public ACS_Tier1(int quantum, int contextSwitch) {

        this.quantum = quantum;
        this.contextSwitch = contextSwitch;
    }

    public void init(Process[] input) {

        tier1.clear();
        tier2.clear();

        currentTime = 0;
        lastProcess = null;

        processes = input.clone();

        Arrays.sort(processes,
                Comparator.comparingInt((Process p) -> p.arrivalTime));

        added = new boolean[processes.length];

        for (Process p : processes) {

            p.remainingTime = p.burstTime;

            p.firstStartTime = -1;
            p.finishTime = -1;

            p.waitingTime = 0;
            p.turnaroundTime = 0;
            p.responseTime = 0;

            p.effectivePriority = p.priority;
        }
    }

    public void addArrivedProcesses() {

        for (int i = 0; i < processes.length; i++) {

            if (!added[i] && processes[i].arrivalTime <= currentTime) {

                tier1.add(processes[i]);
                added[i] = true;
            }
        }
    }

    public void printStatus(Process running) {

        System.out.println("\nTime: " + currentTime);

        if (running == null) {
            System.out.println("Running: None");
        } else {
            System.out.println("Running: P" + running.id);
        }

        System.out.print("Tier 1: ");

        if (tier1.isEmpty()) {
            System.out.print("[Empty]");
        } else {
            printList(tier1);
        }

        System.out.println();

        System.out.print("Tier 2: ");

        if (tier2.isEmpty()) {
            System.out.print("[Empty]");
        } else {
            printList(tier2);
        }

        System.out.println();
    }

    private void printList(Iterable<Process> list) {

        StringBuilder sb = new StringBuilder("[");

        for (Process p : list) {

            if (sb.length() > 1) {
                sb.append(", ");
            }

            sb.append("P").append(p.id)
              .append(" (remaining: ").append(p.remainingTime)
              .append(", Priority: ").append(p.effectivePriority)
              .append(")");
        }

        sb.append("]");
        System.out.print(sb);
    }

    public void executeOneTurn(Process current) {

        int executionTime = 0;

        while (executionTime < quantum && current.remainingTime > 0) {

            if (current.firstStartTime == -1) {
                current.firstStartTime = currentTime;
            }

            current.remainingTime--;

            currentTime++;
            executionTime++;

            addArrivedProcesses();

            printStatus(current);
        }

        if (current.remainingTime == 0) {

            current.finishTime = currentTime;

        } else {

            tier2.add(current);

            System.out.println("\nP" + current.id + " moved to Tier 2");

            printStatus(null);
        }
    }

    public boolean hasNotAddedProcesses() {

        for (boolean a : added) {
            if (!a) {
                return true;
            }
        }

        return false;
    }

    public int getNextArrivalTime() {

        int nextTime = Integer.MAX_VALUE;

        for (int i = 0; i < processes.length; i++) {

            if (!added[i] && processes[i].arrivalTime < nextTime) {
                nextTime = processes[i].arrivalTime;
            }
        }

        return nextTime;
    }

    public void performContextSwitch() {

        if (contextSwitch <= 0) {
            return;
        }

        System.out.println("\nContext Switching...");

        currentTime += contextSwitch;

        addArrivedProcesses();

        printStatus(null);
    }

    public boolean allProcessesFinished() {

        for (Process p : processes) {

            if (p.remainingTime > 0) {
                return false;
            }
        }

        return true;
    }

    public boolean runNextTurn() {

        addArrivedProcesses();

        if (tier1.isEmpty()) {
            return false;
        }

        Process current = tier1.poll();

        if (lastProcess != null && lastProcess != current) {
            performContextSwitch();
        }

        executeOneTurn(current);

        lastProcess = current;

        return true;
    }

    public void run(Process[] input) {

        init(input);

        addArrivedProcesses();
        printStatus(null);

        while (!tier1.isEmpty() || hasNotAddedProcesses()) {

            if (tier1.isEmpty()) {

                currentTime = Math.max(
                        currentTime, getNextArrivalTime());

                lastProcess = null;

                addArrivedProcesses();
            }

            runNextTurn();
        }
    }

    public void calculateMetrics(Process[] input) {

        for (Process p : input) {

            if (p.finishTime == -1) {
                continue;
            }

            p.turnaroundTime = p.finishTime - p.arrivalTime;

            p.waitingTime = p.turnaroundTime - p.burstTime;

            p.responseTime = p.firstStartTime - p.arrivalTime;
        }
    }
    public ArrayList<Process> getTier2() {

        return tier2;
    }
}
