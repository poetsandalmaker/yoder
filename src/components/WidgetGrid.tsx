import { useLayoutEffect, useRef, useState } from 'react';
import type { Slot } from '../widgets/layouts';
import { widgetRegistry } from '../widgets/registry';
import { WidgetCard } from './WidgetCard';
import './WidgetGrid.css';

type Props = {
  slots: Slot[];
  onExpandMap: () => void;
};

type Rect = { x: number; y: number; w: number; h: number };

export function WidgetGrid({ slots, onExpandMap }: Props) {
  const gridRef = useRef<HTMLDivElement>(null);
  const [hole, setHole] = useState<Rect | null>(null);

  // the shade has to leave the bleeding tile uncovered, so measure it after layout
  useLayoutEffect(() => {
    const grid = gridRef.current;
    if (!grid) return;

    const measure = () => {
      const cell = grid.querySelector<HTMLElement>('.cell--bare');
      if (!cell) {
        setHole(null);
        return;
      }
      const gridBox = grid.getBoundingClientRect();
      const k = gridBox.width > 0 ? grid.offsetWidth / gridBox.width : 1;
      const box = cell.getBoundingClientRect();
      setHole({
        x: (box.left - gridBox.left) * k,
        y: (box.top - gridBox.top) * k,
        w: box.width * k,
        h: box.height * k,
      });
    };

    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(grid);
    return () => observer.disconnect();
  }, [slots]);

  const hasBleed = slots.some((slot) => widgetRegistry[slot.id].bare);

  return (
    <div className="widget-grid" ref={gridRef} data-bleed={hasBleed ? '' : undefined}>
      <div className="page-shade" aria-hidden>
        {hole ? (
          <>
            <div style={{ left: 0, top: 0, right: 0, height: hole.y }} />
            <div style={{ left: 0, top: hole.y + hole.h, right: 0, bottom: 0 }} />
            <div style={{ left: 0, top: hole.y, width: hole.x, height: hole.h }} />
            <div style={{ left: hole.x + hole.w, top: hole.y, right: 0, height: hole.h }} />
          </>
        ) : (
          <div style={{ inset: 0 }} />
        )}
      </div>

      <div className="page-divider" aria-hidden />

      {slots.map(({ id, area, side }) => {
        const entry = widgetRegistry[id];
        const Widget = entry.component;

        return (
          <div
            key={id}
            className={`cell${entry.bare ? ' cell--bare' : ''}`}
            style={{ gridArea: area }}
          >
            <WidgetCard bare={entry.bare}>
              <Widget side={side} onExpand={id === 'navi' ? onExpandMap : undefined} />
            </WidgetCard>
          </div>
        );
      })}
    </div>
  );
}
