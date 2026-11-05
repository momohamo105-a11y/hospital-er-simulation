package hospital;

import hospital.sync.Semaphore;
import hospital.resource.WaitingRoom;
import hospital.resource.TreatmentRooms;
import hospital.actor.Patient;
import hospital.actor.Doctor;

public class Hospital {

    private WaitingRoom waitingRoom;
    private TreatmentRooms treatmentRooms;
    private Semaphore completedPatients;
    private Doctor[] doctors;
    private Thread[] patientThreads;

    // Prints messages safely from multiple threads.
    private static synchronized void log(String message) {
        System.out.println(message);
    }

    // Creates the hospital and starts the simulation.
    public Hospital(int capacity, int doctorCount, int patientCount) throws InterruptedException {

        // Validate the input values.
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero");
        }

        if (doctorCount <= 0) {
            throw new IllegalArgumentException("Doctor count must be greater than zero");
        }

        if (patientCount < 0) {
            throw new IllegalArgumentException("Patient count cannot be negative");
        }

        // Create shared resources.
        waitingRoom = new WaitingRoom(capacity);
        treatmentRooms = new TreatmentRooms();
        completedPatients = new Semaphore(0);

        // Create arrays.
        doctors = new Doctor[doctorCount];
        patientThreads = new Thread[patientCount];

        // Create doctors and give them access to shared resources.
        for (int i = 0; i < doctorCount; i++) {
            doctors[i] = new Doctor(
                i + 1,
                waitingRoom,
                treatmentRooms,
                completedPatients,
                Hospital::log
            );
        }

        // Create patients and their threads.
        for (int i = 0; i < patientCount; i++) {
            Patient patient = new Patient(
                i + 1,
                waitingRoom,
                Hospital::log
            );

            patientThreads[i] = new Thread(patient);
        }

        StringBuilder arrivalList = new StringBuilder("Patients arriving: ");
        for (int i = 0; i < patientCount; i++) {
            if (i > 0) arrivalList.append(" ");
            arrivalList.append("P").append(i + 1);
        }
        log(arrivalList.toString());

        // Start all doctors.
        for (int i = 0; i < doctorCount; i++) {
            doctors[i].start();
        }

        // Start all patients.
        for (int i = 0; i < patientCount; i++) {
            patientThreads[i].start();
            Thread.sleep(20);
        }

        // Wait until all patients finish their treatment.
        for (int i = 0; i < patientCount; i++) {
            completedPatients.acquire();
        }

        // Send shutdown signals to stop the doctors.
        waitingRoom.shutdown(doctorCount);

        // Wait for all doctors to finish.
        for (int i = 0; i < doctorCount; i++) {
            doctors[i].join();
        }

        // Wait for all patient threads to finish.
        for (int i = 0; i < patientCount; i++) {
            patientThreads[i].join();
        }

        // Display the final simulation messages.
        log("All patients have been treated.");
        log("Simulation completed.");

    }
}