export type Severity = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW' | 'INFO'
export type Category = 'SYNTAX' | 'LOGICAL_BUG' | 'RUNTIME_ERROR' | 'SECURITY' | 'PERFORMANCE' | 'CODE_SMELL' | 'STYLE' | 'MAINTAINABILITY' | 'RESOURCE_MANAGEMENT' | 'BEST_PRACTICE'
export type FindingSource = 'CROSS_FILE' | 'JAVAPARSER' | 'PMD' | 'CHECKSTYLE' | 'LLM' | 'HYBRID'
export type ReviewMode = 'STATIC_ONLY' | 'AI_ONLY' | 'HYBRID'
export type ReviewStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'PARTIALLY_COMPLETED' | 'FAILED'

export interface Issue {
  id: string; key: string; title: string; category: Category; severity: Severity; evidenceStrength: 'STRONG' | 'MODERATE' | 'WEAK'; source: FindingSource
  analyzer: string | null; ruleId: string | null; startLine: number; endLine: number; startColumn: number | null; endColumn: number | null
  description: string | null; rootCause: string | null; potentialImpact: string | null; originalCode: string | null; suggestedCode: string | null
  correctionScope: string | null; recommendation: string | null; evidence: string | null; assumptions: string[]; provenance: string[]; validationStatus: string
}
export interface AnalyzerInfo { name: string; version: string | null; status: string; durationMs: number; issueCount: number; errorMessage: string | null }
export interface AiInfo { provider: string | null; model: string | null; promptVersion: string | null; inputTokens: number | null; outputTokens: number | null; durationMs: number; status: string; errorMessage: string | null; redactions: number; warnings: string[] }
export interface ReviewDetail {
  id: string; fileName: string; language: string; mode: ReviewMode; status: ReviewStatus; statusMessage: string | null; sourceCode: string | null; totalLines: number; totalIssues: number
  summary: string | null; recommendations: string[]; limitations: string[]; analysisDurationMs: number | null; modelName: string | null; createdAt: string; completedAt: string | null
  severityCounts: Record<string, number>; categoryCounts: Record<string, number>; sourceCounts: Record<string, number>; issues: Issue[]; analyzers: AnalyzerInfo[]; ai: AiInfo | null; noIssuesMessage: string | null
}
export interface ReviewListItem extends Pick<ReviewDetail, 'id' | 'fileName' | 'createdAt' | 'mode' | 'status' | 'totalIssues' | 'analysisDurationMs'> {
  highestSeverity: Severity | null
}
export interface ReviewListPage { items: ReviewListItem[]; page: number; totalPages: number; totalItems: number }
export interface Stage { name: string; state: 'DONE' | 'ACTIVE' | 'PENDING' | 'SKIPPED'; durationMs: number | null }
export interface ReviewStatusInfo { id: string; status: ReviewStatus; currentStage: string | null; statusMessage: string | null; stages: Stage[]; createdAt: string; completedAt: string | null }
export interface SubmitResult { id: string; status: ReviewStatus; createdAt: string; deduplicated: boolean }
export interface ReviewRequest { fileName: string; language: 'java'; sourceCode: string; mode: ReviewMode; externalAiConsent: boolean }
export interface Capabilities {
  version: string; languages: string[]; modes: ReviewMode[]; analyzers: { name: string; version: string; available: boolean }[]
  ai: { available: boolean; provider: string; model: string; transmitsSourceExternally: boolean; notice: string }
  limits: { maxSourceBytes: number; maxLines: number; maxSourceChars: number }; evaluationEnabled: boolean; storageNotice: string
}
export interface Experiment {
  id: string; runGroup: string; experimentName: string; datasetVersion: string; reviewMode: ReviewMode; modelName: string | null; promptVersion: string | null; repeats: number
  truePositives: number; falsePositives: number; falseNegatives: number; precision: number; recall: number; f1Score: number; f1StdDev: number | null; avgDurationMs: number
  inputTokens: number | null; outputTokens: number | null; filesEvaluated: number; filesFailed: number; explanationQuality: number | null; correctionCorrectness: number | null
  rubricNotes: string | null; limitations: string; executionDurationMs: number; createdAt: string; perCategory: Record<string, number[]>; configuration: Record<string, unknown>
}
export interface EvaluationStatus { running: boolean; progress: string }
export interface ErrorBody { code: string; message: string; details?: string[] }
