import java.util.List;


public class AgingManager {

    private final int interval;

    public AgingManager(int interval) {
        if (interval <= 0) {
            throw new IllegalArgumentException("Aging interval must be > 0");
        }
        this.interval = interval;
    }

    public int getInterval() {
        return interval;
    }

    public int getWaitTime(Process p, int now) {
        if (p.tier2EntryTime < 0) return 0;
        return Math.max(0, now - p.tier2EntryTime);
    }

    public int computePriority(Process p, int now) {
        return Math.max(1, p.priority - getWaitTime(p, now) / interval);
    }

    /** Re-computes the effective priority of every process waiting in Tier 2. */
    public void apply(List<Process> tier2, int now, boolean log) {
        for (Process p : tier2) {
            int updated = computePriority(p, now);
            if (updated != p.effectivePriority) {
                p.effectivePriority = updated;
                if (log) {
                    System.out.println("t=" + now + " aging: P" + p.id
                            + " waited " + getWaitTime(p, now)
                            + " -> effectivePriority=" + p.effectivePriority);
                }
            }
        }
    }

    
    public Process selectBest(List<Process> tier2) {
        Process best = null;
        for (Process p : tier2) {
            if (best == null
                    || p.effectivePriority < best.effectivePriority
                    || (p.effectivePriority == best.effectivePriority && p.arrivalTime < best.arrivalTime)
                    || (p.effectivePriority == best.effectivePriority && p.arrivalTime == best.arrivalTime
                        && p.id < best.id)) {
                best = p;
            }
        }
        return best;
    }
}
