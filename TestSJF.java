import java.util.ArrayList;
import java.util.Scanner;

public class TestSJF {
        public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        ArrayList<Process> processes = new ArrayList<>();
        System.out.print("Enter number of processes: ");
        int n = input.nextInt();

        // بنلف بعدد ال processes علشان ناخد بيانات كل واحدة
        for (int i = 0; i < n; i++) {

            // P1 instead of P0 -> i+1
            System.out.println("\nProcess P" + (i + 1));
            System.out.print("Arrival Time: ");
            int arrivalTime = input.nextInt();
            System.out.print("Burst Time: ");
            int burstTime = input.nextInt();
            //بنحطها في الليست و ال priorty 0علشان دي مفيهاش اصلا 
            processes.add(
                    new Process(i + 1, arrivalTime, burstTime, 0)
            );
        }
        System.out.print("\nEnter Context Switching Time: ");
        int contextSwitchTime = input.nextInt();
        if (n <= 0 || contextSwitchTime < 0) {
            System.out.println("Invalid input!");
            input.close();
            return;
        }
        for (Process p : processes) {
            if (p.arrivalTime < 0 || p.burstTime <= 0) {
                System.out.println("Invalid process data!");
                input.close();
                return;
            }
        }
        // هنربط بين الفايلين بقى علشان يشتغلوا
        SJF.runSJF(processes, contextSwitchTime);
        input.close();
    }
}
