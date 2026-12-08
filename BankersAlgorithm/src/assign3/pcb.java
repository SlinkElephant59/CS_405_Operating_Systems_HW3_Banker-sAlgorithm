package assign3;

public class pcb {
    int pid;
    String jobName;
    int[] cpuBursts;
    int[] resourceRequests;
    
    clock myclock;
    semaphore mysemaphore;      // The shared CPU semaphore
    semaphore waitSemaphore;    // Personal semaphore to block thread if resources are unsafe
    
    int maxResources;           // Total max resources this job will ever need
    boolean isWaiting;
    boolean isTerminated;

    public pcb(int pid, String jobName, int[] cpuBursts, int[] resourceRequests, clock myclock, semaphore cpuSem) {
        this.pid = pid;
        this.jobName = jobName;
        this.cpuBursts = cpuBursts;
        this.resourceRequests = resourceRequests;
        this.myclock = myclock;
        this.mysemaphore = cpuSem;
        
        this.waitSemaphore = new semaphore(0); // Starts at 0 so Wait() blocks immediately
        this.isWaiting = false;
        this.isTerminated = false;
        
        // Calculate max resources needed for Banker's Algorithm
        this.maxResources = 0;
        for(int r : resourceRequests) {
            this.maxResources += r;
        }
    }
}