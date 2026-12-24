import { useState } from 'react';
import { MusicIcon, PauseIcon, PlayIcon, SkipBackIcon, SkipForwardIcon } from '../components/icons';
import './widgets.css';

export function AudioWidget() {
  const [playing, setPlaying] = useState(false);

  return (
    <div className="w-audio">
      <div className="w-head w-head--split">
        <span>Alexa</span>
        <span className="w-head__mark w-head__mark--plain">
          <MusicIcon />
        </span>
      </div>
      <p className="w-audio__state">{playing ? 'Playing your mix' : 'Ask Alexa to play music'}</p>
      <div className="w-audio__controls">
        <button type="button" className="w-ctl" aria-label="Previous">
          <SkipBackIcon />
        </button>
        <button
          type="button"
          className="w-ctl w-ctl--main"
          aria-label={playing ? 'Pause' : 'Play'}
          onClick={() => setPlaying((p) => !p)}
        >
          {playing ? <PauseIcon /> : <PlayIcon />}
        </button>
        <button type="button" className="w-ctl" aria-label="Next">
          <SkipForwardIcon />
        </button>
      </div>
    </div>
  );
}
