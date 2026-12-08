import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
export interface Settings { theme: 'light' | 'dark'; fontSize: number; wordWrap: boolean }
const KEY = 'acr.settings.v1'
const defaults = (): Settings => ({ theme: window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light', fontSize: 14, wordWrap: false })

function load(): Settings {
  try { const raw = localStorage.getItem(KEY); if (raw) return { ...defaults(), ...(JSON.parse(raw) as Partial<Settings>) } } catch { /* storage unavailable or corrupt */ }
  return defaults()
}

interface Ctx { settings: Settings; update: (p: Partial<Settings>) => void; toggleTheme: () => void }
const SettingsContext = createContext<Ctx | null>(null)

export function SettingsProvider({ children }: { children: ReactNode }) {
  const [settings, setSettings] = useState<Settings>(load)
  useEffect(() => { document.documentElement.classList.toggle('dark', settings.theme === 'dark') }, [settings.theme])
  const update = useCallback((p: Partial<Settings>) => setSettings((s) => { const n = { ...s, ...p }; try { localStorage.setItem(KEY, JSON.stringify(n)) } catch { /* ignore */ } return n }), [])
  const toggleTheme = useCallback(() => update({ theme: settings.theme === 'dark' ? 'light' : 'dark' }), [settings.theme, update])
  const value = useMemo(() => ({ settings, update, toggleTheme }), [settings, update, toggleTheme])
  return <SettingsContext.Provider value={value}>{children}</SettingsContext.Provider>
}

export function useSettings() {
  const c = useContext(SettingsContext)
  if (!c) throw new Error('useSettings must be used inside SettingsProvider')
  return c
}
