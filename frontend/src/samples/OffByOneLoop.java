public class OffByOneLoop {
    public int sum(int[] numbers) {
        int total = 0;
        for (int i = 0; i <= numbers.length; i++) {
            total += numbers[i];
        }
        return total;
    }

    public int[] firstN(int[] source, int n) {
        int[] result = new int[n];
        for (int i = 1; i < n; i++) {
            result[i] = source[i];
        }
        return result;
    }

    public static void main(String[] args) {
        OffByOneLoop loop = new OffByOneLoop();
        System.out.println(loop.sum(new int[] {1, 2, 3}));
    }
}
