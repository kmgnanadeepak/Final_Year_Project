# Presentation Scripts

**Project:** Verfes - AI-Powered Code Review Platform  
**Date:** December 8, 2026  
**Presentation Date:** December 9, 2026

---

## 30-Second Project Introduction

"Verfes is an AI-powered code analysis and translation tool that combines traditional static analysis with modern AI to help developers find bugs, improve code quality, and translate code between programming languages. It runs locally where possible, understands cross-file relationships, and provides clear, actionable feedback with explanations and suggested corrections."

---

## 1-Minute Project Explanation

"Verfes is a full-stack web application that helps developers review their code more effectively. It has four main features: AI-based code analysis using Google Gemini, traditional static analysis with tools like PMD and Checkstyle, multi-file project analysis that understands how files connect, and code translation between 10 different programming languages.

What makes it unique is its hybrid approach - it combines rule-based analysis with AI understanding, validates AI responses against actual code, and builds dependency graphs to find cross-file issues like circular dependencies. Static analysis works completely offline without any API key, while AI features provide deeper semantic understanding when needed. The application uses Spring Boot for the backend and React with TypeScript for the frontend, with Monaco Editor for code editing."

---

## 5-Minute Complete Presentation Script

### Introduction (30 seconds)

"Good morning/afternoon. I'm here to present my final-year project: Verfes, an AI-Powered Multi-File Code Analysis and Cross-Language Code Transformation platform."

### Problem Statement (45 seconds)

"Developers face several challenges when writing code. Manual code review is time-consuming and error-prone. Traditional static analysis tools like PMD and Checkstyle are great for style and simple bugs, but they can't understand complex logic or provide contextual explanations. Most tools analyze files in isolation, missing cross-file issues. And converting code between languages is difficult and error-prone."

### Proposed Solution (45 seconds)

"Verfes addresses these challenges with a hybrid approach. It combines traditional static analysis tools (PMD, Checkstyle, and JavaParser) with AI-powered analysis using Google Gemini. It analyzes entire projects, not just individual files, by building dependency graphs and understanding cross-file relationships. It also provides code translation between 10 programming languages using AI."

### System Architecture (1 minute)

"The system follows a client-server architecture. The backend is built with Spring Boot (Java 21) and the frontend with React and TypeScript. The backend has three main layers: controllers handle HTTP requests, services contain business logic, and analyzers perform code analysis.

For static analysis, we use PMD for rule-based bug detection, Checkstyle for style checking, and JavaParser for AST-based custom rules. For AI analysis, we use Spring AI to communicate with Google Gemini's OpenAI-compatible API. The frontend uses Monaco Editor for code editing and React Query for state management."

### Core Features (1 minute)

"Verfes has four core features:

First, LLM-based code analysis uses AI to find logical bugs, security issues, and performance problems that traditional tools miss. It provides explanations, root causes, and suggested corrections.

Second, static tool-based analysis uses PMD, Checkstyle, and JavaParser to find coding standard violations, common bug patterns, and style issues. This works completely offline without any API key.

Third, multi-file and repository analysis builds a symbol table and dependency graph to detect cross-file issues like circular dependencies, duplicate code, and layer violations. It supports uploading ZIP files or importing directly from GitHub.

