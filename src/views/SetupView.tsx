import { useCallback, useEffect, useLayoutEffect, useRef, useState, type ReactNode } from 'react';
import {
  BluetoothIcon,
  ChevronIcon,
  DisplayIcon,
  DoubleChevronIcon,
  GearIcon,
  MusicIcon,
  PhoneIcon,
  PinIcon,
  SignalIcon,
  SpeakerIcon,
} from '../components/icons';
import './SetupView.css';

/*
  One row model for the panel. Rows are all the same height, so the panel and the
  category list share a rhythm — that equality is the point of the layout.
*/
type Row =
  | { kind: 'header'; label: string }
  | { kind: 'nav'; label: string }
  | { kind: 'nested'; label: string }
  | { kind: 'select'; label: string; values: string[]; value: number }
  | { kind: 'swatch'; label: string; values: string[]; value: number }
  | { kind: 'toggle'; label: string; on: boolean };

type Category = { id: string; label: string; icon: ReactNode; rows: Row[] };

/* theme previews for the Theme Setting swatch: three stacked bars each */
const themes = [
  ['#e2e6f7', '#9aa2d8', '#3b4060'],
  ['#efe4c8', '#c9a86a', '#5a4a2a'],
  ['#5e6484', '#2b3050', '#12141f'],
];

const categories: Category[] = [
  {
    id: 'general',
    label: 'General',
    icon: <GearIcon />,
    rows: [
      { kind: 'header', label: 'Clock' },
      { kind: 'select', label: 'Language', values: ['English', 'Español', 'Français'], value: 0 },
      { kind: 'nav', label: 'Customize Home Screen' },
      { kind: 'swatch', label: 'Theme Setting', values: ['Modern', 'Classic', 'Night'], value: 0 },
      { kind: 'toggle', label: 'Beep', on: true },
      { kind: 'nested', label: 'Units of Measurement' },
      { kind: 'select', label: 'Time Zone', values: ['Central', 'Eastern', 'Pacific'], value: 0 },
      { kind: 'select', label: 'Clock Display', values: ['12-hour', '24-hour'], value: 0 },
      { kind: 'toggle', label: 'Daylight Saving Time', on: false },
      { kind: 'toggle', label: 'Auto Adjust Clock', on: true },
    ],
  },
  {
    id: 'bluetooth',
    label: 'Bluetooth',
    icon: <BluetoothIcon />,
    rows: [
      { kind: 'header', label: 'Bluetooth' },
      { kind: 'toggle', label: 'Bluetooth', on: true },
      { kind: 'nav', label: 'Pair New Device' },
      { kind: 'nav', label: 'Paired Devices' },
      { kind: 'toggle', label: 'Auto Connect', on: true },
      { kind: 'select', label: 'Device Name', values: ['Sienna', 'Highlander'], value: 0 },
      { kind: 'toggle', label: 'Show Notifications', on: false },
    ],
  },
  {
    id: 'audio',
    label: 'Audio',
    icon: <MusicIcon />,
    rows: [
      { kind: 'header', label: 'Audio' },
      { kind: 'select', label: 'Balance / Fader', values: ['Center', 'Driver'], value: 0 },
      { kind: 'select', label: 'Equalizer', values: ['Flat', 'Pop', 'Rock'], value: 0 },
      { kind: 'toggle', label: 'Speed Volume Control', on: true },
      { kind: 'select', label: 'Source Priority', values: ['Bluetooth', 'USB', 'FM'], value: 0 },
      { kind: 'toggle', label: 'Surround', on: false },
    ],
  },
  {
    id: 'phone',
    label: 'Phone',
    icon: <PhoneIcon />,
    rows: [
      { kind: 'header', label: 'Phone' },
      { kind: 'toggle', label: 'Auto Answer', on: false },
      { kind: 'toggle', label: 'Auto Transfer', on: true },
      { kind: 'nav', label: 'Contact Sync' },
      { kind: 'select', label: 'Ringtone Volume', values: ['3', '4', '5'], value: 1 },
      { kind: 'toggle', label: 'Message Notifications', on: true },
    ],
  },
  {
    id: 'voice',
    label: 'Voice',
    icon: <SpeakerIcon />,
    rows: [
      { kind: 'header', label: 'Voice' },
      { kind: 'select', label: 'Wake Word', values: ['Hey Toyota'], value: 0 },
      { kind: 'select', label: 'Voice Volume', values: ['3', '4', '5'], value: 0 },
      { kind: 'toggle', label: 'Spoken Hints', on: true },
      { kind: 'nav', label: 'Tutorial' },
    ],
  },
  {
    id: 'display',
    label: 'Display',
    icon: <DisplayIcon />,
    rows: [
      { kind: 'header', label: 'Display' },
      { kind: 'select', label: 'Brightness', values: ['Auto', 'Day', 'Night'], value: 0 },
      { kind: 'toggle', label: 'Auto Dimmer', on: true },
      { kind: 'toggle', label: 'Camera Delay', on: false },
      { kind: 'select', label: 'Screen Off', values: ['Never', '30 s', '1 min'], value: 0 },
    ],
  },
  {
    id: 'navigation',
    label: 'Navigation',
    icon: <PinIcon />,
    rows: [
      { kind: 'header', label: 'Navigation' },
      { kind: 'toggle', label: 'Show Traffic', on: true },
      { kind: 'select', label: 'Map Detail', values: ['Normal', 'High'], value: 0 },
      { kind: 'nav', label: 'Map Update' },
      { kind: 'nav', label: 'Calibrate Position' },
    ],
  },
  {
    id: 'data',
    label: 'Data',
    icon: <SignalIcon />,
    rows: [
      { kind: 'header', label: 'Data Services' },
      { kind: 'toggle', label: 'DCM', on: true },
      { kind: 'nav', label: 'Data Plan' },
      { kind: 'select', label: 'Connection', values: ['4G', '3G', 'Off'], value: 0 },
      { kind: 'toggle', label: 'Send Diagnostics', on: false },
    ],
  },
];

