    package hospital;
    import java.util.Scanner;

    public class Main {
        public static void main(String[] args) throws InterruptedException{

            Scanner input = new Scanner(System.in);

            System.out.print("Enter waiting room capacity: ");
                int capacity = input.nextInt();
                while (capacity <= 0) {
            System.out.print("Capacity must be positive. Enter again: ");
            capacity = input.nextInt();
        }

            System.out.print("Enter number of doctors: ");
                int doctorCount = input.nextInt();
            while (doctorCount <= 0) {
        System.out.print(" number of doctors must be positive. Enter again: ");
        doctorCount = input.nextInt();
    }

            System.out.print("Enter number of patients: ");
                int patientCount = input.nextInt();
            while (patientCount  <= 0) {
        System.out.print(" number of patiens must be positive. Enter again: ");
        patientCount = input.nextInt();
    }


            input.close();
        Hospital hospital=new Hospital(capacity,doctorCount,patientCount);
    }
    }