import java.util.Arrays;

public class PopSort {
    public static void main(String[] args) {
        int[] array = new int[]{1, 5, 4, 8, 2, 0, 6, 9, 3, 7, 9, 4, 6, 8, 4, 2, 1, 0, 5, 7, 3};
        for (int i = 1; i < array.length; i++) {
            for (int j = 0; j < array.length - 1; j++) {
                if (array[j] > array[j + 1]) {
                    int temp = array[j];
                    array[j] = array[j + 1];
                    array[j + 1] = temp;
                }
            }
        }
        System.out.println(Arrays.toString(array));
    }
}
