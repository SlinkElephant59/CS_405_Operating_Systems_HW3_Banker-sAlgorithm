package assign3;

import java.util.*;
import java.io.*;

public class BankerSystem extends Thread {
    int totalResources;
    int available;
    int degreeOfMultiprogramming;

    List<pcb> allJobs;
    List<String> excludedJobs;   // Jobs rejected at parse time (impossible requests)
    int nextJobToStartIndex;

    semaphore cpu;
    clock sysclock;

    // Banker's Algorithm 1D arrays (single resource type)
    int[] max;
    int[] allocation;
    int[] need;

    // Run statistics for the final summary 
    int safeAllocations = 0;
    int unsafeWaits = 0;
    int insufficientWaits = 0;
    int terminatedCount = 0;

    public BankerSystem() {
        allJobs = new ArrayList<>();
        excludedJobs = new ArrayList<>();
        cpu = new semaphore(1);
        sysclock = new clock();
    }

    public void run() {
        parseJobs("jobs.dat");
        initializeBanker();

        System.out.println("Hello system is starting at " + sysclock.getTime());
        System.out.println("Total Resources: " + totalResources +
                           " | Degree of Multiprogramming: " + degreeOfMultiprogramming + "\n");

        // Start initial threads up to the degree of multiprogramming
        for (int i = 0; i < degreeOfMultiprogramming && i < allJobs.size(); i++) {
            startJob(i);
        }

        // Edge case: every job was excluded, so nothing was started -> print summary now
        if (allJobs.isEmpty()) {
            printFinalSummary();
        }
    }

    private void parseJobs(String filename) {
        try (Scanner scanner = new Scanner(new File(filename))) {
            totalResources = scanner.nextInt();
            degreeOfMultiprogramming = scanner.nextInt();
            scanner.nextLine();

            int pid = 1;
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split("\\s+");
                String jobName = parts[0];
                List<Integer> bursts = new ArrayList<>();
                List<Integer> requests = new ArrayList<>();

                for (int i = 1; i < parts.length; i++) {
                    if (i % 2 != 0) bursts.add(Integer.parseInt(parts[i]));
                    else requests.add(Integer.parseInt(parts[i]));
                }

                int[] bArr = bursts.stream().mapToInt(Integer::intValue).toArray();
                int[] rArr = requests.stream().mapToInt(Integer::intValue).toArray();

                int jobMaxResources = 0;
                for (int r : rArr) jobMaxResources += r;

                // Reject impossible jobs BEFORE they enter the system
                if (jobMaxResources > totalResources) {
                    excludedJobs.add("Job " + jobName + " requires " + jobMaxResources +
                                     " resources, but system only has " + totalResources + ".");
                    continue;
                }

                pcb p = new pcb(pid++, jobName, bArr, rArr, sysclock, cpu);
                allJobs.add(p);
            }
        } catch (Exception e) {
            System.err.println("Error reading jobs.dat: " + e.getMessage());
        }
        nextJobToStartIndex = degreeOfMultiprogramming;
    }

    private void initializeBanker() {
        int n = allJobs.size();
        max = new int[n];
        allocation = new int[n];
        need = new int[n];
        available = totalResources;

        for (int i = 0; i < n; i++) {
            max[i] = allJobs.get(i).maxResources;
            need[i] = max[i];
        }
    }

    private void startJob(int index) {
        pcb p = allJobs.get(index);
        JobThread t = new JobThread(p, this);
        t.start();
        System.out.println(sysclock.getTime() + "\t[Event] Job " + p.jobName +
                           " started and entered ready queue.");
    }

    public synchronized boolean requestResources(pcb p, int request) {
        int idx = p.pid - 1;

        if (request > available) {
            insufficientWaits++;
            System.out.println(sysclock.getTime() + "\t[Event] Job " + p.jobName +
                               " requests " + request + ". Not enough available. Will wait.");
            p.isWaiting = true;
            return false;
        }

        available -= request;
        allocation[idx] += request;
        need[idx] -= request;

        if (isSafeState()) {
            safeAllocations++;
            System.out.println(sysclock.getTime() + "\t[Event] Job " + p.jobName +
                               " requests " + request + ". SAFE state. Allocated.");
            return true;
        } else {
            available += request;
            allocation[idx] -= request;
            need[idx] += request;
            unsafeWaits++;
            System.out.println(sysclock.getTime() + "\t[Event] Job " + p.jobName +
                               " requests " + request + ". UNSAFE state. Will wait.");
            p.isWaiting = true;
            return false;
        }
    }

    private boolean isSafeState() {
        int workVal = available;
        boolean[] finish = new boolean[allJobs.size()];

        for (int i = 0; i < allJobs.size(); i++) {
            if (allJobs.get(i).isTerminated) finish[i] = true;
        }

        boolean found;
        do {
            found = false;
            for (int i = 0; i < allJobs.size(); i++) {
                if (!finish[i] && need[i] <= workVal) {
                    workVal += allocation[i];
                    finish[i] = true;
                    found = true;
                }
            }
        } while (found);

        for (int i = 0; i < allJobs.size(); i++) {
            if (!finish[i]) return false;
        }
        return true;
    }

    public synchronized void releaseResources(pcb p) {
        int idx = p.pid - 1;
        int released = allocation[idx];
        available += released;
        allocation[idx] = 0;
        need[idx] = max[idx];
        p.isTerminated = true;

        System.out.println(sysclock.getTime() + "\t[Event] Job " + p.jobName +
                           " TERMINATED. Released " + released + " resources.");

        if (nextJobToStartIndex < allJobs.size()) {
            startJob(nextJobToStartIndex);
            nextJobToStartIndex++;
        }

        for (pcb job : allJobs) {
            if (job.isWaiting && !job.isTerminated) {
                System.out.println(sysclock.getTime() + "\t[Event] Waking up waiting job " +
                                   job.jobName + " to retry request.");
                job.waitSemaphore.Signal();
            }
        }

        // Detect end of run: every valid job has terminated
        terminatedCount++;
        if (terminatedCount == allJobs.size()) {
            printFinalSummary();
        }
    }

    // FINAL SUMMARY  
    private synchronized void printFinalSummary() {
        System.out.println("\n=================== TEST SUMMARY ===================");
        System.out.println("System finished at time: " + sysclock.getTime());
        System.out.println("Total resources in system : " + totalResources);
        System.out.println("Degree of multiprogramming: " + degreeOfMultiprogramming);
        System.out.println("Jobs submitted            : " + (allJobs.size() + excludedJobs.size()));
        System.out.println("Jobs executed & terminated: " + terminatedCount);
        System.out.println("Jobs excluded (invalid)   : " + excludedJobs.size());
        System.out.println("Final available resources : " + available);

        System.out.println("\n--- Resource Request Outcomes ---");
        System.out.println("  Allocated (safe)              : " + safeAllocations);
        System.out.println("  Denied (unsafe state)         : " + unsafeWaits);
        System.out.println("  Denied (not enough available) : " + insufficientWaits);

        if (!excludedJobs.isEmpty()) {
            System.out.println("\n--- Excluded Jobs (Invalid Resource Requests) ---");
            for (String jobInfo : excludedJobs) {
                System.out.println("  [EXCLUDED] " + jobInfo);
            }
        } else {
            System.out.println("\nNo jobs were excluded (all requests were valid).");
        }
        System.out.println("====================================================\n");
    }
}