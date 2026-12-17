import { CloseIcon } from './Icons';

const ROWS = [
  ['let x be 10', 'Create or change a variable'],
  ['say x + 1', 'Print a value'],
  ['say "Hi " + name', 'Join text with +'],
  ['if x is greater than 5 then', 'Run the indented block when true'],
  ['else if x == 5 then / else', 'Other branches'],
  ['repeat 3 times', 'Run the block a fixed number of times'],
  ['while x is less than 10', 'Run the block while the test is true'],
  ['define add with a and b', 'Create a function'],
  ['give back a + b', 'Return a value from a function'],
  ['call add with 2 and 3', 'Call a function (also inside expressions)'],
  ['# note', 'Comment'],
];

const COMPARISONS = [
  'is greater than / >', 'is less than / <', 'is at least / >=', 'is at most / <=', 'is equal to / ==',
  'is not equal to / !=',
];

export default function Reference({ onClose }) {
  return (
    <aside aria-labelledby="ref-title" className="flex h-full flex-col overflow-hidden bg-white dark:bg-slate-900">
      <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3 dark:border-slate-800">
        <h2 id="ref-title" className="font-display text-base font-bold">Language reference</h2>
        <button type="button" onClick={onClose} className="rounded-lg p-1.5 text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800" aria-label="Close reference">
          <CloseIcon />
        </button>
      </div>
      <div className="space-y-5 overflow-y-auto p-4 text-sm">
        <dl className="space-y-3">
          {ROWS.map(([code, text]) => (
            <div key={code}>
              <dt><code className="rounded-md bg-slate-100 px-1.5 py-0.5 font-mono text-[13px] text-primary-700 dark:bg-slate-800 dark:text-primary-300">{code}</code></dt>
              <dd className="mt-1 text-slate-600 dark:text-slate-400">{text}</dd>
            </div>
          ))}
        </dl>
        <section>
          <h3 className="mb-2 font-display font-semibold">Comparisons</h3>
          <ul className="space-y-1 font-mono text-[13px] text-slate-700 dark:text-slate-300">
            {COMPARISONS.map((c) => <li key={c}>{c}</li>)}
          </ul>
        </section>
        <section className="space-y-1 text-slate-600 dark:text-slate-400">
          <h3 className="mb-2 font-display font-semibold text-slate-900 dark:text-slate-100">Rules</h3>
          <p>Indent the lines that belong to an <code className="font-mono">if</code>, loop or function.</p>
          <p>Arithmetic follows the usual order: <code className="font-mono">*</code> and <code className="font-mono">/</code> before <code className="font-mono">+</code> and <code className="font-mono">-</code>. Use brackets to group.</p>
          <p>Define a function before you call it. Put brackets around a call used as an argument.</p>
          <p>Runs are sandboxed: 2 seconds, 100,000 loop steps and 10,000 characters of output.</p>
        </section>
      </div>
    </aside>
  );
}
