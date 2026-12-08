import { useEffect, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ArrowLeftRight, Download, Files, Languages, Upload, X } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Select } from '@/components/ui/misc'
import { CodeEditor } from '@/features/review/CodeEditor'
import { TranslationDetails } from '@/features/translation/TranslationDetails'
import { infer, running, translator, type Job, type SourceFile, type Translation } from '@/features/translation/client'
import { useCapabilities } from '@/hooks/useReview'
import { downloadText } from '@/lib/utils'
import { getReviewFiles, uploadWorkspaceZip, downloadWorkspaceZip } from '@/lib/workspace'
import { useToast } from '@/lib/toast'

const demos = import.meta.glob<string>('../translation-samples/**/*', {query:'?raw', import:'default', eager:true})
const samples = Object.entries(demos).map(([name,content]) => {
  const [language,path] = name.split('/translation-samples/')[1].split('/')
  return {language,path,content}
})
const initial: SourceFile = {path:'Main.java', content:'', language:'java'}
type Output = Translation & { edited?: boolean }
let draft = {files:[initial], active:initial.path, target:'python', outputs:[] as Output[], outputPath:'', job:null as Job | null}

export default function TranslatorPage() {
  const [files,setFiles] = useState<SourceFile[]>(draft.files)
  const [active,setActive] = useState(draft.active), [target,setTarget] = useState(draft.target)
  const [selected,setSelected] = useState<string[]>([draft.active])
  const [outputs,setOutputs] = useState<Output[]>(draft.outputs), [outputPath,setOutputPath] = useState(draft.outputPath)
  const [job,setJob] = useState<Job|null>(draft.job), [sending,setSending] = useState(false)
  const [split,setSplit] = useState(50), [message,setMessage] = useState('')
  const [scope,setScope] = useState('current')
  const [showDetailsOverlay,setShowDetailsOverlay] = useState(false)
  const row = useRef<HTMLDivElement>(null), input = useRef<HTMLInputElement>(null)
  const caps = useCapabilities(), toast = useToast()
  const registry = useQuery({queryKey:['translationLanguages'],queryFn:translator.languages,staleTime:Infinity})
  const languages = registry.data ?? []
  const source = files.find(f=>f.path===active) ?? files[0]
  const output = outputs.find(o=>o.translatedFilename===outputPath)
  const busy = sending || running(job?.status)
  const available = caps.data?.ai.available ?? false
  const langName = (id:string) => languages.find(l=>l.id===id)?.name ?? id
  const editorLanguage = (id:string) => languages.find(l=>l.id===id)?.editorLanguage ?? id
  useEffect(()=>{draft = {files,active,target,outputs,outputPath,job}},[files,active,target,outputs,outputPath,job])

  function accept(next: Job) {
    setJob(next)
    if (!running(next.status) && next.results.length) {
      const replaced = new Set(next.results.map(f=>f.translatedFilename))
      setOutputs(prev=>[...prev.filter(o=>!replaced.has(o.translatedFilename)), ...next.results])
      setOutputPath(next.results[0].translatedFilename)
    }
  }
  useEffect(()=>{
    if (!job || !running(job.status)) return
    let disposed = false
    const timer = window.setTimeout(async()=>{
      try { const next = await translator.get(job.id); if (!disposed) { accept(next); setMessage('') } }
      catch (error) { if (!disposed) { setMessage((error as Error).message); setJob({...job,status:'POLL_INTERRUPTED'}) } }
    },700)
    return ()=>{disposed = true; window.clearTimeout(timer)}
  },[job])
  useEffect(()=>{
    const handleEscape = (e: KeyboardEvent) => { if (e.key === 'Escape') setShowDetailsOverlay(false) }
    window.addEventListener('keydown', handleEscape)
    return () => window.removeEventListener('keydown', handleEscape)
  },[])

  function updateSource(update: Partial<SourceFile>) { setFiles(prev=>prev.map(f=>f.path===source.path?{...f,...update}:f)) }
  function add(items: SourceFile[]) {
    if (!items.length) throw Error('There are no eligible source files to import.')
    const prev = files.length===1 && !files[0].content ? [] : files
    const paths = new Set(prev.map(f=>f.path.toLowerCase()))
    for (const item of items) {
      if (paths.has(item.path.toLowerCase())) throw Error('A file already exists at ' + item.path)
      paths.add(item.path.toLowerCase())
    }
    if (paths.size > 100 || [...prev,...items].reduce((n,f)=>n+f.content.length,0)>1_000_000) throw Error('A translator workspace holds up to 100 files and one million characters.')
    setFiles([...prev,...items]); setActive(items[0].path); setSelected(items.map(f=>f.path)); setMessage('')
  }
  async function addUploads(list: FileList | null) {
    if (!list?.length) return
    try {
      const entries: SourceFile[] = []
      let skipped = 0, bytes = 0
      for (const f of Array.from(list)) {
        if (f.name.toLowerCase().endsWith('.zip')) {
          const imported = await uploadWorkspaceZip(f)
          skipped += imported.excludedCount
          for (const entry of imported.files) {
            const language = infer(entry.path,languages)
            if (language) entries.push({...entry,language}); else skipped++
          }
        } else {
          bytes += f.size
          if (bytes>2_000_000 || f.size>250_000 || list.length>100) throw Error('The selected uploads exceed the translator limit.')
          const content = await f.text()
          if (content.includes('\0')) throw Error('Select text source files.')
          entries.push({path:f.webkitRelativePath || f.name,content,language:infer(f.name,languages) ?? source.language})
        }
      }
      add(entries)
      if (skipped) setMessage(skipped+' unsupported or excluded entries skipped.')
    } catch (e) { setMessage((e as Error).message) }
  }
  function importReview() {
    try {
      const workspace = getReviewFiles()
      const eligible = workspace.flatMap(f=>{const language = infer(f.path,languages); return language?[{...f,language}]:[]})
      add(eligible)
      if (eligible.length<workspace.length) setMessage((workspace.length-eligible.length)+' unsupported entries skipped.')
    } catch(e) { setMessage((e as Error).message) }
  }
  function chooseSource(path:string) {
    setActive(path)
    const match = outputs.find(o=>o.originalFilename===path && o.targetLanguage===target)
    setOutputPath(match?.translatedFilename ?? '')
  }
  function swap() {
    const old = source.language
    if (output && output.originalFilename===source.path && output.targetLanguage===target) {
      let path = output.translatedFilename
      const slash = path.lastIndexOf('/') + 1
      while(files.some(f=>f.path.toLowerCase()===path.toLowerCase())) path = path.slice(0,slash)+'reverse_'+path.slice(slash)
      try { add([{path,content:output.translatedCode,language:target}]) }
      catch(e) { setMessage((e as Error).message); return }
      setOutputPath('')
    } else updateSource({language:target})
    setTarget(old)
  }
  const batch = files.filter(f=>(scope==='all' || (scope==='current'? f.path===source.path : selected.includes(f.path))) && f.language!==target && f.content.trim())
  async function translate(regenerate=false) {
    const toSend = regenerate && output ? files.filter(f=>f.path===output.originalFilename) : batch
    const toLanguage = regenerate && output ? output.targetLanguage : target
    if (!toSend.length || busy) return
    if (outputs.some(o=>o.edited && o.targetLanguage===toLanguage && toSend.some(f=>f.path===o.originalFilename)) &&
        !window.confirm('Replace your edited translation with a new Gemini result?')) return
    setSending(true); setMessage('')
    try { accept(await translator.start(toLanguage,toSend)) } catch(e) { setMessage((e as Error).message) } finally { setSending(false) }
  }
  async function copy(text:string) {
    try { await navigator.clipboard.writeText(text); toast('success','Copied') }
    catch { setMessage('Clipboard access was denied by the browser.') }
  }
  async function zip(all:boolean) {
    const items = all?outputs:outputs.filter(o=>selected.includes(o.originalFilename))
    if(!items.length) { setMessage('Select source files with a translated output.'); return }
    try { await downloadWorkspaceZip(items.map(o=>({path:o.translatedFilename,content:o.translatedCode})), 'translated-files.zip') }
    catch(e) { setMessage((e as Error).message) }
  }
  const labelStyle = 'flex items-center gap-2 text-xs text-muted-foreground'
  return <div className="mx-auto flex h-full min-h-[600px] max-w-[1800px] flex-col gap-3 p-3 md:p-5">
    <header className="flex flex-wrap items-center gap-3"><Languages className="h-5 w-5 text-primary"/><h1 className="text-lg font-semibold">Code Translator</h1></header>
    <div className="flex flex-wrap items-center gap-2 rounded-lg border bg-card p-2">
      <label className={labelStyle}>Source<Select aria-label="Source language" value={source.language} disabled={busy} onChange={e=>updateSource({language:e.target.value})}>
        {languages.map(l=><option key={l.id} value={l.id}>{l.name}</option>)}</Select></label>
      <Button size="icon" aria-label="Swap languages" disabled={busy} onClick={swap}><ArrowLeftRight size={16}/></Button>
      <label className={labelStyle}>Target<Select aria-label="Target language" value={target} disabled={busy} onChange={e=>setTarget(e.target.value)}>
        {languages.map(l=><option key={l.id} value={l.id}>{l.name}</option>)}</Select></label>
      <div className="ml-auto flex flex-wrap items-center gap-2">
        <Select aria-label="Translation scope" value={scope} disabled={busy} onChange={e=>setScope(e.target.value)}><option value="current">Current file</option><option value="selected">Selected files</option><option value="all">All eligible files</option></Select>
        <Button variant="primary" disabled={!available || busy || !batch.length} onClick={()=>void translate()}>{busy?'Translating…':scope==='current'?'Translate code':'Translate '+batch.length+' files'}</Button>
      </div>
    </div>
    <p className="text-xs text-muted-foreground">{caps.isLoading?'Checking Gemini availability…':available?'Translation sends selected source files and related module context to Gemini. Review generated code before use.':'Configure GEMINI_API_KEY on the backend to enable translation.'}</p>
    {registry.isError && <div role="alert">Could not load supported languages. <Button size="sm" onClick={()=>registry.refetch()}>Retry</Button></div>}
    {message && <p role="status" className="rounded border p-2 text-sm">{message}</p>}
    {job && <div className="flex flex-wrap items-center gap-2 text-xs" role="status"><strong>{job.status.replaceAll('_',' ').toLowerCase()}</strong>{job.processed} / {job.total} files {job.currentFile ?? ''}
      {running(job.status) && <Button size="sm" onClick={()=>translator.cancel(job.id).then(accept).catch(e=>setMessage(e.message))}>Cancel translation</Button>}
      {job.status==='POLL_INTERRUPTED' && <Button size="sm" onClick={()=>translator.get(job.id).then(accept).catch(e=>setMessage(e.message))}>Reconnect</Button>}
      {job.failures.length>0 && <details><summary>{job.failures.length} files with errors</summary>{job.failures.map(f=><p key={f.path}>{f.path} — {f.message}</p>)}</details>}
    </div>}
    <div className="flex flex-wrap items-center gap-2">
      <input ref={input} hidden multiple type="file" aria-label="Upload translation source" onChange={e=>{void addUploads(e.target.files);e.target.value=''}}/>
      <Button size="sm" disabled={busy || !languages.length} onClick={()=>input.current?.click()}><Upload size={14}/>Files or ZIP</Button>
      <Button size="sm" disabled={busy || !languages.length} onClick={importReview}><Files size={14}/>From Code Review</Button>
      <Select aria-label="Load translation sample" disabled={busy} value="" onChange={e=>{
        try { add(samples.filter(f=>f.language===e.target.value)) } catch(error) { setMessage((error as Error).message) }
      }}><option value="">Load a sample…</option>{languages.map(l=><option key={l.id} value={l.id}>{l.name}{l.id==='python'?' (2 files)':''}</option>)}</Select>
      {files.length>1 && <Button size="sm" disabled={busy} onClick={()=>{if(!window.confirm('Remove '+source.path+' from the translator?'))return;const keep=files.filter(f=>f.path!==source.path);setFiles(keep);chooseSource(keep[0].path)}}>Remove current file</Button>}
    </div>
    <div ref={row} className="flex min-h-[360px] flex-1 flex-col gap-1 lg:flex-row">
      <section className="flex min-h-[260px] min-w-0 flex-1 flex-col overflow-hidden rounded-lg border bg-card lg:flex-none" style={{flexBasis:split+'%'}}>
        <header className="flex flex-wrap items-center gap-2 border-b p-2"><h2 className="mr-auto text-sm font-medium">Original source</h2>
          <Button size="sm" disabled={!source.content} onClick={()=>copy(source.content)}>Copy</Button>
          <Button size="sm" disabled={!source.content || busy} onClick={()=>{if(window.confirm('Clear the contents of '+source.path+'?'))updateSource({content:''})}}>Clear</Button>
          <Button size="icon" aria-label="Download original source" disabled={!source.content} onClick={()=>downloadText(source.path.split('/').pop()!,source.content)}><Download size={15}/></Button>
        </header>
        <div className="flex max-h-28 shrink-0 flex-wrap gap-1 overflow-auto border-b p-1">
          {files.map(f=><span key={f.path} className={'inline-flex items-center gap-1 rounded px-2 py-1 text-xs '+(f.path===source.path?'bg-muted text-primary':'text-muted-foreground')}>
            <input type="checkbox" aria-label={'Select '+f.path} disabled={busy || f.language===target} checked={selected.includes(f.path)} onChange={e=>setSelected(prev=>e.target.checked?[...prev,f.path]:prev.filter(p=>p!==f.path))}/>
            <button title={f.language===target?'Already in target language':langName(f.language)} onClick={()=>chooseSource(f.path)}>{f.path}</button></span>)}
        </div>
        <div className="min-h-0 flex-1"><CodeEditor key={source.path} language={editorLanguage(source.language)} value={source.content} readOnly={busy} onChange={content=>updateSource({content})}/></div>
        {source.language===target && <p className="border-t p-2 text-xs">Choose a different target to translate this file.</p>}
      </section>
      <div role="separator" tabIndex={0} aria-label="Resize translation editors" aria-orientation="vertical"
        aria-valuemin={25} aria-valuemax={75} aria-valuenow={split} className="hidden w-1 shrink-0 cursor-col-resize touch-none bg-border hover:bg-primary lg:block"
        onKeyDown={e=>{if(e.key==='ArrowLeft'||e.key==='ArrowRight')setSplit(n=>Math.max(25,Math.min(75,n+(e.key==='ArrowLeft'?-2:2))))}}
        onPointerDown={e=>{e.currentTarget.setPointerCapture(e.pointerId)}}
        onPointerMove={e=>{if(e.currentTarget.hasPointerCapture(e.pointerId)&&row.current){const r=row.current.getBoundingClientRect();setSplit(Math.max(25,Math.min(75,(e.clientX-r.left)/r.width*100)))}}}/>
      <section className="flex min-h-[260px] min-w-0 flex-1 flex-col overflow-hidden rounded-lg border bg-card">
        <header className="flex flex-wrap items-center gap-2 border-b p-2"><h2 className="mr-auto text-sm font-medium">Translated source</h2>
          <Button size="sm" disabled={!output || !available || busy || !files.some(f=>f.path===output.originalFilename)} onClick={()=>void translate(true)}>Regenerate</Button>
          <Button size="sm" disabled={!output} onClick={()=>output && copy(output.translatedCode)}>Copy</Button>
          <Button size="icon" aria-label="Download translated source" disabled={!output} onClick={()=>output && downloadText(output.translatedFilename.split('/').pop()!,output.translatedCode)}><Download size={15}/></Button>
          <Button size="sm" disabled={!output} onClick={()=>setShowDetailsOverlay(true)}>View Details</Button>
        </header>
        {outputs.length>0 && <div className="flex max-h-28 shrink-0 flex-wrap gap-1 overflow-auto border-b p-1">{outputs.map(o=><Button key={o.translatedFilename} size="sm" variant={o===output?'outline':'ghost'} onClick={()=>setOutputPath(o.translatedFilename)}>{o.translatedFilename}{o.edited?' •':''}</Button>)}</div>}
        <div className="min-h-0 flex-1 relative">
          <CodeEditor key={output?.translatedFilename ?? 'blank'} language={editorLanguage(output?.targetLanguage ?? target)} value={output?.translatedCode ?? ''} readOnly={!output || busy} onChange={code=>setOutputs(prev=>prev.map(o=>o===output?{...o,translatedCode:code,edited:true}:o))}/>
          {showDetailsOverlay && output && <div className="absolute inset-0 z-10 flex flex-col overflow-hidden rounded-lg bg-card">
            <div className="flex items-center justify-between border-b p-2">
              <h3 className="text-sm font-semibold">Translation Details</h3>
              <Button size="icon" aria-label="Close details" onClick={()=>setShowDetailsOverlay(false)}><X size={16}/></Button>
            </div>
            <div className="flex-1 overflow-y-auto p-3 text-sm">
              <p className="mb-2">{output.summary}</p>
              {[
                ['Language-specific changes',output.changes],['Required dependencies',output.dependencies],
                ['Unsupported constructs',output.unsupported],['Behavioral differences',output.differences],
                ['Warnings',output.warnings],['Limitations',output.limitations],
              ].filter(([,items])=>items.length).map(([label,items])=><div key={label} className="mb-3">
                <h4 className="mb-1 font-medium">{label}</h4>
                <ul className="list-disc pl-5 text-muted-foreground">{items.map((item,i)=><li key={i}>{item}</li>)}</ul>
              </div>)}
            </div>
          </div>}
        </div>
        {outputs.length>0 && <div className="flex flex-wrap gap-2 border-t p-2"><Button size="sm" onClick={()=>void zip(false)}>Download selected ZIP</Button><Button size="sm" onClick={()=>void zip(true)}>Download all ZIP</Button></div>}
      </section>
    </div>
  </div>
}
