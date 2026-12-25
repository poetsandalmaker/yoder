import { EcoIcon } from '../components/icons';
import { ecoReadout, useSettings, useT } from '../settings';
import './widgets.css';

export function EcoWidget() {
  const t = useT();
  const read = ecoReadout(useSettings().units, t);

  return (
    <div className="w-eco">
      <span className="w-eco__icon">
        <EcoIcon />
      </span>
      <div className="w-eco__rows">
        <div className="w-eco__row">
          <span className="w-eco__label">{t.widgets.eco.latest}</span>
          <span className="w-eco__value">
            {read.economy.value} <i>{read.economy.unit}</i>
          </span>
        </div>
        <div className="w-eco__row">
          <span className="w-eco__label">{t.widgets.eco.range}</span>
          <span className="w-eco__value">
            {read.range.value} <i>{read.range.unit}</i>
          </span>
        </div>
      </div>
    </div>
  );
}
