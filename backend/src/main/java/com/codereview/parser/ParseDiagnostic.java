package com.codereview.parser;

public record ParseDiagnostic(String message, int line, int column, String detail) {}
