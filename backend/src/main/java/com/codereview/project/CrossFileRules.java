package com.codereview.project;

import com.codereview.common.*;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import com.github.javaparser.ast.stmt.*;
import java.util.*;

/** Rules require an internal declaration or comparable AST bodies in two distinct source files. */
final class CrossFileRules {
  private final ProjectIndex index;
  private final Set<String> selected;
  private final Map<String, ProjectReports.Issue> issues = new LinkedHashMap<>();
  CrossFileRules(ProjectIndex index, Set<String> selected) { this.index = index; this.selected = selected; }

  List<ProjectReports.Issue> run() {
    cycles();
    duplicates();
    for (String path : selected) {
      Map<MethodDeclaration,List<ProjectIndex.Link>> writes = new LinkedHashMap<>();
      for (var link : index.edges.getOrDefault(path,List.of())) {
        Node use = link.usage();
        var caller = use.findAncestor(ClassOrInterfaceDeclaration.class);
        var target = link.declaration() instanceof ClassOrInterfaceDeclaration t ? Optional.of(t) : link.declaration().findAncestor(ClassOrInterfaceDeclaration.class);
        if (caller.isEmpty() || target.isEmpty()) continue;
        boolean repository = annotated(target.get(),"Repository") || target.get().getExtendedTypes().stream()
            .anyMatch(t -> Set.of("JpaRepository","CrudRepository","PagingAndSortingRepository").contains(t.getNameAsString()));
        if (link.kind().equals("UNRESOLVED_CALL") && use instanceof MethodCallExpr call) {
          var overloads = target.get().getMethodsByName(call.getNameAsString());
          if (!overloads.isEmpty() && overloads.stream().noneMatch(m -> m.getParameters().size()==call.getArguments().size()
              || m.getParameters().stream().anyMatch(Parameter::isVarArgs))) {
            add(path, call, "CALL_ARITY", "Argument count differs from declared overloads", Severity.MEDIUM, Category.LOGICAL_BUG,
                "The receiver resolves to a project type, but none of its locally declared overloads accepts this argument count.",
                "The invocation may fail compilation unless an inherited or generated overload applies.",
                "Compare the call with the target declaration and check inherited methods.", List.of(link.to()), false);
          }
        }
        if (link.kind().equals("TYPE") && use.findAncestor(FieldDeclaration.class)
            .filter(f -> annotated(f,"Autowired","Inject")).isPresent() && !repository && !target.get().isInterface()
            && !annotated(target.get(),"Component","Service","Configuration","Controller","RestController","Named")) {
          add(path,use,"INJECTION_TARGET","Injected concrete type has no visible component annotation",Severity.LOW,Category.MAINTAINABILITY,
              "The injected field resolves to a project class without a recognized component annotation.",
              "Injection may fail unless a configuration method or external registration provides this bean.",
              "Check bean configuration and component scanning for the target type.", List.of(link.to()),false);
        }
        if (link.kind().equals("TYPE") && annotated(caller.get(),"Controller","RestController") && repository
            && use.findAncestor(FieldDeclaration.class).isPresent()) {
          add(path,use,"LAYER_BYPASS","Controller directly depends on a repository",Severity.LOW,Category.MAINTAINABILITY,
              "The controller field references a project repository type.", "Business rules in a service may be bypassed.", "Consider delegating persistence operations to a service.",List.of(link.to()),false);
        }
        if (link.kind().equals("TYPE") && annotated(caller.get(),"Controller","RestController") && annotated(target.get(),"Entity")
            && use.findAncestor(MethodDeclaration.class).filter(m -> m.getType().isAncestorOf(use) || m.getType()==use).isPresent()) {
          add(path,use,"ENTITY_RESPONSE","Controller exposes an entity type",Severity.LOW,Category.BEST_PRACTICE,
              "A controller return type contains the project's persistence entity.", "Schema changes or persistence fields can affect the API contract.", "Consider returning a dedicated response DTO.",List.of(link.to()),false);
        }
        if (!(use instanceof MethodCallExpr call) || !(link.declaration() instanceof MethodDeclaration method)) continue;
        boolean dereferenced = call.getParentNode().filter(parent -> parent instanceof MethodCallExpr next && next.getScope().orElse(null)==call
            || parent instanceof com.github.javaparser.ast.expr.FieldAccessExpr field && field.getScope()==call).isPresent();
        boolean canReturnNull = method.findAll(ReturnStmt.class).stream().filter(r -> r.findAncestor(MethodDeclaration.class).orElse(null)==method && r.findAncestor(com.github.javaparser.ast.expr.LambdaExpr.class).isEmpty())
            .anyMatch(r -> r.getExpression().filter(e -> e.isNullLiteralExpr()).isPresent());
        if (dereferenced && canReturnNull) {
          add(path,call,"NULL_CONTRACT","Possible dereference of a nullable result",Severity.HIGH,Category.RUNTIME_ERROR,
              "The resolved method " + method.getNameAsString() + " contains an explicit null return; the caller immediately dereferences its result.",
              "When the null-returning path is reached this expression can throw NullPointerException.", "Check the returned value or strengthen the method's return contract.",List.of(link.to()),false);
        }
        if (!method.getThrownExceptions().isEmpty() && call.findAncestor(TryStmt.class)
            .filter(t -> t.getTryBlock().isAncestorOf(call) && t.getCatchClauses().stream().anyMatch(c -> c.getBody().isEmpty())).isPresent()) {
          add(path,call,"SILENT_CALL_FAILURE","Declared callee exception may be swallowed",Severity.MEDIUM,Category.LOGICAL_BUG,
              "The called method declares exceptions and the surrounding try has an empty catch.",
              "An operation may fail without reaching the caller's error handling.", "Check the catch type against the declared exception and propagate or handle it.",List.of(link.to()),false);
        }
        if (repository && annotated(caller.get(),"Service") && Set.of("save","delete","saveAll","deleteAll","deleteById").contains(method.getNameAsString())) {
          call.findAncestor(MethodDeclaration.class).filter(m -> !annotated(m,"Transactional") && !annotated(caller.get(),"Transactional"))
              .ifPresent(m -> writes.computeIfAbsent(m,k -> new ArrayList<>()).add(link));
        }
      }
      writes.forEach((m,links) -> {
        if (links.size()>1) add(path,m,"WRITE_BOUNDARY","Multiple repository writes without a local transaction annotation",Severity.MEDIUM,Category.LOGICAL_BUG,
            "Several resolved repository writes occur in this service method.", "A failure between writes may leave a partial update if no outer transaction exists.",
            "Verify the caller's transaction or define an appropriate transaction boundary.",links.stream().map(ProjectIndex.Link::to).distinct().toList(),false);
      });
    }
    return List.copyOf(issues.values());
  }

