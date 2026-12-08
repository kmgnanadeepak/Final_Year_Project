import type { Translation } from './client'

export function TranslationDetails({ report }: { report: Translation }) {
  const sections: [string, string[]][] = [
    ['Language-specific changes',report.changes],['Required dependencies',report.dependencies],
    ['Unsupported constructs',report.unsupported],['Behavioral differences',report.differences],
    ['Warnings',report.warnings],['Limitations',report.limitations],
  ]
  return <section className="max-h-60 overflow-y-auto border-t bg-card p-3 text-sm" aria-label="Translation details">
    <h3 className="mb-1 font-semibold">Translation details</h3>
    <p>{report.summary}</p>
    {sections.filter(([,items])=>items.length).map(([label,items])=><div key={label} className="mt-2">
      <h4 className="font-medium">{label}</h4><ul className="list-disc pl-5 text-muted-foreground">{items.map((item,i)=><li key={i}>{item}</li>)}</ul>
    </div>)}
  </section>
}
