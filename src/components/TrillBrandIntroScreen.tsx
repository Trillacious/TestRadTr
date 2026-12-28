import React, { useEffect, useRef, useState } from 'react';
import { Volume2, VolumeX } from 'lucide-react';
import { CLEVELAND_SAFETY_MESSAGES } from '../data/clevelandData';
import { BounceBody2D, PerspectiveCamera, Spring2D, type Vec3 } from '../utils/motionPhysics';
import { soundEffects } from '../utils/audioEngine';

interface Box3D {
  center: Vec3;
  size: Vec3;
  color: [number, number, number];
}

function drawProjectedLine(
  ctx: CanvasRenderingContext2D,
  camera: PerspectiveCamera,
  cx: number,
  cy: number,
  a: Vec3,
  b: Vec3,
  stroke: string,
  lineWidth = 1.2
) {
  const pa = camera.project(a, cx, cy);
  const pb = camera.project(b, cx, cy);
  if (!pa.visible || !pb.visible) return;
  ctx.beginPath();
  ctx.strokeStyle = stroke;
  ctx.lineWidth = lineWidth;
  ctx.moveTo(pa.x, pa.y);
  ctx.lineTo(pb.x, pb.y);
  ctx.stroke();
}

function drawGroundGrid(ctx: CanvasRenderingContext2D, camera: PerspectiveCamera, cx: number, cy: number, color: string) {
  for (let i = -2; i <= 2; i++) {
    drawProjectedLine(ctx, camera, cx, cy, { x: i, y: 0, z: -2 }, { x: i, y: 0, z: 2 }, color);
    drawProjectedLine(ctx, camera, cx, cy, { x: -2, y: 0, z: i }, { x: 2, y: 0, z: i }, color);
  }
}

function drawBoxes(ctx: CanvasRenderingContext2D, boxes: Box3D[], camera: PerspectiveCamera, cx: number, cy: number) {
  const shades = [0.82, 0.62, 0.72, 0.52, 1.0, 0.42];
  interface RenderFace {
    pts: Array<{ x: number; y: number }>;
    depth: number;
    fill: string;
  }
  const faces: RenderFace[] = [];

  for (const box of boxes) {
    const hx = box.size.x * 0.5;
    const hy = box.size.y * 0.5;
    const hz = box.size.z * 0.5;
    const min = { x: box.center.x - hx, y: box.center.y - hy, z: box.center.z - hz };
    const max = { x: box.center.x + hx, y: box.center.y + hy, z: box.center.z + hz };
    const vertsList: Vec3[][] = [
      [{ x: min.x, y: min.y, z: min.z }, { x: max.x, y: min.y, z: min.z }, { x: max.x, y: max.y, z: min.z }, { x: min.x, y: max.y, z: min.z }],
      [{ x: max.x, y: min.y, z: max.z }, { x: min.x, y: min.y, z: max.z }, { x: min.x, y: max.y, z: max.z }, { x: max.x, y: max.y, z: max.z }],
      [{ x: min.x, y: min.y, z: max.z }, { x: min.x, y: min.y, z: min.z }, { x: min.x, y: max.y, z: min.z }, { x: min.x, y: max.y, z: max.z }],
      [{ x: max.x, y: min.y, z: min.z }, { x: max.x, y: min.y, z: max.z }, { x: max.x, y: max.y, z: max.z }, { x: max.x, y: max.y, z: min.z }],
      [{ x: min.x, y: max.y, z: min.z }, { x: max.x, y: max.y, z: min.z }, { x: max.x, y: max.y, z: max.z }, { x: min.x, y: max.y, z: max.z }],
      [{ x: min.x, y: min.y, z: max.z }, { x: max.x, y: min.y, z: max.z }, { x: max.x, y: min.y, z: min.z }, { x: min.x, y: min.y, z: min.z }],
    ];
    vertsList.forEach((verts, idx) => {
      const proj = verts.map((v) => camera.project(v, cx, cy));
      if (proj.some((p) => !p.visible)) return;
      const depth = proj.reduce((sum, p) => sum + p.depth, 0) / proj.length;
      const s = shades[idx];
      const [r, g, b] = box.color;
      faces.push({
        pts: proj,
        depth,
        fill: `rgb(${Math.round(r * s)}, ${Math.round(g * s)}, ${Math.round(b * s)})`,
      });
    });
  }

  faces.sort((a, b) => b.depth - a.depth);
  for (const face of faces) {
    ctx.beginPath();
    face.pts.forEach((p, i) => (i === 0 ? ctx.moveTo(p.x, p.y) : ctx.lineTo(p.x, p.y)));
    ctx.closePath();
    ctx.fillStyle = face.fill;
    ctx.fill();
    ctx.strokeStyle = 'rgba(179, 229, 252, 0.4)';
    ctx.lineWidth = 1.2;
    ctx.stroke();
  }
}

