import java.util.List;
import java.util.Optional;

/** Small utility with defensive, well-structured code used as a no-defect control sample. */
public final class CleanCode {
    private CleanCode() { }

    /**
     * Returns the average of the given values.
     *
     * @param values the values to average
     * @return the average, or empty when there are no values
     */
    public static Optional<Double> average(List<Integer> values) {
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }
        long sum = 0;
        for (int value : values) {
            sum += value;
        }
        return Optional.of((double) sum / values.size());
    }

    /**
     * Checks whether a number is even.
     *
     * @param number the number to test
     * @return true when the number is even
     */
    public static boolean isEven(int number) {
        return number % 2 == 0;
    }

    /**
     * Program entry point.
     *
     * @param args unused
     */
    public static void main(String[] args) {
        System.out.println(average(List.of(1, 2, 3)).orElse(0.0));
    }
}
