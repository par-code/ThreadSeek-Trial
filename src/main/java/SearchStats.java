
import java.util.concurrent.atomic.AtomicLong;

public class SearchStats {

    public AtomicLong filesScanned = new AtomicLong(0);
    public AtomicLong dirsScanned = new AtomicLong(0);
    public AtomicLong dirsSkipped = new AtomicLong(0);
    public AtomicLong matches = new AtomicLong(0);

    private volatile int threadsUsed;
    private long startTime;
    private long endTime;

    public void setThreadsUsed(int threadsUsed) {
        this.threadsUsed = threadsUsed;
    }

    public int getThreadsUsed() {
        return threadsUsed;
    }

    public void start() {
        startTime = System.nanoTime();
        endTime = 0;
    }

    public void stop() {
        endTime = System.nanoTime();
    }

    public double getSeconds() {
        long end = endTime == 0
                ? System.nanoTime() : endTime;

        return (end - startTime) / 1_000_000_000.0;
    }
}
