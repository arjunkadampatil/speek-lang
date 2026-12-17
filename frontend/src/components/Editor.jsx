import { forwardRef, useEffect, useImperativeHandle, useRef } from 'react';
import { Compartment, EditorState, Prec } from '@codemirror/state';
import {
  drawSelection, EditorView, highlightActiveLine, highlightActiveLineGutter, keymap, lineNumbers,
} from '@codemirror/view';
import { defaultKeymap, history, historyKeymap, indentWithTab } from '@codemirror/commands';
import { bracketMatching, indentOnInput, indentUnit } from '@codemirror/language';
import { lintGutter, setDiagnostics } from '@codemirror/lint';
import { speekHighlighting, speekLanguage } from '../lib/speekLanguage';
import { toDiagnostics } from '../lib/diagnostics';

function editorTheme(dark) {
  return EditorView.theme({
    '&': { height: '100%', backgroundColor: 'transparent', color: dark ? '#e2e8f0' : '#0f172a' },
    '.cm-content': { caretColor: dark ? '#a5b4fc' : '#4338ca', padding: '8px 0' },
    '.cm-cursor, .cm-dropCursor': { borderLeftColor: dark ? '#a5b4fc' : '#4338ca' },
    '.cm-gutters': {
      backgroundColor: dark ? '#0b1222' : '#f8fafc',
      color: dark ? '#94a3b8' : '#64748b',
      borderRight: `1px solid ${dark ? '#1e293b' : '#e2e8f0'}`,
    },
    '.cm-activeLine': { backgroundColor: dark ? '#1e293b80' : '#eef2ff80' },
    '.cm-activeLineGutter': { backgroundColor: dark ? '#1e293b' : '#e0e7ff', color: dark ? '#e2e8f0' : '#3730a3' },
    '&.cm-focused .cm-selectionBackground, .cm-selectionBackground, .cm-content ::selection': {
      backgroundColor: dark ? '#4338ca66' : '#c7d2fe',
    },
    '.cm-matchingBracket': { backgroundColor: dark ? '#334155' : '#e0e7ff', outline: 'none' },
    '.cm-tooltip': {
      backgroundColor: dark ? '#0f172a' : '#ffffff', color: dark ? '#e2e8f0' : '#0f172a',
      border: `1px solid ${dark ? '#334155' : '#e2e8f0'}`, borderRadius: '8px',
    },
  }, { dark });
}

const Editor = forwardRef(function Editor({ value, onChange, onRun, errors, dark }, ref) {
  const host = useRef(null);
  const viewRef = useRef(null);
  const themeSlot = useRef(new Compartment());
  const callbacks = useRef({ onChange, onRun });

  useEffect(() => {
    callbacks.current = { onChange, onRun };
  }, [onChange, onRun]);

  useEffect(() => {
    const view = new EditorView({
      parent: host.current,
      state: EditorState.create({
        doc: value,
        extensions: [
          lineNumbers(),
          highlightActiveLineGutter(),
          highlightActiveLine(),
          drawSelection(),
          history(),
          indentOnInput(),
          bracketMatching(),
          indentUnit.of('    '),
          EditorState.tabSize.of(4),
          speekLanguage,
          lintGutter(),
          themeSlot.current.of([editorTheme(dark), speekHighlighting(dark)]),
          Prec.highest(keymap.of([{ key: 'Mod-Enter', run: () => { callbacks.current.onRun(); return true; } }])),
          keymap.of([...defaultKeymap, ...historyKeymap, indentWithTab]),
          EditorView.lineWrapping,
          EditorView.contentAttributes.of({ 'aria-label': 'SPEEK code editor' }),
          EditorView.updateListener.of((update) => {
            if (update.docChanged) callbacks.current.onChange(update.state.doc.toString());
          }),
        ],
      }),
    });
    viewRef.current = view;
    return () => {
      view.destroy();
      viewRef.current = null;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const view = viewRef.current;
    if (view && view.state.doc.toString() !== value) {
      view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: value } });
    }
  }, [value]);

  useEffect(() => {
    viewRef.current?.dispatch({ effects: themeSlot.current.reconfigure([editorTheme(dark), speekHighlighting(dark)]) });
  }, [dark]);

  useEffect(() => {
    const view = viewRef.current;
    if (view) view.dispatch(setDiagnostics(view.state, toDiagnostics(view.state.doc, errors)));
  }, [errors]);

  useImperativeHandle(ref, () => ({
    focusAt(line, column) {
      const view = viewRef.current;
      if (!view) return;
      const doc = view.state.doc;
      const target = doc.line(Math.min(Math.max(line, 1), doc.lines));
      const pos = Math.min(target.from + Math.max(column - 1, 0), target.to);
      view.dispatch({ selection: { anchor: pos }, scrollIntoView: true });
      view.focus();
    },
  }));

  return <div ref={host} className="h-full" />;
});

export default Editor;
