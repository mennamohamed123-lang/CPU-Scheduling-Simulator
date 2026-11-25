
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

    // تخزين آخر عملية تم تنفيذها لمعرفة هل نحتاج إلى Context Switching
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

        // ترتيب العمليات حسب زمن الوصول لضمان إدخالها بالترتيب الصحيح
        Arrays.sort(processes, Comparator.comparingInt((Process p) -> p.arrivalTime));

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

    //بدخل ال process لو وقتها جه ومدخلتش قبل كده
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

    // تنفيذ العملية الحالية لمدة لا تتجاوز الـ Quantum
    public void executeOneTurn(Process current) {

        int executionTime = 0;

        // تستمر العملية في التنفيذ حتى انتهاء الـ Quantum أو انتهاء العملية
        while (executionTime < quantum && current.remainingTime > 0) {

            // تسجيل أول زمن بدأت فيه العملية التنفيذ
            if (current.firstStartTime == -1) {
                current.firstStartTime = currentTime;
            }

            current.remainingTime--;

            currentTime++;
            executionTime++;

            // إدخال العمليات التي وصلت أثناء تنفيذ العملية الحالية
            addArrivedProcesses();

            printStatus(current);
        }
        //بشوف العملية خلصت ولا لا ولوخلصت اسجل خلصت امته
        if (current.remainingTime == 0) {

            current.finishTime = currentTime;
        //لو مخلصتش ادخلها tier2
        } else {
    
            tier2.add(current);

            System.out.println("\nP" + current.id + " moved to Tier 2");

            printStatus(null);
        }
    }
    // بشوف كل العمليات وصلت ولا لا
    public boolean hasNotAddedProcesses() {

        for (boolean a : added) {

            // لو في عمليه موصلتش برجع true
            if (!a) {
                return true;
            }
        }

        return false;
    }

    // تحديد أقرب زمن وصول لعملية لسه مدخلتش
    public int getNextArrivalTime() {

        // استخدام قيمة كبيرة كبداية حتى يتم استبدالها بأقرب زمن وصول
        int nextTime = Integer.MAX_VALUE;

        for (int i = 0; i < processes.length; i++) {

            // البحث عن أصغر زمن وصول للعمليات التي لم يتم إدخالها
            if (!added[i] && processes[i].arrivalTime < nextTime) {
                nextTime = processes[i].arrivalTime;
            }
        }
        return nextTime;
    }

    // تنفيذ فترة الـ Context Switching وتحديث الزمن خلالها
    public void performContextSwitch() {

        if (contextSwitch <= 0) {
            return;
        }

        System.out.println("\nContext Switching...");

        currentTime += contextSwitch;

        addArrivedProcesses();

        printStatus(null);
    }

    // التحقق مما إذا كانت جميع العمليات قد انتهت
    public boolean allProcessesFinished() {

        for (Process p : processes) {
            //لو لقيت وقت متبقي يبقى لسه مخلصناش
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

        // تنفيذ Context Switching عند الانتقال إلى عملية مختلفة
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

        // الاستمرار طالما توجد عمليات في Tier 1 أو عمليات لم تصل بعد
        while (!tier1.isEmpty() || hasNotAddedProcesses()) {

            // التعامل مع حالة عدم وجود عمليات جاهزة للتنفيذ
            if (tier1.isEmpty()) {

                // الانتقال إلى زمن وصول أقرب عملية بدلاً من زيادة الزمن وحدة بوحدة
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
