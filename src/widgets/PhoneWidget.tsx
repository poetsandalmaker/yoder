import { ScoutMark } from '../components/icons';
import { useT } from '../settings';
import './widgets.css';

export function PhoneWidget() {
  const t = useT();
  const w = t.widgets.phone;

  return (
    <div className="w-phone">
      <div className="w-head">
        <span className="w-head__mark">
          <ScoutMark />
        </span>
        {w.title}
      </div>
      <div className="w-phone__body">
        <p className="w-phone__line">{w.offline}</p>
        <p className="w-phone__sub">{w.sub}</p>
      </div>
      <button type="button" className="w-pill">
        {w.register}
      </button>
    </div>
  );
}
