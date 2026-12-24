import {
  Fragment,
  useCallback,
  useEffect,
  useLayoutEffect,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { splitTime, useNow } from '../components/useNow';
import {
  BluetoothIcon,
  ChevronIcon,
  DisplayIcon,
  DoubleChevronIcon,
  GearIcon,
  MusicIcon,
  PhoneIcon,
  PinIcon,
  ReturnIcon,
  SignalIcon,
  SpeakerIcon,
} from '../components/icons';
import './SetupView.css';

/*
  Three ways a row behaves, and they follow the row's own furniture:

  - a chevron means the row is a picker: its choices open underneath it and take
    ordinary row slots, radios showing which one is picked;
  - a switch means the row toggles in place;
  - neither means the row opens a full page of its own, the top bar taking that
    page's title and a return chip taking the scroll column's top slot.
*/
type Row =
  | { kind: 'header'; label: string }
  | { kind: 'nav'; label: string; strong?: boolean; page: string }
  | { kind: 'pick'; label: string; values: string[]; value: number; preview?: 'theme' }
  | { kind: 'toggle'; label: string; on: boolean };

type Panel = { title: string; rows: Row[]; footer?: 'clock' };
type Category = { id: string; label: string; icon: ReactNode; panel: Panel };

/* theme previews: a card in the theme's background with three lines of its ink */
const themes = [
  { name: 'Light', bg: '#eef0ea', lines: ['#8b9ce8', '#c3cbf2', '#e4e8f9'] },
  { name: 'Blue', bg: '#e9eaf1', lines: ['#4f60d8', '#7f8de8', '#b9c1f4'] },
  { name: 'Dark', bg: '#14161f', lines: ['#7d89ff', '#b7beff', '#e0e4ff'] },
  { name: 'Red', bg: '#14161f', lines: ['#d9575c', '#ee9a9c', '#f7cdcd'] },
];

const themeNames = themes.map((theme) => theme.name);

const pages: Record<string, Panel> = {
  clock: {
    title: 'Clock',
    footer: 'clock',
    rows: [
      { kind: 'pick', label: 'Time Zone', values: ['Central', 'Eastern', 'Pacific'], value: 2 },
      { kind: 'toggle', label: 'Daylight Saving Time', on: true },
      { kind: 'toggle', label: 'Auto Adjust by GPS', on: true },
      { kind: 'toggle', label: '24-Hour Time Format', on: false },
    ],
  },
  customize: {
    title: 'Customize Home Screen',
    rows: [
      {
        kind: 'pick',
        label: 'Widget Layout',
        values: ['Clock · Eco', 'Clock · Scout · Eco', 'Navi half', 'Phone · Audio'],
        value: 0,
      },
      { kind: 'toggle', label: 'Show Eco Score', on: true },
      { kind: 'toggle', label: 'Show Audio Info', on: true },
    ],
  },
  pair: {
    title: 'Pair New Device',
    rows: [
      {
        kind: 'pick',
        label: 'Available Device',
        values: ['iPhone 15', 'Pixel 8', 'Galaxy S24'],
        value: 0,
      },
      { kind: 'toggle', label: 'Auto Connect', on: true },
    ],
  },
  paired: {
    title: 'Paired Devices',
    rows: [
      { kind: 'pick', label: 'Device', values: ['iPhone 15'], value: 0 },
      { kind: 'toggle', label: 'Phone Book Sync', on: true },
      { kind: 'toggle', label: 'Message Access', on: false },
    ],
  },
  contacts: {
    title: 'Contact Sync',
    rows: [
      { kind: 'toggle', label: 'Auto Sync', on: true },
      { kind: 'pick', label: 'Sync Frequency', values: ['Daily', 'Weekly', 'Manual'], value: 0 },
      { kind: 'toggle', label: 'Show Photos', on: false },
    ],
  },
  tutorial: {
    title: 'Tutorial',
    rows: [
      {
        kind: 'pick',
        label: 'Topic',
        values: ['Basic Operations', 'Navigation', 'Bluetooth'],
        value: 0,
      },
      { kind: 'toggle', label: 'Show Hints', on: true },
    ],
  },
  mapupdate: {
    title: 'Map Update',
    rows: [
      { kind: 'header', label: 'Installed: 2026.1' },
      { kind: 'pick', label: 'Update Source', values: ['Wi-Fi', 'USB'], value: 0 },
      { kind: 'toggle', label: 'Auto Update', on: true },
    ],
  },
  calibrate: {
    title: 'Calibrate Position',
    rows: [
      { kind: 'header', label: 'Satellites: 12' },
      { kind: 'toggle', label: 'Auto Calibrate', on: true },
      { kind: 'toggle', label: 'Show Compass', on: false },
    ],
  },
  dataplan: {
    title: 'Data Plan',
    rows: [
      { kind: 'header', label: 'Plan: Connected Services' },
      { kind: 'toggle', label: 'Roaming', on: false },
      { kind: 'toggle', label: 'Send Diagnostics', on: false },
    ],
  },
};

const categories: Category[] = [
  {
    id: 'general',
    label: 'General',
    icon: <GearIcon />,
    panel: {
      title: 'General',
      rows: [
        { kind: 'nav', label: 'Clock', strong: true, page: 'clock' },
        { kind: 'pick', label: 'Language', values: ['English', 'Español', 'Français'], value: 0 },
        { kind: 'nav', label: 'Customize Home Screen', page: 'customize' },
        { kind: 'pick', label: 'Theme Setting', values: themeNames, value: 2, preview: 'theme' },
        { kind: 'toggle', label: 'Beep', on: true },
        { kind: 'pick', label: 'Units of Measurement', values: ['mi', 'km'], value: 0 },
        { kind: 'pick', label: 'Date Format', values: ['MM/DD/YYYY', 'DD/MM/YYYY'], value: 0 },
        { kind: 'pick', label: 'Start Screen', values: ['Home', 'Last Used'], value: 0 },
        { kind: 'toggle', label: 'Auto Hide Bar', on: false },
        { kind: 'toggle', label: 'Confirm on Exit', on: true },
      ],
    },
  },
  {
    id: 'bluetooth',
    label: 'Bluetooth',
    icon: <BluetoothIcon />,
    panel: {
      title: 'Bluetooth',
      rows: [
        { kind: 'toggle', label: 'Bluetooth', on: true },
        { kind: 'nav', label: 'Pair New Device', page: 'pair' },
        { kind: 'nav', label: 'Paired Devices', page: 'paired' },
        { kind: 'toggle', label: 'Auto Connect', on: true },
        { kind: 'pick', label: 'Device Name', values: ['Sienna', 'Highlander'], value: 0 },
        { kind: 'toggle', label: 'Show Notifications', on: false },
      ],
    },
  },
  {
    id: 'audio',
    label: 'Audio',
    icon: <MusicIcon />,
    panel: {
      title: 'Audio',
      rows: [
        { kind: 'pick', label: 'Balance / Fader', values: ['Center', 'Driver'], value: 0 },
        { kind: 'pick', label: 'Equalizer', values: ['Flat', 'Pop', 'Rock'], value: 0 },
        { kind: 'toggle', label: 'Speed Volume Control', on: true },
        { kind: 'pick', label: 'Source Priority', values: ['Bluetooth', 'USB', 'FM'], value: 0 },
        { kind: 'toggle', label: 'Surround', on: false },
      ],
    },
  },
  {
    id: 'phone',
    label: 'Phone',
    icon: <PhoneIcon />,
    panel: {
      title: 'Phone',
      rows: [
        { kind: 'toggle', label: 'Auto Answer', on: false },
        { kind: 'toggle', label: 'Auto Transfer', on: true },
        { kind: 'nav', label: 'Contact Sync', page: 'contacts' },
        { kind: 'pick', label: 'Ringtone Volume', values: ['3', '4', '5'], value: 1 },
        { kind: 'toggle', label: 'Message Notifications', on: true },
      ],
    },
  },
  {
    id: 'voice',
    label: 'Voice',
    icon: <SpeakerIcon />,
    panel: {
      title: 'Voice',
      rows: [
        { kind: 'pick', label: 'Wake Word', values: ['Hey Toyota'], value: 0 },
        { kind: 'pick', label: 'Voice Volume', values: ['3', '4', '5'], value: 0 },
        { kind: 'toggle', label: 'Spoken Hints', on: true },
        { kind: 'nav', label: 'Tutorial', page: 'tutorial' },
      ],
    },
  },
  {
    id: 'display',
    label: 'Display',
    icon: <DisplayIcon />,
    panel: {
      title: 'Display',
      rows: [
        { kind: 'pick', label: 'Brightness', values: ['Auto', 'Day', 'Night'], value: 0 },
        { kind: 'toggle', label: 'Auto Dimmer', on: true },
        { kind: 'toggle', label: 'Camera Delay', on: false },
        { kind: 'pick', label: 'Screen Off', values: ['Never', '30 s', '1 min'], value: 0 },
      ],
    },
  },
  {
    id: 'navigation',
    label: 'Navigation',
    icon: <PinIcon />,
    panel: {
      title: 'Navigation',
      rows: [
        { kind: 'toggle', label: 'Show Traffic', on: true },
        { kind: 'pick', label: 'Map Detail', values: ['Normal', 'High'], value: 0 },
        { kind: 'nav', label: 'Map Update', page: 'mapupdate' },
        { kind: 'nav', label: 'Calibrate Position', page: 'calibrate' },
      ],
    },
  },
  {
    id: 'data',
    label: 'Data',
    icon: <SignalIcon />,
    panel: {
      title: 'Data',
      rows: [
        { kind: 'toggle', label: 'DCM', on: true },
        { kind: 'nav', label: 'Data Plan', page: 'dataplan' },
        { kind: 'pick', label: 'Connection', values: ['4G', '3G', 'Off'], value: 0 },
        { kind: 'toggle', label: 'Send Diagnostics', on: false },
      ],
    },
  },
];

const FLICK = 18;
const WHEEL_LOCK = 300;

type Props = {
  /** the top bar follows the open page: its title, or null for the split view */
  onTitle?: (title: string | null) => void;
};

export function SetupView({ onTitle }: Props) {
  const [cats, setCats] = useState<Category[]>(categories);
  const [opened, setOpened] = useState<Record<string, Panel>>(pages);
  const [active, setActive] = useState(0);
  const [pageId, setPageId] = useState<string | null>(null);
  const [pick, setPick] = useState<number | null>(null);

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
  }, [pageId]);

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
    setPanel({
      top: el.scrollTop,
      max: el.scrollHeight - el.clientHeight,
      ratio: el.scrollHeight > 0 ? el.clientHeight / el.scrollHeight : 1,
    });
  }, []);

  /* opening a picker can open its choices below the fold: bring them into view */
  useLayoutEffect(() => {
    if (pick === null) return;
    const opts = panelRef.current?.querySelectorAll('.setup-opt');
    opts?.[opts.length - 1]?.scrollIntoView({ block: 'nearest' });
  }, [pick]);

  useLayoutEffect(() => {
    const el = panelRef.current;
    if (!el) return;
    el.scrollTop = 0;
    readPanel();
    const ro = new ResizeObserver(readPanel);
    ro.observe(el);
    return () => ro.disconnect();
  }, [active, pageId, readPanel]);

  const subPage = pageId ? opened[pageId] : null;
  const panelRows = subPage ? subPage.rows : cats[active].panel.rows;

  useEffect(() => {
    onTitle?.(subPage ? subPage.title : null);
  }, [onTitle, subPage]);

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

  const scrollPanel = (direction: number) => {
    const el = panelRef.current;
    if (!el) return;
    el.scrollBy({ top: direction * el.clientHeight, behavior: 'smooth' });
  };

  const editRow = (index: number, fn: (row: Row) => Row) => {
    const apply = (rows: Row[]) => rows.map((row, i) => (i === index ? fn(row) : row));
    if (pageId) {
      setOpened((all) => ({
        ...all,
        [pageId]: { ...all[pageId], rows: apply(all[pageId].rows) },
      }));
    } else {
      setCats((list) =>
        list.map((cat, i) =>
          i === active ? { ...cat, panel: { ...cat.panel, rows: apply(cat.panel.rows) } } : cat,
        ),
      );
    }
  };

  const pressRow = (index: number) => {
    const row = panelRows[index];
    if (row.kind === 'nav') {
      setPick(null);
      setPageId(row.page);
    } else if (row.kind === 'pick') {
      setPick(pick === index ? null : index);
    } else if (row.kind === 'toggle') {
      editRow(index, (r) => (r.kind === 'toggle' ? { ...r, on: !r.on } : r));
    }
  };

  const choose = (index: number, value: number) => {
    editRow(index, (row) => (row.kind === 'pick' ? { ...row, value } : row));
    setPick(null);
  };

  const goBack = () => {
    setPick(null);
    setPageId(null);
  };

  const atTop = panel.top <= 1;
  const atEnd = panel.max <= 1 || panel.top >= panel.max - 1;
  const thumbH = Math.max(9, panel.ratio * 100);
  const thumbTop = panel.max > 0 ? (panel.top / panel.max) * (100 - thumbH) : 0;
  const showScroll = !subPage || panel.max > 1;

  const select = (index: number) => {
    setActive(index);
    setPick(null);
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

  const format24 = panelRows.some(
    (row) => row.kind === 'toggle' && row.label === '24-Hour Time Format' && row.on,
  );

  return (
    <div className={`setup${subPage ? ' setup--sub' : ''}`}>
      {!subPage && (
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
      )}

      <div className="setup__panel-col">
        <div className="setup__panel" ref={panelRef} onScroll={readPanel}>
          {panelRows.map((row, i) => (
            <Fragment key={`${pageId ?? cats[active].id}-${i}`}>
              <RowView row={row} open={pick === i} onPress={() => pressRow(i)} />

              {pick === i &&
                row.kind === 'pick' &&
                row.values.map((value, vi) => (
                  <button
                    key={value}
                    type="button"
                    className="setup-opt"
                    data-on={vi === row.value}
                    onClick={() => choose(i, vi)}
                  >
                    <span className="setup-opt__radio" />
                    {row.preview === 'theme' ? (
                      <ThemeCard theme={themes[vi]} />
                    ) : (
                      <span className="setup-opt__label">{value}</span>
                    )}
                  </button>
                ))}
            </Fragment>
          ))}
        </div>

        {subPage?.footer === 'clock' && <ClockPreview format24={format24} />}

        <div className="setup__scroll">
          {subPage ? (
            <button
              type="button"
              className="setup__chip setup__chip--back"
              onClick={goBack}
              aria-label="Back"
            >
              <ReturnIcon />
            </button>
          ) : (
            <button
              type="button"
              className="setup__chip setup__chip--up"
              onClick={() => scrollPanel(-1)}
              disabled={atTop}
              aria-label="Page up"
            >
              <DoubleChevronIcon />
            </button>
          )}

          {showScroll && (
            <>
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
            </>
          )}
        </div>
      </div>
    </div>
  );
}

