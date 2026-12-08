import type { HTMLAttributes, ReactNode } from 'react'
import { cn } from '@/lib/utils'

export const Card = ({ className, ...p }: HTMLAttributes<HTMLDivElement>) => <div className={cn('rounded-lg border bg-card', className)} {...p} />
export const CardHeader = ({ title, action, className }: { title: ReactNode; action?: ReactNode; className?: string }) => (
  <div className={cn('flex items-center justify-between gap-2 border-b px-4 py-3', className)}><h3 className="text-sm font-semibold">{title}</h3>{action}</div>
)
export const CardBody = ({ className, ...p }: HTMLAttributes<HTMLDivElement>) => <div className={cn('p-4', className)} {...p} />
