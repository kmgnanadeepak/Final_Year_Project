import { useRef, useState, useSyncExternalStore } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { Select } from '@/components/ui/misc'
import { CodeEditor } from '@/features/review/CodeEditor'
import { ResultsPanel } from '@/features/review/ResultsPanel'
import { FileExplorer } from '@/features/workspace/FileExplorer'
import { ProjectResults, type ProjectJob, type ProjectIssue } from '@/features/workspace/ProjectResults'
import { WorkspaceImports, importFiles } from '@/features/workspace/WorkspaceImports'
import { useCapabilities,useReviewResult } from '@/hooks/useReview'
import { api,request } from '@/lib/api'
import { useToast } from '@/lib/toast'
import { downloadText,replaceLines } from '@/lib/utils'
import { getDraft,subscribeDraft,updateDraft,editFile,openFile,syncWorkspace,jsonPost,downloadWorkspaceZip,type InputMode } from '@/lib/workspace'
import type {Issue,ReviewMode} from '@/types/api'

const methods:InputMode[]=['Single File','Multiple Files','ZIP Project','GitHub Repository']
const running=(status?:string)=>status==='PENDING'||status==='PROCESSING'
export default function WorkspacePage(){
  const d=useSyncExternalStore(subscribeDraft,getDraft), caps=useCapabilities(), toast=useToast()
  const file=d.files.find(f=>f.path===d.active)
  const [mode,setMode]=useState<ReviewMode>('STATIC_ONLY'),[pending,setPending]=useState(false),[error,setError]=useState('')
  const [showTree,setShowTree]=useState(true),[showReport,setShowReport]=useState(true)
  const [singleId,setSingleId]=useState<string|null>(null),[projectId,setProjectId]=useState<string|null>(null)
  const [selected,setSelected]=useState<ProjectIssue|null>(null)
  const singlePath=useRef('')
  const [undo,setUndo]=useState<{path:string;before:string;after:string}|null>(null)
  const analyzed=useRef(new Map<string,string>())
  const single=useReviewResult(singleId)
  const job=useQuery({queryKey:['project-review',projectId],enabled:!!projectId,queryFn:()=>request<ProjectJob>('/project-reviews/'+projectId),refetchInterval:q=>running(q.state.data?.status)?650:false})
  const busy=pending||running(job.data?.status)||!!singleId&&!single.done&&!single.status.isError
  async function run(fn:()=>Promise<void>){setPending(true);setError('');try{await fn()}catch(e){setError((e as Error).message)}finally{setPending(false)}}
  function analyze(paths:string[],project:boolean){
    void run(async()=>{
      if(!paths.length)throw Error('Select Java files to analyze.')
      if(!project&&!file?.content.trim())throw Error('Enter or upload some Java code first.')
      const snapshot=new Map(d.files.map(f=>[f.path,f.content]))
      if(project){const ws=await syncWorkspace();const task=await request<ProjectJob>('/project-reviews',jsonPost({workspaceId:ws.id,mode,paths}));setProjectId(task.id);setSingleId(null)}
      else if(file){const result=await api.submit({fileName:file.path.split('/').at(-1)!,language:'java',sourceCode:file.content,mode,externalAiConsent:mode!=='STATIC_ONLY'});singlePath.current=file.path;setSingleId(result.id);setProjectId(null)}
      analyzed.current=snapshot;setSelected(null);setShowReport(true)
    })
  }
  const issues=job.data?.result?.issues.filter(i=>i.path===d.active)??(singlePath.current===d.active?(single.detail.data?.issues??[]):[])
  function select(i:ProjectIssue|null){setSelected(i);if(i&&d.files.some(f=>f.path===i.path))openFile(i.path)}
  function apply(i:ProjectIssue){
    const target=d.files.find(f=>f.path===i.path)
    if(!target||analyzed.current.get(i.path)!==target.content){setError('The file changed since analysis. Analyze it again before applying the correction.');return}
    const next=i.suggestedCode&&replaceLines(target.content,i.startLine,i.endLine,i.suggestedCode)
    if(next!=null){setUndo({path:i.path,before:target.content,after:next});editFile(i.path,next);openFile(i.path);toast('success','Applied correction to '+i.path)}
  }
  const asProject=(i:Issue):ProjectIssue=>({...i,path:singlePath.current,relatedFiles:[]})
  const project=d.input!=='Single File', java=d.files.filter(f=>f.path.endsWith('.java')).map(f=>f.path)
  return <div className="flex h-full min-h-0 flex-col gap-2 p-3">
    <header className="flex flex-wrap items-center gap-3"><h1 className="mr-2 text-lg font-semibold">Code Review</h1>
      <Select aria-label="Source input" disabled={busy} value={d.input} onChange={e=>updateDraft({input:e.target.value as InputMode})}>{methods.map(m=><option key={m}>{m}</option>)}</Select>
      <WorkspaceImports key={d.input} mode={d.input} busy={busy} run={run}/><Link to="/history" className="ml-auto text-sm text-primary">Review history</Link></header>
    <div className="flex flex-wrap items-center gap-2 rounded border bg-card p-2">
      <Select aria-label="Analysis mode" value={mode} onChange={e=>setMode(e.target.value as ReviewMode)}><option value="STATIC_ONLY">Static only</option><option value="AI_ONLY" disabled={!caps.data?.ai.available}>AI only</option><option value="HYBRID" disabled={!caps.data?.ai.available}>Hybrid</option></Select>
      <Button variant="primary" size="sm" disabled={busy||!file?.path.endsWith('.java')} onClick={()=>analyze([d.active],project)}>{project?'Analyze file':'Analyze code'}</Button>
      {project&&<><Button size="sm" disabled={busy||!d.selected.length} onClick={()=>analyze(d.selected.filter(p=>java.includes(p)),true)}>Analyze selected</Button><Button size="sm" disabled={busy||!java.length} onClick={()=>analyze(java,true)}>Analyze project</Button></>}
      <button className="ml-auto text-xs" onClick={()=>setShowTree(!showTree)}>{showTree?'Hide':'Show'} explorer</button>
      <button className="text-xs" onClick={()=>setShowReport(!showReport)}>{showReport?'Hide':'Show'} report</button>
    </div>
    {mode!=='STATIC_ONLY'&&<p className="text-xs text-muted-foreground">Analysis sends selected source and relevant project context to Gemini.</p>}
    {d.workspace&&<p className="text-xs text-muted-foreground">{d.workspace.name} · {d.files.length} files · {d.workspace.excludedCount} excluded · {[...d.workspace.buildSystems,d.workspace.branch,d.workspace.commit?.slice(0,9)].filter(Boolean).join(' · ')}</p>}
    {pending&&<p role="status">Processing request…</p>}{(error||job.error)&&<p role="alert" className="text-sm text-sev-high">{error||job.error?.message}</p>}
    <div className="flex min-h-0 flex-1 overflow-auto rounded border" onDragOver={e=>e.preventDefault()} onDrop={e=>{e.preventDefault();if(!busy)void run(()=>importFiles(Array.from(e.dataTransfer.files),d.input))}}>
      {showTree&&<FileExplorer draft={d} busy={busy} onPackage={paths=>analyze(paths,true)}/>}
      <section className="flex min-w-56 flex-1 flex-col bg-card"><div className="flex overflow-x-auto border-b">{d.tabs.map(p=><div className="flex shrink-0 items-center gap-2 border-r p-2 text-xs" key={p}><button className={p===d.active?'font-bold text-primary':''} onClick={()=>openFile(p)}>{p.split('/').at(-1)}{d.changed.includes(p)?' •':''}</button><button aria-label={'Close '+p} onClick={()=>{const tabs=d.tabs.filter(t=>t!==p);updateDraft({tabs,active:d.active===p?tabs.at(-1)??'':d.active})}}>×</button></div>)}</div>
      {file?<><div className="flex flex-wrap items-center gap-2 border-b px-2 py-1 text-xs"><span className="mr-auto break-all">{file.path}</span>
        {undo?.path===file.path && file.content===undo.after && <button onClick={()=>{editFile(undo.path,undo.before);setUndo(null)}}>Undo correction</button>}
        <button onClick={()=>void run(()=>navigator.clipboard.writeText(file.content))}>Copy</button><button onClick={()=>editFile(file.path,'')}>Clear</button>
        <button onClick={()=>downloadText(file.path.split('/').at(-1)!,file.content)}>Download file</button></div>
        <div className="min-h-0 flex-1"><CodeEditor key={file.path} path={'review/'+file.path} language={file.path.endsWith('.java')?'java':file.path.endsWith('.xml')?'xml':'plaintext'} value={file.content} onChange={v=>editFile(file.path,v)} issues={issues} highlight={selected?.path===file.path?{start:selected.startLine,end:selected.endLine}:null}/></div></>:<p className="p-3 text-sm">Open a file from the explorer.</p>}
      {project&&<div className="flex gap-3 border-t p-2 text-xs"><button disabled={!d.files.length} onClick={()=>void run(()=>downloadWorkspaceZip(d.files,'project.zip'))}>Download project ZIP</button><button disabled={!d.selected.length} onClick={()=>void run(()=>downloadWorkspaceZip(d.files.filter(f=>d.selected.includes(f.path)),'selected.zip'))}>Download selected</button></div>}</section>
      {showReport&&<aside className="min-h-0 overflow-auto border-l bg-card" style={{width:'36%',minWidth:220,maxWidth:'65%',resize:'horizontal'}}>
        {job.data?<ProjectResults job={job.data} draft={d} selected={selected} select={select} apply={apply} open={openFile} cancel={()=>void run(async()=>{await request('/project-reviews/'+projectId,{method:'DELETE'});await job.refetch()})}/>:
        <ResultsPanel reviewId={singleId} status={single.status} detail={single.detail} done={single.done} selected={selected} onSelect={i=>select(i?asProject(i):null)} onApply={i=>apply(asProject(i))} sourceOverride={single.detail.data?.sourceCode}/>}</aside>}
    </div>
  </div>
}
