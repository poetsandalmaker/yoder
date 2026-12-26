import type { CSSProperties, HTMLAttributes, ReactNode, Ref } from 'react';
import { ChevronIcon } from '../../components/icons';
import './Split.css';

/**
 * The split view both apps wear: a rail of categories on the left, a panel on the right.
 *
 * `surface` decides what the two columns sit on. Setup is opaque — it owns the screen. The
 * Audio app is a wash over the map, which means the backdrop is filtered rather than painted:
 * a scrim dark enough to read against the day map looks exactly like Setup's opaque surface.
 */
type SplitProps = {
  surface?: 'opaque' | 'map';
  /** rail width as a CSS length; the default is Setup's measured 55u/42% */
  railWidth?: string;
  railRef?: Ref<HTMLDivElement>;
  railProps?: HTMLAttributes<HTMLDivElement>;
  ariaHidden?: boolean;
  rail: ReactNode;
  /** the panel column: a scrolling panel and whatever furniture sits beside it */
  children: ReactNode;
  /** a page that slides over the split, full width or from the panel's edge */
  overlay?: ReactNode;
};

export function Split({
  surface = 'opaque',
  railWidth,
  railRef,
  railProps,
  ariaHidden,
  rail,
  children,
  overlay,
}: SplitProps) {
  return (
    <div className="split" data-surface={surface} aria-hidden={ariaHidden || undefined}>
      <div
        className="split__rail"
        ref={railRef}
        style={railWidth ? ({ '--rail-w': railWidth } as CSSProperties) : undefined}
        {...railProps}
      >
        {rail}
      </div>

      <div className="split__panel-col">{children}</div>

      {overlay}
    </div>
  );
}

type ItemProps = {
  icon?: ReactNode;
  label: string;
  on?: boolean;
  onClick?: () => void;
};

/** one category. Its row height is the split's, so both columns stay on one grid. */
export function SplitItem({ icon, label, on, onClick }: ItemProps) {
  return (
    <button type="button" className="split-item" data-on={on} onClick={onClick}>
      {icon && <span className="split-item__art">{icon}</span>}
      <span className="split-item__label">{label}</span>
    </button>
  );
}

type NavProps = {
  dir: 'up' | 'down';
  label: string;
  onClick: () => void;
};

/** a paging chevron that takes a row slot, so the list pages by whole screenfuls */
export function SplitNav({ dir, label, onClick }: NavProps) {
  return (
    <button type="button" className="split-nav" data-dir={dir} onClick={onClick} aria-label={label}>
      <ChevronIcon />
    </button>
  );
}
