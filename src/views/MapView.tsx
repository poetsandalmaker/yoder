import { ReturnIcon } from '../components/icons';
import { MapRail } from '../components/MapRail';
import { splitTime, useNow } from '../components/useNow';
import { useT } from '../settings';
import './MapView.css';

export function MapView({ onBack }: { onBack: () => void }) {
  const t = useT();
  const { time } = splitTime(useNow());

  return (
    <div className="map-view view-fade">
      <MapRail side="left" />
      <div className="map-view__corner">
        <div className="chip chip--time">{time}</div>
        <button type="button" className="chip chip--btn" onClick={onBack} aria-label={t.map.back}>
          <ReturnIcon />
        </button>
      </div>
    </div>
  );
}
