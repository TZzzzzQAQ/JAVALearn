import java.util.Arrays;

public class ReverArray {
    public static void main(String[] args) {
        int[] array = {1, 2, 3, 4, 5, 6};
        for (int i = 0; i <= (array.length - 1) / 2; i++) {
            int temp = array[array.length - 1 - i];
            array[array.length - 1 - i] = array[i];
            array[i] = temp;
        }
        System.out.println(Arrays.toString(array));
    }
}
