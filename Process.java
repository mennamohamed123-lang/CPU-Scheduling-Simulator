public class Process {

    int id;

    int arrivalTime;
    int burstTime;
    int remainingTime;

    int priority;
    int effectivePriority;

    int tier2EntryTime = -1;   // time at which the process was demoted to Tier 2

    int firstStartTime = -1;
    int finishTime = -1;

    int waitingTime = 0;
    int turnaroundTime = 0;
    int responseTime = 0;

    public Process(int id, int arrivalTime,
                   int burstTime, int priority) {

        this.id = id;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.remainingTime = burstTime;

        this.priority = priority;
        this.effectivePriority = priority;
    }
}
