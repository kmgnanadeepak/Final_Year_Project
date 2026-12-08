package com.codereview.translation;

import com.codereview.exception.ApiException;
import org.springframework.http.HttpStatus;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum TranslationLanguage {
  JAVA("Java", "java", "java"), PYTHON("Python", "python", "py"),
  JAVASCRIPT("JavaScript", "javascript", "js", "mjs", "cjs"), TYPESCRIPT("TypeScript", "typescript", "ts", "tsx"),
  C("C", "c", "c", "h"), CPP("C++", "cpp", "cpp", "cc", "cxx", "hpp", "h"), CSHARP("C#", "csharp", "cs"),
  GO("Go", "go", "go"), KOTLIN("Kotlin", "kotlin", "kt", "kts"), RUST("Rust", "rust", "rs");

  public record Description(String id, String name, String editorLanguage, List<String> extensions) {}
  private final Description description;

  TranslationLanguage(String name, String editor, String... extensions) {
    description = new Description(name().toLowerCase(Locale.ROOT), name, editor, List.of(extensions));
  }
  public Description description() { return description; }
  public static TranslationLanguage parse(String value) {
    return Arrays.stream(values()).filter(l -> l.description.id().equalsIgnoreCase(value)).findFirst()
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LANGUAGE", "Select a supported programming language."));
  }

  public String outputPath(String path) {
    int start = path.lastIndexOf('/') + 1;
    String basename = path.substring(start);
    if (basename.lastIndexOf('.') > 0) basename = basename.substring(0, basename.lastIndexOf('.'));
    String[] words = basename.replaceAll("([a-z0-9])([A-Z])", "$1 $2").split("[^a-zA-Z0-9]+");
    StringBuilder name = new StringBuilder();
    for (String word : words) {
      if (word.isEmpty()) continue;
      if (this == JAVA || this == CSHARP || this == KOTLIN) {
        name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
      } else {
        if (!name.isEmpty()) name.append('_');
        name.append(word.toLowerCase(Locale.ROOT));
      }
    }
    if (name.isEmpty() || Character.isDigit(name.charAt(0))) name.insert(0, "Module");
    return path.substring(0, start) + name + "." + description.extensions().getFirst();
  }
}
