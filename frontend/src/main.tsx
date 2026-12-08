import { QueryClientProvider } from '@tanstack/react-query'
import { loader } from '@monaco-editor/react'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router-dom'
import { queryClient } from '@/lib/query'
import { SettingsProvider } from '@/lib/settings'
import { ToastProvider } from '@/lib/toast'
import { createRouter } from '@/routes'
import './styles/index.css'

loader.config({ paths: { vs: `${window.location.origin}${import.meta.env.BASE_URL}monaco/vs` } })

createRoot(document.getElementById('root') as HTMLElement).render(
  <StrictMode>
    <SettingsProvider><QueryClientProvider client={queryClient}><ToastProvider><RouterProvider router={createRouter()} /></ToastProvider></QueryClientProvider></SettingsProvider>
  </StrictMode>,
)
