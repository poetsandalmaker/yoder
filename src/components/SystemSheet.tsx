import { useT } from '../settings';
import './SystemSheet.css';

/*
  A stand-in for the screens Android owns.

  Yoder cannot grant itself anything: it can only hand off to the system and read
  the answer back. The mockup has to show that hand-off, so these are drawn
  deliberately unlike our own UI — light, Roboto, none of our chrome — and they
  are labelled as such. They are not part of the design.
*/
export type SheetSpec =
  | { kind: 'dialog'; title: string; body: string }
  | { kind: 'toggle'; title: string; row: string; note: string; on: boolean }
  | { kind: 'choice'; title: string; options: string[]; selected: number; grant: number };

type Props = {
  spec: SheetSpec;
  onChange: (on: boolean) => void;
  onClose: () => void;
};

export function SystemSheet({ spec, onChange, onClose }: Props) {
  const t = useT();

  return (
    <div className="sys" role="dialog" aria-modal="true">
      <button type="button" className="sys__scrim" aria-label={t.sheet.dismiss} onClick={onClose} />

      {spec.kind === 'dialog' && (
        <div className="sys__card">
          <p className="sys__title">{spec.title}</p>
          <p className="sys__body">{spec.body}</p>
          <div className="sys__actions">
            <button type="button" className="sys__action" onClick={onClose}>
              {t.sheet.deny}
            </button>
            <button
              type="button"
              className="sys__action"
              onClick={() => {
                onChange(true);
                onClose();
              }}
            >
              {t.sheet.allow}
            </button>
          </div>
        </div>
      )}

      {spec.kind === 'toggle' && (
        <div className="sys__page">
          <div className="sys__bar">
            <button type="button" className="sys__back" aria-label={t.sheet.back} onClick={onClose}>
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M15 5l-7 7 7 7" fill="none" stroke="currentColor" strokeWidth="2" />
              </svg>
            </button>
            <p className="sys__title">{spec.title}</p>
          </div>

          <div className="sys__row">
            <span>{spec.row}</span>
            <button
              type="button"
              className="sys__switch"
              data-on={spec.on}
              aria-pressed={spec.on}
              aria-label={spec.row}
              onClick={() => onChange(!spec.on)}
            />
          </div>
          <p className="sys__note">{spec.note}</p>
        </div>
      )}

      {spec.kind === 'choice' && (
        <div className="sys__page">
          <div className="sys__bar">
            <button type="button" className="sys__back" aria-label={t.sheet.back} onClick={onClose}>
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M15 5l-7 7 7 7" fill="none" stroke="currentColor" strokeWidth="2" />
              </svg>
            </button>
            <p className="sys__title">{spec.title}</p>
          </div>

          {spec.options.map((label, i) => (
            <button
              key={label}
              type="button"
              className="sys__row sys__row--tap"
              onClick={() => {
                onChange(i === spec.grant);
                onClose();
              }}
            >
              <span>{label}</span>
              <span className="sys__radio" data-on={i === spec.selected} />
            </button>
          ))}
        </div>
      )}

      <span className="sys__tag">{t.sheet.android}</span>
    </div>
  );
}
