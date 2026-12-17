export function toDiagnostics(doc, errors) {
  return errors.map((error) => {
    const lineNumber = Math.min(Math.max(error.line, 1), doc.lines);
    const line = doc.line(lineNumber);
    const from = Math.min(line.from + Math.max(error.column - 1, 0), line.to);
    const wordEnd = line.text.slice(from - line.from).search(/\s|$/);
    const to = Math.min(from + Math.max(wordEnd, 1), line.to);
    return {
      from,
      to: Math.max(to, from),
      severity: 'error',
      message: error.message,
    };
  });
}
