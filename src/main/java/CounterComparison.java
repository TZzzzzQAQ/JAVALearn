import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class CounterComparison {
    // Scenario 1: fewer threads, lower contention
    private static final int LOW_THREADS = 2;
    private static final int LOW_INCREMENTS_PER_THREAD = 200_000;

    // Scenario 2: more threads, higher contention
    private static final int HIGH_THREADS = 16;
    private static final int HIGH_INCREMENTS_PER_THREAD = 1_000_000;

    private static int synchronizedCount = 0;
    private static int lockCount = 0;
    private static final AtomicInteger atomicCount = new AtomicInteger(0);
    private static final ReentrantLock LOCK = new ReentrantLock();

    private static final Object PAIR_LOCK = new Object();
    private static int syncA = 1_000;
    private static int syncB = 1_000;
    private static final AtomicInteger atomicA = new AtomicInteger(1_000);
    private static final AtomicInteger atomicB = new AtomicInteger(1_000);

    public static void main(String[] args) throws InterruptedException {
        runScenario("Low contention", LOW_THREADS, LOW_INCREMENTS_PER_THREAD);
        runScenario("High contention", HIGH_THREADS, HIGH_INCREMENTS_PER_THREAD);
        runPairConsistencyDemo();
    }

    private static void runScenario(String scenarioName, int threads, int incrementsPerThread)
            throws InterruptedException {
        int expected = threads * incrementsPerThread;
        System.out.println("\n=== " + scenarioName + " ===");
        System.out.println("threads=" + threads + ", increments/thread=" + incrementsPerThread);
        System.out.println("Expected total = " + expected);

        runCase("synchronized", threads, incrementsPerThread, () -> synchronizedCount = 0,
                CounterComparison::synchronizedIncrement, () -> synchronizedCount);
        runCase("ReentrantLock", threads, incrementsPerThread, () -> lockCount = 0,
                CounterComparison::lockIncrement, () -> lockCount);
        runCase("AtomicInteger", threads, incrementsPerThread, () -> atomicCount.set(0),
                CounterComparison::atomicIncrement, atomicCount::get);
    }

    private static void runCase(
            String name,
            int threads,
            int incrementsPerThread,
            Runnable reset,
            Runnable increment,
            IntSupplier valueReader)
            throws InterruptedException {
        reset.run();
        long start = System.nanoTime();

        Thread[] workerThreads = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            workerThreads[i] = new Thread(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    increment.run();
                }
            });
            workerThreads[i].start();
        }

        for (Thread workerThread : workerThreads) {
            workerThread.join();
        }

        long durationMs = (System.nanoTime() - start) / 1_000_000;
        System.out.println(name + " -> actual=" + valueReader.get() + ", time=" + durationMs + "ms");
    }

    private static synchronized void synchronizedIncrement() {
        synchronizedCount++;
    }

    private static void lockIncrement() {
        LOCK.lock();
        try {
            lockCount++;
        } finally {
            LOCK.unlock();
        }
    }

    private static void atomicIncrement() {
        atomicCount.incrementAndGet();
    }

    private static void runPairConsistencyDemo() throws InterruptedException {
        System.out.println("\n=== Multi-variable consistency demo ===");
        System.out.println("Target invariant: a + b must always be 2000");

        int atomicInconsistency = runAtomicPairDemo();
        int synchronizedInconsistency = runSynchronizedPairDemo();

        System.out.println("Atomic pair inconsistent snapshots = " + atomicInconsistency);
        System.out.println("Synchronized pair inconsistent snapshots = " + synchronizedInconsistency);
    }

    private static int runAtomicPairDemo() throws InterruptedException {
        atomicA.set(1_000);
        atomicB.set(1_000);
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicInteger inconsistentSnapshots = new AtomicInteger(0);

        Thread moveAB = new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < 500_000; i++) {
                    atomicA.decrementAndGet();
                    atomicB.incrementAndGet();
                }
            }
        });

        Thread moveBA = new Thread(() -> {
            for (int i = 0; i < 500_000; i++) {
                atomicB.decrementAndGet();
                atomicA.incrementAndGet();
            }
        });

        Thread observer = new Thread(() -> {
            while (running.get()) {
                int sum = atomicA.get() + atomicB.get();
                if (sum != 2_000) {
                    inconsistentSnapshots.incrementAndGet();
                }
            }
        });

        moveAB.start();
        moveBA.start();
        observer.start();

        moveAB.join();
        moveBA.join();
        running.set(false);
        observer.join();

        return inconsistentSnapshots.get();
    }

    private static int runSynchronizedPairDemo() throws InterruptedException {
        synchronized (PAIR_LOCK) {
            syncA = 1_000;
            syncB = 1_000;
        }

        AtomicBoolean running = new AtomicBoolean(true);
        AtomicInteger inconsistentSnapshots = new AtomicInteger(0);

        Thread moveAB = new Thread(() -> {
            for (int i = 0; i < 500_000; i++) {
                transferSyncAtoB();
            }
        });

        Thread moveBA = new Thread(() -> {
            for (int i = 0; i < 500_000; i++) {
                transferSyncBtoA();
            }
        });

        Thread observer = new Thread(() -> {
            while (running.get()) {
                int sum = readSyncSum();
                if (sum != 2_000) {
                    inconsistentSnapshots.incrementAndGet();
                }
            }
        });

        moveAB.start();
        moveBA.start();
        observer.start();

        moveAB.join();
        moveBA.join();
        running.set(false);
        observer.join();

        return inconsistentSnapshots.get();
    }

    private static void transferSyncAtoB() {
        synchronized (PAIR_LOCK) {
            syncA--;
            syncB++;
        }
    }

    private static void transferSyncBtoA() {
        synchronized (PAIR_LOCK) {
            syncB--;
            syncA++;
        }
    }

    private static int readSyncSum() {
        synchronized (PAIR_LOCK) {
            return syncA + syncB;
        }
    }

    @FunctionalInterface
    private interface IntSupplier {
        int get();
    }
}
