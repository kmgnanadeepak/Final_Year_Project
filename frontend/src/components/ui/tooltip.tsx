import * as T from '@radix-ui/react-tooltip'
import type { ReactNode } from 'react'

export function Tooltip({ label, children }: { label: string; children: ReactNode }) {
  return (
    <T.Provider delayDuration={200}>
      <T.Root>
        <T.Trigger asChild>{children}</T.Trigger>
        <T.Portal><T.Content sideOffset={6} className="z-50 max-w-xs rounded-md bg-navy px-2 py-1 text-xs text-white shadow">{label}</T.Content></T.Portal>
      </T.Root>
    </T.Provider>
  )
}
