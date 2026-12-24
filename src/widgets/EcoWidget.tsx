import { EcoIcon } from '../components/icons';
import './widgets.css';

export function EcoWidget() {
  return (
    <div className="w-eco">
      <span className="w-eco__icon">
        <EcoIcon />
      </span>
      <div className="w-eco__rows">
        <div className="w-eco__row">
          <span className="w-eco__label">Latest</span>
          <span className="w-eco__value">
            26.1 <i>MPG</i>
          </span>
        </div>
        <div className="w-eco__row">
          <span className="w-eco__label">Range</span>
          <span className="w-eco__value">
            374 <i>miles</i>
          </span>
        </div>
      </div>
    </div>
  );
}
