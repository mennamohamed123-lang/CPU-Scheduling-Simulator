import java.io.*;
import java.util.*;

public class Main {

    interface Runner { void run(Process[] ps, int q, int cs, int aging, boolean verbose); }

    static final Runner ACS = (ps, q, cs, aging, v) -> {
        ACSScheduler s = new ACSScheduler(q, cs, aging);
        s.setVerbose(v);
        s.run(ps);
        if (v) s.printGantt();
    };

    static final Runner SJF_RUN = (ps, q, cs, aging, v) -> {
        PrintStream real = System.out;
        if (!v) System.setOut(new PrintStream(new OutputStream() { public void write(int b) {} }));
        try { SJF.runSJF(new ArrayList<>(Arrays.asList(ps)), cs); }
        finally { System.setOut(real); }
    };

    static class Case {
        final String name; final int[][] data; final int q, cs, aging;   
        Case(String name, int[][] data, int q, int cs, int aging) {
            this.name = name; this.data = data; this.q = q; this.cs = cs; this.aging = aging;
        }
    }

    static final Case[] CASES = {
        new Case("TC1", new int[][]{{0, 4, 2}, {1, 7, 3}, {3, 2, 1}}, 3, 0, 4),
        new Case("TC2", new int[][]{{0, 5, 4}, {1, 6, 2}, {4, 4, 3}}, 3, 1, 4),
        new Case("TC3", new int[][]{{0, 6, 4}, {0, 6, 3}, {1, 6, 2}, {2, 6, 1}}, 2, 0, 2),
        new Case("TC4", new int[][]{{0, 3, 2}, {10, 5, 1}, {11, 8, 3}, {12, 2, 2}}, 4, 1, 4)
    };

    static class Metrics {
        final Process[] ps;
        double avgWT, avgTAT, avgRT, cpuUtil;

        Metrics(Process[] ps) {
            this.ps = ps;
            int end = 0, busy = 0;
            for (Process p : ps) {
                if (p.finishTime < 0 || p.firstStartTime < 0)
                    throw new IllegalStateException("P" + p.id + " has no start/finish time");
                p.turnaroundTime = p.finishTime - p.arrivalTime;
                p.waitingTime = p.turnaroundTime - p.burstTime;
                p.responseTime = p.firstStartTime - p.arrivalTime;
                avgWT += p.waitingTime; avgTAT += p.turnaroundTime; avgRT += p.responseTime;
                end = Math.max(end, p.finishTime);
                busy += p.burstTime;
            }
            int n = ps.length;
            avgWT /= n; avgTAT /= n; avgRT /= n;
            cpuUtil = end == 0 ? 0 : 100.0 * busy / end;
        }

        void print(String title) {
            System.out.println("\n===== " + title + " =====");
            System.out.printf("%-9s%-9s%-7s%-9s%-9s%-12s%-9s%n",
                    "Process", "Arrival", "Burst", "Finish", "Waiting", "Turnaround", "Response");
            for (Process p : ps)
                System.out.printf("P%-8d%-9d%-7d%-9d%-9d%-12d%-9d%n",
                        p.id, p.arrivalTime, p.burstTime, p.finishTime,
                        p.waitingTime, p.turnaroundTime, p.responseTime);
            System.out.printf("Average Waiting Time    = %.2f%n", avgWT);
            System.out.printf("Average Turnaround Time = %.2f%n", avgTAT);
            System.out.printf("Average Response Time   = %.2f%n", avgRT);
            System.out.printf("CPU Utilization         = %.2f%%%n", cpuUtil);
        }
    }

    static Process[] make(int[][] d) {                 
        Process[] ps = new Process[d.length];
        for (int i = 0; i < d.length; i++) ps[i] = new Process(i + 1, d[i][0], d[i][1], d[i][2]);
        return ps;
    }

    static Metrics eval(Runner r, Case k, int q, int cs) {
        Process[] ps = make(k.data);
        r.run(ps, q, cs, k.aging, false);
        return new Metrics(ps);
    }

    static Metrics runAndReport(String title, Runner r, Case k) {
        try {
            Process[] ps = make(k.data);
            System.out.println("\n################ " + title + " ################");
            r.run(ps, k.q, k.cs, k.aging, true);
            Metrics m = new Metrics(ps);
            m.print(title);
            return m;
        } catch (RuntimeException e) {
            System.out.println("[" + title + "] failed: " + e.getMessage());
            return null;
        }
    }

    static String row(String tc, String alg, int q, int cs, Metrics m) {
        return String.format(Locale.US, "%s,%s,%d,%d,%.2f,%.2f,%.2f,%.2f",
                tc, alg, q, cs, m.avgWT, m.avgTAT, m.avgRT, m.cpuUtil);
    }

    static void sweep() {
        int[] qs = {1, 2, 3, 4, 5, 6, 8, 10};
        int[] css = {0, 1, 2, 3};
        try (PrintWriter w = new PrintWriter("sweep.csv")) {
            w.println("testcase,algorithm,Q,CS,avgWT,avgTAT,avgRT,cpuUtil");
            for (Case k : CASES) {
                for (int cs : css) {
                    for (int q : qs) w.println(row(k.name, "ACS", q, cs, eval(ACS, k, q, cs)));
                    w.println(row(k.name, "SJF", 0, cs, eval(SJF_RUN, k, 0, cs)));   
                }
            }
            System.out.println("Wrote sweep.csv");
        } catch (IOException | RuntimeException e) {
            System.out.println("Sweep failed: " + e.getMessage());
        }
    }

    static Case readCustom(Scanner in) {
        System.out.print("Number of processes: ");
        int n = in.nextInt();
        int[][] d = new int[n][3];
        for (int i = 0; i < n; i++) {
            System.out.print("P" + (i + 1) + " (arrival burst priority): ");
            d[i][0] = in.nextInt(); d[i][1] = in.nextInt(); d[i][2] = in.nextInt();
        }
        System.out.print("Quantum: ");           int q = in.nextInt();
        System.out.print("Context switch: ");    int cs = in.nextInt();
        System.out.print("Aging interval: ");    int ag = in.nextInt();
        return new Case("Custom", d, q, cs, ag);
    }

    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        System.out.println("1-4) Preset test case (Q, CS, aging taken from the report)");
        System.out.println("5) Custom input    6) Sweep -> sweep.csv");
        int c = in.nextInt();
        if (c == 6) { sweep(); return; }

        Case k = (c >= 1 && c <= 4) ? CASES[c - 1] : readCustom(in);
        System.out.println("\n" + k.name + ": Q=" + k.q + ", CS=" + k.cs + ", aging interval=" + k.aging);

        Metrics a = runAndReport("ACS", ACS, k);
        Metrics s = runAndReport("Preemptive SJF", SJF_RUN, k);

        if (a != null && s != null) {
            System.out.println("\n===== Comparison =====");
            System.out.printf("%-16s%-10s%-10s%-10s%-10s%n", "", "avgWT", "avgTAT", "avgRT", "CPU%");
            System.out.printf(Locale.US, "%-16s%-10.2f%-10.2f%-10.2f%-10.2f%n", "ACS", a.avgWT, a.avgTAT, a.avgRT, a.cpuUtil);
            System.out.printf(Locale.US, "%-16s%-10.2f%-10.2f%-10.2f%-10.2f%n", "Preemptive SJF", s.avgWT, s.avgTAT, s.avgRT, s.cpuUtil);
        }
    }
}