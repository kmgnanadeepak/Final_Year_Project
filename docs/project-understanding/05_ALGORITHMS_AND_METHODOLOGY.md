# Algorithms and Methodology

**Project:** Verfes - AI-Powered Code Review Platform  
**Date:** December 8, 2026

---

## Part 1: Algorithms Implemented by the Project

### Algorithm 1: Abstract Syntax Tree (AST) Traversal

**Name:** AST Traversal and Pattern Matching  
**Purpose:** Analyze code structure by traversing the Abstract Syntax Tree  
**Implementation Location:** `backend/src/main/java/com/codereview/staticanalysis/AstAnalyzer.java`

**Input:** Java source code as string  
**Processing Steps:**
1. Parse source code using JavaParser
2. Build CompilationUnit (AST root)
3. Visit specific node types:
   - BinaryExpr for binary operations
   - VariableDeclarator for variable declarations
   - MethodCallExpr for method calls
   - ForStmt/WhileStmt for loops
4. Apply pattern matching on each node type
5. Check for specific patterns (e.g., division by zero)
6. Generate Finding if pattern matches

**Output:** List of Finding objects

**Advantages:**
- Precise line number identification
- Understands code structure
- Can detect semantic patterns
- Language-specific rules

**Limitations:**
- Only works for Java
- Limited to patterns explicitly coded
- Cannot understand business logic
- Requires AST parsing (can fail on invalid code)

**Time Complexity:** O(n) where n = number of AST nodes  
**Space Complexity:** O(n) for AST storage

---

### Algorithm 2: Rule-Based Static Analysis

**Name:** Rule-Based Pattern Matching  
**Purpose:** Detect code issues using predefined rules  
**Implementation Location:** 
- PMD: `backend/src/main/java/com/codereview/staticanalysis/pmd/PmdAnalyzer.java`
- Checkstyle: `backend/src/main/java/com/codereview/staticanalysis/checkstyle/CheckstyleAnalyzer.java`

**Input:** Java source code as string  
**Processing Steps:**
1. Load rule set from XML configuration
2. Parse source code
3. Apply each rule to the AST or source
4. Check for rule violations
5. Map violations to internal Finding model
6. Assign category and severity

**Output:** List of Finding objects

**Advantages:**
- Well-established tools (PMD, Checkstyle)
- Comprehensive rule sets
- Fast execution
- Deterministic results

**Limitations:**
- Rule-based (no understanding)
- False positives possible
- Limited to predefined rules
- Language-specific

**Time Complexity:** O(n × r) where n = lines of code, r = number of rules  
**Space Complexity:** O(n) for AST

---

### Algorithm 3: Pattern Matching with Regular Expressions

**Name:** Regex-Based Secret Detection  
**Purpose:** Detect hardcoded secrets in code  
**Implementation Location:** `backend/src/main/java/com/codereview/staticanalysis/AstAnalyzer.java`

**Input:** Variable name and assigned value  
**Processing Steps:**
1. Extract variable name
2. Match against regex: `(?i).*(password|passwd|pwd|secret|api_?key|access_?key|token).*`
3. If match: check if assigned value is string literal
4. If string literal: flag as hardcoded secret

**Output:** Finding if secret detected

**Advantages:**
- Simple and fast
- Catches obvious secrets
- Easy to extend

**Limitations:**
- Regex-based (imperfect)
- False positives (legitimate variable names)
- False negatives (obfuscated names)
- Only checks string literals

**Time Complexity:** O(1) per variable  
**Space Complexity:** O(1)

---

### Algorithm 4: Hash-Based Deduplication

**Name:** SHA-256 Hash Deduplication  
**Purpose:** Prevent duplicate analysis of identical code  
**Implementation Location:** `backend/src/main/java/com/codereview/review/ReviewService.java`

**Input:** Source code string  
**Processing Steps:**
1. Calculate SHA-256 hash of source code
2. Check ReviewRepository for existing review with same hash
3. If found and still active: return existing review
4. If not found: proceed with new analysis

**Output:** Existing review ID or new review

**Advantages:**
- Prevents redundant work
- Fast lookup
- Cryptographically strong hash

**Limitations:**
- Only exact matches (semantic differences ignored)
- Hash collision possible (extremely unlikely)
- Doesn't consider context differences

**Time Complexity:** O(n) for hash calculation, O(1) for lookup  
**Space Complexity:** O(1) for hash storage

---

### Algorithm 5: Issue Normalization and Mapping

