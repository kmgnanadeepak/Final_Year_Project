# Frontend Explanation

**Project:** Verfes - AI-Powered Code Review Platform  
**Date:** December 8, 2026

**Note:** This document provides a comprehensive overview of the React/TypeScript frontend. For detailed component-by-component analysis, refer to the subagent exploration output which documented all components, hooks, and interactions.

---

## Part 1: Frontend Folder Structure

### Root Structure

```
src/
├── components/          # Reusable UI components
│   ├── Badges.tsx      # Severity, source, status badges
│   └── ui/             # UI component library
│       ├── button.tsx
│       ├── card.tsx
│       ├── dialog.tsx
│       ├── misc.tsx
│       ├── tabs.tsx
│       └── tooltip.tsx
├── features/           # Feature-specific components
│   ├── review/         # Code review components
│   ├── translation/    # Translation components
│   └── workspace/      # Workspace components
├── hooks/              # Custom React hooks
├── layouts/            # Layout components
├── lib/                # Utilities and configurations
├── pages/              # Page components (routes)
├── routes/             # Routing configuration
├── samples/            # Sample Java files
├── translation-samples/ # Sample files for translation
├── styles/             # Global styles
├── test/               # Test files
├── types/              # TypeScript type definitions
└── main.tsx            # Application entry point
```

---

## Part 2: Navigation and Routing

### React Router Configuration

**File:** `src/routes/index.tsx`

**Routes:**
- `/` → WorkspacePage (default, code review)
- `/translator` → TranslatorPage
- `/history` → HistoryPage
- `/reviews/:id` → ReviewPage
- `/evaluation` → EvaluationPage
- `/help` → HelpPage
- `*` → NotFound (404)

**Lazy Loading:** All routes use React.lazy() for code splitting

### Navigation Structure

**AppShell (src/layouts/AppShell.tsx):**
- Sidebar navigation rail (desktop) / drawer (mobile)
- Navigation items:
  - Code Review (→ `/`)
  - Code Translator (→ `/translator`)
  - Theme toggle (light/dark)

**Navigation Flow:**
1. User starts at WorkspacePage (/)
2. Can navigate to TranslatorPage (/translator)
3. Can navigate to HistoryPage (/history) via link
4. From History, click review → navigates to ReviewPage (/reviews/:id)
5. Settings and Help accessible but not in main nav

---

## Part 3: State Management

### State Management Approaches

**1. React Query (@tanstack/react-query)**
- **File:** `src/lib/query.ts`
- **Purpose:** Server state management
- **Configuration:**
  - Retry logic: max 2 attempts for non-4xx errors
  - No refetch on window focus
  - 5-second stale time
- **Used for:** All API calls (reviews, capabilities, health, evaluation)

**2. Context API**
- **SettingsContext** (`src/lib/settings.tsx`):
  - User preferences (theme, fontSize, wordWrap)
  - Stored in localStorage
  - Persists across sessions
- **ToastContext** (`src/lib/toast.tsx`):
  - Toast notifications
  - Auto-dismiss after 5 seconds

**3. Custom External Store**
- **Workspace Draft** (`src/lib/workspace.ts`):
  - Custom external store with pub/sub pattern
  - Manages workspace files, tabs, active file, selections
  - Uses `useSyncExternalStore` hook
  - No persistence (session-only)

**4. Local Component State**
- Form inputs, UI toggles, modal states
- Selection states (selected issue, file, etc.)
- Temporary UI states (loading, error messages)

### Key Hooks

**File:** `src/hooks/useReview.ts`

**Hooks:**
- `useReviewResult(id)` - Polls review status until complete, then loads detail
- `useCapabilities()` - Fetches system capabilities (cached 60s)
- `useHealth()` - Health check (polls every 15s, no retry)

---

## Part 4: Key Pages

### WorkspacePage

**File:** `src/pages/WorkspacePage.tsx`

**Purpose:** Main code review workspace

**Features:**
- Input modes: Single File, Multiple Files, ZIP Project, GitHub Repository
- File management: File explorer with tree view, create/rename/delete
- Code editor: Monaco-based with Java highlighting
- Analysis modes: Static Only, AI Only, Hybrid
- Project analysis: Analyze individual files, selected files, or entire project
- Results panel: Issue filtering, severity cards, detailed issue view
- Undo/Redo: Apply corrections with undo capability
- Export: Download files or project as ZIP

**State:** Custom workspace draft store + React Query for analysis results

---

### ReviewPage

**File:** `src/pages/ReviewPage.tsx`

**Purpose:** View detailed results of a completed review