interface TrillBrandIntroScreenProps {
  onFinished: () => void;
}

const CURSIVE_HEADLINES = ['Trill Safe Hood', 'Trill Productions', 'Cleveland, Tennessee'];
const SCENE_TITLES = ['YOUR NEIGHBORHOOD, IN VIEW', 'BUILT BY TRILL PRODUCTIONS', 'SIGNAL. MAP. AWARENESS.'];
const SCENE_DESCRIPTIONS = [
  'Live Admin-synced scanner audio, neighborhood alerts, and clear maps built for Cleveland.',
  'Smooth futuristic motion, cursive branding, and community moderation powered by T P.',
  'Short-call radio transcripts, color Just Busted profiles, and instant safety reporting.',
];

export const TrillBrandIntroScreen: React.FC<TrillBrandIntroScreenProps> = ({ onFinished }) => {
  const [sceneIndex, setSceneIndex] = useState(0);
  const [tipIndex, setTipIndex] = useState(0);
  const [isMuted, setIsMuted] = useState(soundEffects.isMuted);
  const [reveal, setReveal] = useState(0);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  const advance = (fromUser = true) => {
    if (fromUser) soundEffects.playClick();
    if (sceneIndex < 2) {
      setSceneIndex((prev) => prev + 1);
    } else {
      soundEffects.playChime();
      onFinished();
    }
  };

  useEffect(() => {
    const id = window.setInterval(() => {
      setTipIndex((i) => (i + 1) % CLEVELAND_SAFETY_MESSAGES.length);
    }, 2900);
    return () => window.clearInterval(id);
  }, []);

  useEffect(() => {
    soundEffects.playWhoosh();
    const yawSpring = new Spring2D(-0.8);
    const orb = new BounceBody2D(-1.1, -0.65, 0.85, 1.65);
    const startedAt = performance.now();
    let prev = startedAt;
    let rafId = 0;
    let done = false;

    const frame = (now: number) => {
      const dt = Math.min(Math.max((now - prev) / 1000, 0.001), 0.05);
      prev = now;
      const p = Math.min(Math.max((now - startedAt) / 2800, 0), 1);
      setReveal(Math.min(p * 1.45, 1));
      yawSpring.update(-0.8 + p * 1.6, dt);
      if (sceneIndex === 2) orb.update(dt);

      const canvas = canvasRef.current;
      if (canvas) {
        const dpr = Math.min(window.devicePixelRatio || 1, 2);
        const w = canvas.clientWidth;
        const h = canvas.clientHeight;
        if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
          canvas.width = Math.round(w * dpr);
          canvas.height = Math.round(h * dpr);
        }
        const ctx = canvas.getContext('2d');
        if (ctx) {
          ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
          ctx.clearRect(0, 0, w, h);
          const lightPhase = 0.25 + 0.75 * (0.5 + 0.5 * Math.sin((now / 700) * Math.PI));
          const camera = new PerspectiveCamera(
            yawSpring.value,
            0.43 + 0.08 * Math.sin(p * Math.PI),
            6.4 - p * 0.45,
            Math.min(w, h) * 1.18
          );
          const cx = w / 2;
          const cy = h * 0.54;

          if (sceneIndex === 0) {
            drawGroundGrid(ctx, camera, cx, cy, 'rgba(79,195,247,0.34)');
            const scaleY = 0.3 + p * 0.7;
            const buildings: Box3D[] = [
              { center: { x: -1.45, y: 0.55 * scaleY, z: -0.65 }, size: { x: 0.72, y: 1.1, z: 0.72 }, color: [22, 124, 150] },
              { center: { x: -0.55, y: 0.85 * scaleY, z: -1.05 }, size: { x: 0.65, y: 1.7, z: 0.65 }, color: [40, 84, 111] },
              { center: { x: 0.45, y: 0.42 * scaleY, z: -0.45 }, size: { x: 0.72, y: 0.84, z: 0.72 }, color: [59, 113, 133] },
              { center: { x: 1.35, y: 0.7 * scaleY, z: -0.9 }, size: { x: 0.62, y: 1.4, z: 0.62 }, color: [92, 76, 131] },
              { center: { x: -1.15, y: 0.3 * scaleY, z: 0.75 }, size: { x: 0.68, y: 0.6, z: 0.68 }, color: [36, 72, 94] },
              { center: { x: 0.05, y: 0.32 * scaleY, z: 0.9 }, size: { x: 0.62, y: 0.64, z: 0.62 }, color: [27, 108, 125] },
              { center: { x: 1.15, y: 0.38 * scaleY, z: 0.65 }, size: { x: 0.7, y: 0.76, z: 0.7 }, color: [55, 92, 120] },
            ];
            drawBoxes(ctx, buildings, camera, cx, cy);
            const beacon = camera.project({ x: 0.45, y: 1.25 + lightPhase * 0.12, z: -0.45 }, cx, cy);
            if (beacon.visible) {
              ctx.beginPath();
              ctx.fillStyle = `rgba(255,179,0,${0.22 + lightPhase * 0.28})`;
              ctx.arc(beacon.x, beacon.y, 24, 0, Math.PI * 2);
              ctx.fill();
              ctx.beginPath();
              ctx.fillStyle = '#FFD54F';
              ctx.arc(beacon.x, beacon.y, 6, 0, Math.PI * 2);
              ctx.fill();
            }
          } else if (sceneIndex === 1) {
            drawGroundGrid(ctx, camera, cx, cy, 'rgba(255,179,0,0.34)');
            const r = 0.35 + p * 0.65;
            const tpBoxes: Box3D[] = [
              { center: { x: -0.75, y: 0.72 * r, z: 0 }, size: { x: 1.15, y: 0.34, z: 0.42 }, color: [0, 229, 255] },
              { center: { x: -0.75, y: -0.05 * r, z: 0 }, size: { x: 0.36, y: 1.35 * r, z: 0.42 }, color: [38, 198, 218] },
              { center: { x: 0.45, y: 0, z: 0 }, size: { x: 0.34, y: 1.48 * r, z: 0.42 }, color: [255, 179, 0] },
              { center: { x: 0.95, y: 0.56 * r, z: 0 }, size: { x: 0.75, y: 0.3, z: 0.42 }, color: [255, 213, 79] },
              { center: { x: 0.95, y: 0.14 * r, z: 0 }, size: { x: 0.75, y: 0.28, z: 0.42 }, color: [255, 213, 79] },
              { center: { x: 1.22, y: 0.35 * r, z: 0 }, size: { x: 0.28, y: 0.72 * r, z: 0.42 }, color: [255, 138, 101] },
            ];
            drawBoxes(ctx, tpBoxes, camera, cx, cy);
            const glow = camera.project({ x: 0, y: 1.2, z: 0 }, cx, cy);
            if (glow.visible) {
              ctx.beginPath();
              ctx.fillStyle = `rgba(0,229,255,${0.16 + lightPhase * 0.2})`;
              ctx.arc(glow.x, glow.y, 40, 0, Math.PI * 2);
              ctx.fill();
            }
          } else {
            const radius = 1.15;
            const lineColor = `rgba(0,229,255,${0.34 + p * 0.28})`;
            for (let lat = -60; lat <= 60; lat += 30) {
              const lr = (lat * Math.PI) / 180;
              for (let lon = 0; lon < 360; lon += 10) {
                const l1 = (lon * Math.PI) / 180;
                const l2 = ((lon + 10) * Math.PI) / 180;
                drawProjectedLine(
                  ctx, camera, cx, cy,
                  { x: Math.cos(lr) * Math.cos(l1) * radius, y: Math.sin(lr) * radius, z: Math.cos(lr) * Math.sin(l1) * radius },
                  { x: Math.cos(lr) * Math.cos(l2) * radius, y: Math.sin(lr) * radius, z: Math.cos(lr) * Math.sin(l2) * radius },
                  lineColor
                );
              }
            }
            for (let lon = 0; lon <= 150; lon += 30) {
              const l = (lon * Math.PI) / 180;
              for (let lat = -90; lat < 90; lat += 10) {
                const r1 = (lat * Math.PI) / 180;
                const r2 = ((lat + 10) * Math.PI) / 180;
                drawProjectedLine(
                  ctx, camera, cx, cy,
                  { x: Math.cos(r1) * Math.cos(l) * radius, y: Math.sin(r1) * radius, z: Math.cos(r1) * Math.sin(l) * radius },
                  { x: Math.cos(r2) * Math.cos(l) * radius, y: Math.sin(r2) * radius, z: Math.cos(r2) * Math.sin(l) * radius },
                  lineColor
                );
              }
            }
            const op = camera.project({ x: orb.x, y: orb.y, z: 0.65 }, cx, cy);
            if (op.visible) {
              const orad = Math.min(Math.max((camera.focalLength / op.depth) * 0.12, 4), 24);
              ctx.beginPath();
              ctx.fillStyle = `rgba(255,179,0,${0.18 + lightPhase * 0.22})`;
              ctx.arc(op.x, op.y, orad * 2.2, 0, Math.PI * 2);
              ctx.fill();
              ctx.beginPath();
              ctx.fillStyle = '#FFD54F';
              ctx.arc(op.x, op.y, orad, 0, Math.PI * 2);
              ctx.fill();
            }
          }
        }
      }

      if (p < 1) {
        rafId = requestAnimationFrame(frame);
      } else if (!done) {
        done = true;
        advance(false);
      }
    };

    rafId = requestAnimationFrame(frame);
    return () => cancelAnimationFrame(rafId);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sceneIndex]);

  return (
    <div
      className="relative z-10 min-h-screen w-full flex flex-col justify-between px-5 sm:px-8 py-5 max-w-4xl mx-auto"
      style={{
        background:
          'linear-gradient(180deg, rgba(5,5,5,0.62) 0%, rgba(5,5,5,0.28) 50%, rgba(5,5,5,0.72) 100%)',
      }}
    >
      <div className="flex items-center justify-between gap-4">
        <span className="font-orbitron text-xs font-bold tracking-widest text-[#a3e635]">
          T P · TRILL PRODUCTIONS
        </span>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              const next = !isMuted;
              setIsMuted(next);
              soundEffects.isMuted = next;
            }}
            aria-label={isMuted ? 'Unmute sound effects' : 'Mute sound effects'}
            className="min-h-[44px] min-w-[44px] rounded-xl flex items-center justify-center text-[#c4c4b5] hover:text-[#facc15] transition-colors cursor-pointer"
          >
            {isMuted ? <VolumeX className="w-5 h-5" /> : <Volume2 className="w-5 h-5 text-[#facc15]" />}
          </button>
          <button
            type="button"
            onClick={() => {
              soundEffects.playClick();
              onFinished();
            }}
            className="min-h-[44px] px-4 rounded-xl text-sm font-medium text-[#c4c4b5] hover:text-[#f7f7f2] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            Skip intro
          </button>
        </div>
      </div>

      <div className="mt-2 text-center overflow-hidden">
        <h1
          className="font-cursive text-5xl sm:text-6xl text-[#facc15] leading-tight transition-none"
          style={{
            clipPath: `inset(0 ${(1 - reveal) * 100}% 0 0)`,
          }}
        >
          {CURSIVE_HEADLINES[sceneIndex]}
        </h1>
      </div>

      <div
        className="relative flex-1 min-h-[260px] sm:min-h-[340px] my-3 cursor-pointer"
        onClick={() => advance(true)}
        role="button"
        tabIndex={0}
        onKeyDown={(e) => e.key === 'Enter' && advance(true)}
        aria-label="Advance 3D intro scene"
      >
        <canvas ref={canvasRef} className="w-full h-full block" />
        <span className="absolute top-2 right-2 font-orbitron text-xs text-[#facc15] tabular-nums">
          0{sceneIndex + 1} / 03
        </span>
      </div>

      <div className="space-y-4">
        <div
          className="rounded-xl border px-4 py-2.5 text-center text-xs sm:text-sm text-[#a3e635]"
          style={{
            backgroundColor: 'rgba(10, 10, 10, 0.78)',
            borderColor: 'rgba(250, 204, 21, 0.35)',
          }}
        >
          Safe Hood Tip · {CLEVELAND_SAFETY_MESSAGES[tipIndex]}
        </div>

        <div className="text-center space-y-1">
          <h2 className="font-orbitron text-base sm:text-lg font-bold tracking-wider text-[#f7f7f2]">
            {SCENE_TITLES[sceneIndex]}
          </h2>
          <p className="text-sm text-[#c4c4b5] max-w-xl mx-auto">{SCENE_DESCRIPTIONS[sceneIndex]}</p>
        </div>

        <div className="flex items-center justify-center gap-2">
          {[0, 1, 2].map((idx) => (
            <button
              key={idx}
              type="button"
              aria-label={`Go to scene ${idx + 1}`}
              onClick={() => setSceneIndex(idx)}
              className={`rounded-full transition-all cursor-pointer ${
                idx === sceneIndex ? 'w-3 h-3 bg-[#facc15]' : 'w-2 h-2 bg-[#2c2c24]'
              }`}
            />
          ))}
        </div>

        <button
          type="button"
          onClick={() => advance(true)}
          className="w-full min-h-[52px] rounded-xl font-orbitron font-bold text-sm tracking-wide bg-[#facc15] text-[#050505] hover:bg-[#fde047] active:scale-[0.99] transition-all cursor-pointer"
        >
          {sceneIndex === 2 ? 'Continue to truck' : 'Next scene'}
        </button>
      </div>
    </div>
  );
};
