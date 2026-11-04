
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
                logger.accept("Doctor " + doctorId + " is leaving.");
                break;
            }

            logger.accept("Doctor " + doctorId + " is assigned to " + patient + ".");
            boolean roomAcquired = false;

            try {

                // Try to get a treatment room for at most 3 seconds
                roomAcquired = treatmentRooms.tryAcquire(3000);

                if (!roomAcquired) {

                    logger.accept("Doctor " + doctorId
                            + " could not get a treatment room.");

                    logger.accept("Doctor " + doctorId
                            + " is returning the patient to the waiting room.");

                    waitingRoom.returnPatient(patient);

                    continue;
                }

                logger.accept("Doctor " + doctorId
                        + " acquired a treatment room.");

                logger.accept("Doctor " + doctorId
                        + " started treating the patient.");

                // Generate a random treatment duration
                int treatmentTime = ThreadLocalRandom.current()
                        .nextInt(MIN_TREATMENT_TIME,
                                MAX_TREATMENT_TIME + 1);

                Thread.sleep(treatmentTime);

                // Release the room after treatment
                treatmentRooms.release();
                roomAcquired = false;

                logger.accept("Doctor " + doctorId
                        + " finished treating the patient.");
                patient.completeTreatment();
                completedPatients.release();

                logger.accept("Doctor " + doctorId + " is available again.");

                logger.accept("The patient treated by Doctor "
                        + doctorId + " has left.");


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
