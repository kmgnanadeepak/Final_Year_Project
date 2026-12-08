import {useMemo, useState} from 'react'
import {ChevronDown, ChevronRight, FileCode2, Folder, Plus, Pencil, Trash2} from 'lucide-react'
import {Button} from '@/components/ui/button'
import {Input} from '@/components/ui/misc'
import {openFile, updateDraft, type Draft} from '@/lib/workspace'

interface Tree { files: string[]; folders: Map<string,Tree> }
const empty = (): Tree => ({files:[],folders:new Map()})
export function FileExplorer({draft, onPackage, busy}: {draft:Draft;onPackage:(paths:string[])=>void;busy:boolean}) {
  const [query,setQuery]=useState(''), [collapsed,setCollapsed]=useState<string[]>([])
  const [operation,setOperation]=useState<'new'|'rename'|null>(null), [name,setName]=useState(''), [error,setError]=useState('')
  const tree=useMemo(()=>{
    const root=empty()
    for(const f of [...draft.files].sort((a,b)=>a.path.localeCompare(b.path))) {
      if(!f.path.toLowerCase().includes(query.toLowerCase()))continue
      let node=root
      for(const dir of f.path.split('/').slice(0,-1)){
        if(!node.folders.has(dir)) node.folders.set(dir,empty())
        node=node.folders.get(dir)!
      }
      node.files.push(f.path)
    }
    return root
  },[query,draft.files])
  function save() {
    const path=name.trim(), old=draft.active
    if (!path || path.length>240 || path.split('/').some(s=>!s || s==='.' || s==='..' || /[\\:*?"<>|\x00-\x1f]/.test(s))) {setError('Enter a valid relative file path.');return}
    const others=draft.files.filter(f=>operation==='new' || f.path!==old)
    const key=path.toLowerCase()
    if(others.some(f=>{const p=f.path.toLowerCase();return p===key || p.startsWith(key+'/') || key.startsWith(p+'/')})) {setError('That file or directory already exists.');return}
    const rename=(values:string[])=>values.map(p=>p===old?path:p)
    const create=operation==='new'
    updateDraft({files:create?[...others,{path,content:''}]:draft.files.map(f=>f.path===old?{...f,path}:f),active:path,
      tabs:create?[...draft.tabs,path]:rename(draft.tabs),selected:create?draft.selected:rename(draft.selected),changed:[...new Set([...(create?draft.changed:rename(draft.changed)),path])]})
    setOperation(null)
  }
  function remove() {
    const path=draft.active
    if(!window.confirm('Delete '+path+' from this workspace?'))return
    const files=draft.files.filter(f=>f.path!==path), tabs=draft.tabs.filter(p=>p!==path)
    updateDraft({files,tabs,active:tabs.at(-1)??'',changed:[...new Set([...draft.changed,path])], selected:draft.selected.filter(p=>p!==path)})
  }
  function nodes(node:Tree,prefix:string):React.ReactNode {
    return <ul className="space-y-0.5">{Array.from(node.folders).map(([dir,child])=>{
      const path=prefix+dir+'/', closed=collapsed.includes(path) && !query
      return <li key={path}><div className="flex items-center">
        <button className="flex min-w-0 flex-1 items-center gap-1 py-1 text-left" aria-expanded={!closed} onClick={()=>setCollapsed(closed?collapsed.filter(p=>p!==path):[...collapsed,path])}>
          {closed?<ChevronRight size={13}/>:<ChevronDown size={13}/>}<Folder size={13}/><span className="truncate">{dir}</span></button>
        <button title={'Analyze '+path} aria-label={'Analyze package '+path} disabled={busy} className="px-1 text-muted-foreground hover:text-primary" onClick={()=>onPackage(draft.files.filter(f=>f.path.startsWith(path)&&f.path.endsWith('.java')).map(f=>f.path))}>▷</button>
      </div>{!closed && <div className="ml-2 border-l pl-2">{nodes(child,path)}</div>}</li>
    })}{node.files.map(path=><li key={path} className={'flex items-center gap-1 rounded px-1 '+(draft.active===path?'bg-primary/10 text-primary':'')}>
      <input aria-label={'Select '+path} type="checkbox" checked={draft.selected.includes(path)} onChange={e=>updateDraft({selected:e.target.checked?[...draft.selected,path]:draft.selected.filter(p=>p!==path)})}/>
      <button className="flex min-w-0 flex-1 items-center gap-1.5 py-1.5 text-left" title={path} onClick={()=>openFile(path)}><FileCode2 size={14}/><span className="truncate">{path.split('/').at(-1)}</span>{draft.changed.includes(path)&&' •'}</button>
    </li>)}</ul>
  }
  return <aside aria-label="File explorer" className="min-h-0 overflow-auto border-r bg-card p-2 text-xs" style={{resize:'horizontal',width:205,minWidth:145,maxWidth:'35%'}}>
    <div className="flex items-center justify-between"><b>Explorer</b><div className="flex">
      {(['new','rename'] as const).map(op=><Button key={op} aria-label={op==='new'?'New file':'Rename file'} size="icon" disabled={busy || (op==='rename'&&!draft.active)} onClick={()=>{setOperation(op);setName(op==='new'?'':draft.active);setError('')}}>{op==='new'?<Plus size={13}/>:<Pencil size={13}/>}</Button>)}
      <Button size="icon" disabled={busy||!draft.active} aria-label="Delete file" onClick={remove}><Trash2 size={13}/></Button>
    </div></div>
    {operation && <form className="my-2 space-y-1" onSubmit={e=>{e.preventDefault();save()}}><Input autoFocus aria-label="Relative file path" value={name} onChange={e=>setName(e.target.value)} /><button>Save</button> <button type="button" onClick={()=>setOperation(null)}>Cancel</button>{error&&<p role="alert">{error}</p>}</form>}
    <Input className="my-2 h-7 w-full" aria-label="Search files" placeholder="Find file…" value={query} onChange={e=>setQuery(e.target.value)}/>
    {nodes(tree,'')}
  </aside>
}

