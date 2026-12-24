import { splitTime, useNow } from '../components/useNow';
import './widgets.css';

export function ClockWidget() {
  const { time, meridiem } = splitTime(useNow());

  return (
    <div className="w-clock">
      <div className="w-clock__inner">
        <span className="w-clock__time">{time}</span>
        <span className="w-clock__mer">{meridiem}</span>
      </div>
    </div>
  );
}
