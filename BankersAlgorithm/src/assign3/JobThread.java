package assign3;

public class JobThread extends Thread {
    pcb mypcb;
    BankerSystem sys;
    
    public JobThread(pcb p, BankerSystem sys) {
        this.mypcb = p;
        this.sys = sys;
    }
    
    public void run() {
        int burstIdx = 0;
        int reqIdx = 0;
        
        // Loop through all CPU bursts
        while (burstIdx < mypcb.cpuBursts.length) {
            
            // Request CPU (Mutual Exclusion)
            mypcb.mysemaphore.Wait();
            System.out.println(mypcb.myclock.getTime() + "\t[Event] Job " + mypcb.jobName + " is RUNNING (CPU burst " + (burstIdx + 1) + ").");
            
            // Execute CPU burst
            try { 
                sleep(mypcb.cpuBursts[burstIdx]); 
            } catch (InterruptedException e) {}
            
            // Relinquish CPU
            mypcb.mysemaphore.Signal();
            burstIdx++;
            
            // Check if there is a resource request next
            if (reqIdx < mypcb.resourceRequests.length) {
                int request = mypcb.resourceRequests[reqIdx];
                
                boolean granted = sys.requestResources(mypcb, request);
                
                // Wait loop for unsafe or insufficient resources
                while (!granted) {
                    // Check if the job was terminated due to an invalid request (request > totalResources)
                    if (mypcb.isTerminated) {
                        System.out.println(mypcb.myclock.getTime() + "\t[Event] Job " + mypcb.jobName + " TERMINATED due to invalid resource request.");
                        break; // Exit the wait loop
                    }
                    
                    // Block thread until woken up by the system (resource release)
                    mypcb.waitSemaphore.Wait(); 
                    System.out.println(mypcb.myclock.getTime() + "\t[Event] Job " + mypcb.jobName + " retrying request for " + request + " resources.");
                    granted = sys.requestResources(mypcb, request);
                }
                
                // If the job was terminated due to an invalid request, break the main execution loop
                if (mypcb.isTerminated) {
                    break;
                }
                
                reqIdx++;
            } else {
                // No more requests, job is done
                break; 
            }
        }
        
        // Job finished (or terminated), return all resources to the system
        sys.releaseResources(mypcb);
    }
}