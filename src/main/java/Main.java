public class Main implements Runnable{
    public static void main(String[] args) {
        Main main = new Main();
        Thread thread = new Thread(main);
        thread.start();
        System.out.println("main thread is running");
    }

    @Override
    public void run() {
        System.out.println("child thread is running");
    }
}
