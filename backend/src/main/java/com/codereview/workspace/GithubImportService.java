package com.codereview.workspace;

import static com.codereview.workspace.WorkspacePaths.*;
import com.codereview.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

@Service
public class GithubImportService {
  public record Request(String url, String branch) {}
  public record Info(String name, String defaultBranch, List<String> branches) {}
  private static final Pattern REPOSITORY = Pattern.compile("^https://github[.]com/([A-Za-z0-9][A-Za-z0-9-]{0,38})/([A-Za-z0-9_.-]{1,100})/?$");
  private final GithubTransport transport;
  private final ObjectMapper json;
  private final WorkspaceLimits limits;
  private final WorkspaceArchive archive;

  public GithubImportService(GithubTransport transport, ObjectMapper json, WorkspaceLimits limits, WorkspaceArchive archive) {
    this.transport=transport; this.json=json; this.limits=limits; this.archive=archive;
  }

  static String repository(String url) {
    var match = REPOSITORY.matcher(url == null ? "" : url.strip());
    if (!match.matches()) throw invalid("Enter a public repository URL such as https://github.com/owner/repo.");
    String repo = match.group(2).replaceFirst("[.]git$", "");
    if (repo.isEmpty() || repo.equals(".") || repo.equals("..")) throw invalid("Invalid GitHub repository name.");
    return match.group(1) + "/" + repo;
  }

  private String defaultBranch(String repo) {
    JsonNode metadata = data(api(repo));
    if (!metadata.path("private").isBoolean() || metadata.get("private").booleanValue())
      throw invalid("Only public repositories can be imported.");
    String defaultBranch = metadata.path("default_branch").asText("");
    if (defaultBranch.isEmpty()) throw invalid("Repository has no default branch.");
    return defaultBranch;
  }

  public Info info(Request req) {
    String repo = repository(req.url());
    String current = defaultBranch(repo);
    LinkedHashSet<String> branches = new LinkedHashSet<>();
    branches.add(current);
    // Display up to 300 branch names; import also accepts an explicit valid branch.
    for (int page = 1; page <= 3; page++) {
      JsonNode result = data(api(repo) + "/branches?per_page=100&page=" + page);
      if (!result.isArray()) throw invalid("GitHub returned invalid branch metadata.");
      for (JsonNode b : result) if (b.path("name").isTextual()) branches.add(b.get("name").textValue());
      if (result.size() < 100) break;
    }
    return new Info(repo, current, List.copyOf(branches));
  }

  public WorkspaceService.Import download(Request req) throws IOException {
    String repo = repository(req.url());
    String defaultBranch = defaultBranch(repo);
    String branch = req.branch() == null || req.branch().isBlank() ? defaultBranch : req.branch();
    if (branch.length() > 255 || branch.startsWith("/") || branch.endsWith("/") || branch.contains("..") || branch.contains("//")
        || branch.contains("@{") || branch.chars().anyMatch(c -> c <= 32 || c == 127 || "~^:?*[\\".indexOf(c) >= 0)) throw invalid("Invalid GitHub branch name.");
    JsonNode metadata = data(api(repo) + "/branches/" + UriUtils.encodePathSegment(branch, StandardCharsets.UTF_8));
    String sha = metadata.path("commit").path("sha").asText("");
    if (!sha.matches("[0-9a-fA-F]{40}")) throw invalid("GitHub returned an invalid commit identifier.");
    byte[] zip = transport.get(URI.create("https://codeload.github.com/" + repo + "/zip/" + sha), limits.maxArchiveBytes());
    return archive.read(new ByteArrayInputStream(zip), repo, branch, sha);
  }

  private static String api(String repo) { return "https://api.github.com/repos/" + repo; }
  private JsonNode data(String url) {
    try {
      JsonNode node = json.readTree(transport.get(URI.create(url), 1024*1024));
      if (node == null) throw new IOException();
      return node;
    } catch (IOException e) { throw new ApiException(HttpStatus.BAD_GATEWAY,"GITHUB_METADATA","GitHub returned unreadable metadata."); }
  }
}
