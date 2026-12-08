# Project Overview

**Project Name:** Verfes  
**Full Title:** AI-Powered Multi-File Code Analysis and Cross-Language Code Transformation Using Large Language Models  
**Version:** 1.0.0  
**Date:** December 8, 2026

---

## Part 1: What Exactly Is This Project?

### Simple Explanation

Verfes is a **developer tool** that helps programmers find bugs and improve their code quality. Think of it as an automated code reviewer that can:

1. **Check your code for problems** - Like having a senior developer review your work
2. **Understand multiple files together** - Not just one file at a time, but how files connect
3. **Translate code between languages** - Convert Java code to Python, JavaScript to Go, etc.
4. **Use AI intelligence** - Combine traditional analysis tools with modern AI for smarter reviews

### Technical Explanation

Verfes is a **full-stack web application** built with:

- **Backend:** Spring Boot (Java 21) with static analysis tools (PMD, Checkstyle, JavaParser) and AI integration (Google Gemini via Spring AI)
- **Frontend:** React with TypeScript, Monaco Editor for code editing, and Tailwind CSS for styling
- **Architecture:** Client-server architecture where the frontend runs in the browser and communicates with a local Spring Boot backend

The application provides four core features:
1. **LLM-based code analysis** - AI-powered code review
2. **Static tool-based code analysis** - Traditional rule-based analysis
3. **Multi-file and repository analysis** - Project-level understanding
4. **Programming language conversion** - Cross-language translation

---

## Part 2: What Real-World Problem Does It Solve?

### The Problem

Developers face several challenges when writing code:

1. **Manual code review is time-consuming** - Senior developers spend hours reviewing code, and mistakes can be missed
2. **Static analysis tools have limitations** - Traditional tools like PMD and Checkstyle are great for style and simple bugs, but they can't understand complex logic or provide contextual explanations
3. **Cross-file issues are hard to detect** - Many bugs involve interactions between multiple files, but most tools analyze files in isolation
4. **Language migration is difficult** - Converting code from one programming language to another is error-prone and time-consuming
5. **AI tools can be expensive** - Commercial AI code review tools often require subscriptions and send code to cloud services with unclear privacy policies

### How Verfes Solves These Problems

1. **Automated code review** - Combines multiple analysis tools to find bugs quickly, reducing manual review effort
2. **Hybrid analysis** - Merges rule-based static analysis with AI understanding for more comprehensive coverage
3. **Cross-file analysis** - Builds a symbol table and dependency graph to understand relationships between files
4. **AI-powered translation** - Uses LLMs to translate code between languages while preserving logic
5. **Local execution** - Static analysis runs locally; AI analysis sends only necessary context to external provider with clear consent

---

## Part 3: What Is the Primary Objective?

### Primary Objective

To provide a **comprehensive, accessible code analysis and translation platform** that:

- **Combines multiple analysis techniques** (static analysis + AI) for better bug detection
- **Understands project structure** (not just individual files) for more accurate analysis
- **Supports multiple languages** for code translation
- **Runs locally** where possible for privacy and speed
- **Provides clear, actionable feedback** with explanations and suggested corrections

### Secondary Objectives

- Serve as an **educational tool** for understanding static analysis and AI integration
- Demonstrate **practical AI engineering** in a real-world application
- Provide a **research platform** for evaluating different analysis modes

---

## Part 4: Who Are Its Intended Users?

### Primary Users

1. **Students and Learners**
   - Learning programming best practices
   - Understanding common code patterns and anti-patterns
   - Practicing code review skills

2. **Developers**
   - Reviewing their own code before committing
   - Learning about code quality issues
   - Understanding code from other projects

3. **Educators**
   - Teaching code review concepts
   - Demonstrating static analysis tools
   - Evaluating student code submissions

### Secondary Users

1. **Researchers**
   - Evaluating AI vs. static analysis effectiveness
   - Studying code translation techniques
   - Comparing different analysis modes

2. **Open Source Contributors**
   - Reviewing pull requests
   - Understanding codebases
   - Migrating projects between languages

---

## Part 5: What Are Its Four Core Features?

### Feature 1: LLM-Based Code Analysis

