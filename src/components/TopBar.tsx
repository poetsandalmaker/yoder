import { useNow, splitTime } from './useNow';
import { BatteryIcon, SignalIcon, WifiIcon } from './icons';
import './TopBar.css';

/*
  The title doubles as the way between Home and the Menu, the same as the Home key. Its tap
  target is the full height of the bar and runs past the end of the word, so it is easy to
  hit without aiming at the letters.
*/
export function TopBar({ title, onTitle }: { title: string; onTitle?: () => void }) {
  const now = useNow();
  const { time } = splitTime(now);

  return (
    <header className="topbar">
      {onTitle ? (
        <button type="button" className="topbar__title topbar__title--action" onClick={onTitle}>
          {title}
        </button>
      ) : (
        <h1 className="topbar__title">{title}</h1>
      )}
      <div className="topbar__status">
        <span className="topbar__time">{time}</span>
        <div className="status">
          <span className="status__badge">DCM</span>
          <SignalIcon />
          <WifiIcon />
          <BatteryIcon />
        </div>
      </div>
    </header>
  );
}