const FLICK = 18;
const WHEEL_LOCK = 300;

export function SetupView() {
  const [cats, setCats] = useState<Category[]>(categories);
  const [active, setActive] = useState(0);
  const [offset, setOffset] = useState(0);
  const [slots, setSlots] = useState(6);
  const [dir, setDir] = useState(0);
  const [leaving, setLeaving] = useState<{ offset: number; dir: number } | null>(null);
  const [panel, setPanel] = useState({ top: 0, max: 0, ratio: 1 });

  const listRef = useRef<HTMLDivElement>(null);
  const panelRef = useRef<HTMLDivElement>(null);
  const drag = useRef<{ y: number } | null>(null);
  const flicked = useRef(false);
  const wheelAt = useRef(0);

  /* how many rows the list column shows: measured, not assumed */
  useLayoutEffect(() => {
    const el = listRef.current;
    if (!el) return;
    const measure = () => {
      const pageEl = el.querySelector<HTMLElement>('.setup__page');
      const row = el.querySelector<HTMLElement>('.setup-item, .setup__nav');
      if (!pageEl || !row || row.offsetHeight === 0) return;
      const pad = parseFloat(getComputedStyle(pageEl).paddingTop) || 0;
      setSlots(Math.max(2, Math.floor((pageEl.clientHeight - pad) / row.offsetHeight)));
    };
    measure();
    const ro = new ResizeObserver(measure);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const rows = cats[active].rows;
  const total = cats.length;

  /* which rows a given offset puts on screen, chevrons included */
  const pageFor = (at: number) => {
    const up = at > 0;
    const held = up ? 1 : 0;
    const down = at + (slots - held) < total;
    const count = Math.max(1, slots - held - (down ? 1 : 0));
    return { up, down, count, items: cats.slice(at, at + count) };
  };

  const page = pageFor(offset);
  // the last page keeps a full column: the up chevron takes the freed slot
  const lastOffset = Math.max(0, total - Math.max(1, slots - 1));

  const pageList = (direction: number) => {
    const size = page.count;
    const next =
      direction > 0 ? Math.min(lastOffset, offset + size) : Math.max(0, offset - size);
    if (next === offset) return;
    setLeaving({ offset, dir: direction });
    setDir(direction);
    setOffset(next);
  };

  /* the outgoing layer is dropped when its slide is done — a timer, not
     animationend, so a reduced-motion build that never animates still clears */
  useEffect(() => {
    if (!leaving) return;
    const timer = setTimeout(() => setLeaving(null), 320);
    return () => clearTimeout(timer);
  }, [leaving]);

  const readPanel = useCallback(() => {
    const el = panelRef.current;
    if (!el) return;
    const max = el.scrollHeight - el.clientHeight;
    setPanel({
      top: el.scrollTop,
      max,
      ratio: el.scrollHeight > 0 ? el.clientHeight / el.scrollHeight : 1,
    });
  }, []);

  useLayoutEffect(() => {
    const el = panelRef.current;
    if (!el) return;
    el.scrollTop = 0;
    readPanel();
    const ro = new ResizeObserver(readPanel);
    ro.observe(el);
    return () => ro.disconnect();
  }, [active, readPanel]);

  useEffect(() => {
    const el = listRef.current;
    if (!el) return;
    const onWheel = (e: WheelEvent) => {
      if (Math.abs(e.deltaY) < 2) return;
      const now = Date.now();
      if (now < wheelAt.current) return;
      wheelAt.current = now + WHEEL_LOCK;
      pageList(e.deltaY > 0 ? 1 : -1);
    };
    el.addEventListener('wheel', onWheel, { passive: true });
    return () => el.removeEventListener('wheel', onWheel);
  });

  const scrollPanel = (dir: number) => {
    const el = panelRef.current;
    if (!el) return;
    el.scrollBy({ top: dir * el.clientHeight, behavior: 'smooth' });
  };

  const pressRow = (index: number) => {
    setCats((list) =>
      list.map((cat, ci) => {
        if (ci !== active) return cat;
        return {
          ...cat,
          rows: cat.rows.map((row, ri) => {
            if (ri !== index) return row;
            if (row.kind === 'toggle') return { ...row, on: !row.on };
            if (row.kind === 'select' || row.kind === 'swatch') {
              return { ...row, value: (row.value + 1) % row.values.length };
            }
            return row;
          }),
        };
      }),
    );
  };

  const atTop = panel.top <= 1;
  const atEnd = panel.max <= 1 || panel.top >= panel.max - 1;
  const thumbH = Math.max(9, panel.ratio * 100);
  const thumbTop = panel.max > 0 ? (panel.top / panel.max) * (100 - thumbH) : 0;

  const select = (index: number) => {
    setActive(index);
    setDir(0);
    setOffset(Math.min(offset, lastOffset));
  };

  const isFlick = () => {
    if (!flicked.current) return false;
    flicked.current = false;
    return true;
  };

  /*
    A page is one layer. Paging mounts the next layer sliding in while the old
    one slides out, so the column moves a whole screenful instead of swapping.
  */
  const renderPage = (at: number, kind: 'in' | 'out') => {
    const { up, down, items } = pageFor(at);
    const slide = kind === 'out' ? leaving?.dir ?? 0 : dir;
    return (
      <div
        key={`${kind}-${at}`}
        className={`setup__page setup__page--${kind}${
          slide ? `-${slide > 0 ? 'down' : 'up'}` : ''
        }`}
        aria-hidden={kind === 'out' || undefined}
      >
        {up && (
          <button
            type="button"
            className="setup__nav setup__nav--up"
            onClick={() => pageList(-1)}
            aria-label="Previous"
          >
            <ChevronIcon />
          </button>
        )}

        {items.map((cat, i) => {
          const index = at + i;
          return (
            <button
              key={cat.id}
              type="button"
              className={`setup-item${index === active ? ' is-on' : ''}`}
              onClick={() => {
                if (isFlick()) return;
                select(index);
              }}
            >
              <span className="setup-item__art">{cat.icon}</span>
              <span className="setup-item__label">{cat.label}</span>
            </button>
          );
        })}

        {down && (
          <button
            type="button"
            className="setup__nav setup__nav--down"
            onClick={() => pageList(1)}
            aria-label="More"
          >
            <ChevronIcon />
          </button>
        )}
      </div>
    );
  };

  return (
    <div className="setup">
      <div
        className="setup__list"
        ref={listRef}
        onPointerDown={(e) => {
          drag.current = { y: e.clientY };
          flicked.current = false;
        }}
        onPointerUp={(e) => {
          const start = drag.current;
          drag.current = null;
          if (!start) return;
          const dy = e.clientY - start.y;
          if (Math.abs(dy) < FLICK) return;
          flicked.current = true;
          pageList(dy < 0 ? 1 : -1);
        }}
      >
        {leaving && renderPage(leaving.offset, 'out')}
        {renderPage(offset, 'in')}
      </div>

      <div className="setup__panel-col">
        <div className="setup__panel" ref={panelRef} onScroll={readPanel}>
          {rows.map((row, i) => (
            <RowView key={`${cats[active].id}-${i}`} row={row} onPress={() => pressRow(i)} />
          ))}
        </div>

        <div className="setup__scroll">
          <button
            type="button"
            className="setup__chip setup__chip--up"
            onClick={() => scrollPanel(-1)}
            disabled={atTop}
            aria-label="Page up"
          >
            <DoubleChevronIcon />
          </button>

          <div className="setup__track">
            <div
              className="setup__thumb"
              style={{ top: `${thumbTop}%`, height: `${thumbH}%` }}
            />
          </div>

          <button
            type="button"
            className="setup__chip setup__chip--down"
            onClick={() => scrollPanel(1)}
            disabled={atEnd}
            aria-label="Page down"
          >
            <DoubleChevronIcon />
          </button>
        </div>
      </div>
    </div>
  );
}

function RowView({ row, onPress }: { row: Row; onPress: () => void }) {
  if (row.kind === 'header') {
    return <div className="setup-row setup-row--header">{row.label}</div>;
  }

  return (
    <button
      type="button"
      className={`setup-row setup-row--tap${row.kind === 'nested' ? ' setup-row--solo' : ''}`}
      onClick={onPress}
    >
      <span className="setup-row__label">{row.label}</span>

      {row.kind === 'select' && <span className="setup-row__value">{row.values[row.value]}</span>}

      {row.kind === 'swatch' && (
        <span className="setup-row__swatch" aria-label={row.values[row.value]}>
          {themes[row.value % themes.length].map((colour) => (
            <span key={colour} className="setup-row__bar" style={{ background: colour }} />
          ))}
        </span>
      )}

      {row.kind === 'toggle' && (
        <span className="setup-row__switch" data-on={row.on}>
          <span className="setup-row__switch-fill" />
          <span className="setup-row__switch-label">{row.on ? 'On' : 'Off'}</span>
        </span>
      )}

      {(row.kind === 'select' || row.kind === 'swatch' || row.kind === 'nested') && (
        <span className="setup-row__chev">
          <ChevronIcon />
        </span>
      )}
    </button>
  );
}