**Name:** Finding Normalization  
**Purpose:** Convert tool-specific findings to unified model  
**Implementation Location:** 
- PMD: `PmdAnalyzer.toFinding()`
- Checkstyle: `CheckstyleAnalyzer.Collector`
- AST: `AstAnalyzer` (direct creation)

**Input:** Tool-specific finding (PMD ReportEntry, Checkstyle AuditEvent, AST node)  
**Processing Steps:**
1. Extract: line number, message, rule name
2. Map category: tool category → internal Category enum
3. Map severity: tool severity → internal Severity enum
4. Assign source: tool name → FindingSource enum
5. Create unified Finding object

**Output:** Finding object

**Advantages:**
- Unified data model
- Consistent API
- Easy to merge findings

**Limitations:**
- Mapping may lose information
- Category/severity mapping subjective
- Tool-specific details lost

**Time Complexity:** O(1) per finding  
**Space Complexity:** O(1)

---

### Algorithm 6: Jaccard Similarity for Deduplication

**Name:** Jaccard Similarity Coefficient  
**Purpose:** Detect duplicate findings from different tools  
**Implementation Location:** `backend/src/main/java/com/codereview/review/FindingMerger.java`

**Input:** Two Finding objects  
**Processing Steps:**
1. Extract descriptions from both findings
2. Tokenize descriptions into word sets
3. Calculate Jaccard similarity:
   ```
   J(A,B) = |A ∩ B| / |A ∪ B|
   ```
4. If similarity > threshold: consider duplicate
5. Keep one finding (from static analyzer preferred)

**Output:** Boolean (is duplicate)

**Advantages:**
- Handles slight text variations
- Fuzzy matching
- Configurable threshold

**Limitations:**
- May miss semantic duplicates
- May incorrectly merge different issues
- Threshold tuning required

**Time Complexity:** O(m + n) where m,n = token counts  
**Space Complexity:** O(m + n)

---

### Algorithm 7: File Traversal and Filtering

**Name:** Recursive Directory Traversal  
**Purpose:** Process all files in a directory tree  
**Implementation Location:** `backend/src/main/java/com/codereview/workspace/WorkspaceArchive.java`

**Input:** Directory path or ZIP archive  
**Processing Steps:**
1. If directory: use Files.walk() for recursive traversal
2. If ZIP: iterate through ZipEntry list
3. For each entry:
   - Check path traversal attacks (../)
   - Check file type (extension)
   - Check file size (within limits)
   - Check excluded directories
4. Collect valid entries
5. Read content for text files

**Output:** List of valid file entries

**Advantages:**
- Handles nested structures
- Security checks built-in
- Efficient traversal

**Limitations:**
- Linear scan (can be slow for large trees)
- Memory usage for large archives
- No parallel processing

**Time Complexity:** O(n) where n = number of files  
**Space Complexity:** O(n) for file list

---

### Algorithm 8: Dependency Graph Traversal

**Name:** Breadth-First Search (BFS) on Call Graph  
**Purpose:** Collect related declarations for AI context  
**Implementation Location:** `backend/src/main/java/com/codereview/context/ContextExtractor.java`

**Input:** Starting method/class, ProjectIndex  
**Processing Steps:**
1. Start from current method/class
2. Use BFS to traverse call graph:
   - Queue: [starting node]
   - Visited: empty set
3. While queue not empty:
   - Dequeue node
   - If not visited: add to visited
   - Enqueue all direct callees
   - Stop when token budget reached
4. Collect declarations for visited nodes
5. Return as ContextBundle

**Output:** ContextBundle with related declarations

**Advantages:**
- Collects relevant context
- BFS ensures breadth-first (most relevant first)
- Token budget prevents overflow

**Limitations:**
- May miss deep relationships
- Budget cuts off potentially important context
- Only considers direct calls

**Time Complexity:** O(V + E) where V = vertices, E = edges  
**Space Complexity:** O(V) for visited set and queue

---

### Algorithm 9: Tarjan's Strongly Connected Components

**Name:** Tarjan's SCC Algorithm  
**Purpose:** Detect circular dependencies in code  
**Implementation Location:** `backend/src/main/java/com/codereview/project/CrossFileRules.java`

**Input:** Dependency graph (edges between types)  
**Processing Steps:**
1. Perform DFS on graph
2. Assign each node:
   - index (discovery time)
   - lowlink (lowest index reachable)
   - onStack flag
3. When node's lowlink equals its index:
   - Pop stack to form SCC
   - If SCC size > 1: cycle detected
4. Report cycles as findings

**Output:** List of cycle findings

**Advantages:**
- Linear time complexity
- Detects all cycles
- Well-established algorithm

