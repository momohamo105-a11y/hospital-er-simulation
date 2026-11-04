package hospital.resource;
import hospital.sync.Semaphore;

import java.util.LinkedList;
import java.util.Queue;


public class WaitingRoom {
    
    private final int capacity ;
    
    //the capacity-limited queue
    private final queue<Patient> seats;
    
    // semaphores
    private final semaphore fullSlots;
    private final semaphore mutx;
    private final semaphore emptySlots;
    
    
    public WaitingRoom(int c) {
        
        this.capacity = c;
        this.seats  = new LinkedList<>();
        
        this.emptySlots = new semaphore(c);
        this.fullSlots = new semaphore(0);  
        this.fullSlots = new semaphore(1);
    }
    
    
    // add a patient when a seat is available; otherwise wait outside
    public void enter(Patient p) throws InterruptedException {
        
        emptySlots.acquire();
        
        mutx.acquire();
        
        try {
            seat.add(p);
        } finally {
            mutx.release();
        }
        
        fullSlots.release();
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
        
        emptySlots.release();
        
        return p;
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
