import { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import Tree from 'react-d3-tree';
import { toTreeData } from '../lib/tree';

const DARK_COLORS = {
  Program: '#a5b4fc', Define: '#a5b4fc', Block: '#94a3b8', If: '#c4b5fd', While: '#c4b5fd', Repeat: '#c4b5fd',
  Let: '#67e8f9', Say: '#67e8f9', GiveBack: '#67e8f9', CallStatement: '#67e8f9', Call: '#22d3ee',
  BinaryOp: '#f9a8d4', Negate: '#f9a8d4', Number: '#fcd34d', String: '#6ee7b7', Variable: '#e2e8f0',
};

const COLORS = {
  Program: '#4F46E5', Define: '#4F46E5', Block: '#64748b', If: '#7c3aed', While: '#7c3aed', Repeat: '#7c3aed',
  Let: '#0e7490', Say: '#0e7490', GiveBack: '#0e7490', CallStatement: '#0e7490', Call: '#0891b2',
  BinaryOp: '#be185d', Negate: '#be185d', Number: '#b45309', String: '#047857', Variable: '#334155',
};

function NodeCard({ nodeDatum, toggleNode, dark }) {
  const label = nodeDatum.attributes?.label;
  const text = label ? `${nodeDatum.name} ${label}` : nodeDatum.name;
  const width = Math.max(64, Math.min(220, text.length * 7.4 + 22));
  const color = (dark ? DARK_COLORS : COLORS)[nodeDatum.name] ?? (dark ? '#cbd5e1' : '#475569');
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

export default function AstTree({ ast, dark }) {
  const box = useRef(null);
  const [size, setSize] = useState({ width: 600, height: 400 });
  const [fit, setFit] = useState(null);
  const data = useMemo(() => toTreeData(ast), [ast]);

  useEffect(() => {
    const el = box.current;
    if (!el) return undefined;
    const update = () => setSize({ width: el.clientWidth, height: el.clientHeight });
    update();
    const observer = new ResizeObserver(update);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  useLayoutEffect(() => {
    const group = box.current?.querySelector('g.rd3t-g');
    const bbox = group?.getBBox?.();
    if (!bbox?.width) return;
    const zoom = Math.min(0.9, Math.max(0.6, (size.width - 40) / bbox.width));
    const width = bbox.width * zoom;
    const x = width + 40 <= size.width ? (size.width - width) / 2 - bbox.x * zoom : 20 - bbox.x * zoom;
    const next = { zoom, x, y: 30 - bbox.y * zoom };
    if (!fit || Math.abs(fit.x - next.x) > 1 || Math.abs(fit.zoom - next.zoom) > 0.01) {
      setFit(next);
    }
  }, [data, size.width, fit]);

  return (
    <div ref={box} className="relative h-full min-h-[360px] w-full" data-testid="ast-tree">
      <p className="pointer-events-none absolute bottom-2 left-3 text-xs text-slate-600 dark:text-slate-400">
        Drag to pan, scroll to zoom, click a node to fold it
      </p>
      <Tree
        key={fit ? `${fit.zoom.toFixed(2)}:${Math.round(fit.x)}` : 'initial'}
        data={data}
        orientation="vertical"
        translate={fit ? { x: fit.x, y: fit.y } : { x: size.width / 2, y: 40 }}
        nodeSize={{ x: 190, y: 72 }}
        separation={{ siblings: 1, nonSiblings: 1.15 }}
        pathFunc="step"
        pathClassFunc={() => 'ast-link'}
        zoom={fit?.zoom ?? 0.9}
        scaleExtent={{ min: 0.2, max: 2 }}
        collapsible
        renderCustomNodeElement={(props) => <NodeCard {...props} dark={dark} />}
      />
    </div>
  );
}
