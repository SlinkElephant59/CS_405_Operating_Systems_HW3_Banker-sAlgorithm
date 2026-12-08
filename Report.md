CS405 – Individual Programming Assignment #3
Synchronization and Resource Allocation using Banker’s Algorithm for Timeshared Multi-threaded System
Student Name: Godwin Wangwa
Date: December 6, 2026

1. Introduction
The objective of this project was to develop a timesharing, multiprogramming system in Java that utilizes the Banker’s Algorithm to safely allocate resources and avoid deadlocks. The system simulates a CPU environment where multiple jobs compete for processing time and a finite pool of system resources (pages).
Key constraints and requirements included:
Implementing each job as a separate Java thread.
Using custom semaphores for thread communication and synchronization.
Enforcing strict mutual exclusion for the CPU (only one job runs at a time).
Limiting the number of concurrently active threads based on a specified "degree of multiprogramming."
Ensuring that if a resource request is not safe, the thread waits while retaining its currently held resources, and is only re-evaluated when resources are freed by a terminating job.
Robust Error Handling: Gracefully handling and terminating jobs that request more resources than the system physically possesses, preventing infinite starvation.

2. System Design and Architecture
The solution was built by heavily modifying the provided starter code (which originally featured 4 hardcoded, infinite-looping jobs) and introducing new classes to handle dynamic parsing, the Banker's Algorithm, and file-based logging. The architecture consists of the following core components:
clock & semaphore: Retained from the starter code to track system time and provide low-level thread blocking/signaling mechanisms.
pcb (Process Control Block): Enhanced to store arrays for CPU bursts and resource requests, calculate maxResources, and include a personal waitSemaphore to efficiently block the thread if a resource request is denied.
BankerSystem: The central manager class. It parses the jobs.dat file dynamically, initializes the Banker’s Algorithm arrays (Available, Max, Allocation, Need), enforces the degree of multiprogramming, and handles synchronized resource requests, releases, and invalid request validation.
JobThread: Replaced the original infinite systhread loop with a structured lifecycle that executes finite CPU bursts, relinquishes the CPU, requests resources, and safely terminates.
mytest1 (Driver Class): Updated to initialize the BankerSystem and redirect all standard output to a results.dat file, ensuring the log file is cleanly overwritten on every run.

3. Implementation Details
3.1 The Banker’s Algorithm and Validation
Because the system deals with a single type of resource (pages), the Banker's Algorithm was implemented using 1D arrays.
Pre-execution Validation: Before performing the runtime safety check, the system validates the request against the totalResources during the parsing phase. If a job's total required resources exceed the system's physical capacity, the job is flagged as invalid and excluded from the system entirely.
Safety Check: The isSafeState() method simulates the safety algorithm by iterating through all jobs to see if their Need can be satisfied by the current Available resources.
Request Handling: When a valid job requests resources, the system performs a "pretend allocation." It temporarily updates the arrays and runs the safety check. If the state is unsafe, the changes are rolled back, and the job is put to sleep.
3.2 Synchronization and Concurrency
CPU Mutual Exclusion: A global semaphore initialized to 1 acts as a lock. A job must Wait() on this semaphore to enter the CPU and Signal() it when its CPU burst is complete.
Degree of Multiprogramming: The BankerSystem reads the multiprogramming limit from jobs.dat. It only spawns this exact number of threads initially. When a thread terminates, the system spawns the next job from the queue.
Thread Blocking: Instead of using busy-waiting loops, a job that requests unsafe resources blocks on its own waitSemaphore (initialized to 0). When another job terminates and calls releaseResources(), the system iterates through all waiting jobs and calls Signal() on their personal semaphores, waking them up to retry their requests.
3.3 State Tracking and Deferred Summary
To provide a comprehensive summary at the very end of the execution, a completedJobs counter was implemented in the BankerSystem. Every time a job calls releaseResources(), the counter increments. When completedJobs equals the total number of valid jobs, the system triggers a printFinalSummary() method, which outputs system statistics and details of any excluded jobs directly to the results.dat file.

