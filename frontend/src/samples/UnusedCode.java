import java.util.ArrayList;
import java.util.List;

public class UnusedCode {
    private int counter = 0;
    private String label = "unused";

    public int compute(int a, int b) {
        int temp = a * 2;
        int result = a + b;
        String note = "debug";
        List<String> names = new ArrayList<>();
        return result;
    }

    private void helper() {
        System.out.println("never called");
    }

    public static void main(String[] args) {
        System.out.println(new UnusedCode().compute(1, 2));
    }
}
