import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

/**
 * CHM methods that handle race conditions.
 *
 * Each demo shows:
 *   PROBLEM  — what goes wrong with a naive (non-atomic) approach
 *   SOLUTION — the CHM atomic method that fixes it
 */
public class ConcurrentHashMapOps {

    static final int THREADS = 16;
    static final int LOOPS   = 50_000;

    public static void main(String[] args) throws InterruptedException {
        demoMerge();
        demoCompute();
        demoPutIfAbsent();
        demoConditionalReplace();
        demoConditionalRemove();
    }

    // -------------------------------------------------------------------------
    // 1. merge  — safe counter increment
    // -------------------------------------------------------------------------
    static void demoMerge() throws InterruptedException {
        System.out.println("=== 1. merge — safe counter increment ===");

        // PROBLEM: get + put is two steps; threads can overwrite each other
        ConcurrentHashMap<String, Integer> unsafe = new ConcurrentHashMap<>();
        runAll(() -> {
            Integer v = unsafe.get("c");
            unsafe.put("c", v == null ? 1 : v + 1); // race: another thread may overwrite between get and put
        });
        System.out.println("PROBLEM  get+put  expected=" + (THREADS * LOOPS) + " actual=" + unsafe.getOrDefault("c", 0));

        // SOLUTION: merge does read+compute+write atomically in one step
        ConcurrentHashMap<String, Integer> safe = new ConcurrentHashMap<>();
        runAll(() -> safe.merge("c", 1, Integer::sum));
        System.out.println("SOLUTION merge    expected=" + (THREADS * LOOPS) + " actual=" + safe.getOrDefault("c", 0));
        System.out.println();
    }

    // -------------------------------------------------------------------------
    // 2. compute  — safe conditional update (e.g. cap a value at a maximum)
    // -------------------------------------------------------------------------
    static void demoCompute() throws InterruptedException {
        System.out.println("=== 2. compute — safe conditional update ===");
        int MAX = 100000;

        // PROBLEM: check-then-act across two calls is not atomic
        ConcurrentHashMap<String, Integer> unsafe = new ConcurrentHashMap<>();
        runAll(() -> {
            Integer v = unsafe.getOrDefault("val", 0);
            if (v < MAX) unsafe.put("val", v + 1); // race: multiple threads can pass the check simultaneously
        });
        System.out.println("PROBLEM  check+put  val=" + unsafe.getOrDefault("val", 0) + " (should be <= " + MAX + ")");

        // SOLUTION: compute runs the entire lambda atomically for this key
        ConcurrentHashMap<String, Integer> safe = new ConcurrentHashMap<>();
        runAll(() -> safe.compute("val", (k, v) -> {
            int cur = (v == null) ? 0 : v;
            return cur < MAX ? cur + 1 : cur; // whole read-decide-write is one atomic step
        }));
        System.out.println("SOLUTION compute    val=" + safe.getOrDefault("val", 0) + " (should be exactly " + MAX + ")");
        System.out.println();
    }

    // -------------------------------------------------------------------------
    // 3. putIfAbsent  — safe "initialise only once"
    // -------------------------------------------------------------------------
    static void demoPutIfAbsent() throws InterruptedException {
        System.out.println("=== 3. putIfAbsent — initialise a key exactly once ===");

        // PROBLEM: containsKey + put is two steps; two threads can both see "missing" and both write
        ConcurrentHashMap<String, String> unsafe = new ConcurrentHashMap<>();
        runAll(() -> {
            if (!unsafe.containsKey("owner")) {  // race: both threads pass this check
                unsafe.put("owner", Thread.currentThread().getName());
            }
        });
        System.out.println("PROBLEM  containsKey+put  owner=" + unsafe.get("owner") + " (any thread could have won)");

        // SOLUTION: putIfAbsent is atomic — only the very first caller writes, rest are ignored
        ConcurrentHashMap<String, String> safe = new ConcurrentHashMap<>();
        runAll(() -> safe.putIfAbsent("owner", Thread.currentThread().getName()));
        System.out.println("SOLUTION putIfAbsent      owner=" + safe.get("owner") + " (set exactly once, never overwritten)");
        System.out.println();
    }

    // -------------------------------------------------------------------------
    // 4. replace(key, oldVal, newVal)  — safe compare-and-swap style update
    // -------------------------------------------------------------------------
    static void demoConditionalReplace() throws InterruptedException {
        System.out.println("=== 4. replace(k, oldVal, newVal) — compare-and-swap style update ===");

        // SOLUTION: replace only succeeds if the current value still equals oldVal.
        // If another thread changed it first, this call returns false and we retry.
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        map.put("stock", 1000);

        runAll(() -> {
            while (true) {                                      // retry loop (CAS pattern)
                Integer current = map.get("stock");
                if (current == null || current <= 0) break;    // nothing left to decrement
                if (map.replace("stock", current, current - 1)) break; // only succeeds if value hasn't changed
                // if replace returned false → another thread changed it first → loop and retry
            }
        });
        System.out.println("SOLUTION replace(k,old,new)  final stock=" + map.get("stock") + " (correct: never goes below 0)");
        System.out.println();
    }

    // -------------------------------------------------------------------------
    // 5. remove(key, expectedVal)  — safe conditional delete
    // -------------------------------------------------------------------------
    static void demoConditionalRemove() throws InterruptedException {
        System.out.println("=== 5. remove(k, expectedVal) — delete only if value still matches ===");

        // SOLUTION: remove(k, v) only deletes the entry if the current value == v.
        // Prevents one thread from deleting a value that another thread has already updated.
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        map.put("session", 42);

        // 16 threads all try to delete session=42; only ONE will succeed
        runAll(() -> {
            boolean deleted = map.remove("session", 42);
            if (deleted) System.out.println("  " + Thread.currentThread().getName() + " deleted session=42");
        });
        System.out.println("SOLUTION remove(k,v)  session still in map=" + map.containsKey("session") + " (deleted exactly once)");
        System.out.println();
    }

    // -------------------------------------------------------------------------
    // Helper — run a task on THREADS threads simultaneously, wait for all to finish
    // -------------------------------------------------------------------------
    static void runAll(Runnable task) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done  = new CountDownLatch(THREADS);
        for (int i = 0; i < THREADS; i++) {
            Thread t = new Thread(() -> {
                try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                for (int j = 0; j < LOOPS; j++) task.run();
                done.countDown();
            }, "t-" + i);
            t.start();
        }
        start.countDown(); // release all threads at once
        done.await();      // wait for all threads to finish
    }
}
