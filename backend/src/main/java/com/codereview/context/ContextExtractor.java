package com.codereview.context;

import com.codereview.common.Finding;
import com.codereview.config.AppProperties;
import com.codereview.parser.ParseOutcome;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.TryStmt;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** AST-aware context selection with configurable size limits. Never silently truncates: omitted regions are reported. */
@Service
public class ContextExtractor {
  private static final int SURROUND = 3;
  private final int fullSourceMax;
  private final int contextMax;

  public ContextExtractor(AppProperties props) {
    this.fullSourceMax = props.ai().fullSourceMaxChars();
    this.contextMax = props.ai().contextMaxChars();
  }

  public ContextBundle build(String source, ParseOutcome parse, List<Finding> findings) {
    String[] lines = source.split("\r?\n", -1);
    CompilationUnit cu = parse != null && parse.success() ? parse.unit() : null;
    List<IssueContext> issues = new ArrayList<>();
    for (Finding f : findings) issues.add(issueContext(f, lines, cu));
    String structure = parse != null && parse.structure() != null ? describe(parse) : "AST unavailable (source did not parse).";
    if (source.length() <= fullSourceMax) return new ContextBundle(numbered(lines, 1, lines.length), true, issues, List.of(), structure);
    return selective(lines, cu, findings, issues, structure);
  }

  private ContextBundle selective(String[] lines, CompilationUnit cu, List<Finding> findings, List<IssueContext> issues, String structure) {
    List<String> omitted = new ArrayList<>();
    StringBuilder sb = new StringBuilder();
    if (cu == null) {
      int i = 1;
      while (i <= lines.length && sb.length() < contextMax) { sb.append(numbered(lines, i, i)).append('\n'); i++; }
      if (i <= lines.length) omitted.add("Lines " + i + "-" + lines.length + " omitted (size limit; source did not parse so AST selection was impossible)");
      return new ContextBundle(sb.toString(), false, issues, omitted, structure);
    }
    int headerEnd = cu.getTypes().stream().mapToInt(t -> t.getRange().map(r -> r.begin.line).orElse(1)).min().orElse(1) - 1;
    if (headerEnd >= 1) sb.append(numbered(lines, 1, headerEnd)).append("\n  ...\n");
    List<CallableDeclaration<?>> callables = new ArrayList<>(cu.findAll(CallableDeclaration.class).stream().map(c -> (CallableDeclaration<?>) c).toList());
    Set<CallableDeclaration<?>> wanted = new LinkedHashSet<>();
    for (Finding f : findings) callables.stream().filter(c -> contains(c, f.startLine, f.endLine)).findFirst().ifPresent(wanted::add);
    List<CallableDeclaration<?>> order = new ArrayList<>(wanted);
    callables.stream().filter(c -> !wanted.contains(c)).forEach(order::add);
    for (FieldDeclaration fd : cu.findAll(FieldDeclaration.class)) fd.getRange().ifPresent(r -> sb.append(numbered(lines, r.begin.line, r.end.line)).append('\n'));
    for (CallableDeclaration<?> c : order) {
      int s = c.getRange().get().begin.line, e = c.getRange().get().end.line;
      String text = numbered(lines, s, e);
      boolean must = wanted.contains(c);
      if (sb.length() + text.length() > contextMax && !(must && sb.length() < contextMax * 2)) { omitted.add("Method " + c.getNameAsString() + " (lines " + s + "-" + e + ") omitted: size limit"); continue; }
      sb.append("  ...\n").append(text).append('\n');
    }
    return new ContextBundle(sb.toString(), false, issues, omitted, structure);
  }

