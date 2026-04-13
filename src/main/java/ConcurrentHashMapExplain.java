import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

public class ConcurrentHashMapExplain {
    private static final ConcurrentHashMap<String, Integer> visits = new ConcurrentHashMap<>();

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== What CHM (ConcurrentHashMap) does ===");
        demoThreadSafeAndAtomic();
        demoNoNullAllowed();
        demoWeaklyConsistentIteration();
    }

    private static void demoThreadSafeAndAtomic() throws InterruptedException {
        System.out.println("\n1) Thread-safe access + atomic update");

        int threadCount = 8;
        int loops = 50_000;
        CountDownLatch done = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            Thread worker = new Thread(() -> {
                for (int j = 0; j < loops; j++) {
                    // compute() runs atomically for this key and avoids get+put race conditions.
                    visits.compute("home", (k, v) -> v == null ? 1 : v + 1);
                }
                done.countDown();
            }, "worker-" + i);
            worker.start();
        }

        done.await();
        int expected = threadCount * loops;
        int actual = visits.getOrDefault("home", 0);

        System.out.println("expected=" + expected + ", actual=" + actual);
        System.out.println("Takeaway: CHM supports concurrent access and atomic compound operations such as compute/merge.\n");
    }

    private static void demoNoNullAllowed() {
        System.out.println("2) Null key/value is not allowed");

        try {
            visits.put(null, 1);
        } catch (NullPointerException e) {
            System.out.println("put(null, 1) -> NullPointerException");
        }

        try {
            visits.put("nullValue", null);
        } catch (NullPointerException e) {
            System.out.println("put(\"nullValue\", null) -> NullPointerException");
        }

        System.out.println("Takeaway: CHM forbids null to avoid ambiguous meaning in concurrent reads/writes.\n");
    }

    private static void demoWeaklyConsistentIteration() throws InterruptedException {
        System.out.println("3) Iteration with concurrent modification (weakly consistent)");

        ConcurrentHashMap<String, Integer> scores = new ConcurrentHashMap<>();
        for (int i = 0; i < 6; i++) {
            scores.put("k" + i, i);
        }

        Thread writer = new Thread(() -> {
            for (int i = 6; i < 12; i++) {
                scores.put("k" + i, i);
                sleepMs(10);
            }
        }, "writer");

        writer.start();

        List<Map.Entry<String, Integer>> snapshotLikeRead = new ArrayList<>();
        // entrySet() iterator is weakly consistent: it may reflect some updates during iteration.
        for (Map.Entry<String, Integer> entry : scores.entrySet()) {
            snapshotLikeRead.add(entry);
            sleepMs(5);
        }

        writer.join();

        System.out.println("iterationCount=" + snapshotLikeRead.size());
        System.out.println("finalSize=" + scores.size());
        System.out.println("Takeaway: CHM iterators do not throw ConcurrentModificationException and provide weakly consistent reads.\n");
    }

    private static void sleepMs(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

