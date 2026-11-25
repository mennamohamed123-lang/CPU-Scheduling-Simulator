import java.util.ArrayList;

public class SJF {
    public static Process getShortestProcess(
            ArrayList<Process> processes, int currentTime) {
        Process shortest = null;
        for (Process p : processes) {
            if (p.arrivalTime <= currentTime &&
                    p.remainingTime > 0) {
                if (shortest == null ||
                        p.remainingTime < shortest.remainingTime) {
                    shortest = p;
                }
            }
        }
        return shortest;
    }


    public static void runSJF(
            ArrayList<Process> processes, int contextSwitchTime) {

        int currentTime = 0;
        int completed = 0;
        int numberOfProcesses = processes.size();
        Process previousProcess = null;
        ArrayList<String> ganttChart = new ArrayList<>();

        double totalWaitingTime = 0;
        double totalTurnaroundTime = 0;

        while (completed < numberOfProcesses) {
            Process current = getShortestProcess(
                    processes, currentTime);

            if (current == null) {
                ganttChart.add("NoProcess");
                currentTime++;
                previousProcess = null;
                continue;
            }

            if (previousProcess != null &&
                    previousProcess != current &&
                    contextSwitchTime > 0) {

                for (int i = 0; i < contextSwitchTime; i++) {
                    ganttChart.add("CS");
                    currentTime++;
                }
                previousProcess = null;
                continue;
            }

            if (current.firstStartTime == -1) {
                current.firstStartTime = currentTime;
            }
            
            ganttChart.add("P" + current.id);
            current.remainingTime--;
            currentTime++;

            if (current.remainingTime == 0) {
                current.finishTime = currentTime;

                current.turnaroundTime =
                        current.finishTime - current.arrivalTime;

                current.waitingTime =
                        current.turnaroundTime - current.burstTime;

                current.responseTime =
                        current.firstStartTime - current.arrivalTime;

                totalWaitingTime += current.waitingTime;

                totalTurnaroundTime += current.turnaroundTime;

                completed++;
            }

            previousProcess = current;
        }

        printGanttChart(ganttChart);
        printResults(processes,
                totalWaitingTime,
                totalTurnaroundTime);
    }


    public static void printGanttChart(
            ArrayList<String> ganttChart) {

        System.out.println("\nGantt Chart:");

        if (ganttChart.isEmpty()) {
            return;
        }
        System.out.print("0");
        String previous = ganttChart.get(0);
        for (int i = 1; i < ganttChart.size(); i++) {
            String current = ganttChart.get(i);
            if (!current.equals(previous)) {
                System.out.print(" -- " + previous + " -- " + i);
                previous = current;
            }
        }
        System.out.println(" -- " + previous +
                " -- " + ganttChart.size());
    }


    public static void printResults(
            ArrayList<Process> processes,
            double totalWaitingTime,
            double totalTurnaroundTime) {

        System.out.println("\nScheduling Results:");

        System.out.printf("%-10s %-10s %-10s %-10s %-10s %-10s%n",
                "Process", "Finish", "TAT", "Waiting",
                "Response", "Burst");

        for (Process p : processes) {
            System.out.printf("%-10s %-10d %-10d %-10d %-10d %-10d%n",
                    "P" + p.id,
                    p.finishTime,
                    p.turnaroundTime,
                    p.waitingTime,
                    p.responseTime,
                    p.burstTime);
        }

        int numberOfProcesses = processes.size();

        double averageWaitingTime =
                totalWaitingTime / numberOfProcesses;

        double averageTurnaroundTime =
                totalTurnaroundTime / numberOfProcesses;

        System.out.println("\nAverage Waiting Time = "
                + averageWaitingTime);

        System.out.println("Average Turnaround Time = "
                + averageTurnaroundTime);
    }
}
