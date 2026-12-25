import type { ReactNode } from 'react';
import {
  AppsIcon,
  DisplayIcon,
  GearIcon,
  InfoIcon,
  MusicIcon,
  PhoneIcon,
  PinIcon,
} from '../components/icons';
import type { Dict } from '../i18n';
import { useT } from '../settings';
import './MenuView.css';

export type MenuId = 'destination' | 'audio' | 'phone' | 'apps' | 'info' | 'setup';

type Entry = { id: MenuId; label: string; icon: ReactNode };

const entries = (t: Dict): Entry[] => [
  { id: 'destination', label: t.menu.destination, icon: <PinIcon /> },
  { id: 'audio', label: t.menu.audio, icon: <MusicIcon /> },
  { id: 'phone', label: t.menu.phone, icon: <PhoneIcon /> },
  { id: 'apps', label: t.menu.apps, icon: <AppsIcon /> },
  { id: 'info', label: t.menu.info, icon: <InfoIcon /> },
  { id: 'setup', label: t.menu.setup, icon: <GearIcon /> },
];

type Props = {
  onOpen: (id: MenuId) => void;
};

export function MenuView({ onOpen }: Props) {
  const t = useT();

  return (
    <div className="menu-view view-fade">
      <nav className="menu-view__grid" aria-label={t.nav.menu}>
        {entries(t).map(({ id, label, icon }) => (
          <button
            key={id}
            type="button"
            className="card card--flow menu-tile"
            onClick={() => onOpen(id)}
          >
            <span className="menu-tile__art">{icon}</span>
            <span className="menu-tile__label">{label}</span>
          </button>
        ))}
      </nav>

      <div className="menu-view__foot">
        <button type="button" className="menu-display">
          <DisplayIcon />
          {t.menu.display}
        </button>
      </div>
    </div>
  );
}
