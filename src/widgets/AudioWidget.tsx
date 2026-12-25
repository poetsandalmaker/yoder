import { useState } from 'react';
import { MusicIcon, PauseIcon, PlayIcon, SkipBackIcon, SkipForwardIcon } from '../components/icons';
import { useT } from '../settings';
import './widgets.css';

export function AudioWidget() {
  const t = useT();
  const a = t.widgets.audio;
  const [playing, setPlaying] = useState(false);

  return (
    <div className="w-audio">
      <div className="w-head w-head--split">
        <span>Alexa</span>
        <span className="w-head__mark w-head__mark--plain">
          <MusicIcon />
        </span>
      </div>
      <p className="w-audio__state">{playing ? a.playing : a.idle}</p>
      <div className="w-audio__controls">
        <button type="button" className="w-ctl" aria-label={a.previous}>
          <SkipBackIcon />
        </button>
        <button
          type="button"
          className="w-ctl w-ctl--main"
          aria-label={playing ? a.pause : a.play}
          onClick={() => setPlaying((p) => !p)}
        >
          {playing ? <PauseIcon /> : <PlayIcon />}
        </button>
        <button type="button" className="w-ctl" aria-label={a.next}>
          <SkipForwardIcon />
        </button>
      </div>
    </div>
  );
}
