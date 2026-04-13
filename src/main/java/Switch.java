public class Switch {
    public static void main(String[] args) {
        int number = 6;
        String day = switch (number){
            case 1 -> "Monday";
            case 2 -> "Tuesday";
            case 3 -> "Wednesday";
            case 4 -> "Thursday";
            case 5 -> "Friday";
            case 6 -> "Saturday";
            case 7 -> "Sunday";
            default -> "";
        };
        System.out.println(day);
    }
}
