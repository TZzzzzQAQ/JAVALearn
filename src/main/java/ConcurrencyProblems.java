import java.util.concurrent.atomic.AtomicInteger;

public class ConcurrencyProblems extends Thread {
    public static int amount = 0;
    public static AtomicInteger atomicAmount = new AtomicInteger(0);

    public static void main(String[] args) {
        ConcurrencyProblems main = new ConcurrencyProblems();
        amount++;
        atomicAmount.incrementAndGet();
        System.out.println("amount" + amount);
        System.out.println("atomicAmount" + atomicAmount.get());
        main.start();
        System.out.println("amount" + amount);
        System.out.println("atomicAmount" + atomicAmount.get());
    }

    @Override
    public void run() {
        amount++;
        atomicAmount.incrementAndGet();
    }
}
