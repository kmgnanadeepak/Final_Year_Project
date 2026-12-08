import java.util.ArrayList;
import java.util.List;

public class InefficientCode {
    public String join(List<String> parts) {
        String result = "";
        for (String p : parts) {
            result += p + ",";
        }
        return result;
    }

    public List<String> duplicates(List<String> items) {
        List<String> dups = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                if (items.get(i).equals(items.get(j)) && !dups.contains(items.get(i))) {
                    dups.add(items.get(i));
                }
            }
        }
        return dups;
    }

    public String copy(String s) {
        return new String(s);
    }

    public static void main(String[] args) {
        System.out.println(new InefficientCode().join(List.of("a", "b")));
    }
}
