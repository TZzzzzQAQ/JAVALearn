import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

public class MapConcurrencyComparisonDemo {
    private static final int THREADS = 8;
    private static final int LOOPS_PER_THREAD = 100_000;
    private static final int ROUNDS = 5;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== Why ConcurrentHashMap is better than HashMap in concurrency ===");
        System.out.println("threads=" + THREADS + ", loopsPerThread=" + LOOPS_PER_THREAD + ", rounds=" + ROUNDS);

        compareCorrectness();
    }

    private static void compareCorrectness() throws InterruptedException {
        int expected = THREADS * LOOPS_PER_THREAD;

        for (int round = 1; round <= ROUNDS; round++) {
            long hashMapStart = System.nanoTime();
            int hashMapResult = runHashMapCounter();
            long hashMapMs = (System.nanoTime() - hashMapStart) / 1_000_000;

            long chmStart = System.nanoTime();
            int chmResult = runConcurrentHashMapCounter();
            long chmMs = (System.nanoTime() - chmStart) / 1_000_000;

            System.out.println("\nRound " + round);
            System.out.println("HashMap          expected=" + expected + ", actual=" + hashMapResult + ", timeMs=" + hashMapMs);
            System.out.println("ConcurrentHashMap expected=" + expected + ", actual=" + chmResult + ", timeMs=" + chmMs);
        }

        System.out.println("\nTakeaway:");
        System.out.println("1) Plain HashMap is not thread-safe. In multi-threaded increments, updates are lost.");
        System.out.println("2) ConcurrentHashMap provides thread-safe and atomic operations like merge/compute.");
        System.out.println("3) Use HashMap in single-threaded code; use ConcurrentHashMap for shared mutable state.");
    }

    private static int runHashMapCounter() throws InterruptedException {
        Map<String, Integer> map = new HashMap<>();
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);

        for (int i = 0; i < THREADS; i++) {
            Thread t = new Thread(() -> {
                awaitStart(start);
                for (int j = 0; j < LOOPS_PER_THREAD; j++) {
                    Integer current = map.get("count");
                    int next = (current == null) ? 1 : current + 1;
                    map.put("count", next);
                }
                done.countDown();
            }, "hashmap-worker-" + i);
            t.start();
        }

        start.countDown();
        done.await();
        return map.getOrDefault("count", 0);
    }

    private static int runConcurrentHashMapCounter() throws InterruptedException {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);

        for (int i = 0; i < THREADS; i++) {
            Thread t = new Thread(() -> {
                awaitStart(start);
                for (int j = 0; j < LOOPS_PER_THREAD; j++) {
                    map.merge("count", 1, Integer::sum);
                }
                done.countDown();
            }, "chm-worker-" + i);
            t.start();
        }

        start.countDown();
        done.await();
        return map.getOrDefault("count", 0);
    }

    private static void awaitStart(CountDownLatch start) {
        try {
            start.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

