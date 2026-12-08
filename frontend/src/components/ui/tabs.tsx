import * as T from '@radix-ui/react-tabs'
import type { ReactNode } from 'react'
import { cn } from '@/lib/utils'

export const Tabs = T.Root
export const TabsContent = ({ className, ...p }: T.TabsContentProps) => <T.Content className={cn('mt-3', className)} {...p} />
export const TabsList = ({ className, ...p }: T.TabsListProps) => <T.List className={cn('inline-flex items-center gap-1 rounded-md bg-muted p-1', className)} {...p} />
export const TabsTrigger = ({ className, children, ...p }: T.TabsTriggerProps & { children: ReactNode }) => (
  <T.Trigger className={cn('rounded px-3 py-1 text-xs font-medium text-muted-foreground data-[state=active]:bg-card data-[state=active]:text-foreground data-[state=active]:shadow-sm', className)} {...p}>{children}</T.Trigger>
)
