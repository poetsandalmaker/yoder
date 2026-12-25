import { RefreshIcon, WeatherIcon } from '../components/icons';
import { useT } from '../settings';
import './widgets.css';

export function WeatherWidget() {
  const t = useT();

  return (
    <div className="w-weather">
      <div className="w-head w-head--split">
        <span>Frisco, TX</span>
        <button type="button" className="w-head__btn" aria-label={t.widgets.weather.refresh}>
          <RefreshIcon />
        </button>
      </div>
      <div className="w-weather__row">
        <span className="w-weather__icon">
          <WeatherIcon />
        </span>
        <span className="w-weather__temp">88°</span>
      </div>
      <p className="w-weather__sub">{t.widgets.weather.asOf}</p>
    </div>
  );
}
