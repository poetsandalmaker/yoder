import './Dialog.css';

type Props = {
  /** the question, one line per paragraph */
  lines: string[];
  /* no choices makes it a notice: same design, no buttons */
  confirm?: string;
  cancel?: string;
  onConfirm?: () => void;
  onCancel?: () => void;
  /** fades the whole thing out; the transient "found" notice uses this */
  fading?: boolean;
};

/**
 * A confirm dialog: a dimmed pane, a hairline box, and two choices split across it. Nothing here
 * knows what it is asking, so any screen that needs a yes/no can raise one. It covers the pane it
 * is mounted in, not the bar, which is why the caller positions it inside the pane.
 */
export function Dialog({ lines, confirm, cancel, onConfirm, onCancel, fading }: Props) {
  const choices = confirm !== undefined && cancel !== undefined;

  return (
    <div
      className="dialog"
      data-fading={fading || undefined}
      data-plain={choices ? undefined : true}
      role={choices ? 'dialog' : 'status'}
      aria-modal={choices ? true : undefined}
      aria-live={choices ? undefined : 'polite'}
    >
      <div className="dialog__box">
        {lines.map((line) => (
          <p key={line} className="dialog__line">
            {line}
          </p>
        ))}

        {choices && (
          <div className="dialog__row">
            <button type="button" className="dialog__btn" onClick={onConfirm}>
              {confirm}
            </button>
            <button type="button" className="dialog__btn" onClick={onCancel}>
              {cancel}
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
