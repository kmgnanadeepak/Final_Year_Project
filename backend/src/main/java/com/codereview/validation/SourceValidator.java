package com.codereview.validation;

import com.codereview.config.AppProperties;
import com.codereview.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Validates submitted code against configurable resource limits. The code is only ever parsed/analysed, never executed. */
@Component
public class SourceValidator {
  private static final Pattern FILE_NAME = Pattern.compile("^[A-Za-z_][A-Za-z0-9_$\\-]{0,99}\\.java$");
  private final AppProperties.Limits limits;

  public SourceValidator(AppProperties props) { this.limits = props.limits(); }

  public ValidatedSource validate(String fileName, String language, String source) {
    List<String> problems = new ArrayList<>();
    if (language != null && !language.isBlank() && !"java".equalsIgnoreCase(language.trim()))
      throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_LANGUAGE", "Only Java source code is supported.");
    String name = fileName == null || fileName.isBlank() ? "Main.java" : fileName.trim();
    if (!name.toLowerCase().endsWith(".java")) throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE", "Only .java files are accepted.");
    if (!FILE_NAME.matcher(name).matches()) problems.add("fileName: must match [A-Za-z_][A-Za-z0-9_$-]{0,99}.java and contain no path separators");
    if (source == null || source.isBlank()) problems.add("sourceCode: must not be empty");
    if (!problems.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "The submitted code or file name is invalid.", problems);

    if (source.length() > limits.maxSourceChars() || source.getBytes(StandardCharsets.UTF_8).length > limits.maxSourceBytes())
      throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "SOURCE_TOO_LARGE", "Source code exceeds the configured size limit (" + limits.maxSourceBytes() / 1024 + " KB).");
    if (source.indexOf('\u0000') >= 0 || source.indexOf('\uFFFD') >= 0)
      throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ENCODING", "The source contains NUL or invalid (non UTF-8) characters.");
    String[] lines = source.split("\r?\n", -1);
    if (lines.length > limits.maxLines()) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "TOO_MANY_LINES", "Source exceeds " + limits.maxLines() + " lines.");
    for (String l : lines) if (l.length() > limits.maxLineLength()) throw new ApiException(HttpStatus.BAD_REQUEST, "LINE_TOO_LONG", "A line exceeds " + limits.maxLineLength() + " characters (possible minified or generated code).");
    if (maxBraceDepth(source) > limits.maxBraceDepth()) throw new ApiException(HttpStatus.BAD_REQUEST, "EXCESSIVE_COMPLEXITY", "Block nesting exceeds " + limits.maxBraceDepth() + " levels.");
    return new ValidatedSource(name, source, lines.length);
  }

  /** Cheap pre-parse scan guarding the parser against pathological nesting (ignores braces inside string/char literals and comments). */
  static int maxBraceDepth(String s) {
    int depth = 0, max = 0;
    boolean str = false, chr = false, lineC = false, blockC = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i), n = i + 1 < s.length() ? s.charAt(i + 1) : 0;
      if (lineC) { if (c == '\n') lineC = false; continue; }
      if (blockC) { if (c == '*' && n == '/') { blockC = false; i++; } continue; }
      if (str) { if (c == '\\') i++; else if (c == '"') str = false; continue; }
      if (chr) { if (c == '\\') i++; else if (c == '\'') chr = false; continue; }
      if (c == '/' && n == '/') lineC = true;
      else if (c == '/' && n == '*') blockC = true;
      else if (c == '"') str = true;
      else if (c == '\'') chr = true;
      else if (c == '{') max = Math.max(max, ++depth);
      else if (c == '}') depth = Math.max(0, depth - 1);
    }
    return max;
  }
}