**What it does:** Uses Google Gemini (an LLM) to analyze code and find issues that traditional tools might miss.

**How it works:**
- Sends source code (with context) to the AI
- AI analyzes the code for logical bugs, security issues, performance problems, etc.
- Returns findings with explanations, root causes, and suggested corrections

**What it detects:**
- Logical errors (bugs in the logic)
- Security vulnerabilities
- Performance issues
- Code quality problems
- Runtime risks
- Incorrect programming practices

**Requirement:** Requires a valid Gemini API key

---

### Feature 2: Static Tool-Based Code Analysis

**What it does:** Uses traditional static analysis tools to find code issues without AI.

**How it works:**
- **PMD** - Runs rule-based checks for common Java problems
- **Checkstyle** - Checks coding style and conventions
- **JavaParser (AST Analyzer)** - Analyzes the abstract syntax tree for specific patterns

**What it detects:**
- Syntax errors
- Coding standard violations
- Common bug patterns (e.g., division by zero, string comparison with ==)
- Unused variables
- Hardcoded secrets
- SQL injection risks

**Requirement:** Works completely offline, no API key needed

---

### Feature 3: Multi-File and Repository Analysis

**What it does:** Analyzes entire projects, not just individual files, to understand cross-file relationships.

**How it works:**
- Upload multiple files, a ZIP archive, or import a GitHub repository
- Builds a symbol table and dependency graph
- Runs cross-file analysis rules
- Caches results for efficiency

**What it detects:**
- Dependency cycles (circular dependencies between classes)
- Duplicate code across files
- Layer violations (e.g., controller calling repository directly)
- Call arity mismatches
- Null contract violations
- Spring-specific issues

**Modes:**
- Analyze individual files
- Analyze selected files
- Analyze entire project

**Requirement:** Static analysis works offline; AI analysis requires API key

---

### Feature 4: Programming Language Conversion

**What it does:** Translates source code from one programming language to another using AI.

**How it works:**
- Select source language and target language
- Upload source files
- AI translates code while preserving logic
- Returns translated code with:
  - Changes made
  - Dependencies needed
  - Unsupported constructs
  - Behavioral differences
  - Warnings and limitations

**Supported Languages:** Java, Python, JavaScript, TypeScript, C, C++, C#, Go, Kotlin, Rust (90 translation pairs)

**Requirement:** Requires a valid Gemini API key

---

## Part 6: How Is It Different From Traditional Code Review Tools?

### Traditional Tools (e.g., SonarQube, PMD, Checkstyle)

**Characteristics:**
- Rule-based: Follow predefined rules
- Pattern matching: Detect specific code patterns
- No understanding: Cannot explain "why" something is wrong
- Limited context: Usually analyze files in isolation
- False positives: Many findings that aren't actual problems
- Style-focused: Often focus on coding style rather than logic

### Verfes

**Characteristics:**
- Hybrid approach: Combines rule-based analysis with AI understanding
- Explanatory: Provides explanations, root causes, and context
- Cross-file: Understands relationships between files
- Translation: Can convert code between languages
- Flexible: Multiple analysis modes (Static Only, AI Only, Hybrid)
- Local: Static analysis runs completely offline

**Key Differences:**
1. **AI Integration** - Verfes uses LLMs to understand code semantics, not just patterns
2. **Cross-File Analysis** - Builds dependency graphs to find inter-file issues
3. **Translation** - Can convert code between languages
4. **Multiple Modes** - Can use static analysis alone, AI alone, or both together
5. **Educational Focus** - Designed to help users learn, not just enforce rules

---

## Part 7: How Is It Different From Directly Asking ChatGPT or Gemini?

### Direct LLM Interaction (ChatGPT, Gemini Chat)

**Limitations:**
- No context: You have to manually copy-paste code
- No structure: Free-form conversation, not structured analysis
- No persistence: Results are lost once the chat ends
- No cross-file: Hard to analyze multiple files together
- No validation: No guarantee of structured output
- No integration: Not integrated with your development workflow
- Privacy: Code sent to external service without clear controls

### Verfes

