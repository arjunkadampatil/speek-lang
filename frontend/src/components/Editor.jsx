import { forwardRef, useEffect, useImperativeHandle, useMemo, useRef } from 'react';
import CodeMirror from '@uiw/react-codemirror';
import { EditorView, keymap } from '@codemirror/view';
import { Prec } from '@codemirror/state';
import { lintGutter, setDiagnostics } from '@codemirror/lint';
import { speekHighlighting, speekLanguage } from '../lib/speekLanguage';
import { toDiagnostics } from '../lib/diagnostics';

const Editor = forwardRef(function Editor({ value, onChange, onRun, errors, dark }, ref) {
  const viewRef = useRef(null);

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

  const extensions = useMemo(
    () => [
      speekLanguage,
      speekHighlighting(dark),
      lintGutter(),
      Prec.highest(
        keymap.of([
          { key: 'Mod-Enter', run: () => { onRun(); return true; } },
        ]),
      ),
      EditorView.contentAttributes.of({ 'aria-label': 'SPEEK code editor' }),
      EditorView.lineWrapping,
    ],
    [dark, onRun],
  );

  return (
    <CodeMirror
      value={value}
      height="100%"
      className="h-full"
      theme={dark ? 'dark' : 'light'}
      extensions={extensions}
      onChange={onChange}
      onCreateEditor={(view) => {
        viewRef.current = view;
      }}
      basicSetup={{ foldGutter: false, highlightActiveLineGutter: true, autocompletion: false }}
    />
  );
});

export default Editor;
