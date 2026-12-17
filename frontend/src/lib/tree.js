export function toTreeData(node) {
  return {
    name: node.type,
    attributes: node.label ? { label: node.label } : undefined,
    line: node.line,
    column: node.column,
    children: node.children?.length ? node.children.map(toTreeData) : undefined,
  };
}
