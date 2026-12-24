import { RefreshIcon, WeatherIcon } from '../components/icons';
import './widgets.css';

export function WeatherWidget() {
  return (
    <div className="w-weather">
      <div className="w-head w-head--split">
        <span>Frisco, TX</span>
        <button type="button" className="w-head__btn" aria-label="Refresh weather">
          <RefreshIcon />
        </button>
      </div>
      <div className="w-weather__row">
        <span className="w-weather__icon">
          <WeatherIcon />
        </span>
        <span className="w-weather__temp">88°</span>
      </div>
      <p className="w-weather__sub">As of 10 min. ago</p>
    </div>
  );
}
