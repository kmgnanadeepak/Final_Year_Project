import java.util.*;

public class PoorNaming {
    private static final int max_size = 10;
    private int Counter;

    public int ComputeTotal(int[] Values) {
        int Total = 0;
        for (int V : Values) { Total += V; }
        return Total;
    }

    public void doIt(int a, int b, int c, int d, int e, int f) {
        System.out.println(a + b + c + d + e + f + "this line is intentionally very long so that it exceeds the configured limit of one hundred and twenty characters");
    }

    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>();
        list.add(1);
        System.out.println(new PoorNaming().ComputeTotal(new int[] {1, 2}));
    }
}
