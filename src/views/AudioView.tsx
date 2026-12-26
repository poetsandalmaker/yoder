import type { ReactNode } from 'react';
import { useEffect, useState } from 'react';
import {
  BluetoothIcon,
  ChevronIcon,
  MusicIcon,
  PersonIcon,
  RadioIcon,
  RefreshIcon,
  SpeakerIcon,
  UsbIcon,
} from '../components/icons';
import { useT } from '../settings';
import './AudioView.css';

/**
 * The Audio app. It is the same split view the Setup app uses, but the rail depends on what is
 * playing: Source alone while nothing plays, and Source plus Presets, SXM Replay, Station List,
 * Options and Sound once a radio source runs — at which point the bar reads "Radio".
 *
 * Reference: design/reference/audio-app. Only Source and Presets are photographed, so the other
 * four categories open an empty panel rather than a guessed one, USB and Bluetooth do not start
 * a source, and Reorder is a button with nothing behind it yet.
 */
type SourceId = 'am' | 'fm' | 'sxm' | 'usb' | 'bluetooth';

type CategoryId = 'source' | 'presets' | 'replay' | 'stations' | 'options' | 'sound';

/** what is playing: a band and its frequency, or a satellite channel with its track */
type Now = {
  band: string;
  number: string;
  channel?: string;
  genre?: string;
  artist?: string;
  title?: string;
};

type Source = { id: SourceId; label: string; icon: ReactNode; radio: boolean };

// AM and FM share the antenna glyph in the reference; SXM carries its wordmark, not an icon.
const sources: Source[] = [
  { id: 'am', label: 'AM', icon: <RadioIcon />, radio: true },
  { id: 'fm', label: 'FM', icon: <RadioIcon />, radio: true },
  { id: 'sxm', label: 'SXM', icon: <span className="audio-sxm">sxm</span>, radio: true },
  { id: 'usb', label: 'USB', icon: <UsbIcon />, radio: false },
  {
    id: 'bluetooth',
    label: 'Bluetooth',
    icon: (
      <span className="audio-bt">
        <BluetoothIcon />
      </span>
    ),
    radio: false,
  },
];

type Preset = { id: number; value?: string; sxm?: boolean; hold?: boolean };

// the reference's twelve: six tuned, six still to be set
const presets: Preset[] = [
  { id: 1, value: '87.9' },
  { id: 2, value: '98.1' },
  { id: 3, value: '530' },
  { id: 4, value: '1000' },
  { id: 5, value: '002', sxm: true },
  { id: 6, value: '026', sxm: true },
  { id: 7, hold: true },
  { id: 8, hold: true },
  { id: 9, hold: true },
  { id: 10, hold: true },
  { id: 11, hold: true },
  { id: 12, hold: true },
];

const PER_PAGE = 6;
const LAST_PAGE = Math.ceil(presets.length / PER_PAGE) - 1;

type Props = { onTitle?: (title: string | null) => void };

