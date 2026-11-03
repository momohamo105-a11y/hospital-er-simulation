package hospital.resource;

import hospital.sync.Semaphore;

public class TreatmentRooms {
    private final Semaphore rooms = new Semaphore(2);

    // Try to reserve a room before the timeout expires.
    public boolean tryAcquire(long timeoutMillis) throws InterruptedException {
        return rooms.tryAcquire(timeoutMillis);
    }

    // Release a room that was reserved earlier.
    public void release() {
        rooms.release();
    }
}
