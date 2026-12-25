import {
  Fragment,
  useCallback,
  useEffect,
  useLayoutEffect,
  useRef,
  useState,
  type CSSProperties,
  type ReactNode,
  type RefObject,
} from 'react';
import { splitTime, useNow } from '../components/useNow';
import { SystemSheet, type SheetSpec } from '../components/SystemSheet';
import { themes, type ThemeId } from '../themes';
import { createPortal } from 'react-dom';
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

  A permission is a switch too, but we only mirror it: the switch shows what
  Android currently says, and tapping it hands off to whichever system screen
  owns the grant. Nothing here can be granted from inside the launcher.
*/
type Row =
  | { kind: 'header'; label: string }
  | { kind: 'nav'; label: string; page: string }
  | { kind: 'pick'; label: string; values: string[]; value: number; preview?: 'theme' }
  | { kind: 'toggle'; label: string; on: boolean }
  | { kind: 'grant'; label: string; on: boolean; system: 'home' | 'location' | 'install' };

type Panel = { title: string; rows: Row[]; footer?: 'clock' };
type Category = { id: string; label: string; icon: ReactNode; panel: Panel };

const themeNames = themes.map((theme) => theme.name);

const pages: Record<string, Panel> = {
  permissions: {
    title: 'Permissions',
    rows: [
      { kind: 'grant', label: 'Default Home App', on: false, system: 'home' },
      { kind: 'grant', label: 'Location', on: false, system: 'location' },
      { kind: 'grant', label: 'Install Apps', on: false, system: 'install' },
    ],
  },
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
  projection: { title: 'Projection Settings', rows: [] },
  keyboardhistory: { title: 'Delete Keyboard History', rows: [] },
  driver: { title: 'Driver Setting', rows: [] },
  personaldata: { title: 'Delete Personal Data', rows: [] },
  gracenote: { title: 'Gracenote Database Update', rows: [] },
  softwareinfo: { title: 'Software Information', rows: [] },
  software: {
    title: 'Software Update',
    rows: [
      { kind: 'header', label: 'Installed: 2026.12' },
      { kind: 'toggle', label: 'Automatic Updates', on: true },
      { kind: 'header', label: 'Last Checked: Today 09:41' },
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
        { kind: 'nav', label: 'Clock', page: 'clock' },
        { kind: 'pick', label: 'Language', values: ['English', 'Français', 'Español'], value: 0 },
        { kind: 'nav', label: 'Customize Home Screen', page: 'customize' },
        { kind: 'nav', label: 'Projection Settings', page: 'projection' },
        { kind: 'toggle', label: 'Beep', on: true },
        { kind: 'pick', label: 'Theme Setting', values: themeNames, value: 0, preview: 'theme' },
        { kind: 'pick', label: 'Keyboard Layout', values: ['QWERTY', 'ABC'], value: 0 },
        { kind: 'nav', label: 'Delete Keyboard History', page: 'keyboardhistory' },
        { kind: 'toggle', label: 'Memorize Keyboard History', on: true },
        { kind: 'toggle', label: 'Animation', on: true },
        { kind: 'nav', label: 'Driver Setting', page: 'driver' },
        { kind: 'nav', label: 'Delete Personal Data', page: 'personaldata' },
        { kind: 'nav', label: 'Software Update', page: 'software' },
        { kind: 'nav', label: 'Gracenote Database Update', page: 'gracenote' },
        { kind: 'nav', label: 'Software Information', page: 'softwareinfo' },
        { kind: 'pick', label: 'SW Sensitivity Level', values: ['1', '2', '3', '4', '5'], value: 2 },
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
const SLIDE = 260;
const UNROLL = 240;

type Props = {
  /** the top bar follows the open page: its title, or null for the split view */
  onTitle?: (title: string | null) => void;
  /* the theme picker reads and writes the launcher's theme, not a local copy */
  theme: ThemeId;
  onTheme: (theme: ThemeId) => void;
};

type ScrollInfo = { top: number; max: number; ratio: number };

/* one scroll container's position, re-read on resize and on demand */
function useScroller(ref: RefObject<HTMLDivElement | null>, resetKey: string) {
  const [info, setInfo] = useState<ScrollInfo>({ top: 0, max: 0, ratio: 1 });

  const read = useCallback(() => {
    const el = ref.current;
    if (!el) return;
    setInfo({
      top: el.scrollTop,
      max: el.scrollHeight - el.clientHeight,
      ratio: el.scrollHeight > 0 ? el.clientHeight / el.scrollHeight : 1,
    });
  }, [ref]);

  useLayoutEffect(() => {
    const el = ref.current;
    if (!el) return;
    el.scrollTop = 0;
    read();
    const ro = new ResizeObserver(read);
    ro.observe(el);
    return () => ro.disconnect();
  }, [resetKey, read, ref]);

  return { info, read };
}

export function SetupView({ onTitle, theme, onTheme }: Props) {
  const [cats, setCats] = useState<Category[]>(categories);
  const [opened, setOpened] = useState<Record<string, Panel>>(pages);
  const [active, setActive] = useState(0);
  const [pageId, setPageId] = useState<string | null>(null);
  const [closingPage, setClosingPage] = useState<string | null>(null);
  const [pick, setPick] = useState<number | null>(null);
  const [closingPick, setClosingPick] = useState<number | null>(null);
  /* which permission row is currently handed off to the system */
  const [sheet, setSheet] = useState<number | null>(null);

  const [offset, setOffset] = useState(0);
  const [slots, setSlots] = useState(6);
  const [dir, setDir] = useState(0);
  const [leaving, setLeaving] = useState<{ offset: number; dir: number } | null>(null);

  const listRef = useRef<HTMLDivElement>(null);
  const splitRef = useRef<HTMLDivElement>(null);
  const pageRef = useRef<HTMLDivElement>(null);
  const drag = useRef<{ y: number } | null>(null);
  const flicked = useRef(false);
  const wheelAt = useRef(0);

  const subKey = pageId ?? closingPage;
  const splitScroll = useScroller(splitRef, String(active));
  const pageScroll = useScroller(pageRef, subKey ?? '');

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
    const timer = setTimeout(() => setLeaving(null), SLIDE + 60);
    return () => clearTimeout(timer);
  }, [leaving]);

  useEffect(() => {
    if (!closingPage) return;
    const timer = setTimeout(() => setClosingPage(null), SLIDE + 40);
    return () => clearTimeout(timer);
  }, [closingPage]);

  useEffect(() => {
    if (closingPick === null) return;
    const timer = setTimeout(() => setClosingPick(null), UNROLL);
    return () => clearTimeout(timer);
  }, [closingPick]);

  const subPanel = pageId ? opened[pageId] : closingPage ? opened[closingPage] : null;
  const splitRows = cats[active].panel.rows;

  useEffect(() => {
    onTitle?.(pageId ? opened[pageId].title : null);
  }, [onTitle, pageId, opened]);

  const splitRead = splitScroll.read;
  const pageRead = pageScroll.read;

  /* a picker near the fold opens below it: once the choices have unrolled,
     pull them into view rather than leaving the press with nothing to show */
  useEffect(() => {
    if (pick === null) return;
    const el = pageId ? pageRef.current : splitRef.current;
    if (!el) return;
    const timer = setTimeout(() => {
      const opts = el.querySelectorAll('.setup-opt');
      const last = opts[opts.length - 1];
      if (!last) return;
      const over = last.getBoundingClientRect().bottom - el.getBoundingClientRect().bottom;
      if (over > 0) el.scrollTo({ top: el.scrollTop + over, behavior: 'smooth' });
      (pageId ? pageRead : splitRead)();
    }, UNROLL + 20);
    return () => clearTimeout(timer);
  }, [pick, pageId, pageRead, splitRead]);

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

  const scrollPanel = (ref: RefObject<HTMLDivElement | null>) => (direction: number) => {
    const el = ref.current;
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

  const closePick = (index: number) => {
    setClosingPick(index);
    setPick(null);
  };

  const visibleRows = subPanel ? subPanel.rows : splitRows;

  /* a theme row has no value of its own: it shows the theme the launcher is in */
  const valueOf = (row: Row) =>
    row.kind === 'pick' && row.preview === 'theme'
      ? Math.max(0, themes.findIndex((item) => item.id === theme))
      : row.kind === 'pick'
        ? row.value
        : 0;

  const pressRow = (index: number) => {
    const row = visibleRows[index];
    if (row.kind === 'nav') {
      setClosingPick(null);
      setPick(null);
      setPageId(row.page);
    } else if (row.kind === 'pick') {
      if (pick === index) closePick(index);
      else {
        setClosingPick(null);
        setPick(index);
      }
    } else if (row.kind === 'toggle') {
      editRow(index, (r) => (r.kind === 'toggle' ? { ...r, on: !r.on } : r));
    } else if (row.kind === 'grant') {
      setSheet(index);
    }
  };

  const choose = (index: number, value: number) => {
    const row = visibleRows[index];
    if (row.kind === 'pick' && row.preview === 'theme') {
      onTheme(themes[value].id);
    } else {
      editRow(index, (r) => (r.kind === 'pick' ? { ...r, value } : r));
    }
    closePick(index);
  };

  const goBack = () => {
    if (!pageId) return;
    setSheet(null);
    setClosingPick(null);
    setPick(null);
    setClosingPage(pageId);
    setPageId(null);
  };

  const select = (index: number) => {
    setActive(index);
    setPick(null);
    setClosingPick(null);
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

  /* rows plus whichever picker is open or collapsing under them */
  const renderRows = (rows: Row[], live: boolean) =>
    rows.map((row, i) => {
      const isOpen = live && pick === i;
      const isClosing = live && closingPick === i;
      return (
        <Fragment key={i}>
          <RowView row={row} open={isOpen} value={valueOf(row)} onPress={() => pressRow(i)} />

          {row.kind === 'pick' && (isOpen || isClosing) && (
            <Options
              row={row}
              value={valueOf(row)}
              closing={isClosing}
              onChoose={(value) => choose(i, value)}
            />
          )}
        </Fragment>
      );
    });

  const sheetRow = sheet != null ? visibleRows[sheet] : undefined;
  const sheetSpec = sheetRow?.kind === 'grant' ? sheetFor(sheetRow) : null;

  const clockFormat24 = (subPanel?.rows ?? []).some(
    (row) => row.kind === 'toggle' && row.label === '24-Hour Time Format' && row.on,
  );

  return (
    <div className="setup">
      <div className="setup__split" aria-hidden={!!subPanel}>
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
          <div className="setup__panel" ref={splitRef} onScroll={splitRead}>
            {renderRows(splitRows, !subPanel)}
          </div>

          <ScrollColumn
            info={splitScroll.info}
            top={
              <button
                type="button"
                className="setup__chip setup__chip--up"
                onClick={() => scrollPanel(splitRef)(-1)}
                disabled={splitScroll.info.top <= 1}
                aria-label="Page up"
              >
                <DoubleChevronIcon />
              </button>
            }
            onPage={scrollPanel(splitRef)}
            showTrack
          />
        </div>
      </div>

      {subPanel && (
        <div className={`setup__sub${pageId ? '' : ' is-closing'}`}>
          <div className="setup__panel-col">
            <div className="setup__panel" ref={pageRef} onScroll={pageRead}>
              {renderRows(subPanel.rows, !!pageId)}
            </div>

            {subPanel.footer === 'clock' && <ClockPreview format24={clockFormat24} />}

            <ScrollColumn
              info={pageScroll.info}
              top={
                <button
                  type="button"
                  className="setup__chip setup__chip--back"
                  onClick={goBack}
                  aria-label="Back"
                >
                  <ReturnIcon />
                </button>
              }
              onPage={scrollPanel(pageRef)}
              showTrack={pageScroll.info.max > 1}
            />
          </div>
        </div>
      )}

      {/* a system screen covers the bar too, so it has to leave the view layer */}
      {sheetSpec &&
        sheet != null &&
        createPortal(
          <SystemSheet
            spec={sheetSpec}
            onChange={(on) => editRow(sheet, (r) => (r.kind === 'grant' ? { ...r, on } : r))}
            onClose={() => setSheet(null)}
          />,
          document.querySelector('.stage') ?? document.body,
        )}
    </div>
  );
}

/*
  What the system asks, per permission. These are Android's words, not ours: the
  home app is a radio list, location is a runtime dialog, and install permission
  is a page with one switch. The mockup shows the three shapes we have to cope
  with rather than pretending they are uniform.
*/
function sheetFor(row: Extract<Row, { kind: 'grant' }>): SheetSpec {
  if (row.system === 'home') {
    return {
      kind: 'choice',
      title: 'Home app',
      options: ['Car Launcher', 'Yoder'],
      selected: row.on ? 1 : 0,
      grant: 1,
    };
  }
  if (row.system === 'location') {
    return {
      kind: 'dialog',
      title: 'Allow Yoder to access this device\u2019s location?',
      body: 'While the app is in use',
    };
  }
  return {
    kind: 'toggle',
    title: 'Install unknown apps',
    row: 'Yoder',
    note: 'Allow from this source',
    on: row.on,
  };
}

function ScrollColumn({
  info,
  top,
  onPage,
  showTrack,
}: {
  info: ScrollInfo;
  top: ReactNode;
  onPage: (direction: number) => void;
  showTrack: boolean;
}) {
  const atEnd = info.max <= 1 || info.top >= info.max - 1;
  const thumbH = Math.max(9, info.ratio * 100);
  const thumbTop = info.max > 0 ? (info.top / info.max) * (100 - thumbH) : 0;

  return (
    <div className="setup__scroll">
      {top}

      {showTrack && (
        <>
          <div className="setup__track">
            <div className="setup__thumb" style={{ top: `${thumbTop}%`, height: `${thumbH}%` }} />
          </div>

          <button
            type="button"
            className="setup__chip setup__chip--down"
            onClick={() => onPage(1)}
            disabled={atEnd}
            aria-label="Page down"
          >
            <DoubleChevronIcon />
          </button>
        </>
      )}
    </div>
  );
}

/* the choices a picker opens, on ordinary row slots with radios on the left */
function Options({
  row,
  value,
  closing,
  onChoose,
}: {
  row: Extract<Row, { kind: 'pick' }>;
  value: number;
  closing: boolean;
  onChoose: (value: number) => void;
}) {
  const style = {
    '--opts-h': `calc(var(--row-h) * ${row.values.length})`,
  } as CSSProperties;

  return (
    <div className={`setup-opts${closing ? ' is-closing' : ''}`} style={style}>
      {row.values.map((option, vi) => (
        <button
          key={option}
          type="button"
          className="setup-opt"
          data-on={vi === value}
          onClick={() => onChoose(vi)}
        >
          <span className="setup-opt__radio" />
          {row.preview === 'theme' && <ThemeCard theme={themes[vi]} />}
          <span className="setup-opt__label">{option}</span>
        </button>
      ))}
    </div>
  );
}

function RowView({
  row,
  open,
  value,
  onPress,
}: {
  row: Row;
  open: boolean;
  value: number;
  onPress: () => void;
}) {
  if (row.kind === 'header') {
    return <div className="setup-row setup-row--header">{row.label}</div>;
  }

  return (
    <button
      type="button"
      className={`setup-row setup-row--tap${open ? ' is-open' : ''}`}
      onClick={onPress}
    >
      <span className="setup-row__label">{row.label}</span>

      {row.kind === 'pick' && row.preview !== 'theme' && (
        <span className="setup-row__value">{row.values[value]}</span>
      )}

      {row.kind === 'pick' && row.preview === 'theme' && (
        <span className="setup-row__swatch">
          <ThemeCard theme={themes[value]} />
        </span>
      )}

      {(row.kind === 'toggle' || row.kind === 'grant') && (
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
    <span className="theme-card" style={{ background: theme.card.bg }}>
      {theme.card.lines.map((colour) => (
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
