import { EcoIcon } from '../components/icons';
import { ecoReadout, formatNumber, useSettings, useT } from '../settings';
import './widgets.css';

export function EcoWidget() {
  const t = useT();
  const { units, lang } = useSettings();
  const read = ecoReadout(units, t);

  return (
    <div className="w-eco">
      <span className="w-eco__icon">
        <EcoIcon />
      </span>
      <div className="w-eco__rows">
        <div className="w-eco__row">
          <span className="w-eco__label">{t.widgets.eco.latest}</span>
          <span className="w-eco__value">
            {formatNumber(read.economy.value, lang, read.economy.digits)} <i>{read.economy.unit}</i>
          </span>
        </div>
        <div className="w-eco__row">
          <span className="w-eco__label">{t.widgets.eco.range}</span>
          <span className="w-eco__value">
            {formatNumber(read.range.value, lang, read.range.digits)} <i>{read.range.unit}</i>
          </span>
        </div>
      </div>
    </div>
  );
}
