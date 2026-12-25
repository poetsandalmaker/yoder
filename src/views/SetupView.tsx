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
import { Dialog } from '../components/Dialog';
import { SystemSheet, type SheetSpec } from '../components/SystemSheet';
import {
  SoftwareDetail,
  SoftwareDownload,
  SoftwareTerms,
  SoftwareUpdate,
} from './SoftwareUpdate';
import { themes, type ThemeId } from '../themes';
import { createPortal } from 'react-dom';
import {
  AppsIcon,
  BluetoothIcon,
  CarIcon,
  ChevronIcon,
  DoubleChevronIcon,
  GearIcon,
  MusicIcon,
  PhoneIcon,
  PinIcon,
  ReturnIcon,
  SpeakerIcon,
  WifiIcon,
} from '../components/icons';
import { langs, type Dict } from '../i18n';
import { unitIds, useSettings, useT } from '../settings';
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
  | {
      kind: 'pick';
      label: string;
      values: string[];
      value: number;
      preview?: 'theme';
      /* bound rows read and write a launcher setting rather than a copy of it */
      bind?: 'lang' | 'units';
    }
  | { kind: 'toggle'; label: string; on: boolean; bind?: 'motion'; id?: string }
  | { kind: 'grant'; label: string; on: boolean; system: 'home' | 'location' | 'install' };

type PanelView = 'software' | 'softwareDetail' | 'softwareTerms';

/* a page either renders its rows or hands over to one of the update panes. It is panel-wide
   unless it is marked full, which is the exception and has to be asked for. */
type Panel = { title: string; rows: Row[]; footer?: 'clock'; view?: PanelView; full?: boolean };
type Category = { id: string; label: string; icon: ReactNode; panel: Panel };

