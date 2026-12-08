package com.codereview.ai.prompt;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Best-effort redaction of obvious credentials before source leaves the machine. Preserves line count/numbers. NOT a guarantee that no secret is sent. */
@Component
public class SecretRedactor {
  public record Redaction(String text, int count, List<Integer> lines) {}

  private static final Pattern PRIVATE_KEY = Pattern.compile("-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z ]*PRIVATE KEY-----");
  private static final List<Pattern> TOKENS = List.of(Pattern.compile("AKIA[0-9A-Z]{16}"), Pattern.compile("AIza[0-9A-Za-z_\\-]{35}"), Pattern.compile("gh[pousr]_[A-Za-z0-9]{36,}"),
      Pattern.compile("xox[baprs]-[A-Za-z0-9-]{10,}"), Pattern.compile("eyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}"));
  private static final Pattern ASSIGNMENT = Pattern.compile("(?i)((?:password|passwd|pwd|secret|api[_-]?key|token|credential)[A-Za-z0-9_]*\\s*=\\s*)\"([^\"\\n]{4,})\"");

  public Redaction redact(String source) {
    List<Integer> lines = new ArrayList<>();
    String s = replace(PRIVATE_KEY, source, lines, m -> m.group().replaceAll("[^\\n]+", "[REDACTED PRIVATE KEY]"));
    for (Pattern p : TOKENS) s = replace(p, s, lines, m -> "[REDACTED]");
    s = replace(ASSIGNMENT, s, lines, m -> m.group(1) + "\"[REDACTED]\"");
    return new Redaction(s, lines.size(), lines.stream().distinct().sorted().toList());
  }

  private static String replace(Pattern p, String in, List<Integer> lines, java.util.function.Function<Matcher, String> f) {
    Matcher m = p.matcher(in);
    StringBuilder out = new StringBuilder();
    while (m.find()) {
      lines.add(1 + (int) in.substring(0, m.start()).chars().filter(c -> c == '\n').count());
      m.appendReplacement(out, Matcher.quoteReplacement(f.apply(m)));
    }
    m.appendTail(out);
    return out.toString();
  }
}
