public class SwallowedExceptions {
    public int parse(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
        }
        return 0;
    }

    public void process(Runnable task) {
        try {
            task.run();
        } catch (Exception e) {
            // ignored
        }
    }

    public String load(String name) {
        try {
            if (name.isEmpty()) {
                throw new IllegalStateException("empty");
            }
            return name;
        } catch (IllegalStateException e) {
            throw new RuntimeException("failed");
        }
    }

    public static void main(String[] args) {
        System.out.println(new SwallowedExceptions().parse("abc"));
    }
}