4. Testing and Results Analysis
4.1 Test Input (jobs.dat)
The system was tested using a configuration that includes an edge-case job (Fifth) designed to request more resources than the system possesses:
Total Resources: 50
Degree of Multiprogramming: 3
Jobs:
First: 10 CPU, req 20, 30 CPU, req 5, 25 CPU, req 5, 10 CPU
Second: 20 CPU, req 10, 30 CPU, req 5, 10 CPU, req 5, 60 CPU
Third: 200 CPU, req 10, 10 CPU
Fourth: 10 CPU, req 20, 50 CPU
Fifth: 50 CPU, req 60
4.2 Execution Analysis
The output log (results.dat) confirmed the correct behavior of the system:
Multiprogramming Limit: Only First, Second, and Third started initially. Fourth was held back until a slot opened up.
Resource Contention & Blocking: When Fourth requested 20 resources, the system correctly evaluated the safety state. If resources were insufficient or the state was unsafe, Fourth was put to sleep and successfully woken up when other jobs terminated.
Invalid Request Handling (The Fifth Job Edge Case): During the parsing phase, the system identified that Fifth required 60 resources, which exceeds the 50 total system resources. Instead of entering the system and causing a permanent UNSAFE state, it was rejected and logged.
Mutual Exclusion: At no point did two jobs execute a CPU burst simultaneously; the timestamps and event logs strictly alternated CPU usage.
Final Summary: Upon the termination of the final valid job, the system successfully printed a formatted summary block at the end of the run, detailing the total jobs parsed, successfully executed jobs, and the specific reasons for any exclusions.

5. Challenges and Solutions
5.1 Refactoring the Starter Code
Challenge: The provided starter code was hardcoded for 4 infinite jobs with fixed inside/outside times. It lacked dynamic parsing and any concept of job termination or resource matrices.
Solution: Completely restructured the system and systhread classes into BankerSystem and JobThread. Implemented a Scanner to dynamically parse an unknown number of jobs from jobs.dat, separating CPU bursts and resource requests into distinct arrays within the pcb.
5.2 The "Impossible Request" Infinite Deadlock
Challenge: When testing with Job Fifth (requesting 60 resources out of 50 total), the standard Banker's Safety Algorithm perpetually returned UNSAFE. Because the safety check requires all jobs to eventually finish, the presence of an impossible job caused the system to reject all resource requests forever, resulting in infinite starvation/deadlock.
Solution: Implemented a pre-validation check during the parseJobs phase. By calculating a job's total maxResources before adding it to the allJobs list, the system can identify and exclude impossible jobs immediately. This prevents them from polluting the Banker's matrices and guarantees that the remaining valid jobs can reach a safe state and terminate.
5.3 File Path Resolution
Challenge: Initially, the program threw a FileNotFoundException for jobs.dat. This occurred because the Java Virtual Machine's working directory was set to the project root (HW3), while the file was initially placed in the src folder.
Solution: Moved jobs.dat to the main project root directory to align with the JVM's working directory, ensuring the Scanner could locate the file reliably across different IDEs and command-line executions.
5.4 Efficient Thread Blocking
Challenge: Initial designs considered using while loops to constantly check if resources were available, which wastes CPU cycles (busy-waiting).
Solution: Added a personal waitSemaphore (initialized to 0) to each pcb. When a request is unsafe, the thread calls Wait() on its own semaphore, putting it to sleep efficiently. It is only woken up via an event-driven approach (Signal()) when another job terminates and releases resources.

6. Conclusion
The project successfully demonstrates a robust timesharing, multiprogramming system. By integrating the Banker’s Algorithm with Java threads and semaphores, the system effectively prevents deadlocks while ensuring fair CPU scheduling and strict adherence to the degree of multiprogramming. Furthermore, the addition of pre-execution validation ensures that malformed jobs requesting impossible resources are handled gracefully without crashing or freezing the system. The file-based logging and deferred summary generation provided clear, timestamped evidence of all significant system events, proving the correctness of the resource allocation, safety checks, and error handling.