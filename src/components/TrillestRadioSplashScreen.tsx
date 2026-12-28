import React, { useEffect, useRef, useState } from 'react';
import { CLEVELAND_SAFETY_MESSAGES } from '../data/clevelandData';
import { truckWheelRotationDegrees } from '../utils/motionPhysics';
import { soundEffects } from '../utils/audioEngine';
import { TrillBrandIntroScreen } from './TrillBrandIntroScreen';

interface TrillestRadioSplashScreenProps {
  onAcceptTerms: () => void;
  startAtTruck?: boolean;
}

export const TrillestRadioSplashScreen: React.FC<TrillestRadioSplashScreenProps> = ({
  onAcceptTerms,
  startAtTruck = false,
}) => {
  const [showBrandIntro, setShowBrandIntro] = useState(!startAtTruck);
  const [progress, setProgress] = useState(0);
  const [agreed, setAgreed] = useState(false);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const bodyImgRef = useRef<HTMLImageElement | null>(null);
  const wheelImgRef = useRef<HTMLImageElement | null>(null);

  useEffect(() => {
    if (showBrandIntro) return;
    soundEffects.playWhoosh();

    const bodyImg = new Image();
    bodyImg.src = '/assets/truck_body.png';
    bodyImgRef.current = bodyImg;

    const wheelImg = new Image();
    wheelImg.src = '/assets/truck_wheel_clean.png';
    wheelImgRef.current = wheelImg;

    const startedAt = performance.now();
    const duration = 3800;
    let rafId = 0;
    let chimed = false;

    const draw = (now: number) => {
      const p = Math.min(Math.max((now - startedAt) / duration, 0), 1);
      setProgress(p);
      if (p >= 1 && !chimed) {
        chimed = true;
        soundEffects.playChime();
      }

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

          const truckWidth = w * 0.54;
          const scale = truckWidth / 640;
          const truckHeight = 223 * scale;
          const travel = Math.max(w - truckWidth, 0);
          const truckX = travel * p;
          const truckY = (h - truckHeight) * 0.42;

          const wheelDiameter = 98 * scale;
          const wheelRadius = wheelDiameter / 2;
          const wheelRotation = truckWheelRotationDegrees(truckX, wheelRadius);
          const roadY = truckY + 216 * scale;

          ctx.strokeStyle = 'rgba(250, 204, 21, 0.35)';
          ctx.lineWidth = 3;
          ctx.beginPath();
          ctx.moveTo(0, roadY);
          ctx.lineTo(w, roadY);
          ctx.stroke();

          ctx.strokeStyle = 'rgba(163, 230, 53, 0.28)';
          ctx.lineWidth = 2;
          for (let sx = 0; sx < w; sx += 44) {
            ctx.beginPath();
            ctx.moveTo(sx, roadY + 10);
            ctx.lineTo(sx + 18, roadY + 10);
            ctx.stroke();
          }

          const drawWheel = (cx: number, cy: number) => {
            if (!wheelImg.complete) return;
            ctx.save();
            ctx.translate(cx, cy);
            ctx.rotate((wheelRotation * Math.PI) / 180);
            ctx.drawImage(wheelImg, -wheelRadius, -wheelRadius, wheelDiameter, wheelDiameter);
            ctx.restore();
          };

          drawWheel(truckX + 143 * scale, truckY + 170 * scale);
          drawWheel(truckX + 537 * scale, truckY + 170 * scale);

          if (bodyImg.complete) {
            ctx.drawImage(bodyImg, truckX, truckY, truckWidth, truckHeight);
          }

          // Alternating blue & white emergency lightbar pulses above the cab
          const lightPhase = 0.15 + 0.85 * (0.5 + 0.5 * Math.sin((now / 180) * Math.PI));
          const lr = Math.max(7 * scale, 2.5);
          const blueX = truckX + 330 * scale;
          const whiteX = truckX + 366 * scale;
          const ly = truckY + 24 * scale;

          ctx.beginPath();
          ctx.fillStyle = `rgba(33, 150, 243, ${0.25 + 0.75 * lightPhase})`;
          ctx.arc(blueX, ly, lr * 2.4, 0, Math.PI * 2);
          ctx.fill();
          ctx.beginPath();
          ctx.fillStyle = `rgba(33, 150, 243, ${0.35 + 0.65 * lightPhase})`;
          ctx.arc(blueX, ly, lr, 0, Math.PI * 2);
          ctx.fill();

          ctx.beginPath();
          ctx.fillStyle = `rgba(255, 255, 255, ${0.25 + 0.75 * (1 - lightPhase)})`;
          ctx.arc(whiteX, ly, lr * 2.4, 0, Math.PI * 2);
          ctx.fill();
          ctx.beginPath();
          ctx.fillStyle = `rgba(255, 255, 255, ${0.35 + 0.65 * (1 - lightPhase)})`;
          ctx.arc(whiteX, ly, lr, 0, Math.PI * 2);
          ctx.fill();
        }
      }

      rafId = requestAnimationFrame(draw);
    };

    rafId = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(rafId);
  }, [showBrandIntro]);

  if (showBrandIntro) {
    return <TrillBrandIntroScreen onFinished={() => setShowBrandIntro(false)} />;
  }

  const loadingComplete = progress >= 1;

  return (
    <div
      className="relative z-10 min-h-screen w-full overflow-y-auto px-6 py-8 flex flex-col justify-center"
      style={{
        background:
          'linear-gradient(180deg, rgba(5,5,5,0.65) 0%, rgba(5,5,5,0.32) 50%, rgba(5,5,5,0.78) 100%)',
      }}
    >
      <div className="max-w-2xl w-full mx-auto space-y-4">
        <h1 className="font-cursive text-5xl sm:text-6xl text-[#facc15] leading-tight">
          Trill Safe Hood
        </h1>
        <p className="font-orbitron text-xs tracking-widest text-[#a3e635]">
          OFFICIAL TRILL PRODUCTIONS · CLEVELAND, TN
        </p>
        <p className="text-sm text-[#c4c4b5]">
          {loadingComplete
            ? 'Unit parked · ready for launch'
            : 'Rolling into Cleveland with live safety monitoring…'}
        </p>

        <div className="w-full aspect-[640/245] relative">
          <canvas ref={canvasRef} className="w-full h-full block" />
        </div>

        <div className="w-full h-2 rounded-full bg-[#2b2407] overflow-hidden">
          <div
            className="h-full bg-[#facc15] transition-all duration-100"
            style={{ width: `${Math.round(progress * 100)}%` }}
          />
        </div>

        <p
          className="text-xs font-mono-tabular"
          style={{ color: loadingComplete ? '#facc15' : '#a3e635' }}
        >
          {loadingComplete
            ? 'Vehicle stopped · ready for terms'
            : CLEVELAND_SAFETY_MESSAGES[Math.floor(progress * 3) % CLEVELAND_SAFETY_MESSAGES.length]}
        </p>

        {loadingComplete ? (
          <div
            className="rounded-2xl border p-5 space-y-4"
            style={{
              backgroundColor: 'rgba(10, 10, 10, 0.92)',
              borderColor: 'rgba(250, 204, 21, 0.35)',
            }}
          >
            <h2 className="font-orbitron text-base font-bold text-[#f7f7f2]">TERMS OF SERVICE</h2>
            <p className="text-xs sm:text-sm text-[#c4c4b5] leading-relaxed">
              Trill Safe Hood is a Trill Productions receiver for Admin-managed live radio streams,
              publicly available Bradley County arrest records, NWS weather alerts, and community
              safety maps. It is not an official service of any police department, fire department,
              or government agency. Do not rely on it for emergency dispatch.
            </p>
            <label className="flex items-center gap-3 cursor-pointer min-h-[44px]">
              <input
                type="checkbox"
                checked={agreed}
                onChange={(e) => {
                  setAgreed(e.target.checked);
                  soundEffects.playClick();
                }}
                className="w-5 h-5 accent-[#facc15] rounded cursor-pointer"
              />
              <span className="text-sm text-[#f7f7f2]">I agree to the Terms of Service</span>
            </label>
            <button
              type="button"
              disabled={!agreed}
              onClick={() => {
                soundEffects.playChime();
                onAcceptTerms();
              }}
              className="w-full min-h-[52px] rounded-xl font-orbitron font-bold text-sm transition-all cursor-pointer disabled:cursor-not-allowed disabled:opacity-50"
              style={{
                backgroundColor: agreed ? '#facc15' : '#171b13',
                color: agreed ? '#050505' : '#c4c4b5',
              }}
            >
              {agreed ? 'Agree & Continue' : 'Check the box to continue'}
            </button>
          </div>
        ) : (
          <p className="text-xs text-[#929387]">Please wait for the vehicle to stop.</p>
        )}
      </div>
    </div>
  );
};
