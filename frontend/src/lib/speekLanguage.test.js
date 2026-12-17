import { describe, expect, it } from 'vitest';
import { StringStream } from '@codemirror/language';
import { speekParser } from './speekLanguage';
import { tokenCategory } from './tokens';

function tokens(line) {
  const stream = new StringStream(line, 4, 4);
  const state = speekParser.startState();
  const out = [];
  while (!stream.eol()) {
    const style = speekParser.token(stream, state);
    if (style) out.push([stream.current(), style]);
    stream.start = stream.pos;
  }
  return out;
}

describe('SPEEK highlighting', () => {
  it('classifies keywords, names, numbers and operators', () => {
    expect(tokens('let total be x + 10')).toEqual([
      ['let', 'keyword'], ['total', 'variableName'], ['be', 'keyword'], ['x', 'variableName'],
      ['+', 'operator'], ['10', 'number'],
    ]);
  });

  it('marks function names after define and call', () => {
    expect(tokens('define greet with name')[1]).toEqual(['greet', 'fn']);
    expect(tokens('call add with 2 and 3')).toContainEqual(['add', 'fn']);
    expect(tokens('call add with 2 and 3')).toContainEqual(['and', 'operatorKeyword']);
  });

  it('handles strings with escaped quotes, comments and brackets', () => {
    expect(tokens('say "a \\"b\\"" # note')).toEqual([
      ['say', 'keyword'], ['"a \\"b\\""', 'string'], ['# note', 'comment'],
    ]);
    expect(tokens('say (1)')).toContainEqual(['(', 'punctuation']);
    expect(tokens('say @')).toContainEqual(['@', 'invalid']);
  });

  it('groups token types for the tokens table', () => {
    expect(tokenCategory('LET')).toBe('keyword');
    expect(tokenCategory('GREATER')).toBe('word-operator');
    expect(tokenCategory('IDENTIFIER')).toBe('identifier');
    expect(tokenCategory('NUMBER')).toBe('number');
    expect(tokenCategory('STRING')).toBe('string');
    expect(tokenCategory('PLUS')).toBe('operator');
    expect(tokenCategory('INDENT')).toBe('layout');
  });
});
