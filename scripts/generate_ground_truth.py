#!/usr/bin/env python3
"""Generates evaluation/ground-truth/*.json from the table below by locating each defect in the sample source.
Annotations are AUTHOR/AUTO-GENERATED and NOT independently human reviewed (annotationSource=AUTO_GENERATED).
After a second person reviews a file, change its annotationSource to HUMAN_REVIEWED and set reviewedBy."""
import json, pathlib, shutil
root = pathlib.Path(__file__).resolve().parent.parent
src, ds, gt = root/"samples", root/"evaluation/datasets", root/"evaluation/ground-truth"
ds.mkdir(parents=True, exist_ok=True); gt.mkdir(parents=True, exist_ok=True)
# file -> [(needle, category, ruleHints, description)]
T = {
 "NullPointerRisk": [("return nickname.length();", "RUNTIME_ERROR", [], "Map.get may return null for unknown users; nickname.length() throws NullPointerException"),
                     ("return message.toUpperCase()", "RUNTIME_ERROR", [], "shout() dereferences a parameter that main passes as null")],
 "DivisionByZero": [("return sum / values.size();", "RUNTIME_ERROR", [], "Division by zero (ArithmeticException) when the list is empty"),
                    ("return part * 100 / total;", "RUNTIME_ERROR", [], "Division by zero when total is 0"),
                    ("int scale = value / 0;", "RUNTIME_ERROR", ["AST_DIVISION_BY_ZERO"], "Integer division by literal zero")],
 "OffByOneLoop": [("for (int i = 0; i <= numbers.length; i++)", "LOGICAL_BUG", ["AST_LOOP_BOUND_OFF_BY_ONE"], "Loop bound <= length causes ArrayIndexOutOfBoundsException"),
                  ("for (int i = 1; i < n; i++)", "LOGICAL_BUG", [], "Loop starts at 1 so element 0 is never copied")],
 "WrongLogic": [("return n % 2 == 1;", "LOGICAL_BUG", [], "isEven returns true for odd numbers"),
                ("if (age > 18) {", "LOGICAL_BUG", [], "Adults are 18 or older; boundary uses > instead of >="),
                ("return input == \"run\";", "LOGICAL_BUG", ["UseEqualsToCompareStrings","CompareObjectsWithEquals","AST_STRING_IDENTITY_COMPARISON"], "String compared with == instead of equals"),
                ("if (a > b) {\n            return b;", "LOGICAL_BUG", [], "max returns b in both branches"),
                ("return x > 10 && x < 5;", "LOGICAL_BUG", [], "Condition can never be true")],
 "ResourceLeak": [("BufferedReader reader = new BufferedReader(new FileReader(path));\n        String line", "RESOURCE_MANAGEMENT", ["CloseResource"], "Reader is never closed in firstLine"),
                  ("BufferedReader reader = new BufferedReader(new FileReader(path));\n        while", "RESOURCE_MANAGEMENT", ["CloseResource"], "Reader leaks if readLine throws; close() is not in finally/try-with-resources")],
 "SwallowedExceptions": [("} catch (NumberFormatException e) {", "BEST_PRACTICE", ["EmptyCatchBlock"], "Empty catch block hides parse failures"),
                         ("} catch (Exception e) {", "BEST_PRACTICE", ["EmptyCatchBlock"], "Catch block ignores every exception"),
                         ("throw new RuntimeException(\"failed\");", "BEST_PRACTICE", ["PreserveStackTrace","AvoidLosingExceptionInformation"], "Original exception cause is lost")],
 "UnusedCode": [("int temp = a * 2;", "CODE_SMELL", ["UnusedLocalVariable","UnusedAssignment","AST_UNUSED_LOCAL_VARIABLE"], "Unused local variable temp"),
                ("String note = \"debug\";", "CODE_SMELL", ["UnusedLocalVariable","UnusedAssignment","AST_UNUSED_LOCAL_VARIABLE"], "Unused local variable note"),
                ("List<String> names = new ArrayList<>();", "CODE_SMELL", ["UnusedLocalVariable","UnusedAssignment","AST_UNUSED_LOCAL_VARIABLE"], "Unused local variable names"),
                ("private String label", "CODE_SMELL", ["UnusedPrivateField"], "Unused private field label"),
                ("private void helper()", "CODE_SMELL", ["UnusedPrivateMethod"], "Unused private method helper")],
 "PoorNaming": [("import java.util.*;", "STYLE", ["AvoidStarImport"], "Star import"),
                ("private static final int max_size", "STYLE", ["ConstantName"], "Constant should be UPPER_SNAKE_CASE"),
                ("private int Counter;", "STYLE", ["MemberName"], "Field should be camelCase"),
                ("public int ComputeTotal", "STYLE", ["MethodName"], "Method should be camelCase"),
                ("System.out.println(a + b + c", "STYLE", ["LineLength"], "Line exceeds 120 characters")],
 "InefficientCode": [("result += p + \",\";", "PERFORMANCE", ["UseStringBufferForStringAppends"], "String concatenation in a loop"),
                     ("&& !dups.contains(items.get(i))", "PERFORMANCE", [], "O(n^2) duplicate detection with list.contains"),
                     ("return new String(s);", "PERFORMANCE", ["StringInstantiation"], "Unnecessary String instantiation")],
 "SecurityIssues": [("private static final String DB_PASSWORD", "SECURITY", ["AST_HARDCODED_CREDENTIAL"], "Hard-coded database password"),
                    ("statement.executeQuery(", "SECURITY", ["AST_SQL_STRING_CONCATENATION"], "SQL injection through string concatenation"),
                    ("new File(\"/var/uploads/\" + fileName)", "SECURITY", [], "Path traversal through unvalidated file name")],
 "BankAccount": [("if (amount > balance) {", "LOGICAL_BUG", [], "Withdraw succeeds only when the amount exceeds the balance (inverted condition)"),
                 ("for (int i = 0; i <= history.size(); i++)", "LOGICAL_BUG", ["AST_LOOP_BOUND_OFF_BY_ONE"], "Off-by-one: history.get(size) throws IndexOutOfBoundsException"),
                 ("return total / history.size();", "RUNTIME_ERROR", [], "Division by zero for empty history"),
                 ("return last.trim();", "RUNTIME_ERROR", [], "last may be null when history is empty")],
 "CleanCode": [],
}
for name, items in T.items():
    text = (src/f"{name}.java").read_text()
    issues = []
    for needle, cat, hints, desc in items:
        i = text.find(needle)
        assert i >= 0, (name, needle)
        start = text[:i].count("\n") + 1
        end = start + needle.count("\n")
        issues.append({"startLine": start, "endLine": end, "category": cat, "ruleHints": hints, "description": desc})
    shutil.copy(src/f"{name}.java", ds/f"{name}.java")
    (gt/f"{name}.json").write_text(json.dumps({"file": f"{name}.java", "annotationSource": "AUTO_GENERATED", "reviewedBy": None, "issues": issues}, indent=2) + "\n")
(root/"evaluation/dataset-version.txt").write_text("1.0.0\n")
print("files:", len(T), "issues:", sum(len(v) for v in T.values()))
