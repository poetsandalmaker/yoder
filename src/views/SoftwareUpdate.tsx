import { useT } from '../settings';
import './SoftwareUpdate.css';

/* the unit's own identity, as the OEM page reports it */
const MODEL_DCU = '17TDT2NA-DA30';
const MODEL_MEU = '17TMT2NA-DA50';

/* what a check would find: the same build for both modules */
const NEXT = '1225';

const MODULES = [
  { key: 'audio', current: '1162' },
  { key: 'navigation', current: '1150' },
] as const;

type MainProps = {
  found: boolean;
  onCheck: () => void;
  onUpdate: () => void;
};

/**
 * Software Update. Two states of one page: nothing found, where the button checks, and found,
 * where it updates. The found notice is not here — it is a transient dialog raised by the view.
 * Model Info and History are furniture — they have no screen behind them yet.
 */
export function SoftwareUpdate({ found, onCheck, onUpdate }: MainProps) {
  const t = useT();

  return (
    <div className="update">
      <div className="update__body">
        <p className="update__id">
          <span>{t.update.modelDcu}</span>
          <span>{MODEL_DCU}</span>
        </p>
        <p className="update__id">
          <span>{t.update.modelMeu}</span>
          <span>{MODEL_MEU}</span>
        </p>

        <div className="update__table">
          <div className="update__head">
            <span />
            <span>{t.update.current}</span>
            <span>{t.update.next}</span>
          </div>

          {MODULES.map((module) => (
            <div className="update__row" key={module.key}>
              <span className="update__label">{t.update[module.key]}</span>
              <span className="update__cur">
                <i>:</i>
                <span>{module.current}</span>
              </span>
              <span className="update__next">{found ? NEXT : '–'}</span>
            </div>
          ))}
        </div>
      </div>

      <div className="update__foot">
        <button type="button" className="update__btn">
          {t.update.modelInfo}
        </button>
        <button type="button" className="update__btn">
          {t.update.history}
        </button>
        <button
          type="button"
          className="update__btn update__btn--primary"
          onClick={found ? onUpdate : onCheck}
        >
          {found ? t.update.update : t.update.check}
        </button>
      </div>
    </div>
  );
}

/**
 * Software Update Detail. Release notes and OK — and the notes are here again on the terms page,
 * which is how the OEM does it.
 */
export function SoftwareDetail({ onOk }: { onOk: () => void }) {
  const t = useT();

  return (
    <div className="update">
      <div className="update__body">
        <div className="update__rule" />
        <div className="update__notes">
          {t.update.notes.map((line) => (
            <p key={line}>{line}</p>
          ))}
        </div>
      </div>

      <div className="update__foot update__foot--end">
        <button type="button" className="update__btn" onClick={onOk}>
          {t.update.ok}
        </button>
      </div>
    </div>
  );
}

export function SoftwareTerms({
  onAgree,
  onDisagree,
}: {
  onAgree: () => void;
  onDisagree: () => void;
}) {
  const t = useT();

  return (
    <div className="update">
      <div className="update__body">
        <div className="update__rule" />
        <div className="update__notes">
          <p>{t.update.termsBody}</p>
        </div>
      </div>

      <div className="update__foot update__foot--pair">
        <button type="button" className="update__btn" onClick={onAgree}>
          {t.update.agree}
        </button>
        <button type="button" className="update__btn" onClick={onDisagree}>
          {t.update.disagree}
        </button>
      </div>
    </div>
  );
}

/**
 * The install. Its own page under the bar, with none of the update page's furniture behind it —
 * on the unit this is where the APK goes to the package installer and the screen goes with the
 * reboot.
 */
export function SoftwareDownload() {
  const t = useT();

  return (
    <div className="download">
      <p className="download__title">{t.update.installing}</p>
      <Spinner />

      <div className="download__warn">
        <WarnIcon />
        <div className="download__lines">
          <p>{t.update.keepMedia}</p>
          <p>{t.update.noUsb}</p>
        </div>
      </div>

      <div className="download__rule" />
    </div>
  );
}

function Spinner() {
  return (
    <svg className="download__spin" viewBox="0 0 24 24" aria-hidden="true">
      {Array.from({ length: 12 }, (_, i) => (
        <line
          key={i}
          x1="12"
          y1="3.4"
          x2="12"
          y2="7.6"
          transform={`rotate(${i * 30} 12 12)`}
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
          opacity={0.18 + i * 0.068}
        />
      ))}
    </svg>
  );
}

function WarnIcon() {
  return (
    <svg className="download__warn-icon" viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 1.4 22.6 12 12 22.6 1.4 12Z" fill="currentColor" />
      <rect x="11.05" y="6.4" width="1.9" height="7.4" rx="0.95" fill="#0b0d10" />
      <circle cx="12" cy="16.6" r="1.15" fill="#0b0d10" />
    </svg>
  );
}