/* the pages, in the language we are in: rebuilt whenever it changes */
function buildPages(t: Dict): Record<string, Panel> {
  const r = t.setup.rows;
  const v = t.setup.values;
  return {
    permissions: {
      title: t.setup.pages.permissions,
      rows: [
        { kind: 'grant', label: r.defaultHome, on: false, system: 'home' },
        { kind: 'grant', label: r.location, on: false, system: 'location' },
        { kind: 'grant', label: r.installApps, on: false, system: 'install' },
      ],
    },
    clock: {
      title: t.setup.pages.clock,
      footer: 'clock',
      rows: [
        { kind: 'pick', label: r.timeZone, values: [v.central, v.eastern, v.pacific], value: 2 },
        { kind: 'toggle', label: r.daylightSaving, on: true },
        { kind: 'toggle', label: r.autoGps, on: true },
        { kind: 'toggle', label: r.hour24, on: false, id: 'hour24' },
      ],
    },
    customize: {
      title: t.setup.pages.customize,
      rows: [
        {
          kind: 'pick',
          label: r.widgetLayout,
          values: [v.clockEco, v.clockScoutEco, v.naviHalf, v.phoneAudio],
          value: 0,
        },
        { kind: 'toggle', label: r.showEco, on: true },
        { kind: 'toggle', label: r.showAudio, on: true },
      ],
    },
    pair: {
      title: t.setup.pages.pair,
      rows: [
        {
          kind: 'pick',
          label: r.availableDevice,
          values: ['iPhone 15', 'Pixel 8', 'Galaxy S24'],
          value: 0,
        },
        { kind: 'toggle', label: r.autoConnect, on: true },
      ],
    },
    paired: {
      title: t.setup.pages.paired,
      rows: [
        { kind: 'pick', label: r.device, values: ['iPhone 15'], value: 0 },
        { kind: 'toggle', label: r.phoneBook, on: true },
        { kind: 'toggle', label: r.messageAccess, on: false },
      ],
    },
    contacts: {
      title: t.setup.pages.contacts,
      rows: [
        { kind: 'toggle', label: r.autoSync, on: true },
        { kind: 'pick', label: r.syncFrequency, values: [v.daily, v.weekly, v.manual], value: 0 },
        { kind: 'toggle', label: r.showPhotos, on: false },
      ],
    },
    tutorial: {
      title: t.setup.pages.tutorial,
      rows: [
        {
          kind: 'pick',
          label: r.topic,
          values: [v.basicOps, t.setup.categories.navigation, t.setup.categories.bluetooth],
          value: 0,
        },
        { kind: 'toggle', label: r.showHints, on: true },
      ],
    },
    mapupdate: {
      title: t.setup.pages.mapUpdate,
      rows: [
        { kind: 'header', label: t.setup.headers.installed('2026.1') },
        { kind: 'pick', label: r.updateSource, values: [v.wifi, v.usb], value: 0 },
        { kind: 'toggle', label: r.autoUpdate, on: true },
      ],
    },
    calibrate: {
      title: t.setup.pages.calibrate,
      rows: [
        { kind: 'header', label: t.setup.headers.satellites('12') },
        { kind: 'toggle', label: r.autoCalibrate, on: true },
        { kind: 'toggle', label: r.showCompass, on: false },
      ],
    },
    dataplan: {
      title: t.setup.pages.dataPlan,
      rows: [
        { kind: 'header', label: t.setup.headers.plan('Connected Services') },
        { kind: 'toggle', label: r.roaming, on: false },
        { kind: 'toggle', label: r.sendDiagnostics, on: false },
      ],
    },
    software: {
      title: t.setup.pages.software,
      rows: [],
      view: 'software',
    },
    softwareDetail: {
      title: t.update.detail,
      rows: [],
      view: 'softwareDetail',
    },
    softwareTerms: {
      title: t.update.terms,
      rows: [],
      view: 'softwareTerms',
    },
    /* opened by General, not designed yet */
    projection: { title: t.setup.pages.projection, rows: [] },
    keyboardhistory: { title: t.setup.pages.keyboardHistory, rows: [] },
    driver: { title: t.setup.pages.driver, rows: [] },
    personaldata: { title: t.setup.pages.personalData, rows: [] },
    gracenote: { title: t.setup.pages.gracenote, rows: [] },
    softwareinfo: { title: t.setup.pages.softwareInfo, rows: [] },

    /* the owner's list: pages that exist but are not designed yet. A page's title is its row's own
       words, so one string serves both and the two cannot drift apart. */
    softwareupdatesetting: { title: r.softwareUpdateSetting, rows: [] },

    registereddevice: { title: r.registeredDevice, rows: [] },
    adddevice: { title: r.addNewDevice, rows: [] },
    removedevice: { title: r.removeDevice, rows: [] },

    audiocommon: {
      title: r.common,
      rows: [
        { kind: 'pick', label: r.balance, values: ['Center', 'Driver'], value: 0 },
        { kind: 'pick', label: r.equalizer, values: ['Flat', 'Pop', 'Rock'], value: 0 },
        { kind: 'toggle', label: r.speedVolume, on: true },
        { kind: 'pick', label: r.sourcePriority, values: ['Bluetooth', 'USB', 'FM'], value: 0 },
        { kind: 'toggle', label: r.surround, on: false },
      ],
    },
    radio: { title: r.radio, rows: [] },

    connectphone: { title: r.connectPhone, rows: [] },
    sounds: { title: r.sounds, rows: [] },
    notificationsdisplay: { title: r.notificationsDisplay, rows: [] },
    messaging: { title: r.messaging, rows: [] },

    trainvoice: { title: r.trainRecognition, rows: [] },
    voicedefault: { title: r.resetDefault, rows: [] },

    maintenance: { title: r.maintenance, rows: [] },
    vehiclecustom: { title: r.vehicleCustomization, rows: [] },
    valetmode: { title: r.valetMode, rows: [] },

    navhome: { title: r.navHome, rows: [] },
    navfavorites: { title: r.favorites, rows: [] },
    navareas: { title: r.areasToAvoid, rows: [] },
    navsettings: { title: r.detailedNavi, rows: [] },

    howtoconnect: { title: r.howToConnect, rows: [] },
  };
}