  private boolean annotated(NodeWithAnnotations<?> n,String... names) {
    return n.getAnnotations().stream().anyMatch(a -> Arrays.asList(names).contains(a.getName().getIdentifier()));
  }

  /** Tarjan strongly connected components over resolved inter-file references. */
  private void cycles() {
    Map<String,Integer> order = new HashMap<>(), low = new HashMap<>();
    Deque<String> stack = new ArrayDeque<>(); Set<String> active = new HashSet<>();
    for (String path : index.sources.keySet()) if (!order.containsKey(path)) visit(path,order,low,stack,active);
  }
  private void visit(String path, Map<String,Integer> order, Map<String,Integer> low, Deque<String> stack, Set<String> active) {
    order.put(path,order.size()); low.put(path,order.get(path)); stack.push(path); active.add(path);
    for (var link : index.edges.getOrDefault(path,List.of())) {
      String next = link.to();
      if (!order.containsKey(next)) {
        visit(next,order,low,stack,active);
        low.put(path,Math.min(low.get(path),low.get(next)));
      } else if (active.contains(next)) low.put(path,Math.min(low.get(path),order.get(next)));
    }
    if (!low.get(path).equals(order.get(path))) return;
    Set<String> component = new LinkedHashSet<>();
    String member;
    do { member=stack.pop(); active.remove(member); component.add(member); } while (!member.equals(path));
    if (component.size()<2) return;
    component.stream().filter(selected::contains).sorted().findFirst().ifPresent(owner -> {
      var edge = index.edges.get(owner).stream().filter(e -> component.contains(e.to())).findFirst().orElseThrow();
      add(owner,edge.usage(),"DEPENDENCY_CYCLE","Circular source dependency",Severity.MEDIUM,Category.MAINTAINABILITY,
          "Resolved type or method references form a strongly connected group of " + component.size() + " files.",
          "Changes to these types can require coordinated changes throughout the cycle.", "Review the references and consider extracting a shared interface.",
          component.stream().filter(p -> !p.equals(owner)).sorted().toList(),true);
    });
  }

  private void duplicates() {
    record Body(String path, MethodDeclaration method) {}
    Map<String,List<Body>> groups = new HashMap<>();
    index.parsed.forEach((path, parse) -> {
      if (!parse.success()) return;
      for (var m : parse.unit().findAll(MethodDeclaration.class)) {
        m.getBody().filter(b -> b.getStatements().size()>=4).ifPresent(body ->
          groups.computeIfAbsent(body.toString(), k -> new ArrayList<>()).add(new Body(path,m)));
      }
    });
    for (var group : groups.values()) {
      var paths=group.stream().map(Body::path).distinct().toList();
      if (paths.size()<2) continue;
      group.stream().filter(b -> selected.contains(b.path())).findFirst().ifPresent(b ->
          add(b.path(),b.method(),"DUPLICATE_BODY","Identical method bodies in different files",Severity.LOW,Category.MAINTAINABILITY,
              "Parsed method bodies have the same statements.", "Independent edits may cause these implementations to diverge.",
              "Consider sharing the implementation if these methods serve the same purpose.",paths.stream().filter(p -> !p.equals(b.path())).toList(),true));
    }
  }
  private void add(String path,Node node,String rule,String title,Severity severity,Category category,String reason,String impact,String advice,List<String> related,boolean definite) {
    int line=ProjectIndex.line(node);
    String key=path+"|"+line+"|"+rule+"|"+String.join(",",related);
    if (issues.containsKey(key)) return;
    Finding f=new Finding();
    f.id="X-"+(issues.size()+1); f.fileName=path; f.ruleId=rule; f.title=title; f.source=FindingSource.CROSS_FILE;
    f.analyzer="Cross-file analysis"; f.severity=severity; f.category=category; f.evidenceStrength=definite? EvidenceStrength.STRONG:EvidenceStrength.MODERATE;
    f.description=reason; f.rootCause=reason; f.potentialImpact=impact; f.recommendation=advice; f.evidence=reason+" See "+String.join(", ",related)+".";
    f.startLine=line; f.endLine=line; f.originalCode=index.sources.get(path).lines().skip(line-1L).findFirst().orElse("");
    f.provenance.add("ProjectIndex:"+rule);
    issues.put(key,ProjectReports.issue(path,f,index,related));
  }
}