**Advantages:**
- **Structured analysis:** Provides structured, machine-readable findings
- **Cross-file understanding:** Analyzes projects with dependency graphs
- **Validation:** Validates AI responses against source code
- **Hybrid approach:** Combines AI with static analysis for better accuracy
- **Persistence:** Saves review history locally
- **Integration:** Monaco editor integration with issue highlighting
- **Workflow:** Designed for code review workflow, not conversation
- **Consent:** Explicit consent required before sending code to AI
- **Redaction:** Best-effort secret redaction before sending to AI
- **Local execution:** Static analysis runs completely offline

**Key Differences:**
1. **Workflow Integration** - Verfes is a tool, not a chat interface
2. **Structure** - Provides structured findings, not free-form text
3. **Validation** - Validates AI responses against actual code
4. **Hybrid** - Combines AI with traditional tools
5. **Context** - Understands project structure and dependencies
6. **Privacy** - Clear consent and redaction before external AI calls

---

## Part 8: What Are the Actual Innovative Aspects?

### Innovation 1: Hybrid Analysis Architecture

**What it is:** Combining rule-based static analysis with AI understanding in a single workflow.

**Why it's innovative:**
- Most tools are either static analysis OR AI, not both
- Verfes merges findings from both sources
- Deduplicates overlapping findings
- Provides provenance (which tool found which issue)

**Implementation:**
- Static analysis runs first (PMD, Checkstyle, JavaParser)
- AI analysis receives static findings as context
- FindingMerger combines and deduplicates results
- User can see which tool found each issue

---

### Innovation 2: Cross-File Dependency Analysis

**What it is:** Building a symbol table and dependency graph to understand relationships between files.

**Why it's innovative:**
- Most static analysis tools analyze files in isolation
- Verfes uses JavaParser's symbol resolution to understand cross-file references
- Detects issues that only appear when considering multiple files together

**Implementation:**
- ProjectIndex builds a symbol table from all Java files
- Uses JavaSymbolSolver with MemoryTypeSolver for project types
- Tracks type ownership, method calls, field references
- CrossFileRules runs analysis on the dependency graph

**What it detects:**
- Circular dependencies (cycles)
- Duplicate method bodies
- Layer violations
- Null contract violations
- Spring-specific architectural issues

---

### Innovation 3: Structured AI Response Validation

**What it is:** Validating AI responses against the actual source code to prevent hallucinations.

**Why it's innovative:**
- LLMs can hallucinate (make things up)
- Verfes validates every AI finding against the source
- Rejects findings that don't match actual code
- Never fabricates data

**Implementation:**
- AiResponseValidator parses AI JSON response
- Validates line numbers against actual source
- Validates code snippets match actual code
- Rejects invalid items rather than guessing

---

### Innovation 4: Project-Level Context for AI

**What it is:** Providing relevant project context to the AI to improve analysis quality.

**Why it's innovative:**
- Most AI code analysis sends single files without context
- Verfes includes related declarations, method signatures, and structural information
- Uses AST-aware context selection with size limits

**Implementation:**
- ContextExtractor builds context bundles
- Includes related declarations from ProjectIndex
- Follows call graph breadth-first to include relevant context
- Chunks large files to stay within token limits

---

### Innovation 5: Multi-Language Translation with Identifier Mapping

**What it is:** Translating code between languages while preserving module-level identifier relationships.

**Why it's innovative:**
- Most translation tools translate files independently
- Verfes builds a project-wide identifier map
- Passes identifier mappings between files to maintain consistency

**Implementation:**
- TranslationEngine builds identifier map from completed files
- Passes identifierMap to subsequent file translations
- Includes related module declarations as context
- Validates identifier map format in response

---

## Part 9: What Are Its Current Limitations?

### Technical Limitations

1. **Java-Only for Static Analysis**
   - PMD, Checkstyle, and JavaParser only support Java
   - AI analysis can theoretically handle any language, but the application is optimized for Java
   - Translation supports 10 languages, but static analysis is Java-specific

2. **No Code Execution**
   - The application does NOT compile or execute submitted code
   - Cannot detect runtime errors that only occur during execution
   - Cannot verify translated code actually works

3. **No Semantic Equivalence Verification**
   - Translated code is not compiled or executed
   - Behavioral equivalence is not verified
   - Users must manually test translated code

