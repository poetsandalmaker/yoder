const stroke = {
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 1.8,
  strokeLinecap: 'round' as const,
  strokeLinejoin: 'round' as const,
};

export function SignalIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M4.5 19v-4" />
      <path d="M9.5 19v-7" />
      <path d="M14.5 19v-10" />
      <path d="M19.5 19V5" opacity="0.35" />
    </svg>
  );
}

export function WifiIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M3.5 9.2a13 13 0 0 1 17 0" />
      <path d="M6.8 12.7a8.4 8.4 0 0 1 10.4 0" />
      <path d="M10 16.2a4 4 0 0 1 4 0" />
      <circle cx="12" cy="19.4" r="0.9" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function BatteryIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <rect x="2.5" y="8" width="16.5" height="8" rx="2.2" />
      <path d="M21.2 11.2v1.6" />
      <rect x="4.4" y="9.9" width="11" height="4.2" rx="1" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function PlusIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M12 5.5v13" />
      <path d="M5.5 12h13" />
    </svg>
  );
}

export function MinusIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M5.5 12h13" />
    </svg>
  );
}

export function ReturnIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M9 8h6.9a4.1 4.1 0 0 1 0 8.2h-4.6" />
      <path d="M9.6 3.9 4.4 8l5.2 4.1z" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function MusicIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M9.2 17.4V6.2l9.6-1.9v11.2" />
      <circle cx="6.6" cy="17.6" r="2.6" />
      <circle cx="16.2" cy="15.7" r="2.6" />
    </svg>
  );
}

export function EcoIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M5 19v-5" />
      <path d="M11 19V9" />
      <path d="M17 19v-7" />
      <path d="M22 19V4" />
    </svg>
  );
}

export function ScoutMark() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <circle cx="12" cy="12" r="9" />
      <path d="m16 8-2.3 5.7L8 16l2.3-5.7Z" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function RefreshIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M20.2 12a8.2 8.2 0 1 1-2.7-6.1" />
      <path d="M20.4 4.2v4.7h-4.7" />
    </svg>
  );
}

export function WeatherIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <circle cx="12" cy="12" r="4.3" />
      <path d="M12 3.2v2.1M12 18.7v2.1M3.2 12h2.1M18.7 12h2.1M5.9 5.9l1.5 1.5M16.6 16.6l1.5 1.5M18.1 5.9l-1.5 1.5M7.4 16.6l-1.5 1.5" />
    </svg>
  );
}

export function PhoneIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M6.4 3.6h3.1l1.6 4-2.1 1.5a12.4 12.4 0 0 0 6 6l1.5-2.1 4 1.6v3.1a2.1 2.1 0 0 1-2.3 2.1A17.4 17.4 0 0 1 4.3 5.9a2.1 2.1 0 0 1 2.1-2.3Z" />
    </svg>
  );
}

export function SkipBackIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden>
      <path d="M18 5.5v13L8 12Z" fill="currentColor" />
      <rect x="4.6" y="5.5" width="2" height="13" rx="0.6" fill="currentColor" />
    </svg>
  );
}

export function SkipForwardIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden>
      <path d="M6 5.5v13L16 12Z" fill="currentColor" />
      <rect x="17.4" y="5.5" width="2" height="13" rx="0.6" fill="currentColor" />
    </svg>
  );
}

export function PauseIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden>
      <rect x="6.4" y="5" width="4" height="14" rx="0.8" fill="currentColor" />
      <rect x="13.6" y="5" width="4" height="14" rx="0.8" fill="currentColor" />
    </svg>
  );
}

export function PlayIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden>
      <path d="M7.5 4.8v14.4L19.5 12Z" fill="currentColor" />
    </svg>
  );
}

export function HouseIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M4.2 10.6 12 4l7.8 6.6" />
      <path d="M6.4 9.6V19h11.2V9.6" />
      <path d="M10.2 19v-5.2h3.6V19" />
    </svg>
  );
}

export function PinIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M12 21.2c3.6-4 6.4-7 6.4-10.6a6.4 6.4 0 1 0-12.8 0c0 3.6 2.8 6.6 6.4 10.6Z" />
      <circle cx="12" cy="10.4" r="2.3" />
    </svg>
  );
}

