import { describe, expect, it } from 'vitest';
import { Text } from '@codemirror/state';
import { toDiagnostics } from './diagnostics';

describe('toDiagnostics', () => {
  const doc = Text.of(['let x be 1', 'say mystery']);

  it('underlines the word at the error position', () => {
    const [d] = toDiagnostics(doc, [{ line: 2, column: 5, message: 'boom' }]);
    expect(doc.sliceString(d.from, d.to)).toBe('mystery');
    expect(d.severity).toBe('error');
    expect(d.message).toBe('boom');
  });

  it('clamps positions outside the document', () => {
    const [d] = toDiagnostics(doc, [{ line: 9, column: 99, message: 'end' }]);
    expect(d.from).toBe(doc.length);
    expect(d.to).toBe(doc.length);
  });
});
