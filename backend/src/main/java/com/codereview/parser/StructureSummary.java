package com.codereview.parser;

import java.util.List;

/** AST-derived structural facts about a compilation unit (syntax-level only; says nothing about compilability). */
public record StructureSummary(String packageName, List<String> imports, List<TypeInfo> types, int methods, int constructors, int variables, int loops, int conditionals, int tryBlocks, int astNodes) {
  public record TypeInfo(String kind, String name, int startLine, int endLine, List<MethodInfo> methods) {}
  public record MethodInfo(String name, String returnType, List<String> parameters, int startLine, int endLine, boolean constructor) {}
}
