import { expect, test } from '@playwright/test';

test.beforeEach(async ({ page }, testInfo) => {
  const problems = [];
  page.on('pageerror', (e) => problems.push(`page error: ${e.message}`));
  page.on('console', (m) => m.type() === 'error' && problems.push(`console error: ${m.text()}`));
  page.on('response', (r) => r.status() >= 500 && problems.push(`HTTP ${r.status()} ${r.url()}`));
  testInfo.problems = problems;
});

test.afterEach(async ({ page: _page }, testInfo) => {
  expect(testInfo.problems).toEqual([]);
});

test('runs the default program and visits every tab', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: /SPEEK Playground/ })).toBeVisible();
  await expect(page.getByTestId('program-output')).toHaveText('Hello, Sitare!\n2 + 3 = 5');

  await page.getByRole('tab', { name: /Tokens/ }).click();
  await expect(page.getByRole('table')).toContainText('IDENTIFIER');

  await page.getByRole('tab', { name: 'AST' }).click();
  await expect(page.getByTestId('ast-tree').locator('svg')).toBeVisible();
  await expect(page.getByTestId('ast-tree')).toContainText('Define');

  await page.getByRole('tab', { name: 'Output' }).click();
  await expect(page.getByTestId('program-output')).toBeVisible();
});

test('every example runs without errors', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByTestId('program-output')).toBeVisible();
  const select = page.getByLabel('Load an example');
  const ids = await select.locator('option:not([disabled])').evaluateAll((options) => options.map((o) => o.value));
  expect(ids.length).toBeGreaterThanOrEqual(12);
  for (const id of ids) {
    const response = page.waitForResponse('**/api/run');
    await select.selectOption(id);
    const body = await (await response).json();
    expect(body.errors, id).toEqual([]);
    await expect(page.getByTestId('program-output')).toHaveText(body.output);
  }
});

test('errors are listed, underlined and clickable', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByTestId('program-output')).toBeVisible();
  await page.locator('.cm-content').click();
  await page.keyboard.press('Control+End');
  await page.keyboard.type('\nsay mystery');
  await page.keyboard.press('Control+Enter');
  const jump = page.getByRole('button', { name: 'Line 12, column 5' });
  await expect(jump).toBeVisible();
  await expect(page.locator('.cm-lintRange-error')).toHaveCount(1);
  await jump.click();
  await expect(page.locator('.cm-content')).toBeFocused();
});

test('share link reopens the same program', async ({ page, context }) => {
  await context.grantPermissions(['clipboard-read', 'clipboard-write']);
  await page.goto('/');
  await page.getByLabel('Load an example').selectOption('07-while');
  await expect(page.getByTestId('program-output')).toContainText('Liftoff!');
  await page.getByRole('button', { name: 'Copy a share link' }).click();
  await expect(page.getByRole('status')).toBeVisible();
  const url = page.url();
  expect(url).toContain('#code=');

  const fresh = await context.newPage();
  await fresh.goto(url);
  await expect(fresh.getByTestId('program-output')).toContainText('Liftoff!');
});

test('reference panel and theme toggle work', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('button', { name: 'Language reference' }).click();
  await expect(page.getByRole('heading', { name: 'Language reference' })).toBeVisible();
  await page.getByRole('button', { name: 'Close reference' }).click();
  await expect(page.getByRole('heading', { name: 'Language reference' })).toBeHidden();

  const html = page.locator('html');
  const wasDark = (await html.getAttribute('class'))?.includes('dark') ?? false;
  await page.getByRole('button', { name: wasDark ? 'Switch to light mode' : 'Switch to dark mode' }).click();
  await expect(html).toHaveClass(wasDark ? '' : /dark/);
  await expect(page.getByRole('link', { name: 'Source code on GitHub' }))
    .toHaveAttribute('href', 'https://github.com/arjunkadampatil/speek-lang');
});

test('the API docs and health endpoints are up', async ({ request }) => {
  expect((await request.get('/api/health')).ok()).toBe(true);
  expect((await request.get('http://localhost:8080/api/openapi.json')).ok()).toBe(true);
});