Fourth, programming language conversion translates code between 10 languages (Java, Python, JavaScript, TypeScript, C, C++, C#, Go, Kotlin, and Rust) while preserving logic and maintaining identifier consistency across files."

### Methodology and Algorithms (30 seconds)

"The project implements several key algorithms: AST traversal for custom rule detection, rule-based pattern matching via PMD and Checkstyle, Jaccard similarity for finding deduplication, Tarjan's algorithm for cycle detection, and BFS for context extraction from dependency graphs. We use structured prompt engineering for AI interaction and validate all AI responses against the actual source code to prevent hallucinations."

### Advantages (30 seconds)

"Key advantages include: the hybrid approach combining static and AI analysis for better accuracy, cross-file understanding for more comprehensive analysis, local execution for privacy and speed, clear explanations with suggested corrections, and support for 90 language translation pairs."

### Limitations (30 seconds)

"Current limitations include: static analysis is Java-only, no code execution or verification, translation correctness is not guaranteed, AI features require an API key, and there's no database or user authentication. These are design trade-offs for simplicity and educational focus."

### Future Scope (30 seconds)

"Future improvements could include: adding support for more programming languages in static analysis, implementing a database for better persistence, adding user authentication and collaboration features, developing IDE integrations, and enhancing the AI with retrieval-augmented generation for better context."

### Conclusion (15 seconds)

"In conclusion, Verfes demonstrates how hybrid analysis combining traditional tools with AI can provide more comprehensive code review than either approach alone. Thank you for your attention. I'm happy to answer any questions."

---

## 10-Minute Detailed Technical Presentation Script

### Introduction (45 seconds)

"Good morning/afternoon, evaluators. My name is [Your Name] and I'm here to present my final-year engineering project titled 'AI-Powered Multi-File Code Analysis and Cross-Language Code Transformation Using Large Language Models,' which I've named Verfes."

### Problem Statement (1 minute)

"Let me start with the problem this project addresses. In software development, code review is essential but time-consuming. Senior developers spend hours reviewing code, and mistakes can be missed. Traditional static analysis tools like PMD and Checkstyle are excellent for detecting style violations and simple bug patterns, but they have significant limitations: they follow predefined rules without understanding code semantics, they analyze files in isolation missing cross-file issues, and they cannot provide contextual explanations or suggested corrections.

On the other hand, directly using AI chatbots like ChatGPT for code review has its own problems: no structured output, no cross-file understanding, no persistence, and privacy concerns about sending code to external services. Additionally, migrating code between programming languages is a common but error-prone task that lacks good tooling."

### Existing System and Limitations (1 minute)

"Existing solutions fall into two categories. Traditional tools like SonarQube provide excellent static analysis but are primarily rule-based, lack semantic understanding, and are often expensive. AI-based tools like GitHub Copilot provide intelligent suggestions but are primarily autocomplete-focused rather than comprehensive review, and they don't provide the structured analysis and reporting needed for code review workflows.

The key limitations are: no hybrid approach combining rule-based and semantic analysis, limited cross-file understanding, no structured reporting for review workflows, and translation tools that don't preserve project-level relationships."

### Proposed System (1 minute)

"Verfes addresses these limitations with a hybrid architecture that combines the strengths of both approaches. The system provides four core features:

1. AI-based code analysis using Google Gemini for semantic understanding
2. Static tool-based analysis using PMD, Checkstyle, and JavaParser for rule-based detection
3. Multi-file and repository analysis with cross-file dependency graphs
4. Cross-language code translation with identifier mapping

The key innovation is the hybrid analysis mode where static analysis runs first, findings are provided as context to the AI, and results are merged and deduplicated. This gives us the determinism of rule-based analysis with the semantic understanding of AI."

### System Architecture (2 minutes)

"Let me explain the technical architecture. The system uses a client-server architecture. The backend is built with Spring Boot 3.4.5 using Java 21, and the frontend is built with React 18 and TypeScript.

The backend is organized into clear layers:
- Controllers handle HTTP requests and return JSON responses
- Services contain business logic and orchestrate workflows
- Analyzers implement the StaticAnalyzer interface for extensibility
- Repositories manage data storage (in-memory for performance, with file-based persistence for reviews)

For AI integration, we use Spring AI version 1.0.0 with the OpenAI client library. Interestingly, we use Spring AI's OpenAI client to communicate with Google Gemini's OpenAI-compatible API endpoint. This is a common pattern as Gemini provides an OpenAI-compatible interface.

The frontend uses React Query for server state management, Context API for app settings, and a custom external store pattern for workspace management. Monaco Editor provides the code editing experience with custom theming and issue highlighting.

All communication between frontend and backend is via REST APIs over HTTP. The frontend dev server proxies API requests to the backend to avoid CORS issues."

### Technology Stack (1 minute)

"The technology stack includes:

**Backend:**
- Java 21 with Spring Boot 3.4.5
- Spring AI 1.0.0 for AI integration
- PMD 7.7.0 for rule-based analysis
- Checkstyle 10.21.0 for style checking
- JavaParser 3.26.2 for AST-based custom rules
- OpenPDF 2.0.3 for PDF report generation

**Frontend:**
- React 18 with TypeScript
- Vite 5.4.10 for build tooling
- Monaco Editor 0.58.0 for code editing
- TanStack React Query 5.59.0 for state management
- Radix UI for accessible components
- Tailwind CSS 3.4.14 for styling

**Key point:** Static analysis works completely offline without any API key. AI features require a Gemini API key for the external service."

### Detailed Feature Explanation (2 minutes)

"Let me explain each feature in more detail.

**AI-based code analysis:** When a user submits code in AI-only or hybrid mode, the system first parses the code with JavaParser to build an Abstract Syntax Tree. It then extracts relevant context using a breadth-first search on the call graph. Before sending to AI, we apply best-effort secret redaction using pattern matching. We construct structured prompts with clear instructions and send them to Gemini. The AI returns JSON findings which we validate against the actual source code - checking line numbers, code snippets, and required fields. Invalid findings are rejected. The AI can detect logical bugs, security vulnerabilities, performance issues, and provide explanations and suggested corrections.

**Static tool-based analysis:** PMD runs a curated rule set focusing on error-prone code, best practices, performance, and security. Checkstyle checks coding conventions, naming, and style. Our custom AST analyzer uses JavaParser to detect specific patterns like division by zero, string comparison with ==, loop bound issues, hardcoded secrets, SQL injection via concatenation, and unused variables. All three analyzers run in parallel with timeout protection.

**Multi-file analysis:** For project analysis, we build a ProjectIndex that parses all Java files and uses JavaParser's symbol resolution to create a symbol table. We track type ownership, method calls, and build a call graph. CrossFileRules then runs Tarjan's strongly connected components algorithm to detect circular dependencies, identifies duplicate method bodies, and checks for architectural violations like layer bypasses and entity exposure. We use an LRU cache to store file analysis results and can analyze individual files, selected files, or the entire project.

**Code translation:** The translation engine supports 90 language pairs among 10 languages. For each file, we redact secrets, build input JSON with the source code, identifier map from previous files, and related module declarations. We send this to Gemini with a translation-specific prompt. The AI returns translated code along with metadata about changes, dependencies, unsupported constructs, behavioral differences, and warnings. We validate the response structure and propagate identifier mappings across files to maintain consistency."

### Algorithms and Methodology (1 minute)

"The project implements several key algorithms:

For static analysis, we use AST traversal and pattern matching for custom rules, rule-based pattern matching via PMD and Checkstyle, and regex-based secret detection. For data processing, we use SHA-256 hashing for deduplication, Jaccard similarity for finding deduplication, and recursive directory traversal for file processing.

For cross-file analysis, we use breadth-first search on the call graph for context extraction, and Tarjan's strongly connected components algorithm for cycle detection. For AI integration, we use structured prompt engineering with nonce-based injection protection, JSON parsing and validation, and exponential backoff retry for transient failures.

Important to note: The project does NOT implement machine learning training. It uses a pretrained LLM (Gemini) via API. The innovation is in how we integrate, validate, and combine AI results with traditional analysis."

### Advantages (30 seconds)

"Key advantages: The hybrid approach provides more comprehensive coverage than either approach alone. Cross-file understanding detects issues that single-file analysis misses. Local execution of static analysis ensures privacy and speed. Structured validation prevents AI hallucinations. The system provides clear explanations and suggested corrections. Translation supports 90 language pairs with identifier mapping."

### Limitations (30 seconds)

"Current limitations: Static analysis is Java-only due to tool limitations. No code execution or verification means we can't detect runtime errors. Translation correctness is not guaranteed - users must manually test. AI features require an API key and consume quota. No database means limited persistence. No user authentication means single-user only. These are design trade-offs prioritizing simplicity and educational value."

### Future Scope (30 seconds)

"Future improvements could include: Adding support for more languages in static analysis. Implementing a database for better querying and persistence. Adding user authentication and collaboration features. Developing IDE integrations (VS Code, IntelliJ). Enhancing AI with retrieval-augmented generation for better context. Adding semantic equivalence verification for translated code."

### Conclusion (15 seconds)

"In conclusion, Verfes demonstrates how hybrid analysis combining traditional static tools with AI can provide more comprehensive code review. The project successfully integrates multiple analysis techniques, validates AI responses, and provides practical features for developers. Thank you for your attention. I'm now ready to answer your questions."

---

## Live Demonstration Plan

### Demonstration Order

1. **Static Analysis Only (5 minutes)**
   - Purpose: Show that it works without API key
   - Sample: Java code with obvious issues
   - Mode: Static Only
   - Expected: PMD, Checkstyle, AST findings

2. **AI Analysis (5 minutes)**
   - Purpose: Show AI capabilities (if API key available)
   - Sample: Java code with logical bug
   - Mode: AI Only
   - Expected: AI findings with explanations
   - **Backup:** If no API key, explain limitation and skip

3. **Hybrid Analysis (5 minutes)**
   - Purpose: Show combined approach
   - Sample: Java code with both static and logical issues
   - Mode: Hybrid
   - Expected: Merged findings from both sources
   - **Backup:** If no API key, explain limitation and skip

4. **Multi-File Analysis (5 minutes)**
   - Purpose: Show cross-file understanding
   - Sample: Two-file circular dependency sample
   - Mode: Static Only or Hybrid
   - Expected: Cross-file cycle detected

5. **Translation (5 minutes)**
   - Purpose: Show language conversion
   - Sample: Simple Java class
   - Target: Python
   - Expected: Translated code with metadata
   - **Backup:** If no API key, explain limitation and skip

### Sample Programs

**For Static Analysis:**
```java
public class Example {
    public static void main(String[] args) {
        String s1 = "hello";
        String s2 = "hello";
        if (s1 == s2) {  // String comparison with ==
            System.out.println("Equal");
        }
        int x = 5 / 0;  // Division by zero
        int unused = 10;  // Unused variable
    }
}
```

**For AI Analysis:**
```java
public class LoginService {
    public boolean login(String username, String password) {
        // SQL injection vulnerability
        String query = "SELECT * FROM users WHERE username='" + username + 
                      "' AND password='" + password + "'";
        // Execute query...
        return true;
    }
}
```

**For Circular Dependency:**
- Use provided two-file sample from project

**For Translation:**
- Simple Calculator class with add method

### Backup Demonstration Plan

**If AI provider returns HTTP 429 or 503:**

1. **Focus on Static Analysis** (always works)
   - Demonstrate PMD, Checkstyle, AST findings
   - Show cross-file cycle detection
   - Explain that AI requires API key

2. **Explain AI Integration**
   - Show architecture diagram
   - Explain how AI would work if key available
   - Show verification report screenshots
   - Explain HTTP 429/503 errors

3. **Demonstrate Translation UI**
   - Show language selection
   - Show sample code
   - Explain how it would work with AI
   - Skip actual translation

4. **Q&A Focus**
   - Be prepared to explain why AI not working
   - Have VERIFICATION_REPORT.md ready
   - Explain that AI worked during verification with temporary key

### Important Notes for Demonstration

1. **Start with Static Only** - Always works, no dependencies
2. **Check AI availability** - Visit /api/v1/system/capabilities first
3. **Have samples ready** - Pre-load sample files
4. **Know the limits** - Be ready to explain why something doesn't work
5. **Be honest** - Don't claim AI works if it doesn't
6. **Focus on what works** - Static analysis is robust and impressive
7. **Have documentation ready** - Refer to verification report if needed

---

## Key Points to Emphasize

### During Presentation

1. **Hybrid Approach** - This is the key innovation
2. **Cross-File Understanding** - Not just single-file analysis
3. **Validation** - AI responses validated against source code
4. **Local Execution** - Static analysis works offline
5. **Clear Trade-offs** - Honest about limitations
6. **Educational Value** - Learned about static analysis, AI integration, Spring Boot, React

### What to Avoid

1. **Don't claim AI works** if it doesn't have an API key
2. **Don't claim translated code is correct** - it's not verified
3. **Don't claim it supports all languages** for static analysis (Java only)
4. **Don't claim it executes code** - it does not
5. **Don't claim it has a database** - it uses in-memory storage
6. **Don't claim it trains ML models** - it uses a pretrained LLM

### If Asked About AI Not Working

**Response:**
"AI features require a Gemini API key. During the verification phase, a temporary key was used and AI analysis worked successfully as documented in the verification report. For this demonstration, we're focusing on static analysis which works completely offline and demonstrates the core architecture. The AI integration is fully implemented and would work with a valid API key."

### If Asked About Translation Without AI

**Response:**
"Translation requires AI to understand code semantics and generate idiomatic target code. Without an API key, translation is not available. However, the translation UI and workflow are fully implemented, and the verification report shows successful translations were performed during testing with a temporary API key."

---

## Tips for Success

1. **Practice the demo** - Run through it multiple times
2. **Know your samples** - Understand what each sample should show
3. **Have screenshots ready** - In case of failures
4. **Be confident** - You know the system better than anyone
5. **Be honest** - Admit limitations, explain trade-offs
6. **Focus on what you built** - Not what you didn't
7. **Show enthusiasm** - This is your project, be proud of it
8. **Answer questions directly** - If you don't know, say so
9. **Reference documentation** - Point to docs if needed
10. **Stay calm** - If something fails, have a backup plan

---

## Summary

You have multiple script options:
- **30-second** - Quick introduction
- **1-minute** - Concise overview
- **5-minute** - Complete presentation
- **10-minute** - Detailed technical presentation

Choose based on your time allocation. The 5-minute script is most appropriate for a typical final-year project presentation.

**Remember:** Focus on what works (static analysis), be honest about what doesn't (AI without key), and emphasize the hybrid architecture as your key innovation.
