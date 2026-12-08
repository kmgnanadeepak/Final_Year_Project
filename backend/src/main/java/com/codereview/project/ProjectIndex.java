package com.codereview.project;

import com.codereview.parser.JavaParserService;
import com.codereview.parser.ParseOutcome;
import com.codereview.validation.SourceValidator;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.javaparsermodel.JavaParserFacade;
import com.github.javaparser.symbolsolver.resolution.typesolvers.*;
import java.util.*;
import java.util.function.Consumer;

/** Per-job symbol table. Only uploaded compilation units and JVM platform types participate. */
final class ProjectIndex {
  record Link(String from, String to, Node usage, Node declaration, String kind) {}
  final Map<String, String> sources;
  final Map<String, ParseOutcome> parsed = new LinkedHashMap<>();
  final Map<String, String> failures = new LinkedHashMap<>();
  final Map<String, List<Link>> edges = new LinkedHashMap<>();
  final Set<String> unresolved = new LinkedHashSet<>();
  private final Map<String, String> owners = new HashMap<>();
  private final Map<String, TypeDeclaration<?>> types = new HashMap<>();
  private final Set<String> ambiguous = new HashSet<>();
  private final MemoryTypeSolver memory = new MemoryTypeSolver();
  private final CombinedTypeSolver solver = new CombinedTypeSolver(memory, new ReflectionTypeSolver(true));
  private final JavaSymbolSolver resolver = new JavaSymbolSolver(solver);

  ProjectIndex(Map<String,String> sources) { this.sources = sources; }

  void build(JavaParserService parser, SourceValidator validator, int maxNodes, Consumer<String> checkpoint) {
    int nodes = 0;
    for (var entry : sources.entrySet()) {
      String path = entry.getKey();
      checkpoint.accept(path);
      try {
        validator.validate("Source.java", "java", entry.getValue());
        ParseOutcome outcome = parser.parse(entry.getValue());
        if (outcome.success()) {
          if (nodes + outcome.structure().astNodes() > maxNodes) {
            failures.put(path, "Project AST node budget exceeded.");
            continue;
          }
          nodes += outcome.structure().astNodes();
          resolver.inject(outcome.unit());
          for (TypeDeclaration<?> type : outcome.unit().findAll(TypeDeclaration.class)) {
            type.getFullyQualifiedName().ifPresent(name -> {
              if (owners.putIfAbsent(name, path) != null) ambiguous.add(name);
              types.putIfAbsent(name, type);
            });
          }
        }
        parsed.put(path, outcome);
      } catch (RuntimeException | StackOverflowError e) {
        failures.put(path, "Source exceeded validation or parsing limits.");
      }
    }
    for (var entry : types.entrySet()) {
      if (ambiguous.contains(entry.getKey())) {
        note("Ambiguous project type: " + entry.getKey());
        continue;
      }
      try { memory.addDeclaration(entry.getKey(), JavaParserFacade.get(solver).getTypeDeclaration(entry.getValue())); }
      catch (RuntimeException | StackOverflowError e) { note("Unsupported declaration: " + entry.getKey()); }
    }
    for (var entry : parsed.entrySet()) {
      checkpoint.accept(entry.getKey());
      if (entry.getValue().success()) resolve(entry.getKey(), entry.getValue());
    }
  }

  private void resolve(String path, ParseOutcome file) {
    for (ClassOrInterfaceType use : file.unit().findAll(ClassOrInterfaceType.class)) {
      try {
        var type = use.resolve();
        if (type.isReferenceType()) {
          String name = type.asReferenceType().getQualifiedName();
          link(path, name, use, types.get(name), "TYPE");
        }
      } catch (RuntimeException | StackOverflowError e) { unresolved(path, use, use.getNameAsString()); }
    }
    for (MethodCallExpr call : file.unit().findAll(MethodCallExpr.class)) {
      try { methodLink(path, call, call.resolve()); }
      catch (RuntimeException | StackOverflowError e) {
        unresolved(path, call, call.getNameAsString() + "()");
        // The receiver may still resolve even when none of its overloads accept the arguments.
        call.getScope().ifPresent(scope -> {
          try {
            var type = scope.calculateResolvedType();
            if (type.isReferenceType()) {
              var name = type.asReferenceType().getQualifiedName();
              link(path, name, call, types.get(name), "UNRESOLVED_CALL");
            }
          } catch (RuntimeException | StackOverflowError ignored) { /* Already listed as unresolved. */ }
        });
      }
    }
    for (MethodReferenceExpr ref : file.unit().findAll(MethodReferenceExpr.class)) {
      try { methodLink(path, ref, ref.resolve()); }
      catch (RuntimeException | StackOverflowError e) { unresolved(path, ref, ref.getIdentifier()); }
    }
  }

  private void methodLink(String path, Node use, ResolvedMethodDeclaration method) {
    String owner = method.declaringType().getQualifiedName();
    link(path, owner, use, method.toAst().orElse(null), "CALL");
  }
  private void link(String path, String name, Node use, Node declaration, String kind) {
    String target = owners.get(name);
    if (target != null && !target.equals(path) && !ambiguous.contains(name) && declaration != null)
      edges.computeIfAbsent(path, k -> new ArrayList<>()).add(new Link(path, target, use, declaration, kind));
  }
  private void unresolved(String path, Node node, String name) { note(path + ":" + line(node) + " — unresolved " + name); }
  private void note(String message) {
    if (unresolved.size() < 200) unresolved.add(message);
    else unresolved.add("Further unresolved references omitted (display limit).");
  }
  static int line(Node n) { return n.getBegin().map(p -> p.line).orElse(1); }

  /** Breadth-first, call targets first, then type declarations. Snippets retain their originating paths. */
  String context(String path, int budget) {
    StringBuilder out = new StringBuilder();
    Set<String> visited = new LinkedHashSet<>(List.of(path));
    var queue = new ArrayDeque<String>(); queue.add(path);
    while (!queue.isEmpty() && out.length() < budget) {
      var links = new ArrayList<>(edges.getOrDefault(queue.remove(), List.of()));
      links.sort(Comparator.comparing(link -> !link.kind().equals("CALL")));
      for (Link link : links) {
        if (!visited.add(link.to())) continue;
        queue.add(link.to());
        int start = line(link.declaration());
        int end = link.declaration().getEnd().map(p -> p.line).orElse(start);
        out.append("\nRelated file ").append(link.to()).append(", lines ").append(start).append(" onward:\n");
        sources.get(link.to()).lines().skip(start-1L).limit(Math.min(12, end-start+1)).forEachOrdered(s -> {
          if (out.length() < budget) out.append(s).append('\n');
        });
        if (out.length() >= budget) break;
      }
    }
    return out.substring(0, Math.min(out.length(), budget));
  }
}