function RowView({ row, open, onPress }: { row: Row; open: boolean; onPress: () => void }) {
  if (row.kind === 'header') {
    return <div className="setup-row setup-row--header">{row.label}</div>;
  }

  return (
    <button
      type="button"
      className={`setup-row setup-row--tap${open ? ' is-open' : ''}${
        row.kind === 'nav' && row.strong ? ' is-strong' : ''
      }`}
      onClick={onPress}
    >
      <span className="setup-row__label">{row.label}</span>

      {row.kind === 'pick' && row.preview !== 'theme' && (
        <span className="setup-row__value">{row.values[row.value]}</span>
      )}

      {row.kind === 'pick' && row.preview === 'theme' && (
        <span className="setup-row__swatch">
          <ThemeCard theme={themes[row.value]} />
        </span>
      )}

      {row.kind === 'toggle' && (
        <span className="setup-row__switch" data-on={row.on}>
          <span className="setup-row__switch-fill" />
          <span className="setup-row__switch-label">{row.on ? 'On' : 'Off'}</span>
        </span>
      )}

      {row.kind === 'pick' && (
        <span className="setup-row__chev">
          <ChevronIcon />
        </span>
      )}
    </button>
  );
}

function ThemeCard({ theme }: { theme: (typeof themes)[number] }) {
  return (
    <span className="theme-card" style={{ background: theme.bg }}>
      {theme.lines.map((colour) => (
        <span key={colour} className="theme-card__line" style={{ background: colour }} />
      ))}
    </span>
  );
}

/* the clock page's own readout, bottom right, following the format switch */
function ClockPreview({ format24 }: { format24: boolean }) {
  const now = useNow();
  const { time, meridiem } = splitTime(now);
  const hours = String(now.getHours()).padStart(2, '0');
  const minutes = String(now.getMinutes()).padStart(2, '0');

  return (
    <div className="setup-preview">{format24 ? `${hours}:${minutes}` : `${time} ${meridiem}`}</div>
  );
}
