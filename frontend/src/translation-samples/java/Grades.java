import java.util.Arrays;
public class Grades {
    public static void main(String[] args) {
        int[] scores = {84, 91, 76};
        Arrays.sort(scores);
        for (int score : scores) System.out.println(score);
    }
}
