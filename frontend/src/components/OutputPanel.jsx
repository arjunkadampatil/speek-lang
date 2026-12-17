const KIND_LABEL = { LEXICAL: 'Lexical', SYNTAX: 'Syntax', RUNTIME: 'Runtime', LIMIT: 'Limit' };

export default function OutputPanel({ result, error, running, onJump }) {
  if (error) {
    return (
      <div role="alert" className="m-4 rounded-[12px] border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900 dark:border-amber-700 dark:bg-amber-950/40 dark:text-amber-100">
        {error}
      </div>
    );
  }
  if (!result) {
    return (
      <p className="p-4 text-sm text-slate-600 dark:text-slate-400">
        {running ? 'Running…' : 'Press Run (or Ctrl+Enter) to run your program.'}
      </p>
    );
  }
  const hasOutput = result.output.length > 0;
  return (
    <div className="space-y-3 p-4">
      {hasOutput ? (
        <pre data-testid="program-output" className="whitespace-pre-wrap break-words font-mono text-sm leading-6 text-slate-900 dark:text-slate-100">{result.output}</pre>
      ) : (
        result.errors.length === 0 && <p className="text-sm text-slate-600 dark:text-slate-400">The program ran but did not say anything.</p>
      )}
      {result.errors.length > 0 && (
        <ul className="space-y-2" aria-label="Errors">
          {result.errors.map((e, i) => (
            <li key={i} className="rounded-[12px] border border-red-200 bg-red-50 p-3 text-sm dark:border-red-900 dark:bg-red-950/40">
              <div className="flex flex-wrap items-center gap-2">
                <span className="rounded-md bg-red-600 px-1.5 py-0.5 text-xs font-semibold text-white">{KIND_LABEL[e.kind] ?? e.kind}</span>
                <button
                  type="button"
                  onClick={() => onJump(e.line, e.column)}
                  className="rounded font-mono text-xs font-medium text-red-800 underline underline-offset-2 hover:text-red-950 dark:text-red-200 dark:hover:text-white"
                >
                  Line {e.line}, column {e.column}
                </button>
              </div>
              <p className="mt-1.5 text-red-900 dark:text-red-100">{e.message.replace(/^.*?: /, '')}</p>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
