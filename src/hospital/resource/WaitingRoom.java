package hospital.resource;
import hospital.sync.Semaphore;
import hospital.actor.Patient;

import java.util.LinkedList;
import java.util.Queue;


public class WaitingRoom {
    
    //the capacity-limited queue
    private final Queue<Patient> seat;
    
    // semaphores
    private final Semaphore fullSlots;
    private final Semaphore mutx;
    private final Semaphore emptySlots;
    
    
    public WaitingRoom(int c) {
        
        this.seat  = new LinkedList<>();
        
        this.emptySlots = new Semaphore(c);
        this.fullSlots = new Semaphore(0);  
        this.mutx = new Semaphore(1);  
        }
        
    
    // add a patient when a seat is available; otherwise wait outside
    public void enter(Patient p) throws InterruptedException {
        boolean hasSeat;

        mutx.acquire();
        try {
            hasSeat = emptySlots.tryAcquire(0);

            if (hasSeat) {
                seat.add(p);
                p.onEnteredWaitingRoom();
                fullSlots.release();
                return;
            }

            p.onWaitingRoomFull();
            p.onWaitingOutside();
        } finally {
            mutx.release();
        }

        emptySlots.acquire();
        mutx.acquire();
        try {
            seat.add(p);
            p.onEnteredWaitingRoom();
            fullSlots.release();
        } finally {
            mutx.release();
        }
    }
    
    //  let a doctor take the next waiting patient
    public Patient take() throws InterruptedException {
        
        fullSlots.acquire();
        
        mutx.acquire();
        
        Patient p ;
        
        try{
            p = seat.poll();
        } finally {
            mutx.release();
        }
        
        return p;
    }

    // Mark the seat as free after the doctor receives the patient.
    public void freeSeat() {
        emptySlots.release();
    }
    
    // If the time runs out and the patient has not completed the treatment
    public void returnPatient(Patient p) throws InterruptedException {
        
        enter(p);
    }
    
    // If all patients are treated
    public void shutdown(int doctorCount) throws InterruptedException {
        for (int i = 0; i < doctorCount; i++) {
            
            enter(Patient.POISON_PILL);
        }
    }
    
}
