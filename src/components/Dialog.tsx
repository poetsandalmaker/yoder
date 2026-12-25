import './Dialog.css';

type Props = {
  /** the question, one line per paragraph */
  lines: string[];
  confirm: string;
  cancel: string;
  onConfirm: () => void;
  onCancel: () => void;
};

/**
 * A confirm dialog: a dimmed pane, a hairline box, and two choices split across it. Nothing here
 * knows what it is asking, so any screen that needs a yes/no can raise one. It covers the pane it
 * is mounted in, not the bar, which is why the caller positions it inside the pane.
 */
export function Dialog({ lines, confirm, cancel, onConfirm, onCancel }: Props) {
  return (
    <div className="dialog" role="dialog" aria-modal="true">
      <div className="dialog__box">
        {lines.map((line) => (
          <p key={line} className="dialog__line">
            {line}
          </p>
        ))}

        <div className="dialog__row">
          <button type="button" className="dialog__btn" onClick={onConfirm}>
            {confirm}
          </button>
          <button type="button" className="dialog__btn" onClick={onCancel}>
            {cancel}
          </button>
        </div>
      </div>
    </div>
  );
}