export function AppsIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <rect x="3.2" y="3.2" width="7.4" height="7.4" rx="0.8" />
      <rect x="13.4" y="3.2" width="7.4" height="7.4" rx="0.8" />
      <rect x="3.2" y="13.4" width="7.4" height="7.4" rx="0.8" />
      <rect x="13.4" y="13.4" width="7.4" height="7.4" rx="0.8" />
    </svg>
  );
}

export function InfoIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <circle cx="12" cy="12" r="8.6" />
      <path d="M12 11.2v5.4" />
      <circle cx="12" cy="8.1" r="0.95" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function GearIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <circle cx="12" cy="12" r="6.3" />
      <circle cx="12" cy="12" r="2.2" />
      {Array.from({ length: 9 }, (_, i) => (
        <line key={i} x1="12" y1="2.7" x2="12" y2="4.6" transform={`rotate(${i * 40} 12 12)`} />
      ))}
    </svg>
  );
}

export function DisplayIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <rect x="2.8" y="5" width="18.4" height="11.6" rx="1.2" />
      <path d="M9.2 20.2h5.6" />
      <path d="M12 16.6v3.6" />
    </svg>
  );
}

export function BluetoothIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M7.2 7.6 16.8 16.2 12 21V3l4.8 4.8L7.2 16.4" />
    </svg>
  );
}

export function CarIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M4.4 15.4h15.2v2.4H4.4z" />
      <path d="M5.8 15.4 7.6 9.6h8.8l1.8 5.8" />
      <path d="M7.6 9.6h8.8" />
      <circle cx="7.6" cy="17.8" r="1.4" />
      <circle cx="16.4" cy="17.8" r="1.4" />
    </svg>
  );
}

export function SpeakerIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M4 9.4h3.1L11.4 6v12L7.1 14.6H4z" />
      <path d="M14.8 9.2a4.2 4.2 0 0 1 0 5.6" />
      <path d="M17.9 6.6a8.2 8.2 0 0 1 0 10.8" />
    </svg>
  );
}

export function ChevronIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M6.5 9.5 12 15.2l5.5-5.7" />
    </svg>
  );
}

export function DoubleChevronIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M6.5 5.8 12 11.4l5.5-5.6" />
      <path d="M6.5 12.6 12 18.2l5.5-5.6" />
    </svg>
  );
}

/** points at north: the map turns under it, so the needle shows the way up */
export function CompassNeedle({ bearing }: { bearing: number }) {
  return (
    <svg viewBox="0 0 24 24" aria-hidden style={{ transform: `rotate(${-bearing}deg)` }}>
      <path d="M12 2.5 L16.2 12 L12 10.1 L7.8 12 Z" fill="currentColor" />
      <path d="M12 21.5 L7.8 12 L12 13.9 L16.2 12 Z" fill="currentColor" opacity="0.42" />
    </svg>
  );
}

/* ---- audio sources ---------------------------------------------------------------- */

export function PersonIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <circle cx="12" cy="8.4" r="3.4" />
      <path d="M5.2 20.2c0-3.4 3-5.8 6.8-5.8s6.8 2.4 6.8 5.8" />
    </svg>
  );
}

export function RadioIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M12 20.5V11" />
      <path d="M8.6 14.6a4.8 4.8 0 0 1 6.8 0" />
      <path d="M5.8 11.4a8.9 8.9 0 0 1 12.4 0" />
      <circle cx="12" cy="20.5" r="1" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function CarPlayIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <rect x="2.6" y="5.2" width="18.8" height="12.2" rx="2.6" />
      <path d="M10.3 9.1l4.6 2.6-4.6 2.6z" />
    </svg>
  );
}

export function UsbIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M12 20.4V5.4" />
      <path d="M9.7 7.7 12 5.4l2.3 2.3" />
      <path d="M12 15.6 8 12.9V10.2" />
      <circle cx="8" cy="8.6" r="1.6" />
      <path d="M12 17.2l4-2.7v-1.6" />
      <rect x="14.4" y="9.7" width="3.2" height="3.2" rx="0.6" />
    </svg>
  );
}

export function AuxIcon() {
  return (
    <svg viewBox="0 0 24 24" {...stroke} aria-hidden>
      <path d="M8.6 3.6v6.2a3.4 3.4 0 0 0 6.8 0V3.6" />
      <path d="M12 13.2v7.2" />
      <path d="M9.4 20.4h5.2" />
    </svg>
  );
}

