package hospital.sync;

public class Semaphore {
    private int permits;

    // Create the semaphore with its starting number of permits.
    public Semaphore(int initialPermits) {
        if (initialPermits < 0) {
            throw new IllegalArgumentException("Initial permits cannot be negative");
        }
        permits = initialPermits;
    }

    // Wait until a permit is available, then take it.
    public synchronized void acquire() throws InterruptedException {
        while (permits == 0) {
            wait();
        }
        permits--;
    }

    // Return one permit and wake up waiting threads.
    public synchronized void release() {
        permits++;
        notifyAll();
    }

    // Try to take a permit, waiting for at most the given time.
    public synchronized boolean tryAcquire(long timeoutMillis) throws InterruptedException {
        if (timeoutMillis < 0) {
            throw new IllegalArgumentException("Timeout cannot be negative");
        }

        if (permits > 0) {
            permits--;
            return true;
        }

        long startNanos = System.nanoTime();
        long timeoutNanos = timeoutMillis * 1_000_000L;

        while (permits == 0) {
            long elapsedNanos = System.nanoTime() - startNanos;
            long remainingNanos = timeoutNanos - elapsedNanos;
            if (remainingNanos <= 0) {
                return false;
            }

            long waitMillis = remainingNanos / 1_000_000L;
            int waitNanos = (int) (remainingNanos % 1_000_000L);
            wait(waitMillis, waitNanos);
        }

        permits--;
        return true;
    }
}
