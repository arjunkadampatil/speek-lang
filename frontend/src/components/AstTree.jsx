import { useEffect, useRef, useState } from 'react';
import Tree from 'react-d3-tree';
import { toTreeData } from '../lib/tree';

const COLORS = {
  Program: '#4F46E5', Define: '#4F46E5', Block: '#64748b', If: '#7c3aed', While: '#7c3aed', Repeat: '#7c3aed',
  Let: '#0e7490', Say: '#0e7490', GiveBack: '#0e7490', CallStatement: '#0e7490', Call: '#0891b2',
  BinaryOp: '#be185d', Negate: '#be185d', Number: '#b45309', String: '#047857', Variable: '#334155',
};

function NodeCard({ nodeDatum, toggleNode, dark }) {
  const label = nodeDatum.attributes?.label;
  const text = label ? `${nodeDatum.name} ${label}` : nodeDatum.name;
  const width = Math.max(64, Math.min(220, text.length * 7.4 + 22));
  const color = COLORS[nodeDatum.name] ?? '#475569';
  const collapsed = nodeDatum.__rd3t?.collapsed && nodeDatum.children?.length;
  return (
    <g onClick={toggleNode} style={{ cursor: nodeDatum.children ? 'pointer' : 'default' }}>
      <title>{`${text} (line ${nodeDatum.line}, column ${nodeDatum.column})`}</title>
      <rect x={-width / 2} y={-15} width={width} height={30} rx={8} fill={dark ? '#0f172a' : '#ffffff'} stroke={color} strokeWidth={collapsed ? 3 : 1.5} />
      <text x={0} y={5} textAnchor="middle" fontSize={12} fontFamily="ui-monospace, Menlo, Consolas, monospace" fill={dark ? '#e2e8f0' : '#0f172a'} stroke="none">
        <tspan fontWeight={700} fill={color}>{nodeDatum.name}</tspan>
        {label ? <tspan>{' ' + (label.length > 22 ? label.slice(0, 21) + '…' : label)}</tspan> : null}
      </text>
    </g>
  );
}

function countLeaves(node) {
  return node.children?.length ? node.children.reduce((sum, child) => sum + countLeaves(child), 0) : 1;
}

export default function AstTree({ ast, dark }) {
  const box = useRef(null);
  const [size, setSize] = useState({ width: 600, height: 400 });

  useEffect(() => {
    const el = box.current;
    if (!el) return undefined;
    const update = () => setSize({ width: el.clientWidth, height: el.clientHeight });
    update();
    const observer = new ResizeObserver(update);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const data = toTreeData(ast);
  const zoom = Math.min(0.9, Math.max(0.35, size.width / (countLeaves(ast) * 190 + 40)));

  return (
    <div ref={box} className="h-full min-h-[360px] w-full" data-testid="ast-tree">
      <Tree
        key={zoom.toFixed(2)}
        data={data}
        orientation="vertical"
        translate={{ x: size.width / 2, y: 40 }}
        nodeSize={{ x: 190, y: 72 }}
        separation={{ siblings: 1, nonSiblings: 1.15 }}
        pathFunc="step"
        pathClassFunc={() => 'ast-link'}
        zoom={zoom}
        scaleExtent={{ min: 0.2, max: 2 }}
        collapsible
        renderCustomNodeElement={(props) => <NodeCard {...props} dark={dark} />}
      />
    </div>
  );
}
