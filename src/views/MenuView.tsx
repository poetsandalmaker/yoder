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
import './MenuView.css';

export type MenuId = 'destination' | 'audio' | 'phone' | 'apps' | 'info' | 'setup';

type Entry = { id: MenuId; label: string; icon: ReactNode };

const entries: Entry[] = [
  { id: 'destination', label: 'Destination', icon: <PinIcon /> },
  { id: 'audio', label: 'Audio', icon: <MusicIcon /> },
  { id: 'phone', label: 'Phone', icon: <PhoneIcon /> },
  { id: 'apps', label: 'Apps', icon: <AppsIcon /> },
  { id: 'info', label: 'Info', icon: <InfoIcon /> },
  { id: 'setup', label: 'Setup', icon: <GearIcon /> },
];

type Props = {
  onOpen: (id: MenuId) => void;
};

export function MenuView({ onOpen }: Props) {
  return (
    <div className="menu-view view-fade">
      <nav className="menu-view__grid" aria-label="Menu">
        {entries.map(({ id, label, icon }) => (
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
          Display
        </button>
      </div>
    </div>
  );
}
