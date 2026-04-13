import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class LockDemoSimple {
    private static int syncCounter = 0;
    private static int lockCounter = 0;
    private static final ReentrantLock COUNTER_LOCK = new ReentrantLock();

    private static final ReadWriteLock RW_LOCK = new ReentrantReadWriteLock();
    private static final Lock READ_LOCK = RW_LOCK.readLock();
    private static final Lock WRITE_LOCK = RW_LOCK.writeLock();
    private static final Map<String, Integer> stock = new HashMap<>();

    public static void main(String[] args) throws InterruptedException {
        demoSynchronized();
        demoReentrantLock();
        demoReadWriteLock();
    }

    private static void demoSynchronized() throws InterruptedException {
        syncCounter = 0;
        System.out.println("\n=== synchronized demo ===");
        runThreads(8, 200_000, new Runnable() {
            @Override
            public void run() {
                incrementWithSynchronized();
            }
        });
        System.out.println("expected=1600000, actual=" + syncCounter);
    }

    private static synchronized void incrementWithSynchronized() {
        syncCounter++;
    }

    private static void demoReentrantLock() throws InterruptedException {
        lockCounter = 0;
        System.out.println("\n=== ReentrantLock demo ===");
        runThreads(8, 200_000, new Runnable() {
            @Override
            public void run() {
                incrementWithLock();
            }
        });
        System.out.println("expected=1600000, actual=" + lockCounter);
    }

    private static void incrementWithLock() {
        COUNTER_LOCK.lock();
        try {
            lockCounter++;
        } finally {
            COUNTER_LOCK.unlock();
        }
    }

    private static void demoReadWriteLock() throws InterruptedException {
        System.out.println("\n=== ReadWriteLock demo (two writers) ===");
        setStock("apple", 10);

        Thread writer1 = new Thread(() -> {
            for (int i = 0; i < 5; i++) {
                setStock("apple", 100 + i);
                sleepMs(40);
            }
        }, "writer-1");

        Thread writer2 = new Thread(() -> {
            for (int i = 0; i < 5; i++) {
                setStock("apple", 200 + i);
                sleepMs(40);
            }
        }, "writer-2");

        Thread reader = new Thread(() -> {
            for (int i = 0; i < 10; i++) {
                System.out.println("reader sees apple=" + getStock("apple"));
                sleepMs(20);
            }
        }, "reader");

        writer1.start();
        writer2.start();
        reader.start();

        writer1.join();
        writer2.join();
        reader.join();

        System.out.println("final apple=" + getStock("apple"));
    }

    private static int getStock(String key) {
        READ_LOCK.lock();
        try {
            Integer value = stock.get(key);
            return value == null ? 0 : value;
        } finally {
            READ_LOCK.unlock();
        }
    }

    private static void setStock(String key, int value) {
        WRITE_LOCK.lock();
        try {
            stock.put(key, value);
            System.out.println(Thread.currentThread().getName() + " writes " + key + "=" + value);
        } finally {
            WRITE_LOCK.unlock();
        }
    }

    private static void runThreads(int threadCount, int loopCount, Runnable task) throws InterruptedException {
        Thread[] threads = new Thread[threadCount];
        for (int i = 0; i < threadCount; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < loopCount; j++) {
                    task.run();
                }
            });
            threads[i].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }
    }

    private static void sleepMs(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
