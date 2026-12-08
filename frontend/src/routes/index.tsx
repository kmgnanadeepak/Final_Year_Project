import { lazy, Suspense } from 'react'
import { createBrowserRouter, Link } from 'react-router-dom'
import { AppShell } from '@/layouts/AppShell'
import { Skeleton } from '@/components/ui/misc'

const lazyPage = (f: () => Promise<{ default: React.ComponentType }>) => { const C = lazy(f); return <Suspense fallback={<div className="p-6"><Skeleton className="h-64" /></div>}><C /></Suspense> }
const NotFound = () => <div className="p-10 text-center"><p className="text-lg font-semibold">Page not found</p><Link to="/" className="text-primary hover:underline">Back to overview</Link></div>

export const routes = [{
  path: '/', element: <AppShell />, children: [
    { index: true, element: lazyPage(() => import('@/pages/WorkspacePage')) },
    { path: 'translator', element: lazyPage(() => import('@/pages/TranslatorPage')) },
    { path: 'history', element: lazyPage(() => import('@/pages/HistoryPage')) },
    { path: 'reviews/:id', element: lazyPage(() => import('@/pages/ReviewPage')) },
    { path: 'evaluation', element: lazyPage(() => import('@/pages/EvaluationPage')) },
    { path: 'help', element: lazyPage(() => import('@/pages/HelpPage')) },
    { path: '*', element: <NotFound /> },
  ],
}]
export const createRouter = () => createBrowserRouter(routes)
