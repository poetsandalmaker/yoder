import type { ReactNode } from 'react';
import { HouseIcon } from '../components/icons';
import './bench.css';

export function frameSize(width: number, height: number) {
  const side = Math.round(width * 0.018);
  const top = side;
  const bottom = Math.round(width * 0.062);
  return { side, top, bottom, width: width + side * 2, height: height + top + bottom };
}

type Props = {
  width: number;
  height: number;
  scale: number;
  onHome: () => void;
  children: ReactNode;
};

/**
 * The head unit itself: a bezel around the screen with a hard Home key. Laid out
 * in design pixels and scaled as a whole, so the bezel keeps its proportion.
 */
export function DeviceFrame({ width, height, scale, onHome, children }: Props) {
  const box = frameSize(width, height);
  const { side, top, bottom } = box;
  const frameWidth = box.width;
  const frameHeight = box.height;

  return (
    <div className="rig" style={{ width: frameWidth * scale, height: frameHeight * scale }}>
      <div
        className="rig__frame"
        style={{
          width: frameWidth,
          height: frameHeight,
          transform: `scale(${scale})`,
          ['--b-side' as string]: `${side}px`,
        }}
      >
        <div className="rig__glass" style={{ width, height, left: side, top }}>
          {children}
        </div>

        <div className="rig__chin" style={{ height: bottom }}>
          <button type="button" className="rig__key" onClick={onHome} aria-label="Home">
            <HouseIcon />
          </button>
          <span className="rig__key-label">HOME</span>
        </div>
      </div>
    </div>
  );
}
