import { HighlightStyle, StreamLanguage, syntaxHighlighting } from '@codemirror/language';
import { tags as t } from '@lezer/highlight';

export const KEYWORDS = [
  'let', 'be', 'say', 'if', 'then', 'else', 'repeat', 'times', 'while', 'define', 'with', 'call', 'give', 'back',
];
export const WORD_OPERATORS = ['is', 'greater', 'less', 'than', 'at', 'least', 'most', 'equal', 'not', 'to', 'and'];

const keywordSet = new Set(KEYWORDS);
const wordOperatorSet = new Set(WORD_OPERATORS);

export const speekParser = {
  name: 'speek',
  startState: () => ({ expectName: false }),
  token(stream, state) {
    if (stream.eatSpace()) return null;
    if (stream.match('#')) {
      stream.skipToEnd();
      return 'comment';
    }
    if (stream.peek() === '"') {
      stream.next();
      let escaped = false;
      let ch;
      while ((ch = stream.next()) != null) {
        if (ch === '"' && !escaped) break;
        escaped = !escaped && ch === '\\';
      }
      return 'string';
    }
    if (stream.match(/^\d+(\.\d+)?/)) return 'number';
    const word = stream.match(/^[A-Za-z_]\w*/);
    if (word) {
      const lower = word[0].toLowerCase();
      if (state.expectName) {
        state.expectName = false;
        return 'fn';
      }
      if (lower === 'define' || lower === 'call') {
        state.expectName = true;
        return 'keyword';
      }
      if (keywordSet.has(lower)) return 'keyword';
      if (wordOperatorSet.has(lower)) return 'operatorKeyword';
      return 'variableName';
    }
    state.expectName = false;
    if (stream.match(/^(==|!=|<=|>=|[+\-*/<>])/)) return 'operator';
    if (stream.match(/^[(),]/)) return 'punctuation';
    stream.next();
    return 'invalid';
  },
  languageData: { commentTokens: { line: '#' } },
  tokenTable: { fn: t.function(t.variableName) },
};

export const speekLanguage = StreamLanguage.define(speekParser);

const lightStyle = HighlightStyle.define([
  { tag: t.keyword, color: '#4338ca', fontWeight: '600' },
  { tag: t.operatorKeyword, color: '#7c3aed' },
  { tag: t.function(t.variableName), color: '#0e7490', fontWeight: '600' },
  { tag: t.variableName, color: '#0f172a' },
  { tag: t.number, color: '#b45309' },
  { tag: t.string, color: '#047857' },
  { tag: t.comment, color: '#64748b', fontStyle: 'italic' },
  { tag: t.operator, color: '#be185d' },
  { tag: t.invalid, color: '#dc2626', textDecoration: 'underline wavy' },
]);

const darkStyle = HighlightStyle.define([
  { tag: t.keyword, color: '#a5b4fc', fontWeight: '600' },
  { tag: t.operatorKeyword, color: '#c4b5fd' },
  { tag: t.function(t.variableName), color: '#67e8f9', fontWeight: '600' },
  { tag: t.variableName, color: '#e2e8f0' },
  { tag: t.number, color: '#fcd34d' },
  { tag: t.string, color: '#6ee7b7' },
  { tag: t.comment, color: '#94a3b8', fontStyle: 'italic' },
  { tag: t.operator, color: '#f9a8d4' },
  { tag: t.invalid, color: '#f87171', textDecoration: 'underline wavy' },
]);

export function speekHighlighting(dark) {
  return syntaxHighlighting(dark ? darkStyle : lightStyle);
}

export function tokenCategory(type) {
  if (['NEWLINE', 'INDENT', 'DEDENT', 'EOF'].includes(type)) return 'layout';
  if (['NUMBER'].includes(type)) return 'number';
  if (['STRING'].includes(type)) return 'string';
  if (type === 'IDENTIFIER') return 'identifier';
  if (WORD_OPERATORS.includes(type.toLowerCase())) return 'word-operator';
  if (KEYWORDS.includes(type.toLowerCase())) return 'keyword';
  return 'operator';
}
