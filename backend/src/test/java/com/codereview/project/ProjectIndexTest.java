package com.codereview.project;
import com.codereview.TestSupport;
import com.codereview.parser.JavaParserService;
import com.codereview.validation.SourceValidator;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProjectIndexTest {
  @Test void distinguishesResolvedCyclesNullableCallsAndWrongArity() {
    var sources=Map.of("api/A.java","package api; class A { B b; int run(){ b.get(1); return b.get().length(); }}",
        "api/B.java","package api; class B { A a; String get(){ return null; }}");
    var index=new ProjectIndex(sources);
    index.build(new JavaParserService(TestSupport.props()),new SourceValidator(TestSupport.props()),10000,path->{});
    var issues=new CrossFileRules(index,sources.keySet()).run();
    var rules=issues.stream().map(i->i.issue().ruleId()).toList();
    assertTrue(rules.containsAll(List.of("DEPENDENCY_CYCLE","NULL_CONTRACT","CALL_ARITY")),rules.toString());
    assertTrue(index.context("api/A.java",2000).contains("api/B.java"));
    assertTrue(issues.stream().allMatch(i->!i.relatedFiles().isEmpty()));
  }
}