4. **Limited Cross-File Resolution**
   - Cross-file analysis is limited by available source code
   - External library dependencies may remain unresolved
   - Runtime Spring wiring and reflection require manual review

5. **Token Limits**
   - AI context is limited by token budget (14,000 chars for full source, 24,000 for context)
   - Large files are chunked, which may lose some context
   - Very large projects may not fit within limits

6. **No Persistence for Workspaces**
   - Project workspaces and translation jobs are temporary (in-memory)
   - Only single-file review history persists across restarts
   - Users must download work before closing the browser

---

### AI-Specific Limitations

1. **API Key Required**
   - AI features require a valid Gemini API key
   - No free tier is guaranteed by the application
   - Rate limits (HTTP 429) can block usage

2. **External Data Transmission**
   - Source code is sent to external AI provider (with consent)
   - Despite best-effort redaction, some secrets might slip through
   - Privacy concerns for sensitive codebases

3. **AI Hallucinations**
   - LLMs can generate incorrect findings
   - Validation helps but doesn't eliminate all hallucinations
   - Users must review AI findings critically

4. **Cost**
   - Gemini API usage consumes quota
   - Cost depends on the user's API key plan
   - No built-in cost tracking or limits

---

### Usability Limitations

1. **No Database**
   - Uses in-memory storage for most data
   - No persistent database for reviews (except local JSON files)
   - Limited search and filtering capabilities

2. **No User Authentication**
   - No multi-user support
   - No access control
   - All users share the same local instance

3. **No Collaboration Features**
   - No sharing of reviews
   - No comments or discussions on findings
   - No review assignment workflow

4. **Limited IDE Integration**
   - Standalone web application
   - No VS Code extension
   - No IntelliJ plugin

---

### Known Defects

From the verification report:
- Previously fixed: Sample selector encoding issue
- Previously fixed: Saved-report highlight timing issue
- HTTP 503 and HTTP 404 errors with some Gemini models
- Some translation pairs not runtime-verified (only tested with mock provider)

---

## Part 10: Summary for Presentation

### 30-Second Introduction

"Verfes is an AI-powered code analysis and translation tool that combines traditional static analysis with modern AI to help developers find bugs, improve code quality, and translate code between programming languages. It runs locally, understands cross-file relationships, and provides clear, actionable feedback."

### 1-Minute Explanation

"Verfes is a full-stack web application that helps developers review their code more effectively. It has four main features: AI-based code analysis using Google Gemini, traditional static analysis with tools like PMD and Checkstyle, multi-file project analysis that understands how files connect, and code translation between 10 different programming languages. What makes it unique is its hybrid approach - it combines rule-based analysis with AI understanding, validates AI responses against actual code, and builds dependency graphs to find cross-file issues. Static analysis works completely offline without any API key, while AI features provide deeper semantic understanding when needed."

### Key Points for Evaluators

1. **Real-World Problem:** Addresses the time-consuming nature of manual code review and limitations of traditional tools
2. **Innovation:** Hybrid analysis combining static tools with AI, cross-file dependency analysis, structured AI response validation
3. **Practical Value:** Works offline for static analysis, provides clear explanations, supports translation
4. **Technical Depth:** Uses Spring Boot, React, multiple static analysis tools, AI integration via Spring AI
5. **Educational Value:** Helps students learn code review, static analysis, and AI engineering

### What to Claim During Presentation

✅ **Safe to Claim:**
- Uses Google Gemini for AI analysis
- Combines PMD, Checkstyle, and JavaParser for static analysis
- Implements cross-file dependency analysis with symbol resolution
- Validates AI responses against source code
- Translates code between 10 programming languages
- Static analysis works completely offline
- Uses Spring Boot backend with React frontend
- Implements hybrid analysis mode merging static and AI findings

⚠️ **Claim with Qualification:**
- AI features require a Gemini API key (currently not configured)
- Translation preserves logic but is not verified (manual testing required)
- Cross-file analysis is limited by available source code

❌ **Do NOT Claim:**
- AI features are currently working (they require an API key)
- Translated code is guaranteed to be correct (not verified)
- All programming languages are supported for static analysis (Java only)
- The application executes or compiles code (it does not)
- The application has a database (it uses in-memory storage)