**Limitations:**
- Only detects type-level cycles
- May flag acceptable cycles
- Doesn't distinguish severity

**Time Complexity:** O(V + E)  
**Space Complexity:** O(V)

---

### Algorithm 10: Context Extraction with Size Limits

**Name:** Budgeted Context Selection  
**Purpose:** Extract code context within token budget  
**Implementation Location:** `backend/src/main/java/com/codereview/context/ContextExtractor.java`

**Input:** Source code, line ranges, token budget  
**Processing Steps:**
1. Calculate available budget
2. Select code snippets:
   - Issue code snippet (required)
   - Surrounding context (optional)
   - Method/class structure (optional)
3. Estimate token count (chars / 4)
4. If exceeds budget:
   - Truncate from least important
   - Keep issue snippet
5. Return truncated context

**Output:** ContextBundle with budgeted context

**Advantages:**
- Stays within AI limits
- Prioritizes important parts
- Prevents truncation errors

**Limitations:**
- Heuristic token estimation
- May lose important context
- Fixed budget may be too small

**Time Complexity:** O(n) where n = lines of code  
**Space Complexity:** O(n)

---

### Algorithm 11: Prompt Engineering

**Name:** Structured Prompt Construction  
**Purpose:** Build effective prompts for LLM  
**Implementation Location:** `backend/src/main/java/com/codereview/ai/prompt/PromptBuilder.java`

**Input:** Source code, context, mode, static findings  
**Processing Steps:**
1. Build system prompt:
   - Role definition
   - Task instructions
   - Output format requirements
   - Security instructions
2. Build user prompt:
   - File name and line count
   - Redacted source code
   - Context bundle
   - Static findings (if hybrid)
   - Analysis mode
3. Add nonce for prompt injection protection
4. Return system and user prompts

**Output:** Prompt object with system and user prompts

**Advantages:**
- Structured, consistent prompts
- Version-controlled (prompt-version)
- Injection protection via nonce

**Limitations:**
- Manual prompt design
- May not be optimal for all cases
- LLM interpretation varies

**Time Complexity:** O(n) where n = prompt length  
**Space Complexity:** O(n)

---

### Algorithm 12: LLM Inference (External)

**Name:** LLM Text Generation  
**Purpose:** Generate analysis results using AI  
**Implementation Location:** External (Google Gemini API)

**Input:** System prompt, user prompt  
**Processing Steps:**
1. Send prompts to Gemini API
2. Gemini processes using transformer architecture
3. Generates JSON response
4. Returns response to application

**Output:** JSON string with findings

**Advantages:**
- Semantic understanding
- Flexible, adaptable
- Can explain reasoning

**Limitations:**
- External dependency
- May hallucinate
- Requires API key
- Network latency

**Time Complexity:** External (varies)  
**Space Complexity:** External

---

### Algorithm 13: Structured Response Parsing

**Name:** JSON Parsing and Validation  
**Purpose:** Parse and validate LLM JSON response  
**Implementation Location:** `backend/src/main/java/com/codereview/ai/response/AiResponseValidator.java`

**Input:** Raw JSON string from LLM  
**Processing Steps:**
1. Extract JSON from response (handle code fences)
2. Parse JSON string
3. Validate structure:
   - Must be array
   - Each item must have required fields
   - Fields must have correct types
4. Validate content:
   - Line numbers within range
   - Code snippets match source
   - Categories/severity valid
5. Reject invalid items
6. Return validated findings

**Output:** ValidatedAiResponse

**Advantages:**
- Prevents hallucinations
- Ensures data integrity
- Clear error messages

**Limitations:**
- May reject valid but unusual responses
- Doesn't catch all hallucinations
- Strict validation may be too rigid

**Time Complexity:** O(n) where n = number of findings  
**Space Complexity:** O(n)

---

### Algorithm 14: Severity Classification

**Name:** Severity Assignment  
**Purpose:** Assign severity levels to findings  
**Implementation Location:** 
- Static: Tool-specific mapping
- AI: AI assigns based on analysis

**Input:** Finding data  
**Processing Steps:**

**Static analysis:**
1. PMD: Map priority 1→CRITICAL, 2→HIGH, 3→MEDIUM, 4→LOW, 5→INFO
2. Checkstyle: Map ERROR→MEDIUM, WARNING→LOW, default→INFO
3. AST: Hardcoded severity per rule

**AI analysis:**
1. AI analyzes impact and likelihood
2. Assigns severity based on:
   - Potential damage
   - Likelihood of occurrence
   - Best practices

**Output:** Severity enum value

**Advantages:**
- Consistent severity assignment
- User-configurable mappings
- AI provides nuanced assessment

