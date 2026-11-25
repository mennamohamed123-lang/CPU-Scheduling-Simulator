import java.util.*;

public class Tier2PriorityTest {
    static void runCase(String name, Process[] processes, int quantum, int contextSwitch) {

        System.out.println("____________________________");
        System.out.println(name);
        System.out.println("____________________________");

        // Tier 1:
        ACS_Tier1 tier1 = new ACS_Tier1(quantum, contextSwitch);
        tier1.run(processes);

        System.out.println();
        System.out.println("Tier 1 Finished at Time = " + tier1.currentTime);

        ArrayList<Process> tier2Processes = tier1.getTier2();

        // Tier 2:
        if (!tier2Processes.isEmpty()) {
            Tier2Priority tier2 = new Tier2Priority(
                    tier2Processes, tier1.currentTime, contextSwitch, 4);

            tier2.setLastProcess(tier1.lastProcess);

            tier2.run();
        }

        // Final Metrics:
        double totalWaiting = 0;
        double totalTurnaround = 0;
        double totalResponse = 0;

        System.out.println();
        System.out.println("--------------- Results ---------------");

        for (Process p : processes) {
            if (p.finishTime == -1) {
                System.out.println("WARNING: P" + p.id + " never finished.");
                continue;
            }

            p.turnaroundTime = p.finishTime - p.arrivalTime;
            p.waitingTime = p.turnaroundTime - p.burstTime;
            p.responseTime = p.firstStartTime - p.arrivalTime;

            totalWaiting += p.waitingTime;
            totalTurnaround += p.turnaroundTime;
            totalResponse += p.responseTime;

            System.out.println(
                    "P" + p.id
                            + "  Finish: " + p.finishTime
                            + "  Waiting: " + p.waitingTime
                            + "  Turnaround: " + p.turnaroundTime
                            + "  Response: " + p.responseTime);
        }

        System.out.println();

        System.out.printf("Average Waiting Time = %.2f%n", totalWaiting / processes.length);
        System.out.printf("Average Turnaround Time = %.2f%n", totalTurnaround / processes.length);
        System.out.printf("Average Response Time = %.2f%n", totalResponse / processes.length);
        System.out.println();
    }

    public static void main(String[] args) {

        // Test Case 1:
        runCase("Test Case 1:", new Process[] {
                new Process(1, 0, 4, 2),
                new Process(2, 1, 7, 3),
                new Process(3, 3, 2, 1)
        }, 3, 0);

        // Test Case 2:
        runCase("Test Case 2:", new Process[] {
                new Process(1, 0, 5, 4),
                new Process(2, 1, 6, 2),
                new Process(3, 4, 4, 3)
        }, 3, 1);
    }
}
