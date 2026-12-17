import { lazy, Suspense, useCallback, useEffect, useRef, useState } from 'react';
import OutputPanel from './components/OutputPanel';
import TokensTable from './components/TokensTable';
import Reference from './components/Reference';
import { BookIcon, GitHubIcon, MoonIcon, PlayIcon, ShareIcon, SunIcon } from './components/Icons';
import { examples } from './lib/examples';
import { decodeHash, encodeCode, shareUrl } from './lib/share';
import { runCode } from './lib/api';

const Editor = lazy(() => import('./components/Editor'));
const AstTree = lazy(() => import('./components/AstTree'));

const DEFAULT_EXAMPLE = examples.find((e) => e.id === '08-functions') ?? examples[0];
const TABS = [
  { id: 'output', label: 'Output' },
  { id: 'tokens', label: 'Tokens' },
  { id: 'ast', label: 'AST' },
];

function initialCode() {
  return decodeHash(window.location.hash) ?? localStorage.getItem('speek-code') ?? DEFAULT_EXAMPLE.code;
}

function initialExample(code) {
  return examples.find((e) => e.code === code)?.id ?? '';
}

export default function App() {
  const [code, setCode] = useState(initialCode);
  const [exampleId, setExampleId] = useState(() => initialExample(code));
  const [result, setResult] = useState(null);
  const [requestError, setRequestError] = useState(null);
  const [running, setRunning] = useState(false);
  const [tab, setTab] = useState('output');
  const [showReference, setShowReference] = useState(false);
  const [dark, setDark] = useState(() => document.documentElement.classList.contains('dark'));
  const [toast, setToast] = useState(null);
  const [errors, setErrors] = useState([]);
  const [editorReady, setEditorReady] = useState(false);
  const editorRef = useRef(null);
  const abortRef = useRef(null);
  const codeRef = useRef(code);
  const tabRefs = useRef({});

  const run = useCallback(async (source = codeRef.current) => {
    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;
    setRunning(true);
    setRequestError(null);
    try {
      const body = await runCode(source, { signal: controller.signal });
      setResult(body);
      setErrors(body.errors);
    } catch (e) {
      if (e.name === 'AbortError') return;
      setResult(null);
      setErrors([]);
      setRequestError(e.message);
    } finally {
      if (abortRef.current === controller) setRunning(false);
    }
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    run();
    const onHash = () => {
      const shared = decodeHash(window.location.hash);
      if (shared && shared !== codeRef.current) {
        codeRef.current = shared;
        setCode(shared);
        setExampleId(initialExample(shared));
        run(shared);
      }
    };
    window.addEventListener('hashchange', onHash);
    return () => window.removeEventListener('hashchange', onHash);
  }, [run]);

  useEffect(() => {
    const idle = window.requestIdleCallback ?? ((cb) => setTimeout(cb, 1));
    const cancel = window.cancelIdleCallback ?? clearTimeout;
    const id = idle(() => setEditorReady(true), { timeout: 1500 });
    return () => cancel(id);
  }, []);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark);
    localStorage.setItem('speek-theme', dark ? 'dark' : 'light');
  }, [dark]);

  useEffect(() => {
    const onKey = (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
        e.preventDefault();
        run();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [run]);

  useEffect(() => {
    if (!toast) return undefined;
    const id = setTimeout(() => setToast(null), 3000);
    return () => clearTimeout(id);
  }, [toast]);

  const onChange = useCallback((value) => {
    codeRef.current = value;
    setCode(value);
    setErrors([]);
    localStorage.setItem('speek-code', value);
  }, []);

  const onRunShortcut = useCallback(() => run(), [run]);

  const chooseExample = (id) => {
    const example = examples.find((e) => e.id === id);
    if (!example) return;
    setExampleId(id);
    onChange(example.code);
    run(example.code);
  };

  const share = async () => {
    const url = shareUrl(code);
    window.history.replaceState(null, '', encodeCode(code));
    try {
      await navigator.clipboard.writeText(url);
      setToast('Link copied to clipboard');
    } catch {
      setToast('Link is in the address bar');
    }
  };

  const jump = (line, column) => editorRef.current?.focusAt(line, column);

  const onTabKey = (e, index) => {
    const delta = e.key === 'ArrowRight' ? 1 : e.key === 'ArrowLeft' ? -1 : 0;
    if (!delta) return;
    e.preventDefault();
    const next = TABS[(index + delta + TABS.length) % TABS.length].id;
    setTab(next);
    tabRefs.current[next]?.focus();
  };

  const status = running
    ? 'Running…'
    : result
      ? result.errors.length
        ? `${result.errors.length} ${result.errors.length === 1 ? 'error' : 'errors'}`
        : `Ran in ${result.timeMs} ms`
      : '';

  const codePreview = (
    <pre className="h-full overflow-auto whitespace-pre-wrap py-2 pl-14 pr-4 font-mono text-sm leading-[1.6] text-slate-700 dark:text-slate-300">{code}</pre>
  );

  const button = 'inline-flex h-10 items-center gap-2 rounded-[12px] px-3 text-sm font-medium transition-colors';
  const ghost = `${button} border border-slate-200 bg-white text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800`;

  return (
    <div className="flex h-full flex-col">
      <a href="#editor" className="sr-only focus:not-sr-only focus:absolute focus:left-2 focus:top-2 focus:z-50 focus:rounded-lg focus:bg-white focus:px-3 focus:py-2 dark:focus:bg-slate-900">
        Skip to editor
      </a>
      <header className="border-b border-slate-200 bg-white/90 backdrop-blur dark:border-slate-800 dark:bg-slate-900/90">
        <div className="flex flex-wrap items-center gap-3 px-3 py-2.5 sm:px-5">
          <div className="mr-auto flex items-center gap-2.5">
            <img src="/favicon.svg" alt="" width="32" height="32" className="size-8" />
            <div>
              <h1 className="font-display text-lg font-extrabold leading-tight tracking-tight">SPEEK <span className="text-primary-600 dark:text-primary-400">Playground</span></h1>
              <p className="hidden text-xs text-slate-600 sm:block dark:text-slate-400">Plain-English programs, run in a sandbox</p>
            </div>
          </div>
          <label className="flex items-center gap-2 text-sm">
            <span className="sr-only sm:not-sr-only text-slate-600 dark:text-slate-400">Example</span>
            <select
              value={exampleId}
              onChange={(e) => chooseExample(e.target.value)}
              aria-label="Load an example"
              className="h-10 max-w-[11rem] rounded-[12px] border border-slate-200 bg-white px-2 text-sm text-slate-800 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
            >
              <option value="" disabled>Choose…</option>
              {examples.map((e) => <option key={e.id} value={e.id}>{e.title}</option>)}
            </select>
          </label>
          <button type="button" onClick={share} className={ghost} aria-label="Copy a share link">
            <ShareIcon /><span className="hidden md:inline">Share</span>
          </button>
          <button type="button" onClick={() => setShowReference((v) => !v)} className={ghost} aria-pressed={showReference} aria-label="Language reference">
            <BookIcon /><span className="hidden md:inline">Reference</span>
          </button>
          <button type="button" onClick={() => setDark((v) => !v)} className={ghost} aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'}>
            {dark ? <SunIcon /> : <MoonIcon />}
          </button>
          <a href="https://github.com/arjunkadampatil/speek-lang" className={ghost} aria-label="Source code on GitHub" target="_blank" rel="noreferrer">
            <GitHubIcon />
          </a>
          <button
            type="button"
            onClick={() => run()}
            disabled={running}
            className={`${button} bg-primary-600 px-4 text-white shadow-sm hover:bg-primary-700 disabled:opacity-70`}
          >
            <PlayIcon />Run<kbd className="hidden rounded bg-primary-800 px-1.5 py-0.5 font-sans text-[11px] lg:inline">Ctrl ↵</kbd>
          </button>
        </div>
      </header>

      <main className={`grid min-h-0 flex-1 grid-cols-1 gap-3 p-3 sm:p-4 lg:grid-rows-1 ${showReference ? 'lg:grid-cols-[1fr_1fr_20rem]' : 'lg:grid-cols-2'}`}>
        <section id="editor" aria-label="Editor" className="flex h-[50vh] min-h-[280px] flex-col overflow-hidden rounded-[12px] border border-slate-200 bg-white shadow-sm lg:h-auto dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center justify-between border-b border-slate-200 px-4 py-2 text-xs text-slate-600 dark:border-slate-800 dark:text-slate-400">
            <span className="font-mono">program.speek</span>
            <span aria-live="polite">{status}</span>
          </div>
          <div className="min-h-0 flex-1">
            {editorReady ? (
              <Suspense fallback={codePreview}>
                <Editor ref={editorRef} value={code} onChange={onChange} onRun={onRunShortcut} errors={errors} dark={dark} />
              </Suspense>
            ) : codePreview}
          </div>
        </section>

        <section aria-label="Results" className="flex min-h-[320px] flex-col overflow-hidden rounded-[12px] border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div role="tablist" aria-label="Result views" className="flex gap-1 border-b border-slate-200 px-2 pt-2 dark:border-slate-800">
            {TABS.map((t, i) => (
              <button
                key={t.id}
                ref={(el) => { tabRefs.current[t.id] = el; }}
                role="tab"
                id={`tab-${t.id}`}
                aria-selected={tab === t.id}
                aria-controls={`panel-${t.id}`}
                tabIndex={tab === t.id ? 0 : -1}
                onClick={() => setTab(t.id)}
                onKeyDown={(e) => onTabKey(e, i)}
                className={`-mb-px rounded-t-lg border-b-2 px-3 py-2 text-sm font-medium ${tab === t.id
                  ? 'border-primary-600 text-primary-700 dark:border-primary-400 dark:text-primary-300'
                  : 'border-transparent text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100'}`}
              >
                {t.label}
                {t.id === 'tokens' && result?.tokens?.length ? <span className="ml-1.5 rounded-full bg-slate-100 px-1.5 text-xs dark:bg-slate-800">{result.tokens.length}</span> : null}
                {t.id === 'output' && result?.errors?.length ? <span className="ml-1.5 rounded-full bg-red-600 px-1.5 text-xs text-white">{result.errors.length}</span> : null}
              </button>
            ))}
          </div>
          <div id={`panel-${tab}`} role="tabpanel" aria-labelledby={`tab-${tab}`} tabIndex={0} className="min-h-0 flex-1 overflow-auto">
            {tab === 'output' && <OutputPanel result={result} error={requestError} running={running} onJump={jump} />}
            {tab === 'tokens' && <TokensTable tokens={result?.tokens} onJump={jump} />}
            {tab === 'ast' && (result?.ast ? (
              <Suspense fallback={<p className="p-4 text-sm">Loading tree…</p>}>
                <AstTree ast={result.ast} dark={dark} />
              </Suspense>
            ) : (
              <p className="p-4 text-sm text-slate-600 dark:text-slate-400">
                {result ? 'Fix the errors in the Output tab to see the syntax tree.' : 'Run the program to see its syntax tree.'}
              </p>
            ))}
          </div>
        </section>

        {showReference && (
          <div className="fixed inset-0 z-40 lg:static lg:z-auto">
            <div className="h-full overflow-hidden border-slate-200 shadow-sm lg:rounded-[12px] lg:border dark:border-slate-800">
              <Reference onClose={() => setShowReference(false)} />
            </div>
          </div>
        )}
      </main>

      {toast && (
        <div role="status" className="fixed bottom-4 left-1/2 z-50 -translate-x-1/2 rounded-[12px] bg-slate-900 px-4 py-2 text-sm text-white shadow-lg dark:bg-slate-100 dark:text-slate-900">
          {toast}
        </div>
      )}
    </div>
  );
}