  private IssueContext issueContext(Finding f, String[] lines, CompilationUnit cu) {
    int from = Math.max(1, f.startLine - SURROUND), to = Math.min(lines.length, f.endLine + SURROUND);
    String snippet = numbered(lines, from, to);
    if (cu == null) return new IssueContext(f.id, f.startLine, f.endLine, snippet, null, null, null, List.of(), List.of(), List.of(), List.of(), List.of(), f.evidence);
    Optional<? extends CallableDeclaration<?>> method = cu.findAll(CallableDeclaration.class).stream().map(c -> (CallableDeclaration<?>) c).filter(c -> contains(c, f.startLine, f.endLine))
        .min(Comparator.comparingInt(c -> c.getRange().get().end.line - c.getRange().get().begin.line));
    Optional<? extends TypeDeclaration<?>> type = cu.findAll(TypeDeclaration.class).stream().map(t -> (TypeDeclaration<?>) t).filter(t -> contains(t, f.startLine, f.endLine))
        .min(Comparator.comparingInt(t -> t.getRange().get().end.line - t.getRange().get().begin.line));
    Node scope = method.<Node>map(m -> m).orElse(type.<Node>map(t -> t).orElse(cu));
    Set<String> usedNames = new LinkedHashSet<>(), calls = new LinkedHashSet<>();
    scope.findAll(NameExpr.class).stream().filter(n -> onLines(n, f)).forEach(n -> usedNames.add(n.getNameAsString()));
    scope.findAll(MethodCallExpr.class).stream().filter(m -> onLines(m, f)).forEach(m -> calls.add(m.getNameAsString() + "(" + m.getArguments().size() + " args)"));
    List<String> vars = scope.findAll(VariableDeclarator.class).stream().filter(v -> usedNames.contains(v.getNameAsString()) || onLines(v, f))
        .map(v -> v.getTypeAsString() + " " + v.getNameAsString() + " (line " + v.getRange().map(r -> r.begin.line).orElse(0) + ")").distinct().limit(15).toList();
    List<String> exc = new ArrayList<>();
    for (TryStmt t : scope.findAll(TryStmt.class)) if (contains(t, f.startLine, f.endLine) || t.getCatchClauses().stream().anyMatch(c -> contains(c, f.startLine, f.endLine)))
      exc.add("try at lines " + t.getRange().get().begin.line + "-" + t.getRange().get().end.line + " catches " + t.getCatchClauses().stream().map(c -> c.getParameter().getTypeAsString() + (c.getBody().isEmpty() ? " (empty body)" : "")).collect(Collectors.joining(", "))
          + (t.getFinallyBlock().isPresent() ? "; has finally" : "") + (t.getResources().isEmpty() ? "" : "; try-with-resources"));
    String scopeText = scope.toString();
    List<String> imports = cu.getImports().stream().map(i -> i.getNameAsString()).filter(n -> scopeText.contains(n.substring(n.lastIndexOf('.') + 1))).limit(15).toList();
    return new IssueContext(f.id, f.startLine, f.endLine, snippet, type.map(t -> t.getNameAsString()).orElse(null), method.map(m -> m.getNameAsString()).orElse(null),
        method.filter(m -> m instanceof MethodDeclaration).map(m -> ((MethodDeclaration) m).getTypeAsString()).orElse(null),
        method.map(m -> m.getParameters().stream().map(p -> p.getTypeAsString() + " " + p.getNameAsString()).toList()).orElse(List.of()), imports, vars, exc, new ArrayList<>(calls), f.evidence);
  }

  private static boolean onLines(Node n, Finding f) { return n.getRange().map(r -> r.begin.line >= f.startLine && r.end.line <= f.endLine).orElse(false); }

  private static boolean contains(Node n, int s, int e) { return n.getRange().map(r -> r.begin.line <= s && r.end.line >= e).orElse(false); }

  static String numbered(String[] lines, int from, int to) {
    StringBuilder sb = new StringBuilder();
    for (int i = from; i <= to && i <= lines.length; i++) sb.append(String.format("%4d| %s%n", i, lines[i - 1]));
    return sb.toString().stripTrailing();
  }

  private static String describe(ParseOutcome p) {
    var s = p.structure();
    return "package=" + (s.packageName().isEmpty() ? "(default)" : s.packageName()) + ", types=" + s.types().stream().map(t -> t.kind() + " " + t.name()).collect(Collectors.joining("; "))
        + ", methods=" + s.methods() + ", constructors=" + s.constructors() + ", loops=" + s.loops() + ", conditionals=" + s.conditionals() + ", tryBlocks=" + s.tryBlocks();
  }
}
