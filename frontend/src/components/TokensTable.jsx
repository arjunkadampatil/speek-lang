import { useState } from 'react';
import { tokenCategory } from '../lib/speekLanguage';

const STYLES = {
  keyword: 'bg-primary-100 text-primary-700 dark:bg-primary-700/30 dark:text-primary-300',
  'word-operator': 'bg-violet-100 text-violet-800 dark:bg-violet-900/40 dark:text-violet-200',
  identifier: 'bg-slate-200 text-slate-800 dark:bg-slate-700 dark:text-slate-100',
  number: 'bg-amber-100 text-amber-800 dark:bg-amber-900/40 dark:text-amber-200',
  string: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-900/40 dark:text-emerald-200',
  operator: 'bg-pink-100 text-pink-800 dark:bg-pink-900/40 dark:text-pink-200',
  layout: 'bg-cyan-50 text-accent-700 dark:bg-cyan-950/50 dark:text-accent-300',
};

function show(token) {
  if (token.type === 'NEWLINE') return '↵';
  if (token.type === 'STRING') return `"${token.value}"`;
  return token.value || '—';
}

export default function TokensTable({ tokens, onJump }) {
  const [hideLayout, setHideLayout] = useState(false);
  if (!tokens || tokens.length === 0) {
    return <p className="p-4 text-sm text-slate-600 dark:text-slate-400">Run the program to see its tokens.</p>;
  }
  const rows = hideLayout ? tokens.filter((t) => tokenCategory(t.type) !== 'layout') : tokens;
  return (
    <div className="p-4">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <p className="text-sm text-slate-600 dark:text-slate-400">{tokens.length} tokens</p>
        <label className="flex items-center gap-2 text-sm text-slate-700 dark:text-slate-300">
          <input type="checkbox" checked={hideLayout} onChange={(e) => setHideLayout(e.target.checked)} className="size-4 accent-primary-600" />
          Hide line and indent tokens
        </label>
      </div>
      <div className="overflow-x-auto rounded-[12px] border border-slate-200 dark:border-slate-800">
        <table className="w-full text-left text-sm">
          <caption className="sr-only">Tokens produced by the tokenizer</caption>
          <thead className="bg-slate-100 text-xs uppercase tracking-wide text-slate-600 dark:bg-slate-900 dark:text-slate-400">
            <tr>
              <th scope="col" className="px-3 py-2">#</th>
              <th scope="col" className="px-3 py-2">Type</th>
              <th scope="col" className="px-3 py-2">Value</th>
              <th scope="col" className="px-3 py-2">Position</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
            {rows.map((t, i) => (
              <tr key={`${t.line}:${t.column}:${t.type}:${i}`} className="hover:bg-slate-50 dark:hover:bg-slate-900/60">
                <td className="px-3 py-1.5 tabular-nums text-slate-500 dark:text-slate-400">{i + 1}</td>
                <td className="px-3 py-1.5">
                  <span className={`rounded-md px-1.5 py-0.5 font-mono text-xs font-semibold ${STYLES[tokenCategory(t.type)]}`}>{t.type}</span>
                </td>
                <td className="px-3 py-1.5 font-mono">{show(t)}</td>
                <td className="px-3 py-1.5">
                  <button type="button" onClick={() => onJump(t.line, t.column)} className="rounded font-mono text-xs text-primary-700 underline-offset-2 hover:underline dark:text-primary-300">
                    {t.line}:{t.column}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
