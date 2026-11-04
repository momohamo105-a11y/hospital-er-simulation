
package hospital.actor;

import hospital.sync.Semaphore;
import hospital.resource.WaitingRoom;
import hospital.resource.TreatmentRooms;
import java.util.concurrent.ThreadLocalRandom;

public class Doctor extends Thread {

    private int doctorId;
    private WaitingRoom waitingRoom;
    private TreatmentRooms treatmentRooms;
    private Semaphore completedPatients;

    private static final int MIN_TREATMENT_TIME = 1000;
    private static final int MAX_TREATMENT_TIME = 5000;

    public Doctor(int doctorId, WaitingRoom waitingRoom,
            TreatmentRooms treatmentRooms,
            Semaphore completedPatients) {

        this.doctorId = doctorId;
        this.waitingRoom = waitingRoom;
        this.treatmentRooms = treatmentRooms;
        this.completedPatients = completedPatients;
    }

    // this prevents overlapping of messages from different doctors
    private static synchronized void log(String message) {
        System.out.println(message);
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
                log("Doctor " + doctorId + " is leaving.");
                break;
            }

            log("Doctor " + doctorId + " received a patient.");

            boolean roomAcquired = false;

            try {

                // Try to get a treatment room for at most 3 seconds
                roomAcquired = treatmentRooms.tryAcquire(3000);

                if (!roomAcquired) {

                    log("Doctor " + doctorId
                            + " could not get a treatment room.");

                    log("Doctor " + doctorId
                            + " is returning the patient to the waiting room.");

                    waitingRoom.returnPatient(patient);

                    continue;
                }

                log("Doctor " + doctorId
                        + " acquired a treatment room.");

                log("Doctor " + doctorId
                        + " started treating the patient.");

                // Generate a random treatment duration
                int treatmentTime = ThreadLocalRandom.current()
                        .nextInt(MIN_TREATMENT_TIME,
                                MAX_TREATMENT_TIME + 1);

                Thread.sleep(treatmentTime);

                // Release the room after treatment
                treatmentRooms.release();
                roomAcquired = false;

                log("Doctor " + doctorId
                        + " finished treating the patient.");
                patient.completeTreatment();

                log("Doctor " + doctorId + " is available again.");

                log("The patient treated by Doctor "
                        + doctorId + " has left.");

                // Tell Hospital that one patient completed treatment
                completedPatients.release();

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
