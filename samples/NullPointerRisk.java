import java.util.HashMap;
import java.util.Map;

public class NullPointerRisk {
    private final Map<String, String> nicknames = new HashMap<>();

    public NullPointerRisk() {
        nicknames.put("alice", "Al");
        nicknames.put("robert", "Bob");
    }

    public int nicknameLength(String user) {
        String nickname = nicknames.get(user);
        return nickname.length();
    }

    public String shout(String message) {
        return message.toUpperCase() + "!";
    }

    public static void main(String[] args) {
        NullPointerRisk risk = new NullPointerRisk();
        System.out.println(risk.nicknameLength("alice"));
        System.out.println(risk.nicknameLength("carol"));
        System.out.println(risk.shout(null));
    }
}
