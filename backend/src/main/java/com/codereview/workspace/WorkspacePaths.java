package com.codereview.workspace;

import com.codereview.exception.ApiException;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

final class WorkspacePaths {
  private static final Set<String> IGNORED = Set.of("target", "build", "out", "bin", "obj", "dist", ".git", ".idea", ".vscode", ".gradle", ".m2", ".cache", "node_modules", "vendor", "__pycache__", ".venv", "venv", ".ssh", ".aws", ".gnupg", ".kube");
  private static final Set<String> EXTENSIONS = Set.of("java","py","js","mjs","cjs","jsx","ts","tsx","c","h","cpp","cc","cxx","hpp","hh","cs","go","kt","kts","rs","xml","gradle","properties","yml","yaml","json","toml","md","txt");
  private static final Pattern DEVICE = Pattern.compile("(?i)(con|aux|prn|nul|com[1-9]|lpt[1-9])(?:\\..*)?");
  static ApiException invalid(String message) { return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WORKSPACE", message); }
  static ApiException limit(String message) { return new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "WORKSPACE_LIMIT", message); }

  static String check(String path) {
    if (path == null || path.isBlank() || path.length() > 512 || path.chars().anyMatch(c -> c < 32 || c == 127 || "\\:*?\"<>|".indexOf(c) >= 0))
      throw invalid("A file path contains unsupported characters or exceeds 512 characters.");
    String[] segments = path.split("/", -1);
    if (segments.length > 64) throw invalid("Folder nesting is too deep.");
    for (String s : segments)
      if (s.isEmpty() || s.equals(".") || s.equals("..") || s.endsWith(".") || s.endsWith(" ") || s.length() > 255 || DEVICE.matcher(s).matches())
        throw invalid("File paths must be safe, relative paths.");
    return path;
  }

  static boolean allowed(String path) {
    String[] parts = path.toLowerCase(Locale.ROOT).split("/");
    for (String part : parts) {
      if (IGNORED.contains(part) || part.startsWith(".env") || part.contains("credential") || part.contains("secret")
          || part.contains("service-account") || part.contains("service_account") || part.contains("private_key")
          || part.contains("private-key") || part.startsWith("id_rsa") || part.startsWith("id_ed25519")) return false;
    }
    String file = parts[parts.length - 1];
    int dot = file.lastIndexOf('.');
    return file.equals("go.mod") || (dot > 0 && EXTENSIONS.contains(file.substring(dot+1)));
  }

  // Check both directions of file/directory conflicts, including case-folded Windows aliases.
  static final class Registry {
    private final Map<String,String> files = new HashMap<>();
    private final Map<String,String> dirs = new HashMap<>();
    void add(String path, boolean directory) {
      int slash = path.indexOf('/');
      while (slash >= 0) {
        addDirectory(path.substring(0, slash));
        slash = path.indexOf('/', slash + 1);
      }
      if (directory) { addDirectory(path); return; }
      String key = path.toLowerCase(Locale.ROOT);
      if (dirs.containsKey(key) || files.putIfAbsent(key, path) != null) throw invalid("Duplicate or conflicting file path: " + path);
    }
    private void addDirectory(String path) {
      String key = path.toLowerCase(Locale.ROOT);
      String previous = dirs.putIfAbsent(key, path);
      if (files.containsKey(key) || (previous != null && !previous.equals(path))) throw invalid("Conflicting folder path: " + path);
    }
  }
}
