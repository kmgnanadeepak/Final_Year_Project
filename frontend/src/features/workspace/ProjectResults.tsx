import {useState} from 'react'
import type {Issue} from '@/types/api'
import {IssueDetail} from '@/features/review/IssueDetail'
import {SeverityBadge} from '@/components/Badges'
import {Button} from '@/components/ui/button'
import {Select} from '@/components/ui/misc'
import {fmtMs,humanize,SEVERITIES} from '@/lib/utils'
import type {Draft} from '@/lib/workspace'

export interface ProjectIssue extends Issue { path:string;className?:string;methodName?:string;relatedFiles:string[] }
export interface ProjectJob {
  id:string; status:string; stage:string; currentPath:string|null; total:number; processed:number; error:string|null
  result:null|{issues:ProjectIssue[];files:{path:string;status:string;message?:string;cached:boolean}[];totalFiles:number;javaFiles:number;analyzedFiles:number;skippedFiles:number;failedFiles:number;crossFileIssues:number;severityCounts:Record<string,number>;durationMs:number;unresolved:string[]}
}
type Props={job:ProjectJob;draft:Draft;selected:ProjectIssue|null;select:(issue:ProjectIssue|null)=>void;apply:(issue:ProjectIssue)=>void;open:(p:string)=>void;cancel:()=>void}
export function ProjectResults({job,draft,selected,select,apply,open,cancel}:Props) {
  const [file,setFile]=useState(''),[severity,setSeverity]=useState(''),[source,setSource]=useState(''),[limit,setLimit]=useState(80)
  const r=job.result, active=['PROCESSING','PENDING'].includes(job.status)
  const issues=r?.issues.filter(i=>(!file||i.path===(file==='current'?draft.active:file))&&(!severity||severity===i.severity)&&(!source||source===i.source))??[]
  return <section aria-label="Project analysis results" className="flex h-full flex-col gap-2 overflow-auto p-3 text-sm">
    <div className="flex items-center justify-between"><h2 className="font-semibold">Project findings</h2><span>{humanize(job.status)}</span></div>
    {active&&<div role="status"><progress max={Math.max(1,job.total)} value={job.processed} className="w-full"/><p>{job.stage} · {job.processed}/{job.total}</p><p className="break-all text-xs">{job.currentPath}</p><Button size="sm" onClick={cancel}>Cancel analysis</Button></div>}
    {job.error&&<p role="alert">{job.error}</p>}
    {r&&<>
      <p>{r.issues.length} issues · {r.crossFileIssues} cross-file · {fmtMs(r.durationMs)}</p>
      <p className="text-xs text-muted-foreground">{r.totalFiles} files · {r.javaFiles} Java · {r.analyzedFiles} analyzed · {r.skippedFiles} skipped · {r.failedFiles} failed</p>
      <div className="flex flex-wrap gap-1">{SEVERITIES.map(s=><button title={'Filter '+s} className="rounded border px-1.5 py-1 text-xs" key={s} onClick={()=>setSeverity(severity===s?'':s)}>{humanize(s)} {r.severityCounts[s]??0}</button>)}</div>
      <details className="rounded border p-2"><summary>Analysis details</summary><div className="max-h-48 overflow-auto text-xs">{r.files.map(f=><p key={f.path}>{f.path} · {humanize(f.status)} {f.cached?'(cached)':''} {f.message}</p>)}{r.unresolved?.map(u=><p key={u}>Unresolved · {u}</p>)}</div></details>
      <div className="flex flex-wrap gap-1">
        <Select aria-label="Filter file" value={file} onChange={e=>setFile(e.target.value)} className="max-w-40"><option value="">All files</option><option value="current">Current file</option>{r.files.map(f=><option key={f.path}>{f.path}</option>)}</Select>
        <Select aria-label="Filter severity" value={severity} onChange={e=>setSeverity(e.target.value)}><option value="">All severities</option>{SEVERITIES.map(s=><option key={s}>{s}</option>)}</Select>
        <Select aria-label="Filter source" value={source} onChange={e=>setSource(e.target.value)}><option value="">All sources</option>{[...new Set(r.issues.map(i=>i.source))].map(s=><option key={s}>{s}</option>)}</Select>
      </div>
      {issues.length===0&&<p className="text-muted-foreground">No matching findings.</p>}
      {issues.slice(0,limit).map(i=><div key={i.id} className="rounded-md border bg-card">
        <button aria-expanded={selected?.id===i.id} className="w-full p-2 text-left" onClick={()=>select(selected?.id===i.id?null:i)}>
          <SeverityBadge severity={i.severity}/> <b>{i.title}</b><span className="block break-all text-xs text-muted-foreground">{i.path} · L{i.startLine} · {i.source}</span>
        </button>
        {selected?.id===i.id&&<div className="space-y-2 border-t p-2"><p className="text-xs">{[i.className,i.methodName].filter(Boolean).join(' · ')}</p>
          <IssueDetail issue={i} fileName={i.path.split('/').at(-1)!} source={draft.files.find(f=>f.path===i.path)?.content??null} onApply={()=>apply(i)}/>
          {i.relatedFiles?.map(p=><button className="block break-all text-xs text-primary underline" key={p} onClick={()=>open(p)}>{p}</button>)}
        </div>}
      </div>)}
      {issues.length>limit&&<Button onClick={()=>setLimit(limit+80)}>Show more findings</Button>}
    </>}
  </section>
}

