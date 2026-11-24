public class TestTier1 {

    static void runCase(String name, Process[] processes, int q, int cs) {

        System.out.println("==================================");
        System.out.println(name + "  (Q = " + q + ", CS = " + cs + ")");
        System.out.println("==================================");

        ACS_Tier1 scheduler = new ACS_Tier1(q, cs);

        scheduler.run(processes);

        System.out.println("\nTier 1 finished at time " + scheduler.currentTime);

        System.out.println("\nTier 2 Processes:");

        for (Process p : scheduler.getTier2()) {
            System.out.println("P" + p.id + " Remaining Time: " + p.remainingTime);
        }

        System.out.println("\nFinished in Tier 1:");

        for (Process p : processes) {
            if (p.remainingTime == 0) {
                System.out.println("P" + p.id + " finished at " + p.finishTime);
            }
        }

        System.out.println();
    }

    public static void main(String[] args) {

        // Test Case 1: Q = 3, CS = 0
        // Expected: P3 finishes at 8; P1 and P2 end in Tier 2 (remaining 1 and 4)
        runCase("Test Case 1", new Process[] {
                new Process(1, 0, 4, 2),
                new Process(2, 1, 7, 3),
                new Process(3, 3, 2, 1)
        }, 3, 0);

        // Test Case 2: Q = 3, CS = 1
        // Expected: P1, P2 end in Tier 2 (remaining 2 and 3); P3 stays at 11 with remaining 1
        runCase("Test Case 2", new Process[] {
                new Process(1, 0, 5, 4),
                new Process(2, 1, 6, 2),
                new Process(3, 4, 4, 3)
        }, 3, 1);
    }
}