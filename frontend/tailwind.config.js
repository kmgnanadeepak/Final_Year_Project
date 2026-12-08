/** @type {import('tailwindcss').Config} */
export default {
  darkMode: ['class'],
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      fontFamily: { sans: ['Inter', 'ui-sans-serif', 'system-ui', 'sans-serif'], mono: ['JetBrains Mono', 'ui-monospace', 'SFMono-Regular', 'Menlo', 'monospace'] },
      colors: {
        background: 'hsl(var(--background))',
        foreground: 'hsl(var(--foreground))',
        card: 'hsl(var(--card))',
        'sidebar-bg': 'hsl(var(--sidebar-bg))',
        'panel-bg': 'hsl(var(--panel-bg))',
        'editor-bg': 'hsl(var(--editor-bg))',
        'elevated-bg': 'hsl(var(--elevated-bg))',
        'input-bg': 'hsl(var(--input-bg))',
        border: 'hsl(var(--border))',
        muted: 'hsl(var(--muted))',
        'muted-foreground': 'hsl(var(--muted-foreground))',
        primary: 'hsl(var(--primary))',
        'primary-foreground': 'hsl(var(--primary-foreground))',
        ai: 'hsl(var(--ai))',
        navy: 'hsl(var(--navy))',
        'analyze-btn': 'hsl(var(--analyze-btn))',
        sev: {
          critical: 'hsl(var(--sev-critical))',
          high: 'hsl(var(--sev-high))',
          medium: 'hsl(var(--sev-medium))',
          low: 'hsl(var(--sev-low))',
          info: 'hsl(var(--sev-info))',
          ok: 'hsl(var(--ok))'
        },
      },
      borderRadius: {
        lg: '0.75rem',
        md: '0.5rem',
        sm: '0.375rem',
      },
      spacing: {
        '18': '4.5rem',
      },
    },
  },
  plugins: [],
}
