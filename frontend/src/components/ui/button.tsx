import { cva, type VariantProps } from 'class-variance-authority'
import { forwardRef, type ButtonHTMLAttributes } from 'react'
import { cn } from '@/lib/utils'

const variants = cva('inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-md text-sm font-medium transition-colors disabled:pointer-events-none disabled:opacity-50', {
  variants: {
    variant: {
      primary: 'bg-primary text-primary-foreground hover:bg-primary/90', ai: 'bg-ai text-white hover:bg-ai/90', outline: 'border bg-card hover:bg-muted',
      ghost: 'hover:bg-muted', danger: 'bg-sev-high text-white hover:bg-sev-high/90',
    },
    size: { sm: 'h-8 px-3 text-xs', md: 'h-9 px-4', icon: 'h-8 w-8' },
  },
  defaultVariants: { variant: 'outline', size: 'md' },
})

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement>, VariantProps<typeof variants> {}
export const Button = forwardRef<HTMLButtonElement, ButtonProps>(({ className, variant, size, type = 'button', ...p }, ref) => <button ref={ref} type={type} className={cn(variants({ variant, size }), className)} {...p} />)
Button.displayName = 'Button'