**Features:**
- Three tabs:
  1. Code & Issues - Side-by-side code editor with issue highlighting
  2. Overview - Summary, recommendations, distribution charts
  3. Analysis Details - Static analyzer info, AI analysis info, limitations
- Export options: JSON, PDF, source code download
- Delete: Delete review with confirmation dialog
- Issue navigation: Click issue to highlight in editor

**State:** React Query for review data, local state for selection

---

### TranslatorPage

**File:** `src/pages/TranslatorPage.tsx`

**Purpose:** Translate code between programming languages

**Features:**
- Language support: Dynamic registry from backend
- File management: Multiple source files, batch translation
- Split view: Source editor + translated editor (resizable)
- Translation scope: Current file, selected files, all files
- Translation details: Changes, dependencies, unsupported constructs, warnings
- Import: From Code Review workspace, upload files/ZIP
- Export: Download translated files as ZIP
- Polling: Real-time progress updates

**State:** Local state for files, outputs, job status; polling for translation progress

---

### HistoryPage

**File:** `src/pages/HistoryPage.tsx`

**Purpose:** Browse and manage review history

**Features:**
- Filtering: Search by filename, filter by status/mode
- Sorting: By date, filename, issues, duration (asc/desc)
- Pagination: 10 items per page
- Actions: View, export (JSON/PDF), delete individual reviews
- Bulk actions: Clear all history with confirmation

**State:** React Query with pagination, local state for filters

---

### SettingsPage

**File:** `src/pages/SettingsPage.tsx`

**Purpose:** Configure application and view server status

**Features:**
- Interface settings (browser-local):
  - Theme (light/dark)
  - Editor font size (10-24px)
  - Word wrap toggle
- Server status (read-only):
  - Application version
  - Static analyzer availability
  - AI provider configuration
- Danger zone: Clear all review history

**State:** Settings context for UI, React Query for server info

---

### EvaluationPage

**File:** `src/pages/EvaluationPage.tsx`

**Purpose:** Academic evaluation dashboard

**Features:**
- Experiment management: Run new experiments, view past results
- Charts: Precision/Recall/F1 bar chart comparison
- Results table: TP/FP/FN, metrics, token usage
- Per-category breakdown: Category-specific TP/FP/FN
- Manual rubric: Human-entered quality scores
- Configuration: Dataset info, execution details
- Polling: Real-time progress during experiment runs

**State:** React Query for experiments and status, local state for form inputs

---

## Part 5: Feature Components

### CodeEditor

**File:** `src/features/review/CodeEditor.tsx`

**Purpose:** Monaco Editor wrapper with custom theming and issue highlighting

**Features:**
- Custom dark theme matching design system
- Java syntax highlighting (supports other languages too)
- Issue markers (squiggle underlines) based on severity
- Line highlighting for selected issue
- Configurable font size and word wrap
- Read-only or editable modes

**Monaco Configuration:**
- Custom theme defined via `defineTheme`
- Uses `setModelMarkers` for issue decorations
- Uses `deltaDecorations` for line highlighting
- No minimap, folding enabled, bracket colorization

---

### IssueList

**File:** `src/features/review/IssueList.tsx`

**Purpose:** Accordion-style list of issues with inline expansion

**Features:**
- Collapsible issue items
- Severity badge, source badge, category display
- Line number indicator
- Inline expansion shows IssueDetail
- Scrollable container

---

### IssueDetail

**File:** `src/features/review/IssueDetail.tsx`

**Purpose:** Detailed view of a single issue with action buttons

**Features:**
- Displays: explanation, root cause, potential impact, evidence, recommendation
- Shows assumptions and provenance
- Original code snippet
- Suggested correction with diff view
- Actions: Copy, download snippet, preview corrected file, download corrected file, apply to editor
- AI warnings for potential issues

---

### ModeSelector

**File:** `src/features/review/ModeSelector.tsx`

**Purpose:** Radio group for selecting analysis mode

**Features:**
- Three modes: Static Only, AI Only, Hybrid
- Icons and descriptions for each mode
- Disabled state for AI modes when not available
- Visual selection state

---

### ResultsPanel

**File:** `src/features/review/ResultsPanel.tsx`

**Purpose:** Right-hand panel showing analysis results

**Features:**
- Progress stages while running
- Severity summary cards (Total, High, Medium, Low, Info)
- Three tabs: Issues, Summary, Details
- Search and filter (severity, category, source)
- Export buttons (JSON, PDF)
- Status message display

---

### FileExplorer

**File:** `src/features/workspace/FileExplorer.tsx`

