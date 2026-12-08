import { BarChart3, Code2, Languages, Menu, Moon, Sun, X } from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import { useHealth } from '@/hooks/useReview'
import { useSettings } from '@/lib/settings'
import { Button } from '@/components/ui/button'
import { Tooltip } from '@/components/ui/tooltip'
import { cn } from '@/lib/utils'

const NAV = [
  { to: '/', label: 'Code Review', icon: Code2, end: true },
  { to: '/translator', label: 'Code Translator', icon: Languages },
]

export function AppShell() {
  const { settings, toggleTheme } = useSettings()
  const [open, setOpen] = useState(false)
  const health = useHealth()

  return (
    <div className="flex h-full bg-background">
      {/* Compact navigation rail */}
      <aside className={cn('fixed inset-y-0 left-0 z-40 w-[60px] shrink-0 flex-col border-r border-border bg-sidebar-bg text-foreground md:static md:flex', open ? 'flex' : 'hidden')} aria-label="Primary">
        {/* Logo icon */}
        <div className="flex h-14 items-center justify-center px-2">
          <BarChart3 className="h-6 w-6 text-primary" />
          <button className="ml-auto md:hidden" aria-label="Close menu" onClick={() => setOpen(false)}><X className="h-4 w-4" /></button>
        </div>

        {/* Navigation icons */}
        <nav className="flex-1 space-y-1 px-2 py-4">
          {NAV.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              aria-label={label}
              to={to}
              end={end}
              onClick={() => setOpen(false)}
              className={({ isActive }) => cn(
                'flex items-center justify-center rounded-lg p-2 transition-colors',
                isActive
                  ? 'bg-primary/10 text-foreground'
                  : 'text-muted-foreground hover:bg-white/5 hover:text-foreground'
              )}
            >
              <Tooltip label={label}>
                <Icon className="h-5 w-5" />
              </Tooltip>
            </NavLink>
          ))}
        </nav>

        {/* Theme toggle at bottom */}
        <div className="px-2 pb-4">
          <Tooltip label={settings.theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}>
            <Button
              variant="ghost"
              size="icon"
              className="h-9 w-9"
              aria-label={settings.theme === "dark" ? "Switch to light theme" : "Switch to dark theme"} onClick={toggleTheme}
            >
              {settings.theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
          </Tooltip>
        </div>
      </aside>

      {/* Main content area */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Mobile menu button */}
        <header className="flex h-14 shrink-0 items-center gap-3 border-b border-border bg-card px-4 md:hidden">
          <Button variant="ghost" size="icon" className="md:hidden" aria-label="Open menu" onClick={() => setOpen(true)}><Menu className="h-4 w-4" /></Button>
          <h1 className="text-sm font-semibold">Verfes</h1>
        </header>

        {/* Backend error banner */}
        {health.isError && <div role="alert" className="border-b border-sev-high/30 bg-sev-high/10 px-4 py-2 text-xs text-sev-high">The backend is unreachable. Start it (see README) and this banner will clear automatically.</div>}

        {/* Main content */}
        <main className="min-h-0 flex-1 overflow-auto"><Outlet /></main>
      </div>
    </div>
  )
}
