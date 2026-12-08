import { expect, test } from '@playwright/test'

// Needs the backend (8080) and frontend (5173) running locally. Static-only tests need no AI key.
test.describe('code review workspace', () => {
  test('opens directly on the workspace with no login and a History link', async ({ page }) => {
    await page.goto('/')
    await expect(page.getByRole('button', { name: 'Analyze code' })).toBeVisible()
    await expect(page.getByText(/sign in|log in|register/i)).toHaveCount(0)
    await expect(page.getByRole('link', { name: 'Review history' })).toBeVisible()
  })

  test('static analysis of a sample: progress, issues, highlight, diff, exports', async ({ page }) => {
    await page.goto('/')
    await page.getByLabel('Load sample').selectOption('BankAccount.java')
    await page.getByLabel('Analysis mode').selectOption('STATIC_ONLY')
    await page.getByRole('button', { name: 'Analyze code' }).click()
    await expect(page.getByRole('list', { name: 'Issues' })).toBeVisible({ timeout: 60_000 })
    await page.getByRole('list', { name: 'Issues' }).getByRole('button').first().click()
    await expect(page.locator('.highlight-line').first()).toBeVisible()
    await expect(page.getByRole('article')).toBeVisible()
    const [pdf] = await Promise.all([page.waitForEvent('download'), page.getByRole('link', { name: /PDF/ }).click()])
    expect(pdf.suggestedFilename()).toMatch(/\.pdf$/)
    const [json] = await Promise.all([page.waitForEvent('download'), page.getByRole('link', { name: /JSON/ }).click()])
    expect(json.suggestedFilename()).toMatch(/\.json$/)
  })

  test('empty code is rejected before calling the backend', async ({ page }) => {
    await page.goto('/')
    await page.getByRole('button', { name: 'Analyze code' }).click()
    await expect(page.getByText('Enter or upload some Java code first.')).toBeVisible()
  })

  test('theme switch', async ({ page }) => {
    await page.goto('/')
    await page.getByRole('button', { name: /Switch to (dark|light) theme/ }).click()
    await expect(page.locator('html')).toHaveClass(/dark|^$/)
  })

  test('reviews a cross-file cycle and opens the finding at its source', async ({page}) => {
    await page.goto('/')
    await page.getByLabel('Source input').selectOption('Multiple Files')
    await page.getByLabel('Load sample').selectOption('CircularDependencies')
    await page.getByText(/^CircularDependencies.*2 files/).waitFor()
    await page.getByRole('button',{name:'Analyze project',exact:true}).click()
    await page.getByRole('button',{name:/Circular source dependency/}).click({timeout:60000})
    await expect(page.locator('.highlight-line').first()).toBeVisible()
    await expect(page.getByRole('article')).toContainText('DEPENDENCY_CYCLE')
    const zip=page.waitForEvent('download')
    await page.getByRole('button',{name:'Download project ZIP'}).click()
    expect((await zip).suggestedFilename()).toBe('project.zip')
  })

  test('translator offers ten source and target languages and swaps without submitting', async ({page})=>{
    await page.goto('/translator')
    const source=page.getByLabel('Source language'), target=page.getByLabel('Target language')
    await expect(source.locator('option')).toHaveCount(10)
    await expect(target.locator('option')).toHaveCount(10)
    await page.getByLabel('Load translation sample').selectOption('python')
    await target.selectOption('rust')
    await page.getByLabel('Swap languages').click()
    await expect(source).toHaveValue('rust')
    await expect(target).toHaveValue('python')
  })
})
