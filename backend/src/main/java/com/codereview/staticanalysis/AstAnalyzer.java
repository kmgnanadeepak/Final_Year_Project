package com.codereview.staticanalysis;

import com.codereview.common.*;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Small set of AST-based (JavaParser) checks that PMD/Checkstyle do not cover. Every finding is derived from real syntax-tree patterns, not regular expressions over text. */
@Component
public class AstAnalyzer implements StaticAnalyzer {
  private static final Pattern SECRET_NAME = Pattern.compile("(?i).*(password|passwd|pwd|secret|api_?key|access_?key|token).*");
  private static final Set<String> SQL_METHODS = Set.of("executeQuery", "executeUpdate", "execute", "prepareStatement", "prepareCall");

  @Override public String name() { return "JavaParser AST"; }
  @Override public String version() { return "3.26.2"; }

  @Override
  public List<Finding> analyze(Path file, String fileName, String source) {
    var result = new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)).parse(source);
    if (!result.isSuccessful() || result.getResult().isEmpty()) return List.of();
    CompilationUnit cu = result.getResult().get();
    List<Finding> out = new ArrayList<>();
    cu.findAll(BinaryExpr.class).forEach(b -> { divisionByZero(b, fileName).ifPresent(out::add); stringIdentity(b, fileName).ifPresent(out::add); });
    cu.findAll(ForStmt.class).forEach(f -> loopBound(f, fileName).ifPresent(out::add));
    cu.findAll(VariableDeclarator.class).forEach(v -> hardcodedSecret(v, fileName).ifPresent(out::add));
    cu.findAll(MethodCallExpr.class).forEach(m -> sqlConcat(m, fileName).ifPresent(out::add));
    cu.findAll(VariableDeclarationExpr.class).forEach(d -> out.addAll(unusedLocals(d, fileName)));
    return out;
  }

  private Optional<Finding> divisionByZero(BinaryExpr b, String file) {
    if (b.getOperator() != BinaryExpr.Operator.DIVIDE && b.getOperator() != BinaryExpr.Operator.REMAINDER) return Optional.empty();
    Expression r = b.getRight();
    boolean zero = r instanceof IntegerLiteralExpr i && i.getValue().equals("0") || r instanceof LongLiteralExpr l && l.getValue().matches("0[lL]?");
    if (!zero) return Optional.empty();
    return Optional.of(make(b, file, "Integer division by literal zero", "AST_DIVISION_BY_ZERO", Category.RUNTIME_ERROR, Severity.HIGH, EvidenceStrength.STRONG,
        "The expression divides or takes the remainder by the integer literal 0, which throws ArithmeticException at runtime."));
  }

  private Optional<Finding> stringIdentity(BinaryExpr b, String file) {
    boolean eq = b.getOperator() == BinaryExpr.Operator.EQUALS || b.getOperator() == BinaryExpr.Operator.NOT_EQUALS;
    if (!eq || !(b.getLeft() instanceof StringLiteralExpr || b.getRight() instanceof StringLiteralExpr)) return Optional.empty();
    return Optional.of(make(b, file, "String compared with == or !=", "AST_STRING_IDENTITY_COMPARISON", Category.LOGICAL_BUG, Severity.MEDIUM, EvidenceStrength.STRONG,
        "A String literal is compared using reference equality. This compares object identity, not content; use equals()."));
  }

  private Optional<Finding> loopBound(ForStmt f, String file) {
    if (f.getCompare().isEmpty() || !(f.getCompare().get() instanceof BinaryExpr c) || c.getOperator() != BinaryExpr.Operator.LESS_EQUALS) return Optional.empty();
    Expression r = c.getRight();
    boolean sizeBound = r instanceof FieldAccessExpr fa && fa.getNameAsString().equals("length") || r instanceof MethodCallExpr m && m.getArguments().isEmpty() && Set.of("size", "length").contains(m.getNameAsString());
    if (!sizeBound) return Optional.empty();
    return Optional.of(make(f, file, "Loop bound uses <= with a length/size (possible off-by-one)", "AST_LOOP_BOUND_OFF_BY_ONE", Category.LOGICAL_BUG, Severity.MEDIUM, EvidenceStrength.MODERATE,
        "The loop condition uses <= against a length or size. Zero-based indexing normally needs <, so the last iteration may index out of bounds. This is a heuristic: it is only a bug if the index is used for element access."));
  }

  private Optional<Finding> hardcodedSecret(VariableDeclarator v, String file) {
    if (!SECRET_NAME.matcher(v.getNameAsString()).matches() || v.getInitializer().isEmpty() || !(v.getInitializer().get() instanceof StringLiteralExpr s) || s.getValue().length() < 4) return Optional.empty();
    return Optional.of(make(v, file, "Hard-coded credential in variable '" + v.getNameAsString() + "'", "AST_HARDCODED_CREDENTIAL", Category.SECURITY, Severity.HIGH, EvidenceStrength.MODERATE,
        "A variable whose name suggests a secret is initialised with a non-trivial string literal. Secrets in source code leak through version control and builds. Name-based heuristic; the value itself is not inspected beyond its length."));
  }

  private Optional<Finding> sqlConcat(MethodCallExpr m, String file) {
    if (!SQL_METHODS.contains(m.getNameAsString()) || m.getArguments().isEmpty()) return Optional.empty();
    Expression a = m.getArgument(0);
    if (!(a instanceof BinaryExpr b) || b.getOperator() != BinaryExpr.Operator.PLUS || b.findAll(StringLiteralExpr.class).isEmpty() || b.findAll(NameExpr.class).isEmpty() && b.findAll(MethodCallExpr.class).isEmpty()) return Optional.empty();
    return Optional.of(make(m, file, "SQL built by string concatenation", "AST_SQL_STRING_CONCATENATION", Category.SECURITY, Severity.HIGH, EvidenceStrength.MODERATE,
        "A SQL string is assembled with + and passed straight to " + m.getNameAsString() + ". If any operand is user-controlled this enables SQL injection; use a PreparedStatement with parameters."));
  }

  /** PMD 7.7's UnusedLocalVariable did not flag declared-but-never-referenced locals in our verification run, so this AST check covers them. */
  private List<Finding> unusedLocals(VariableDeclarationExpr decl, String file) {
    List<Finding> r = new ArrayList<>();
    if (!(decl.getParentNode().orElse(null) instanceof ExpressionStmt) || decl.findAncestor(BlockStmt.class).isEmpty()) return r;
    BlockStmt scope = decl.findAncestor(BlockStmt.class).get();
    for (VariableDeclarator v : decl.getVariables()) {
      String n = v.getNameAsString();
      if (scope.findAll(NameExpr.class).stream().noneMatch(x -> x.getNameAsString().equals(n)))
        r.add(make(v, file, "Unused local variable '" + n + "'", "AST_UNUSED_LOCAL_VARIABLE", Category.CODE_SMELL, Severity.LOW, EvidenceStrength.STRONG,
            "The local variable '" + n + "' is declared but never referenced in its enclosing block. Remove it, or use it if a statement is missing."));
    }
    return r;
  }

  private Finding make(Node n, String file, String title, String rule, Category cat, Severity sev, EvidenceStrength ev, String desc) {
    Finding f = new Finding();
    f.analyzer = name();
    f.source = FindingSource.JAVAPARSER;
    f.ruleId = rule;
    f.title = title;
    f.fileName = file;
    f.category = cat;
    f.severity = sev;
    f.evidenceStrength = ev;
    f.description = desc;
    f.startLine = n.getRange().map(r -> r.begin.line).orElse(1);
    f.endLine = n.getRange().map(r -> r.end.line).orElse(f.startLine);
    f.startColumn = n.getRange().map(r -> r.begin.column).orElse(0);
    f.endColumn = n.getRange().map(r -> r.end.column).orElse(0);
    f.evidence = "AST pattern " + rule + " matched at lines " + f.startLine + "-" + f.endLine;
    f.provenance.add("JavaParser:" + rule);
    return f;
  }
}
