public class Recursion {
    public static void main(String[] args) {
        int result = function(5);
        System.out.println(result);
    }

    public static int function(int number) {
        if (number == 1) {
            return 1;
        } else {
            return number * function(number - 1);
        }
    }
}
