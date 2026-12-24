import { ScoutMark } from '../components/icons';
import './widgets.css';

export function PhoneWidget() {
  return (
    <div className="w-phone">
      <div className="w-head">
        <span className="w-head__mark">
          <ScoutMark />
        </span>
        Scout GPS Link
      </div>
      <div className="w-phone__body">
        <p className="w-phone__line">The phone is not connected.</p>
        <p className="w-phone__sub">Connect a phone to use navigation and phone features on this screen.</p>
      </div>
      <button type="button" className="w-pill">
        Register phone
      </button>
    </div>
  );
}
