import { useNow, splitTime } from './useNow';
import { BatteryIcon, SignalIcon, WifiIcon } from './icons';
import './TopBar.css';

export function TopBar({ title }: { title: string }) {
  const now = useNow();
  const { time } = splitTime(now);

  return (
    <header className="topbar">
      <h1 className="topbar__title">{title}</h1>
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
