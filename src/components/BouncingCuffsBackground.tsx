import React, { useEffect, useRef, useState } from 'react';
import { BouncingCuffsPhysics } from '../utils/motionPhysics';
import { soundEffects } from '../utils/audioEngine';

const CUFF_IMAGES = [
  '/assets/cuffs_silver.png',
  '/assets/cuffs_blue.png',
  '/assets/cuffs_gold.png',
  '/assets/cuffs_green.png',
  '/assets/cuffs_purple.png',
  '/assets/cuffs_red.png',
  '/assets/cuffs_sky.png',
];

interface BouncingCuffsBackgroundProps {
  alpha: number;
  playBounceSound: boolean;
}

export const BouncingCuffsBackground: React.FC<BouncingCuffsBackgroundProps> = ({
  alpha,
  playBounceSound,
}) => {
  const physicsRef = useRef<BouncingCuffsPhysics>(new BouncingCuffsPhysics(24, 48, 155, 128, CUFF_IMAGES.length));
  const imgRef = useRef<HTMLImageElement | null>(null);
  const [colorIndex, setColorIndex] = useState(0);
  const playBounceRef = useRef(playBounceSound);

  useEffect(() => {
    playBounceRef.current = playBounceSound;
  }, [playBounceSound]);

  useEffect(() => {
    const prefersReduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    if (prefersReduced) return;

    let rafId = 0;
    let lastTime = performance.now();

    const tick = (now: number) => {
      const dt = Math.min(Math.max((now - lastTime) / 1000, 0.001), 0.05);
      lastTime = now;

      const el = imgRef.current;
      const itemW = Math.min(Math.max(window.innerWidth * 0.2, 86), 148);
      const itemH = itemW * 0.62;
      const bounced = physicsRef.current.step(dt, window.innerWidth, window.innerHeight, itemW, itemH);

      if (el) {
        el.style.width = `${itemW}px`;
        el.style.height = `${itemH}px`;
        el.style.transform = `translate3d(${physicsRef.current.x}px, ${physicsRef.current.y}px, 0)`;
      }

      if (bounced) {
        setColorIndex(physicsRef.current.colorIndex);
        if (playBounceRef.current) {
          soundEffects.playCuffBounce();
        }
      }
      rafId = requestAnimationFrame(tick);
    };

    rafId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(rafId);
  }, []);

  return (
    <div
      className="fixed inset-0 pointer-events-none overflow-hidden select-none z-0 transition-opacity duration-500"
      style={{ opacity: alpha }}
      aria-hidden="true"
    >
      <img
        ref={imgRef}
        src={CUFF_IMAGES[colorIndex]}
        alt=""
        className="absolute top-0 left-0 object-contain will-change-transform drop-shadow-[0_0_24px_rgba(250,204,21,0.18)]"
        style={{ width: 120, height: 74, transform: 'translate3d(24px, 48px, 0)' }}
        referrerPolicy="no-referrer"
      />
    </div>
  );
};
