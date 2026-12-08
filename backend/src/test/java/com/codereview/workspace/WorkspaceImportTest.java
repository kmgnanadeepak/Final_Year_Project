package com.codereview.workspace;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.codereview.workspace.WorkspaceService.*;

import com.codereview.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.commons.compress.archivers.zip.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class WorkspaceImportTest {
  final WorkspaceLimits limits = new WorkspaceLimits(6, 256, 2048, 4096, 10, 2, 1);
  final WorkspaceArchive zip = new WorkspaceArchive(limits);
  final WorkspaceService store = new WorkspaceService(limits);
  final GithubTransport network = mock(GithubTransport.class);
  final GithubImportService github = new GithubImportService(network, new ObjectMapper(), limits, zip);
  static SourceFile file(String path, String content) { return new SourceFile(path, content); }

  static byte[] archive(Map<String,String> files) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipArchiveOutputStream out = new ZipArchiveOutputStream(bytes)) {
      for (var f : files.entrySet()) {
        ZipArchiveEntry entry = new ZipArchiveEntry(f.getKey());
        if (f.getKey().equals("Link.java")) entry.setUnixMode(0120777);
        out.putArchiveEntry(entry);
        out.write(f.getValue().getBytes(StandardCharsets.UTF_8));
        out.closeArchiveEntry();
      }
    }
    return bytes.toByteArray();
  }

  Import read(byte[] content) throws IOException { return zip.read(new ByteArrayInputStream(content), "project", null, null); }

  @Test void importsStructureAndExcludesBuildArtifactsAndSensitiveFiles() throws IOException {
    var w = store.store(read(archive(Map.of("src/main/java/example/App.java", "class App {}", "target/A.java", "build output",
        ".env", "key", "credentials.json", "{}", "pom.xml", "<project/>", "src/test/resources/application.yml", "profile: test"))));
    assertEquals(3,w.files().size());
    assertEquals(3,w.excludedCount());
    assertEquals(List.of("Maven"),w.buildSystems());
    assertEquals(List.of("src/main/java","src/test/resources"),w.sourceRoots());
  }

  @Test void editedWorkspaceExportsExactNewSourceAndPaths() throws IOException {
    var w = store.create(new Input("work",List.of(file("a/A.java","before"),file("b/A.java","second"))));
    var edited = store.replace(w.id(),new Input("work",List.of(file("new/R.java","updated\r\n"),file("b/A.java","second"))));
    assertSame(edited,store.get(w.id()));
    assertEquals(w.files().getFirst().content(),"before");
    assertEquals(edited.files(),store.store(read(zip.export(edited.files()))).files());
    store.delete(w.id());
    assertThrows(ApiException.class, () -> store.get(w.id()));
  }

  @Test void registryIsBoundedAndRetainsRecentlyUsedWorkspaces() {
    Input input = new Input("sample",List.of(file("A.java","ok")));
    var a=store.create(input); var b=store.create(input);
    store.get(a.id()); store.create(input);
    assertThrows(ApiException.class, () -> store.get(b.id()));
    assertEquals(a,store.get(a.id()));
  }

  @ParameterizedTest
  @ValueSource(strings={"../A.java", "/abs/A.java", "C:/A.java", "D\\A.java", "src//A.java", "aux.java", "a/./A.java"})
  void rejectsUnsafeWorkspacePaths(String path) {
    assertThrows(ApiException.class, () -> store.create(new Input("bad",List.of(file(path,"")))));
  }

  @Test void rejectsDuplicateAndFileDirectoryConflictsAndKeepsPreviousSnapshot() {
    var old=store.create(new Input("sample",List.of(file("x/A.java","original"))));
    for (String second : List.of("x/a.java","x/A.java","X/Other.java","x/A.java/nested.java","x")) {
      assertThrows(ApiException.class, () -> store.replace(old.id(),new Input("bad",List.of(file("x/A.java","a"),file(second,"b")))));
      assertSame(old,store.get(old.id()));
    }
  }

  @Test void rejectsUnsafeOrOversizedArchives() throws IOException {
    assertThrows(ApiException.class, () -> read(archive(Map.of("../A.java","x"))));
    assertThrows(ApiException.class, () -> read(archive(Map.of("Link.java","target"))));
    assertThrows(ApiException.class, () -> read(archive(Map.of("large.java","x".repeat(300)))));
    assertThrows(ApiException.class, () -> read(archive(Map.of("build/big.bin","x".repeat(2050)))));
    assertThrows(ApiException.class, () -> read(new byte[4097]));
    assertThrows(ApiException.class, () -> read("invalid".getBytes(StandardCharsets.UTF_8)));
    byte[] good = archive(Map.of("A.java","source"));
    assertThrows(ApiException.class, () -> read(Arrays.copyOf(good,good.length-4)));
    Map<String,String> files=new HashMap<>();
    for(int i=0;i<11;i++) files.put("file"+i+".java","");
    assertThrows(ApiException.class, () -> read(archive(files)));
  }

  @ParameterizedTest
  @ValueSource(strings={"http://localhost/repo","https://github.com.evil.example/a/b","https://github.com/user/repo?next=local",
      "https://github.com:443/user/repo","https://example.com/repo","https://github.com/u/../","https://github.com/user/repo/tree/main"})
  void rejectsNonRepositoryUrlsBeforeNetworking(String url) {
    assertThrows(ApiException.class, () -> github.info(new GithubImportService.Request(url,null)));
    verifyNoInteractions(network);
  }

  @Test void importsSelectedBranchByCommitAndRemovesOnlyArchiveWrapper() throws IOException {
    String repo = "https://api.github.com/repos/example/project";
    String sha = "a".repeat(40);
    stubJson(repo,"{\"private\":false,\"default_branch\":\"main\"}");
    stubJson(repo+"/branches?per_page=100&page=1","[{\"name\":\"topic/one\"}]");
    stubJson(repo+"/branches/topic%2Fone","{\"commit\":{\"sha\":\""+sha+"\"}}");
    when(network.get(URI.create("https://codeload.github.com/example/project/zip/"+sha),4096))
        .thenReturn(archive(Map.of("project-aaaa/src/A.java","class A {}")));
    var req = new GithubImportService.Request("https://github.com/example/project.git","topic/one");
    assertEquals(List.of("main","topic/one"),github.info(req).branches());
    var w=store.store(github.download(req));
    assertEquals(sha,w.commit());
    assertEquals("topic/one",w.branch());
    assertEquals("src/A.java",w.files().getFirst().path());
  }

  @Test void refusesPrivateRepositoriesAndPropagatesRateLimits() {
    String api = "https://api.github.com/repos/example/project";
    var req=new GithubImportService.Request("https://github.com/example/project",null);
    stubJson(api,"{\"private\":true}");
    assertThrows(ApiException.class, () -> github.download(req));
    when(network.get(URI.create(api),1024*1024)).thenThrow(new ApiException(HttpStatus.TOO_MANY_REQUESTS,"GITHUB_RATE_LIMIT","quota"));
    assertEquals(HttpStatus.TOO_MANY_REQUESTS,assertThrows(ApiException.class, () -> github.info(req)).status());
  }
  private void stubJson(String url, String content) {
    when(network.get(URI.create(url),1024*1024)).thenReturn(content.getBytes(StandardCharsets.UTF_8));
  }
}