**Limitations:**
- Static mapping may be arbitrary
- AI severity may be inconsistent
- No objective severity measure

**Time Complexity:** O(1)  
**Space Complexity:** O(1)

---

### Algorithm 15: Result Aggregation

**Name:** Finding Collection and Statistics  
**Purpose:** Aggregate results from multiple sources  
**Implementation Location:** `backend/src/main/java/com/codereview/review/FindingMerger.java`

**Input:** Multiple Finding lists (static, AI, cross-file)  
**Processing Steps:**
1. Collect all findings from all sources
2. Deduplicate using Jaccard similarity
3. Assign sources (STATIC, LLM, HYBRID, CROSS_FILE)
4. Count by severity
5. Count by category
6. Generate statistics

**Output:** Aggregated findings list with statistics

**Advantages:**
- Unified result set
- Clear statistics
- Provenance tracking

**Limitations:**
- Deduplication may be imperfect
- Order may not be meaningful
- Statistics may be misleading

**Time Complexity:** O(n²) for deduplication (n = total findings)  
**Space Complexity:** O(n)

---

### Algorithm 16: Batch Processing with Thread Pools

**Name:** Concurrent Analysis Execution  
**Purpose:** Run multiple analyzers in parallel  
**Implementation Location:** `backend/src/main/java/com/codereview/staticanalysis/StaticAnalysisOrchestrator.java`

**Input:** Source code, list of analyzers  
**Processing Steps:**
1. Create temp directory with source file
2. Submit each analyzer to ThreadPoolTaskExecutor
3. Collect results with timeout
4. Cancel any analyzers still running after timeout
5. Clean up temp directory
6. Return collected results

**Output:** Combined results from all analyzers

