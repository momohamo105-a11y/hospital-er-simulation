
package hospital.actor;
import hospital.sync.Semaphore;
import hospital.resource.WaitingRoom;
import hospital.resource.TreatmentRooms;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.Objects;
public class Doctor extends Thread {

    private int doctorId;
    private WaitingRoom waitingRoom;
    private TreatmentRooms treatmentRooms;
    private Semaphore completedPatients;
    private final Consumer<String> logger;
    private static final int MIN_TREATMENT_TIME = 1000;
    private static final int MAX_TREATMENT_TIME = 5000;

    public Doctor(int doctorId, WaitingRoom waitingRoom,
            TreatmentRooms treatmentRooms,
            Semaphore completedPatients, Consumer<String> logger) {

        this.doctorId = doctorId;
        this.waitingRoom = waitingRoom;
        this.treatmentRooms = treatmentRooms;
        this.completedPatients = completedPatients;
        this.logger = Objects.requireNonNull(logger);
    }


    @Override
    public void run() {

        while (true) {

            Patient patient;

            // Get the next patient from the waiting room
            try {
                patient = waitingRoom.take();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }

            // Stop if the hospital is shutting down
            if (patient == Patient.POISON_PILL) {
                waitingRoom.freeSeat();
                logger.accept("Doctor " + doctorId + " is leaving.");
                break;
            }

            logger.accept("Doctor " + doctorId + " is assigned to " + patient + ".");
            waitingRoom.freeSeat();
            boolean roomAcquired = false;

            try {

                // Try to get a treatment room for at most 3 seconds
                logger.accept("Doctor " + doctorId
                        + " is trying to acquire a treatment room.");
                roomAcquired = treatmentRooms.tryAcquire(3000);

                if (!roomAcquired) {

                    logger.accept("Doctor " + doctorId
                            + " could not acquire a treatment room.");

                    logger.accept("Doctor " + doctorId
                            + " is sending " + patient + " back to the waiting room.");

                    waitingRoom.returnPatient(patient);
                    logger.accept("Doctor " + doctorId + " is now available.");

                    continue;
                }

                logger.accept("Doctor " + doctorId
                        + " acquired a treatment room.");

                logger.accept("Doctor " + doctorId
                        + " begins treating " + patient + ".");

                // Generate a random treatment duration
                int treatmentTime = ThreadLocalRandom.current()
                        .nextInt(MIN_TREATMENT_TIME,
                                MAX_TREATMENT_TIME + 1);

                Thread.sleep(treatmentTime);

                logger.accept("Doctor " + doctorId
                        + " finished treating " + patient + ".");
                logger.accept("Doctor " + doctorId
                        + " released the treatment room.");
                treatmentRooms.release();
                roomAcquired = false;
                patient.completeTreatment();
                completedPatients.release();

                logger.accept("Doctor " + doctorId + " is now available.");

                logger.accept(patient + " left.");


            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
                break;

            } finally {

                // Make sure a room is never left occupied "permenant"
                // if the doctor is interrupted during treatment
                if (roomAcquired) {
                    treatmentRooms.release();
                }
            }
        }
    }
}
