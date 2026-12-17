export const KEYWORDS = [
  'let', 'be', 'say', 'if', 'then', 'else', 'repeat', 'times', 'while', 'define', 'with', 'call', 'give', 'back',
];
export const WORD_OPERATORS = ['is', 'greater', 'less', 'than', 'at', 'least', 'most', 'equal', 'not', 'to', 'and'];

export function tokenCategory(type) {
  if (['NEWLINE', 'INDENT', 'DEDENT', 'EOF'].includes(type)) return 'layout';
  if (['NUMBER'].includes(type)) return 'number';
  if (['STRING'].includes(type)) return 'string';
  if (type === 'IDENTIFIER') return 'identifier';
  if (WORD_OPERATORS.includes(type.toLowerCase())) return 'word-operator';
  if (KEYWORDS.includes(type.toLowerCase())) return 'keyword';
  return 'operator';
}
