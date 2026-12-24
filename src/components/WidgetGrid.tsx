import type { Slot } from '../widgets/layouts';
import { widgetRegistry } from '../widgets/registry';
import { WidgetCard } from './WidgetCard';
import './WidgetGrid.css';

type Props = {
  slots: Slot[];
  onExpandMap: () => void;
};

export function WidgetGrid({ slots, onExpandMap }: Props) {
  return (
    <div className="widget-grid">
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