export function AudioView({ onTitle }: Props) {
  const t = useT();
  const [now, setNow] = useState<Now | null>(null);
  const [category, setCategory] = useState<CategoryId>('source');
  const [presetPage, setPresetPage] = useState(0);
  const [preset, setPreset] = useState<number | null>(null);

  const playing = now !== null;

  useEffect(() => {
    onTitle?.(playing ? t.audio.radio : t.audio.selectSource);
  }, [onTitle, playing, t]);

  const rail: { id: CategoryId; label: string; icon: ReactNode }[] = [
    { id: 'source', label: t.audio.source, icon: <SpeakerIcon /> },
  ];
  if (playing) {
    rail.push(
      { id: 'presets', label: t.audio.presets, icon: <MusicIcon /> },
      { id: 'replay', label: t.audio.sxmReplay, icon: <RefreshIcon /> },
      { id: 'stations', label: t.audio.stationList, icon: <RadioIcon /> },
      { id: 'options', label: t.audio.options, icon: <span className="audio-rail-item__dots">···</span> },
      { id: 'sound', label: t.audio.sound, icon: <SpeakerIcon /> },
    );
  }

  /** picking a source starts it and moves the rail to Presets; the two we have no reference for
   *  do nothing rather than invent a rail */
  const start = (id: SourceId) => {
    if (id === 'usb' || id === 'bluetooth') return;

    setNow(
      id === 'sxm'
        ? {
            band: 'SXM',
            number: '002',
            channel: 'Hits 1',
            genre: 'Pop',
            artist: 'Billie Eilish',
            title: 'Therefore I Am',
          }
        : { band: id.toUpperCase(), number: id === 'am' ? '1000' : '87.9' },
    );
    setPreset(id === 'sxm' ? 5 : null);
    setPresetPage(0);
    setCategory('presets');
  };

  return (
    <div className="audio">
      <div className="audio__split">
        <nav className="audio__rail" aria-label={t.nav.audio}>
          {rail.map(({ id, label, icon }) => (
            <button
              key={id}
              type="button"
              className="audio-rail-item"
              data-on={category === id}
              aria-current={category === id}
              onClick={() => setCategory(id)}
            >
              {icon && <span className="audio-rail-item__art">{icon}</span>}
              <span className="audio-rail-item__label">{label}</span>
            </button>
          ))}
        </nav>

        <div className="audio__panel">
          {category === 'source' && (
            <>
              <p className="audio-panel__state">{now ? now.band : t.audio.off}</p>

              <div className="audio-pager">
                <button
                  type="button"
                  className="audio-pager__chev"
                  data-dir="left"
                  disabled
                  aria-label={t.audio.source}
                >
                  <ChevronIcon />
                </button>

                <div className="audio-sources">
                  {sources.map(({ id, label, icon, radio }) => (
                    <button
                      key={id}
                      type="button"
                      className="audio-tile"
                      disabled={!radio}
                      onClick={() => start(id)}
                    >
                      <span className="audio-tile__art">{icon}</span>
                      <span className="audio-tile__label">{label}</span>
                    </button>
                  ))}
                </div>

                <button
                  type="button"
                  className="audio-pager__chev"
                  data-dir="right"
                  disabled
                  aria-label={t.audio.source}
                >
                  <ChevronIcon />
                </button>
              </div>

              <button type="button" className="audio-reorder">
                {t.audio.reorder}
              </button>
            </>
          )}

          {category === 'presets' && now && (
            <>
              <div className="audio-now">
                <div className="audio-now__text">
                  <div className="audio-now__line">
                    <span className="audio-now__band">{now.band}</span>
                    <span className="audio-now__number">{now.number}</span>
                    {now.channel && <span className="audio-now__channel">{now.channel}</span>}
                  </div>

                  {now.artist && (
                    <div className="audio-now__row">
                      <PersonIcon />
                      <span>{now.artist}</span>
                    </div>
                  )}

                  {now.title && (
                    <div className="audio-now__row">
                      <MusicIcon />
                      <span>{now.title}</span>
                    </div>
                  )}
                </div>

                <div className="audio-now__art" data-art={now.genre ? 'art' : 'band'}>
                  {now.genre && <span className="audio-now__genre">{now.genre}</span>}
                  {!now.genre && <RadioIcon />}
                </div>
              </div>

              <div className="audio-pager">
                <button
                  type="button"
                  className="audio-pager__chev"
                  data-dir="left"
                  disabled={presetPage === 0}
                  onClick={() => setPresetPage((page) => Math.max(0, page - 1))}
                >
                  <ChevronIcon />
                </button>

                <div className="audio-presets">
                  {presets
                    .slice(presetPage * PER_PAGE, presetPage * PER_PAGE + PER_PAGE)
                    .map(({ id, value, sxm, hold }) => (
                      <button
                        key={id}
                        type="button"
                        className="audio-preset"
                        data-on={preset === id}
                        disabled={hold}
                        onClick={() => setPreset(id)}
                      >
                        <span className="audio-preset__n">{id}</span>
                        <span className="audio-preset__v">
                          {hold ? t.audio.holdEdit : value}
                        </span>
                        {sxm && <span className="audio-preset__sxm">sxm</span>}
                      </button>
                    ))}
                </div>

                <button
                  type="button"
                  className="audio-pager__chev"
                  data-dir="right"
                  disabled={presetPage === LAST_PAGE}
                  onClick={() => setPresetPage((page) => Math.min(LAST_PAGE, page + 1))}
                >
                  <ChevronIcon />
                </button>
              </div>
            </>
          )}

          {category !== 'source' && category !== 'presets' && (
            <p className="audio-panel__state">{rail.find((item) => item.id === category)?.label}</p>
          )}
        </div>
      </div>
    </div>
  );
}
