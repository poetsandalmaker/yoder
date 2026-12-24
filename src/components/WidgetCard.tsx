import type { ReactNode } from 'react';
import './WidgetCard.css';

type Props = {
  children: ReactNode;
  bare?: boolean;
  onActivate?: () => void;
};

export function WidgetCard({ children, bare = false, onActivate }: Props) {
  const className = `card${bare ? ' card--bare' : ''}`;

  if (onActivate) {
    return (
      <button type="button" className={className} onClick={onActivate}>
        {children}
      </button>
    );
  }

  return <div className={className}>{children}</div>;
}
