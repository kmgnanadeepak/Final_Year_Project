import { Card, CardBody, CardHeader } from '@/components/ui/card'

export default function HelpPage() {
  return (
    <div className="mx-auto max-w-3xl space-y-4 p-4 md:p-6">
      <Card><CardHeader title="Analysis modes" /><CardBody className="space-y-2 text-sm">
        <p><b>Static only</b> — PMD, Checkstyle and JavaParser AST checks. Deterministic and offline. No AI key needed, nothing leaves your machine.</p>
        <p><b>AI only</b> — the LLM reviews the code alone. Every finding is a <i>potential</i> issue that needs human review.</p>
        <p><b>Hybrid</b> — static findings are kept and explained by the AI; extra AI findings are added and overlapping ones are merged (never merged by line number alone).</p>
      </CardBody></Card>
      <Card><CardHeader title="Reading results" /><CardBody className="space-y-2 text-sm">
        <p>Badges show who found an issue: <b>PMD / Checkstyle / AST</b> are rule-based; <b>AI (potential)</b> is an LLM suggestion; <b>Hybrid</b> means a rule finding enriched or confirmed by the AI.</p>
        <p>Suggested corrections replace exactly the listed line range. They are never applied automatically and have not been compiled or tested.</p>
        <p>“No issues detected” does not prove the code is bug free.</p>
      </CardBody></Card>
      <Card><CardHeader title="Limits & privacy" /><CardBody className="space-y-2 text-sm">
        <p>Single-file Java only. Parsing success is not compilation. Submitted code is never executed.</p>
        <p>AI and hybrid modes send source code to Google Gemini after best-effort credential redaction. History stores each finished review on this machine. Open a saved report to inspect the original source and findings.</p>
        <p>API documentation: <a className="text-primary hover:underline" href="/swagger-ui.html" target="_blank" rel="noreferrer">Swagger UI</a> (served by the backend).</p>
      </CardBody></Card>
    </div>
  )
}
