import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import App from './App';
import { decodeHash, encodeCode } from './lib/share';

const okResult = {
  output: 'Hello, Sitare!\n2 + 3 = 5',
  tokens: [
    { type: 'SAY', value: 'say', line: 1, column: 1 },
    { type: 'NUMBER', value: '1', line: 1, column: 5 },
    { type: 'NEWLINE', value: '\n', line: 1, column: 6 },
    { type: 'EOF', value: '', line: 1, column: 6 },
  ],
  ast: { type: 'Program', label: '', line: 1, column: 1, children: [] },
  errors: [],
  timeMs: 3,
};

function mockFetch(...bodies) {
  const fn = vi.fn();
  bodies.forEach((body) => fn.mockResolvedValueOnce({ ok: true, status: 200, json: () => Promise.resolve(body) }));
  fn.mockResolvedValue({ ok: true, status: 200, json: () => Promise.resolve(okResult) });
  vi.stubGlobal('fetch', fn);
  return fn;
}

beforeEach(() => {
  localStorage.clear();
  window.history.replaceState(null, '', '/');
});

afterEach(() => vi.unstubAllGlobals());

describe('App', () => {
  it('runs the default example on load and shows the output', async () => {
    const fetch = mockFetch(okResult);
    render(<App />);
    expect(await screen.findByText(/Hello, Sitare!/)).toBeInTheDocument();
    expect(screen.getByText('Ran in 3 ms')).toBeInTheDocument();
    expect(JSON.parse(fetch.mock.calls[0][1].body).code).toContain('define greet');
  });

  it('shows tokens and can hide layout tokens', async () => {
    mockFetch(okResult);
    const user = userEvent.setup();
    render(<App />);
    await screen.findByText(/Hello, Sitare!/);
    await user.click(screen.getByRole('tab', { name: /Tokens/ }));
    const table = screen.getByRole('table');
    expect(within(table).getAllByRole('row')).toHaveLength(5);
    await user.click(screen.getByLabelText(/Hide line and indent tokens/));
    expect(within(table).getAllByRole('row')).toHaveLength(3);
  });

  it('lists errors with their position', async () => {
    mockFetch({
      ...okResult,
      output: '',
      ast: null,
      errors: [{ kind: 'SYNTAX', message: 'Syntax error at line 2, column 3: Expected be', line: 2, column: 3 }],
    });
    const user = userEvent.setup();
    render(<App />);
    expect(await screen.findByText('Expected be')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Line 2, column 3' })).toBeInTheDocument();
    expect(screen.getByText('1 error')).toBeInTheDocument();
    await user.click(screen.getByRole('tab', { name: 'AST' }));
    expect(screen.getByText(/Fix the errors/)).toBeInTheDocument();
  });

  it('loads and runs an example from the menu', async () => {
    const fetch = mockFetch(okResult, okResult);
    const user = userEvent.setup();
    render(<App />);
    await screen.findByText(/Hello, Sitare!/);
    await user.selectOptions(screen.getByLabelText('Load an example'), '07-while');
    expect(fetch).toHaveBeenCalledTimes(2);
    expect(JSON.parse(fetch.mock.calls[1][1].body).code).toContain('Liftoff');
  });

  it('opens code from a share link', async () => {
    window.history.replaceState(null, '', '/' + encodeCode('say "shared"\n'));
    const fetch = mockFetch(okResult);
    render(<App />);
    await screen.findByText(/Hello, Sitare!/);
    expect(JSON.parse(fetch.mock.calls[0][1].body).code).toBe('say "shared"\n');
  });

  it('copies a share link and toggles the theme and reference', async () => {
    mockFetch(okResult);
    const user = userEvent.setup();
    const writeText = vi.spyOn(navigator.clipboard, 'writeText').mockResolvedValue();
    render(<App />);
    await screen.findByText(/Hello, Sitare!/);
    await user.click(screen.getByRole('button', { name: 'Copy a share link' }));
    expect(await screen.findByText('Link copied to clipboard')).toBeInTheDocument();
    expect(decodeHash(new URL(writeText.mock.calls[0][0]).hash)).toContain('define greet');

    await user.click(screen.getByRole('button', { name: 'Switch to dark mode' }));
    expect(document.documentElement).toHaveClass('dark');
    await user.click(screen.getByRole('button', { name: 'Switch to light mode' }));

    await user.click(screen.getByRole('button', { name: 'Language reference' }));
    expect(screen.getByRole('heading', { name: 'Language reference' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Close reference' }));
    expect(screen.queryByRole('heading', { name: 'Language reference' })).not.toBeInTheDocument();
  });

  it('shows a friendly message when the server is unreachable', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    render(<App />);
    expect(await screen.findByRole('alert')).toHaveTextContent('sleeps when idle');
  });

  it('switches tabs with the arrow keys', async () => {
    mockFetch(okResult);
    const user = userEvent.setup();
    render(<App />);
    await screen.findByText(/Hello, Sitare!/);
    screen.getByRole('tab', { name: 'Output' }).focus();
    await user.keyboard('{ArrowRight}');
    expect(screen.getByRole('tab', { name: /Tokens/ })).toHaveAttribute('aria-selected', 'true');
    await user.keyboard('{ArrowLeft}{ArrowLeft}');
    expect(screen.getByRole('tab', { name: 'AST' })).toHaveAttribute('aria-selected', 'true');
  });
});