**Advantages:**
- Faster execution (parallel)
- Timeout protection
- Isolation (analyzer failure doesn't affect others)

**Limitations:**
- Thread pool limits concurrency
- Timeout may cut off slow analyzers
- Resource contention

**Time Complexity:** O(n / t) where n = analyzers, t = threads  
**Space Complexity:** O(n)

---

### Algorithm 17: Retry and Fallback Mechanism

**Name:** Exponential Backoff Retry  
**Purpose:** Handle transient AI failures  
**Implementation Location:** `backend/src/main/java/com/codereview/ai/provider/Completion.java`

**Input:** AI provider call  
**Processing Steps:**
1. Attempt AI call
2. If failure:
   - Check if retryable (rate limit, timeout, unavailable)
   - If retryable: wait with exponential backoff
   - Increment retry count
   - Retry if max retries not exceeded
3. If success: return result
4. If max retries exceeded: throw exception

**Output:** AiResult or exception

**Advantages:**
- Handles transient failures
- Exponential backoff reduces load
- Configurable retry count

**Limitations:**
- Only works for transient failures
- Increases total latency
- May still fail after retries

**Time Complexity:** O(r × t) where r = retries, t = timeout  
**Space Complexity:** O(1)

---

## Part 2: Algorithms Provided by External Libraries

### Library: JavaParser

**Algorithms:**
- **AST Parsing:** Converts source code to Abstract Syntax Tree
- **Symbol Resolution:** Resolves type and method references
- **Type Inference:** Infers types from context

**Not implemented by project:**
- Used as library, not implemented internally

---

### Library: PMD

**Algorithms:**
- **Rule-Based Analysis:** Applies predefined rules to AST
- **Data Flow Analysis:** Tracks variable usage
- **Control Flow Analysis:** Analyzes execution paths

**Not implemented by project:**
- Used as library, not implemented internally

---

### Library: Checkstyle

**Algorithms:**
- **Lexical Analysis:** Tokenizes source code
- **Style Checking:** Applies style rules
- **Metric Calculation:** Calculates code metrics

**Not implemented by project:**
- Used as library, not implemented internally

---

### Library: Spring AI

**Algorithms:**
- **HTTP Client:** Communicates with AI API
- **Prompt Management:** Manages prompt/response handling
- **Response Parsing:** Parses AI responses

**Not implemented by project:**
- Used as library, not implemented internally

---

## Part 3: Techniques Used by the LLM

**Note:** These are NOT implemented by the project. They are internal to the Gemini LLM.

### Transformer Architecture
- Self-attention mechanisms
- Multi-head attention
- Positional encoding
- Feed-forward networks

### Natural Language Processing
- Tokenization
- Semantic understanding
- Code comprehension
- Pattern recognition

### Prompt Following
- Instruction following
- Format adherence
- Constraint satisfaction

---

## Part 4: Machine Learning in the Project

### Does the project train any machine learning model?

**NO.**

The project:
- Does NOT train any ML model
- Does NOT fine-tune any LLM
- Does NOT implement any learning algorithms
- Does NOT use any ML libraries for training

### Does the project use a pretrained LLM?

**YES.**

The project:
- Uses Google Gemini (a pretrained LLM)
- Calls Gemini via API
- Does NOT host the model locally
- Does NOT modify the model

### Techniques Used

**Implemented by project:**
- Prompt engineering (structured prompts)
- Response validation (JSON schema validation)
- Context extraction (AST-based)
- Secret redaction (pattern-based)

**NOT implemented:**
- Retrieval-Augmented Generation (RAG)
- Fine-tuning
- Agentic AI
- Custom model training

---

## Part 5: Correct Methodology for Presentation

### What to Claim

**✅ Claim:**
- "The project uses rule-based static analysis with PMD, Checkstyle, and JavaParser"
- "The project integrates Google Gemini for AI-powered code analysis"
- "The project implements AST-based pattern matching for specific bug detection"
- "The project uses Jaccard similarity for finding deduplication"
- "The project uses Tarjan's algorithm for cycle detection"
- "The project uses BFS for context extraction from dependency graphs"
- "The project uses SHA-256 hashing for deduplication"
- "The project implements structured prompt engineering for LLM interaction"

**❌ Do NOT claim:**
- "The project uses machine learning" (it uses an ML model, doesn't implement ML)
- "The project trains an AI model" (it does not)
- "The project implements RAG" (it does not)
- "The project uses agentic AI" (it does not)
- "The project fine-tunes LLMs" (it does not)

### Academic Methodology

**For presentation, describe the methodology as:**

1. **Hybrid Analysis Approach**
   - Combines rule-based static analysis with AI semantic understanding
   - Static analysis provides deterministic, fast pattern matching
   - AI provides contextual understanding and explanations

2. **Multi-Tool Integration**
   - PMD for rule-based bug detection
   - Checkstyle for style and convention checking
   - JavaParser for AST-based custom rules
   - Gemini for semantic analysis

3. **Cross-File Analysis**
   - Symbol resolution across files
   - Dependency graph construction
   - Cycle detection using Tarjan's algorithm
   - Context-aware analysis

4. **AI Integration**
   - Structured prompt engineering
   - Response validation
   - Secret redaction
   - Context injection

5. **Translation**
   - AI-based code translation
   - Identifier mapping for consistency
   - Context preservation across files

### Key Algorithms to Mention

1. **AST Traversal** - For custom rule implementation
2. **Rule-Based Pattern Matching** - Via PMD and Checkstyle
3. **Jaccard Similarity** - For finding deduplication
4. **Tarjan's SCC** - For cycle detection
5. **BFS** - For context extraction
6. **SHA-256 Hashing** - For deduplication
7. **Prompt Engineering** - For AI interaction

### What Makes It Innovative

1. **Hybrid Architecture** - Combining static and AI analysis
2. **Cross-File Understanding** - Symbol resolution and dependency graphs
3. **Structured Validation** - Validating AI responses against source code
4. **Context-Aware AI** - Providing relevant project context to LLM
5. **Multi-Language Translation** - Single AI model for 90 language pairs

---

## Summary

**Algorithms implemented by the project:**
1. AST Traversal and Pattern Matching
2. Rule-Based Static Analysis (via PMD/Checkstyle)
3. Regex-Based Secret Detection
4. SHA-256 Hash Deduplication
5. Finding Normalization and Mapping
6. Jaccard Similarity for Deduplication
7. Recursive Directory Traversal
8. BFS on Call Graph
9. Tarjan's SCC for Cycle Detection
10. Budgeted Context Selection
11. Structured Prompt Construction
12. JSON Parsing and Validation
13. Severity Classification
14. Result Aggregation
15. Concurrent Batch Processing
16. Exponential Backoff Retry

**Algorithms provided by libraries:**
- JavaParser: AST parsing, symbol resolution
- PMD: Rule-based analysis, data flow analysis
- Checkstyle: Lexical analysis, style checking
- Spring AI: HTTP client, prompt management

**Techniques used by LLM (external):**
- Transformer architecture
- Natural language processing
- Code comprehension

**ML implementation:**
- NO training
- NO fine-tuning
- NO custom ML models
- Uses pretrained Gemini via API

**Correct methodology for presentation:**
- Hybrid analysis approach
- Multi-tool integration
- Cross-file analysis
- AI integration with validation
- Focus on implemented algorithms, not external ones