function buildCategories(t: Dict): Category[] {
  const r = t.setup.rows;
  const c = t.setup.categories;
  const v = t.setup.values;
  const themeNames = themes.map((item) => t.setup.themes[item.id]);

  return [
    {
      id: 'general',
      label: c.general,
      icon: <GearIcon />,
      panel: {
        title: c.general,
        rows: [
          { kind: 'nav', label: r.clock, page: 'clock' },
          {
            kind: 'pick',
            label: r.language,
            values: langs.map((lang) => t.languages[lang]),
            value: 0,
            bind: 'lang',
          },
          { kind: 'nav', label: r.customize, page: 'customize' },
          { kind: 'nav', label: r.projection, page: 'projection' },
          { kind: 'toggle', label: r.beep, on: true },
          { kind: 'pick', label: r.theme, values: themeNames, value: 0, preview: 'theme' },
          { kind: 'pick', label: r.temperature, values: [v.celsius, v.fahrenheit], value: 0 },
          {
            kind: 'pick',
            label: r.units,
            values: [t.setup.units.kmL, t.setup.units.l100, t.setup.units.mpgUs, t.setup.units.mpgImp],
            value: 2,
            bind: 'units',
          },
          { kind: 'toggle', label: r.autoChangeScreen, on: true },
          { kind: 'pick', label: r.keyboard, values: [v.qwerty, v.qwertz, v.abc], value: 0 },
          { kind: 'nav', label: r.deleteKeyboardHistory, page: 'keyboardhistory' },
          { kind: 'toggle', label: r.memorizeKeyboardHistory, on: true },
          { kind: 'toggle', label: r.animation, on: true, bind: 'motion' },
          { kind: 'nav', label: r.driver, page: 'driver' },
          { kind: 'nav', label: r.deletePersonalData, page: 'personaldata' },
          { kind: 'nav', label: r.softwareUpdate, page: 'software' },
          { kind: 'nav', label: r.softwareUpdateSetting, page: 'softwareupdatesetting' },
          { kind: 'nav', label: r.gracenoteUpdate, page: 'gracenote' },
          { kind: 'nav', label: r.softwareInfo, page: 'softwareinfo' },
          { kind: 'pick', label: r.swSensitivity, values: [v.high, v.normal, v.low], value: 1 },
          { kind: 'nav', label: r.permissions, page: 'permissions' },
        ],
      },
    },
    {
      id: 'bluetooth',
      label: c.bluetooth,
      icon: <BluetoothIcon />,
      panel: {
        title: c.bluetooth,
        rows: [
          { kind: 'nav', label: r.registeredDevice, page: 'registereddevice' },
          { kind: 'nav', label: r.addNewDevice, page: 'adddevice' },
          { kind: 'nav', label: r.removeDevice, page: 'removedevice' },
        ],
      },
    },
    {
      id: 'audio',
      label: c.audio,
      icon: <MusicIcon />,
      panel: {
        title: c.audio,
        rows: [
          { kind: 'nav', label: r.common, page: 'audiocommon' },
          { kind: 'nav', label: r.radio, page: 'radio' },
        ],
      },
    },
    {
      id: 'phone',
      label: c.phone,
      icon: <PhoneIcon />,
      panel: {
        title: c.phone,
        rows: [
          { kind: 'nav', label: r.connectPhone, page: 'connectphone' },
          { kind: 'nav', label: r.sounds, page: 'sounds' },
          { kind: 'nav', label: r.notificationsDisplay, page: 'notificationsdisplay' },
          { kind: 'nav', label: r.contactsCallHistory, page: 'contacts' },
          { kind: 'nav', label: r.messaging, page: 'messaging' },
        ],
      },
    },
    {
      id: 'voice',
      label: c.voice,
      icon: <SpeakerIcon />,
      panel: {
        title: c.voice,
        rows: [
          { kind: 'pick', label: r.voiceVolume, values: ['1', '2', '3', '4', '5'], value: 2 },
          { kind: 'toggle', label: r.automaticGuidance, on: true },
          { kind: 'toggle', label: r.guidanceAllModes, on: false },
          { kind: 'pick', label: r.recognitionPrompts, values: [v.long, v.short], value: 0 },
          { kind: 'nav', label: r.trainRecognition, page: 'trainvoice' },
          { kind: 'nav', label: r.recognitionTutorial, page: 'tutorial' },
          { kind: 'pick', label: r.guidanceTone, values: [v.tone1, v.tone2, v.tone3], value: 0 },
          { kind: 'toggle', label: r.promptInterrupt, on: true },
          { kind: 'nav', label: r.resetDefault, page: 'voicedefault' },
        ],
      },
    },
    {
      id: 'navigation',
      label: c.navigation,
      icon: <PinIcon />,
      panel: {
        title: c.navigation,
        rows: [
          { kind: 'nav', label: r.navHome, page: 'navhome' },
          { kind: 'nav', label: r.favorites, page: 'navfavorites' },
          { kind: 'nav', label: r.areasToAvoid, page: 'navareas' },
          { kind: 'nav', label: r.detailedNavi, page: 'navsettings' },
        ],
      },
    },
    {
      id: 'vehicle',
      label: c.vehicle,
      icon: <CarIcon />,
      panel: {
        title: c.vehicle,
        rows: [
          { kind: 'nav', label: r.maintenance, page: 'maintenance' },
          { kind: 'nav', label: r.vehicleCustomization, page: 'vehiclecustom' },
          { kind: 'nav', label: r.valetMode, page: 'valetmode' },
        ],
      },
    },
    {
      id: 'wifi',
      label: c.wifi,
      icon: <WifiIcon />,
      panel: {
        title: c.wifi,
        rows: [
          { kind: 'toggle', label: r.hotspot, on: false },
          { kind: 'pick', label: r.password, values: [v.on, v.off], value: 0 },
          { kind: 'nav', label: r.howToConnect, page: 'howtoconnect' },
        ],
      },
    },
    {
      id: 'apps',
      label: c.apps,
      icon: <AppsIcon />,
      panel: {
        title: c.apps,
        rows: [
          { kind: 'pick', label: r.dataUsageMessage, values: [v.on, v.off], value: 0 },
          { kind: 'toggle', label: r.autoDetectIphone, on: true },
          { kind: 'toggle', label: r.usbEnhanced, on: false },
        ],
      },
    },
  ];
}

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
  const t = useT();
  const settings = useSettings();
  const [cats, setCats] = useState<Category[]>(() => buildCategories(t));
  const [opened, setOpened] = useState<Record<string, Panel>>(() => buildPages(t));

  /* rows carry their words, so a language change has to rebuild them */
  useEffect(() => {
    setCats(buildCategories(t));
    setOpened(buildPages(t));
  }, [t]);
  const [active, setActive] = useState(0);
  const [pageId, setPageId] = useState<string | null>(null);
  const [closingPage, setClosingPage] = useState<string | null>(null);
  const [pick, setPick] = useState<number | null>(null);
  const [closingPick, setClosingPick] = useState<number | null>(null);
  /* which permission row is currently handed off to the system */
  const [sheet, setSheet] = useState<number | null>(null);

  /* the update flow's own state: what a check found, whether the confirm is up, and whether the
     install is running. It outlives the pages because the flow walks across three of them. */
  const [update, setUpdate] = useState({ found: false, dialog: false, downloading: false });

  /* the found notice: shown, then faded, then dropped. It is not part of the page's state —
     the page keeps the found state, the notice is just how the check reports itself. */
  const [notice, setNotice] = useState<'in' | 'out' | null>(null);

  useEffect(() => {
    if (!notice) return;
    const next = window.setTimeout(() => setNotice(notice === 'in' ? 'out' : null), notice === 'in' ? 1600 : 420);
    return () => window.clearTimeout(next);
  }, [notice]);

  /* review states: ?update=found|detail|terms|dialog|downloading lands on that screen */
  useEffect(() => {
    const step = new URLSearchParams(window.location.search).get('update');
    if (!step || !['found', 'detail', 'terms', 'dialog', 'downloading'].includes(step)) return;
    setUpdate((u) => ({
      ...u,
      found: true,
      dialog: step === 'dialog',
      downloading: step === 'downloading',
    }));
    if (step === 'found') setNotice('in');
    setPageId(
      step === 'found' || step === 'downloading'
        ? 'software'
        : step === 'detail'
          ? 'softwareDetail'
          : 'softwareTerms',
    );
  }, []);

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

  /* bound rows and the theme row show the launcher's state, not a copy of it */
  const valueOf = (row: Row) => {
    if (row.kind !== 'pick') return 0;
    if (row.bind === 'lang') return Math.max(0, langs.indexOf(settings.lang));
    if (row.bind === 'units') return Math.max(0, unitIds.indexOf(settings.units));
    if (row.preview === 'theme') return Math.max(0, themes.findIndex((item) => item.id === theme));
    return row.value;
  };

  /* the animation switch is the setting itself, so it is drawn from it too */
  const shown = (row: Row) =>
    row.kind === 'toggle' && row.bind === 'motion' ? { ...row, on: settings.motion } : row;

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
      if (row.bind === 'motion') settings.setMotion(!settings.motion);
      else editRow(index, (r) => (r.kind === 'toggle' ? { ...r, on: !r.on } : r));
    } else if (row.kind === 'grant') {
      setSheet(index);
    }
  };

  const choose = (index: number, value: number) => {
    const row = visibleRows[index];
    if (row.kind === 'pick' && row.bind === 'lang') {
      settings.setLang(langs[value]);
    } else if (row.kind === 'pick' && row.bind === 'units') {
      settings.setUnits(unitIds[value]);
    } else if (row.kind === 'pick' && row.preview === 'theme') {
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
            aria-label={t.sheet.previousPage}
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
            aria-label={t.sheet.more}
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
          <RowView row={shown(row)} open={isOpen} value={valueOf(row)} onPress={() => pressRow(i)} />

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
    (row) => row.kind === 'toggle' && row.id === 'hour24' && row.on,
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
                aria-label={t.sheet.previousPage}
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
        <div className={`setup__sub${subPanel.full ? ' setup__sub--full' : ''}${pageId ? '' : ' is-closing'}`}>
          <div className="setup__panel-col">
            <div
              className={`setup__panel${subPanel.view ? ' setup__panel--view' : ''}`}
              ref={pageRef}
              onScroll={pageRead}
            >
              {subPanel.view === 'software' && (
                <SoftwareUpdate
                  found={update.found}
                  onCheck={() => {
                    setUpdate((u) => ({ ...u, found: true }));
                    setNotice('in');
                  }}
                  onUpdate={() => setPageId('softwareDetail')}
                />
              )}
              {subPanel.view === 'softwareDetail' && (
                <SoftwareDetail onOk={() => setPageId('softwareTerms')} />
              )}
              {subPanel.view === 'softwareTerms' && (
                <SoftwareTerms
                  onAgree={() => setUpdate((u) => ({ ...u, dialog: true }))}
                  onDisagree={goBack}
                />
              )}
              {!subPanel.view && renderRows(subPanel.rows, !!pageId)}
            </div>

            {subPanel.footer === 'clock' && <ClockPreview format24={clockFormat24} />}

            <ScrollColumn
              info={pageScroll.info}
              top={
                <button
                  type="button"
                  className="setup__chip setup__chip--back"
                  onClick={goBack}
                  aria-label={t.sheet.back}
                >
                  <ReturnIcon />
                </button>
              }
              onPage={scrollPanel(pageRef)}
              showTrack={pageScroll.info.max > 1}
            />

            {notice && <Dialog lines={[t.update.found]} fading={notice === 'out'} />}

            {update.dialog && (
              <Dialog
                lines={[t.update.dialog('858 MB'), t.update.dialogAsk]}
                confirm={t.update.yes}
                cancel={t.update.no}
                onConfirm={() => {
                  setUpdate((u) => ({ ...u, dialog: false, downloading: true }));
                  setPageId('software');
                }}
                onCancel={() => setUpdate((u) => ({ ...u, dialog: false }))}
              />
            )}
          </div>
        </div>
      )}

      {/* the install covers the bar too, so it leaves the view layer as well */}
      {update.downloading &&
        createPortal(<SoftwareDownload />, document.querySelector('.stage') ?? document.body)}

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
  const t = useT();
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
            aria-label={t.sheet.nextPage}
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