**Purpose:** Tree view of workspace files

**Features:**
- Hierarchical folder/file tree
- Search/filter files
- Collapse/expand folders
- File selection checkboxes
- Create/rename/delete files
- Package-level analysis trigger
- Changed file indicator (•)

---

### WorkspaceImports

**File:** `src/features/workspace/WorkspaceImports.tsx`

**Purpose:** Import files from various sources

**Features:**
- Single file upload
- Multiple files upload
- ZIP project upload
- Folder upload
- GitHub repository import (with branch selection)
- Sample code loader
- File eligibility filtering (excludes build artifacts, node_modules, etc.)

---

## Part 6: API Communication

### API Client

**File:** `src/lib/api.ts`

**Base URL:**
```typescript
BASE = (import.meta.env.VITE_API_BASE as string | undefined) ?? ''
```

**All requests go to:** `${BASE}/api/v1{path}`

**Request Function:**
- Wraps `fetch` with error handling
- Automatic JSON content-type (except FormData)
- Custom `ApiError` class with status, code, message, details
- Network error detection

### API Endpoints Used

**Health & Capabilities:**
- GET /health
- GET /system/capabilities

**Reviews:**
- POST /reviews
- GET /reviews/:id/status
- GET /reviews/:id
- GET /reviews (with filters)
- DELETE /reviews/:id
- DELETE /reviews

**Dashboard:**
- GET /dashboard/summary
- GET /dashboard/statistics

**Evaluation:**
- GET /evaluation/experiments
- GET /evaluation/status
- POST /evaluation/experiments

**Workspaces:**
- POST /workspaces
- PUT /workspaces/:id
- POST /workspaces/zip
- POST /workspaces/export
- POST /workspaces/github/info
- POST /workspaces/github

**Translations:**
- GET /translations/languages
- POST /translations
- GET /translations/:id
- DELETE /translations/:id

**Exports:**
- GET /reviews/:id/export/json
- GET /reviews/:id/export/pdf

### Error Handling

- Network errors: Custom error message
- HTTP errors: Parse error body from JSON
- 4xx errors: No retry (client error)
- 5xx errors: Retry up to 2 times

### Loading States

- React Query `isLoading`, `isError` states
- Skeleton components for placeholder
- Progress indicators for long-running operations

---

## Part 7: Monaco Editor Integration

### Configuration

**Initialization** (`src/main.tsx`):
```typescript
loader.config({ 
  paths: { vs: `${window.location.origin}${import.meta.env.BASE_URL}monaco/vs` } 
})
```

Monaco files are copied from `node_modules/monaco-editor` to `public/monaco/vs` via npm script.

### Custom Dark Theme

**Base:** `vs-dark`

