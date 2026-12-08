package com.codereview.parser;

import com.codereview.config.AppProperties;
import com.codereview.exception.ApiException;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseProblemException;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Position;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.stmt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Parses Java 21 source with JavaParser and extracts structural information. A fresh parser per call (JavaParser instances are not thread-safe). */
@Service
public class JavaParserService {
  private final int maxAstNodes;

  public JavaParserService(AppProperties props) { this.maxAstNodes = props.limits().maxAstNodes(); }

  public ParseOutcome parse(String source) {
    ParseResult<CompilationUnit> result;
    try {
      result = new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)).parse(source);
    } catch (StackOverflowError | RuntimeException e) {
      return new ParseOutcome(false, null, List.of(new ParseDiagnostic("The parser could not process this source (too complex or malformed).", 0, 0, e.getClass().getSimpleName())), null);
    }
    if (!result.isSuccessful() || result.getResult().isEmpty()) {
      List<ParseDiagnostic> d = new ArrayList<>();
      for (Problem p : result.getProblems()) {
        Position pos = p.getLocation().flatMap(l -> l.getBegin().getRange()).map(r -> r.begin).orElse(new Position(0, 0));
        d.add(new ParseDiagnostic(firstLine(p.getMessage()), pos.line, pos.column, "Syntax parsing error. Fix this first; later stages that need a valid AST were skipped."));
      }
      return new ParseOutcome(false, null, d, null);
    }
    CompilationUnit cu = result.getResult().get();
    int nodes = cu.findAll(Node.class).size();
    if (nodes > maxAstNodes) throw new ApiException(HttpStatus.BAD_REQUEST, "EXCESSIVE_COMPLEXITY", "The syntax tree has too many nodes (" + nodes + ").");
    return new ParseOutcome(true, cu, List.of(), summarize(cu, nodes));
  }

  private static String firstLine(String s) { return s == null ? "Syntax error" : s.lines().findFirst().orElse(s); }

  static StructureSummary summarize(CompilationUnit cu, int nodes) {
    List<StructureSummary.TypeInfo> types = new ArrayList<>();
    for (TypeDeclaration<?> t : cu.findAll(TypeDeclaration.class)) {
      String kind = t instanceof ClassOrInterfaceDeclaration c ? (c.isInterface() ? "interface" : "class") : t instanceof EnumDeclaration ? "enum" : t instanceof RecordDeclaration ? "record" : "type";
      List<StructureSummary.MethodInfo> ms = new ArrayList<>();
      for (BodyDeclaration<?> m : t.getMembers()) {
        if (m instanceof MethodDeclaration md) ms.add(new StructureSummary.MethodInfo(md.getNameAsString(), md.getTypeAsString(), md.getParameters().stream().map(p -> p.getTypeAsString() + " " + p.getNameAsString()).toList(), line(md, true), line(md, false), false));
        else if (m instanceof ConstructorDeclaration cd) ms.add(new StructureSummary.MethodInfo(cd.getNameAsString(), "", cd.getParameters().stream().map(p -> p.getTypeAsString() + " " + p.getNameAsString()).toList(), line(cd, true), line(cd, false), true));
      }
      types.add(new StructureSummary.TypeInfo(kind, t.getNameAsString(), line(t, true), line(t, false), ms));
    }
    int loops = cu.findAll(ForStmt.class).size() + cu.findAll(ForEachStmt.class).size() + cu.findAll(WhileStmt.class).size() + cu.findAll(DoStmt.class).size();
    int cond = cu.findAll(IfStmt.class).size() + cu.findAll(SwitchStmt.class).size() + cu.findAll(ConditionalExpr.class).size();
    return new StructureSummary(cu.getPackageDeclaration().map(p -> p.getNameAsString()).orElse(""), cu.getImports().stream().map(i -> i.getNameAsString()).toList(), types,
        cu.findAll(MethodDeclaration.class).size(), cu.findAll(ConstructorDeclaration.class).size(), cu.findAll(VariableDeclarator.class).size(), loops, cond, cu.findAll(TryStmt.class).size(), nodes);
  }

  public static int line(Node n, boolean begin) { return n.getRange().map(r -> begin ? r.begin.line : r.end.line).orElse(0); }
}
