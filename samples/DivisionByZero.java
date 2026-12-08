import java.util.List;

public class DivisionByZero {
    public int average(List<Integer> values) {
        int sum = 0;
        for (int v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    public int percentage(int part, int total) {
        return part * 100 / total;
    }

    public int broken(int value) {
        int scale = value / 0;
        return scale;
    }

    public static void main(String[] args) {
        DivisionByZero d = new DivisionByZero();
        System.out.println(d.average(List.of()));
        System.out.println(d.percentage(5, 0));
    }
}
