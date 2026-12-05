// ParkOperations

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Runs independent attraction cycles together and totals their admissions.
 */
public final class ParkOperations {
    // Prevents construction of this class of operations.
    private ParkOperations() {
    }

    /**
     * Runs one cycle per registered attraction using a fixed thread pool.
     *
     * @param park the park to run
     * @param workerCount the positive maximum number of worker threads
     * @param timeout the positive amount of time to wait
     * @param unit the unit for the timeout
     * @return the admissions for this round, or {@code -1} if the run is incomplete
     */
    public static int runConcurrentCycles(Park park, int workerCount, long timeout, TimeUnit unit) {
        Objects.requireNonNull(park, "Park");
        Objects.requireNonNull(unit, "Timeout unit");
        if (workerCount <= 0 || timeout <= 0) {
            throw new IllegalArgumentException("Worker count and timeout must be positive.");
        }

        List<Attraction> attractions;
        ExecutorService pool;
        // Check that the park is free before starting another round.
        synchronized (park) {
            if (park.hasOperatingWorkers()) {
                System.out.println("[REFUSED] Concurrent run incomplete: previous workers have not terminated.");
                return -1;
            }
            attractions = park.getAttractions();
            if (attractions.isEmpty()) {
                return 0;
            }
            pool = Executors.newFixedThreadPool(Math.min(workerCount, attractions.size()));
            park.trackOperatingWorkers(pool);
        }

        ServiceCounter counter = new ServiceCounter();
        try {
            for (Attraction attraction : attractions) {
                // Each attraction is owned by a single task for this run.
                pool.execute(new CycleTask(attraction, counter));
            }
            pool.shutdown();
            if (!pool.awaitTermination(timeout, unit)) {
                System.out.println("[REFUSED] Concurrent run incomplete: timed out waiting for workers.");
                return -1;
            }

            int total = counter.getTotal(attractions.size());
            if (total < 0) {
                System.out.println("[REFUSED] Concurrent run incomplete: a task failed or the total is too large.");
            }
            return total;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("[REFUSED] Concurrent run incomplete: the waiting thread was interrupted.");
            return -1;
        } finally {
            // Ask the workers to stop. The park stays busy until they finish.
            if (!pool.isTerminated()) {
                pool.shutdownNow();
            }
        }
    }

    /**
     * Runs one attraction and contributes its actual admissions to the total.
     */
    private static final class CycleTask implements Runnable {
        private final Attraction attraction;
        private final ServiceCounter counter;

        // Connects one attraction to the shared counter.
        private CycleTask(Attraction attraction, ServiceCounter counter) {
            this.attraction = attraction;
            this.counter = counter;
        }

        /**
         * Runs the assigned attraction and adds its admissions to the current round.
         */
        @Override
        public void run() {
            System.out.println("[CHECK] " + Thread.currentThread().getName() + " running " + attraction.getId() + ".");
            try {
                counter.recordCycle(attraction.runWorkerCycle());
            } catch (RuntimeException e) {
                System.out.println("[REFUSED] Worker for " + attraction.getId() + " failed: " + e.getMessage());
            }
        }
    }

    /**
     * Counts admissions and completed tasks for one round.
     */
    private static final class ServiceCounter {
        private long total;
        private int completedTasks;

        // Starts a new run with zero admissions.
        private ServiceCounter() {
        }

        // Count the finished task. A refused cycle adds zero admissions.
        private synchronized void recordCycle(int served) {
            if (served >= 0) {
                total += served;
            }
            completedTasks++;
        }

        // Read the round total after all tasks finish. Return -1 if it is unavailable or too large.
        private synchronized int getTotal(int expectedTasks) {
            if (completedTasks != expectedTasks || total > Integer.MAX_VALUE) {
                return -1;
            }
            return (int) total;
        }
    }
}