**Custom token colors:**
- Keywords: Blue (#3B82F6)
- Strings: Orange (#F97316)
- Numbers: Amber (#F59E0B)
- Comments: Gray italic (#6B7280)
- Types: Light blue (#60A5FA)
- Identifiers: Light gray (#E5E7EB)

### Issue Markers

**Uses:** `monaco.editor.setModelMarkers`

**Severity mapping:**
- CRITICAL/HIGH → Error
- MEDIUM → Warning
- LOW → Info
- INFO → Hint

**Message format:** `[SEVERITY] title`

### Line Highlighting

**Uses:** `editor.deltaDecorations`

**Features:**
- Highlights selected issue's line range
- Custom CSS class `.highlight-line` (orange background + left border)
- Auto-reveals line in center when selected

### Editor Options

- Font: JetBrains Mono
- Font size: Configurable (10-24px, default 14px)
- Word wrap: Configurable
- Minimap: Disabled
- Folding: Enabled
- Bracket pair colorization: Enabled
- Automatic layout: Enabled

### Diff Editor

**File:** `src/features/review/DiffView.tsx`

**Features:**
- Side-by-side comparison
- Original vs suggested code
- Read-only
- Same theming as main editor

---

## Part 8: UI Components Library

### Radix UI Components Used

**@radix-ui/react-dialog:**
- Wrapped in `src/components/ui/dialog.tsx`
- Modal dialogs with overlay
- Used for confirmations (delete, clear history)

**@radix-ui/react-tabs:**
- Wrapped in `src/components/ui/tabs.tsx`
- Tab navigation in ReviewPage and ResultsPanel
- Styled with Tailwind

**@radix-ui/react-tooltip:**
- Wrapped in `src/components/ui/tooltip.tsx`
- Hover tooltips for navigation icons
- 200ms delay, navy background

### Custom UI Components

**Button** (`src/components/ui/button.tsx`):
- Variants: primary, ai, outline, ghost, danger
- Sizes: sm, md, icon
- Uses class-variance-authority (CVA)
- Disabled states handled

**Card** (`src/components/ui/card.tsx`):
- Card, CardHeader, CardBody
- Used throughout for content grouping
- Simple div wrappers with borders

**Input/Select** (`src/components/ui/misc.tsx`):
- Styled form inputs
- Full-width, rounded, border
- Dark mode support

**Skeleton** (`src/components/ui/misc.tsx`):
- Loading placeholder
- Animated pulse effect
- Gray background

**EmptyState/ErrorState** (`src/components/ui/misc.tsx`):
- Consistent empty/error display
- Icons (Inbox, AlertTriangle)
- Action buttons support

### Badge Components

**File:** `src/components/Badges.tsx`

**SeverityBadge:**
- Color-coded by severity (CRITICAL, HIGH, MEDIUM, LOW, INFO)
- Uses HSL color variables from CSS

**SourceBadge:**
- Indicates finding source (PMD, Checkstyle, AST, AI, Hybrid)
- AI/Hybrid uses orange theme

**StatusBadge:**
- Review status (COMPLETED, PARTIALLY_COMPLETED, FAILED, PENDING, PROCESSING)
- Color-coded by status

**Pill:**
- Generic pill for metadata
- Muted background

---

## Part 9: Styling Approach

### Tailwind CSS

- Utility-first CSS framework
- Custom config in `tailwind.config.js`
- Dark mode via class strategy

### CSS Variables

**File:** `src/styles/index.css`

**HSL color system for theming:**
- Light and dark theme variables
- Custom properties: background, foreground, card, border, primary, ai, severity colors

### Custom CSS

- `.highlight-line` for Monaco editor highlighting
- `.mono-pre` for code snippets
- Custom scrollbar styling
- Dark mode select styling

### Utility Functions

**File:** `src/lib/utils.ts`

- `cn()` - Merges clsx and tailwind-merge for conditional classes
- `humanize()` - Converts snake_case to Title Case
- `fmtMs()`, `fmtDate()`, `pct()` - Formatting utilities
- `replaceLines()` - Line-based code replacement
- `downloadText()` - File download helper

---

## Part 10: Key Workflows

### Code Review Workflow (Single File)

1. User opens WorkspacePage (default route)
2. Selects "Single File" mode
3. Uploads Java file or loads sample
4. Chooses analysis mode (Static/AI/Hybrid)
5. Clicks "Analyze code"
6. API submits review request → returns review ID
7. Frontend polls status endpoint every second
8. When complete, loads full review detail
9. ResultsPanel shows issues with severity cards
10. User clicks issue → highlights in CodeEditor
11. User can view details, copy code, or apply correction
12. Corrections applied via line replacement with undo

### Project Review Workflow

1. User selects "Multiple Files", "ZIP Project", or "GitHub Repository"
2. Imports files via WorkspaceImports
3. FileExplorer shows tree view
4. User selects files (checkboxes)
5. Clicks "Analyze selected" or "Analyze project"
6. API creates workspace and submits project review
7. Polls project review status
8. ProjectResults shows findings across files
9. User can filter by file, severity, source
10. Clicking finding opens file and highlights lines

### Translation Workflow

1. User navigates to /translator
2. Selects source and target languages
3. Uploads source files or loads sample
4. Chooses translation scope (current/selected/all)
5. Clicks "Translate"
6. API starts translation job
7. Frontend polls job status every 700ms
8. Results appear in translated editor
9. User can view details, edit translation, regenerate
10. Download translated files as ZIP

### History Management

1. User navigates to /history
2. Table shows paginated review list
3. User can filter/sort/search
4. Click "View" → navigates to /reviews/:id
5. Click export → downloads JSON/PDF
6. Click delete → confirms and removes from database

---

## Summary

The React/TypeScript frontend is:

- **Component-based:** Clear separation of pages, features, UI components
- **Modern state management:** React Query for server state, Context for app state, custom store for workspace
- **Type-safe:** Comprehensive TypeScript types
- **Accessible:** Radix UI primitives with proper ARIA labels
- **Responsive:** Mobile-friendly with drawer navigation
- **Themed:** Comprehensive dark mode support
- **Monaco-integrated:** Custom theming, issue highlighting, diff view
- **Error-handled:** Consistent error states, retry logic, toast notifications
- **Performant:** Lazy-loaded routes, caching, polling optimization

**For detailed component-by-component analysis, refer to the subagent exploration output which documented all components, hooks, state management, and interactions.**
