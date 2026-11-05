package hospital.actor;

import hospital.resource.WaitingRoom;

import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

public class Patient implements Runnable {

    // Special signal used by WaitingRoom to stop doctors.
    public static final Patient POISON_PILL = new Patient();

    private final int id;
    private final WaitingRoom waitingRoom;
    private final Consumer<String> logger;
    private final CountDownLatch treatmentCompleted;

    private final boolean poisonPill;

    public Patient(int id, WaitingRoom waitingRoom, Consumer<String> logger) {
        if (id <= 0) {
            throw new IllegalArgumentException("Patient ID must be positive");
        }

        this.id = id;
        this.waitingRoom = Objects.requireNonNull(waitingRoom);
        this.logger = Objects.requireNonNull(logger);
        this.treatmentCompleted = new CountDownLatch(1);
        this.poisonPill = false;
    }

    // Constructor for the shutdown signal.
    private Patient() {
        this.id = -1;
        this.waitingRoom = null;
        this.logger = message -> { };
        this.treatmentCompleted = new CountDownLatch(0);
        this.poisonPill = true;
    }

    @Override
    public void run() {
        if (poisonPill) {
            return;
        }

        try {
            logger.accept(this + " arrived.");

            // Request entry into the bounded waiting room.
            waitingRoom.enter(this);

            // Stay alive until the doctor completes treatment.
            treatmentCompleted.await();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Called by WaitingRoom when no seat is available.
    public void onWaitingRoomFull() {
        if (!poisonPill) {
            logger.accept("The waiting room is full.");
        }
    }

    // Called by WaitingRoom when no seat is available.
    public void onWaitingOutside() {
        if (!poisonPill) {
            logger.accept(this + " is waiting outside for an available seat.");
        }
    }

    // Called by WaitingRoom after the patient gets a seat.
    public void onEnteredWaitingRoom() {
        if (!poisonPill) {
            logger.accept(this + " entered the waiting room.");
        }
    }

    // Called by Doctor after successful treatment.
    public void completeTreatment() {
        if (!poisonPill) {
            treatmentCompleted.countDown();
        }
    }

    public boolean isPoisonPill() {
        return poisonPill;
    }

    public int getId() {
        return id;
    }

    @Override
    public String toString() {
        return poisonPill ? "POISON_PILL" : "P" + id;
    }
}
