package com.codereview.workspace;

import static com.codereview.workspace.WorkspacePaths.*;

import com.codereview.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.Duration;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class WorkspaceService {
  public record SourceFile(String path, String content) {}
  public record Input(String name, List<SourceFile> files) {}
  public record Workspace(UUID id, String name, List<SourceFile> files, int excludedCount,
      List<String> buildSystems, List<String> sourceRoots, String branch, String commit) {}
  record Import(String name, List<SourceFile> files, int excluded, String branch, String commit) {}
  private record Entry(Workspace workspace, Instant touched) {}

  private final WorkspaceLimits limits;
  private final LinkedHashMap<UUID, Entry> entries = new LinkedHashMap<>(16, .75f, true);

  public WorkspaceService(WorkspaceLimits limits) { this.limits = limits; }

  public Workspace create(Input input) {
    if (input == null) throw invalid("Missing workspace.");
    return store(new Import(input.name(), input.files(), 0, null, null));
  }

  synchronized Workspace store(Import input) {
    Workspace result = validate(UUID.randomUUID(), input);
    expire();
    if (entries.size() >= limits.maxWorkspaces()) entries.pollFirstEntry();
    entries.put(result.id(), new Entry(result, Instant.now()));
    return result;
  }

  public synchronized Workspace replace(UUID id, Input input) {
    Workspace old = get(id);
    if (input == null) throw invalid("Missing workspace.");
    Workspace updated = validate(id, new Import(input.name(), input.files(), old.excludedCount(), old.branch(), old.commit()));
    entries.put(id, new Entry(updated, Instant.now()));
    return updated;
  }

  public synchronized Workspace get(UUID id) {
    expire();
    Entry entry = entries.get(id);
    if (entry == null) throw new ApiException(HttpStatus.NOT_FOUND, "WORKSPACE_NOT_FOUND", "Workspace expired or does not exist. Reimport the files.");
    entries.put(id, new Entry(entry.workspace(), Instant.now()));
    return entry.workspace();
  }

  public synchronized void delete(UUID id) { entries.remove(id); }

  private void expire() {
    Instant cutoff = Instant.now().minus(Duration.ofMinutes(limits.idleMinutes()));
    entries.values().removeIf(entry -> entry.touched().isBefore(cutoff));
  }

  Workspace validate(UUID id, Import input) {
    String name = input.name() == null || input.name().isBlank() ? "Workspace" : input.name().strip();
    if (name.length() > 180 || name.chars().anyMatch(Character::isISOControl)) throw invalid("Invalid workspace name.");
    if (input.files() == null) throw invalid("Missing file list.");
    if (input.files().size() > limits.maxArchiveEntries()) throw limit("Too many input files.");
    List<SourceFile> accepted = new ArrayList<>();
    Set<String> builds = new TreeSet<>(), roots = new TreeSet<>();
    Registry paths = new Registry();
    int excluded = input.excluded();
    long total = 0;
    for (SourceFile file : input.files()) {
      if (file == null || file.content() == null) throw invalid("Each file needs a path and text content.");
      String path = check(file.path());
      paths.add(path, false);
      if (!allowed(path)) { excluded++; continue; }
      int bytes = file.content().getBytes(StandardCharsets.UTF_8).length;
      total += bytes;
      if (bytes > limits.maxFileBytes()) throw limit("File exceeds the size limit: " + path);
      if (total > limits.maxTotalBytes() || accepted.size() >= limits.maxFiles()) throw limit("Workspace exceeds the total byte or file count limit.");
      if (file.content().indexOf(0) >= 0) { excluded++; continue; }
      accepted.add(file);
      String leaf = path.substring(path.lastIndexOf('/') + 1);
      if (leaf.equals("pom.xml")) builds.add("Maven");
      if (leaf.equals("build.gradle") || leaf.equals("build.gradle.kts")) builds.add("Gradle");
      String prefixed = "/" + path;
      for (String dir : List.of("/src/main/java/", "/src/test/java/", "/src/main/resources/", "/src/test/resources/")) {
        int index = prefixed.indexOf(dir);
        if (index >= 0) roots.add(prefixed.substring(1, index + dir.length() - 1));
      }
    }
    accepted.sort(Comparator.comparing(SourceFile::path));
    return new Workspace(id, name, List.copyOf(accepted), excluded, List.copyOf(builds), List.copyOf(roots), input.branch(), input.commit());
  }
}
