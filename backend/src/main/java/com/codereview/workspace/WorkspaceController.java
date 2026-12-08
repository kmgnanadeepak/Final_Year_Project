package com.codereview.workspace;

import static com.codereview.workspace.WorkspacePaths.*;
import static com.codereview.workspace.WorkspaceService.*;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/workspaces")
public class WorkspaceController {
  private final WorkspaceService workspaces;
  private final WorkspaceArchive archive;
  private final GithubImportService github;
  private final WorkspaceLimits limits;
  private final ObjectMapper json;

  public WorkspaceController(WorkspaceService workspaces, WorkspaceArchive archive, GithubImportService github, WorkspaceLimits limits, ObjectMapper json) {
    this.workspaces = workspaces; this.archive = archive; this.github = github; this.limits = limits; this.json = json;
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  public Workspace create(InputStream body) throws IOException { return workspaces.create(input(body)); }

  @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public Workspace replace(@PathVariable UUID id, InputStream body) throws IOException { return workspaces.replace(id, input(body)); }

  @GetMapping("/{id}")
  public Workspace get(@PathVariable UUID id) { return workspaces.get(id); }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id) { workspaces.delete(id); }

  @PostMapping(value = "/zip", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public Workspace zip(@RequestParam("file") MultipartFile file) throws IOException {
    if (file.getSize() > limits.maxArchiveBytes()) throw limit("ZIP exceeds the compressed archive size limit.");
    String name = file.getOriginalFilename();
    if (name == null || name.isBlank()) name = "ZIP project";
    name = name.replace('\\','/');
    try (InputStream in = file.getInputStream()) {
      return workspaces.store(archive.read(in, name.substring(name.lastIndexOf('/') + 1), null, null));
    }
  }

  @PostMapping(value = "/github/info", consumes = MediaType.APPLICATION_JSON_VALUE)
  public GithubImportService.Info info(InputStream body) throws IOException { return github.info(repositoryRequest(body)); }

  @PostMapping(value = "/github", consumes = MediaType.APPLICATION_JSON_VALUE)
  public Workspace github(InputStream body) throws IOException { return workspaces.store(github.download(repositoryRequest(body))); }

  @PostMapping(value = "/export", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<byte[]> export(InputStream body) throws IOException {
    Input input = input(body);
    Workspace checked = workspaces.validate(UUID.randomUUID(), new Import(input.name(), input.files(), 0, null, null));
    if (checked.excludedCount() != 0) throw invalid("ZIP export includes an excluded file. Select supported source files.");
    return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/zip"))
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"workspace.zip\"").body(archive.export(checked.files()));
  }

  private Input input(InputStream body) throws IOException {
    return read(body, Input.class, limits.maxTotalBytes() * 2 + 65536, limits.maxArchiveEntries() * 8 + 8);
  }

  private GithubImportService.Request repositoryRequest(InputStream body) throws IOException {
    return read(body, GithubImportService.Request.class, 4096, 16);
  }

  private <T> T read(InputStream body, Class<T> type, int byteLimit, int tokenLimit) throws IOException {
    byte[] bytes = body.readNBytes(byteLimit + 1);
    if (bytes.length > byteLimit) throw limit("Workspace request is too large.");
    try (JsonParser parser = json.createParser(bytes)) {
      int tokens = 0;
      while (parser.nextToken() != null) if (++tokens > tokenLimit) throw limit("Workspace request contains too many entries.");
      T value = json.readValue(bytes, type);
      if (value == null) throw invalid("Missing request.");
      return value;
    } catch (com.fasterxml.jackson.core.JacksonException e) { throw invalid("Invalid workspace request."); }
  }
}
