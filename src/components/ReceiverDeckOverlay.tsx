import React from 'react';
import {
  ChevronUp,
  Pause,
  Play,
  SkipBack,
  SkipForward,
  Square,
  X,
} from 'lucide-react';
import type { PlayerState } from '../types/models';

interface MiniTunerBarProps {
  player: PlayerState;
  onPlayPause: () => void;
  onStop: () => void;
  onExpand: () => void;
}

export const MiniTunerBar: React.FC<MiniTunerBarProps> = ({
  player,
  onPlayPause,
  onStop,
  onExpand,
}) => {
  if (!player.activeFeed) return null;
  return (
    <div
      className="mx-2 sm:mx-0 rounded-2xl border px-3.5 py-2.5 flex items-center justify-between gap-3 backdrop-blur-md shadow-xl"
      style={{
        backgroundColor: 'color-mix(in srgb, var(--bg2) 94%, transparent)',
        borderColor: 'var(--accent)',
      }}
    >
      <button type="button" onClick={onExpand} className="flex items-center gap-2.5 min-w-0 flex-1 text-left cursor-pointer">
        <ChevronUp className="w-4 h-4 shrink-0" style={{ color: 'var(--accent)' }} />
        <div className="min-w-0">
          <p className="text-xs font-bold truncate" style={{ color: 'var(--txt)' }}>
            {player.activeFeed.name}
          </p>
          <p className="text-[11px] font-mono-tabular" style={{ color: player.status === 'LIVE' ? 'var(--accent2)' : 'var(--dim2)' }}>
            {player.status}
          </p>
        </div>
      </button>
      <div className="flex items-center gap-1.5 shrink-0">
        <button
          type="button"
          onClick={onPlayPause}
          aria-label="Play or pause"
          className="min-h-[38px] min-w-[38px] rounded-xl flex items-center justify-center cursor-pointer"
          style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
        >
          {player.status === 'LIVE' || player.status === 'BUFFERING' ? (
            <Pause className="w-4 h-4" />
          ) : (
            <Play className="w-4 h-4" />
          )}
        </button>
        <button
          type="button"
          onClick={onStop}
          aria-label="Stop"
          className="min-h-[38px] min-w-[38px] rounded-xl border flex items-center justify-center cursor-pointer"
          style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
        >
          <Square className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
};

interface ReceiverDeckOverlayProps {
  open: boolean;
  onClose: () => void;
  player: PlayerState;
  onPlayPause: () => void;
  onStop: () => void;
  onPrev: () => void;
  onNext: () => void;
  onGainChange: (gain: number) => void;
  onToggleBandpass: () => void;
  onToggleCompressor: () => void;
  onSetSleepTimer: (mins: number | null) => void;
}

export const ReceiverDeckOverlay: React.FC<ReceiverDeckOverlayProps> = ({
  open,
  onClose,
  player,
  onPlayPause,
  onStop,
  onPrev,
  onNext,
  onGainChange,
  onToggleBandpass,
  onToggleCompressor,
  onSetSleepTimer,
}) => {
  if (!open || !player.activeFeed) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/75 backdrop-blur-sm">
      <div
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl border p-5 space-y-5"
        style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}
      >
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <p className="text-xs font-mono-tabular font-bold" style={{ color: 'var(--accent2)' }}>
              {player.status} · {player.activeFeed.category}
            </p>
            <h2 className="font-display font-bold text-lg truncate" style={{ color: 'var(--txt)' }}>
              {player.activeFeed.name}
            </h2>
          </div>
          <button type="button" onClick={onClose} aria-label="Close receiver deck" className="cursor-pointer" style={{ color: 'var(--dim)' }}>
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex items-center justify-center gap-3">
          <button
            type="button"
            onClick={onPrev}
            aria-label="Previous channel"
            className="min-h-[46px] min-w-[46px] rounded-full border flex items-center justify-center cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
          >
            <SkipBack className="w-5 h-5" />
          </button>
          <button
            type="button"
            onClick={onPlayPause}
            aria-label="Play or pause"
            className="min-h-[58px] min-w-[58px] rounded-full flex items-center justify-center cursor-pointer"
            style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
          >
            {player.status === 'LIVE' || player.status === 'BUFFERING' ? (
              <Pause className="w-6 h-6" />
            ) : (
              <Play className="w-6 h-6" />
            )}
          </button>
          <button
            type="button"
            onClick={onNext}
            aria-label="Next channel"
            className="min-h-[46px] min-w-[46px] rounded-full border flex items-center justify-center cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
          >
            <SkipForward className="w-5 h-5" />
          </button>
          <button
            type="button"
            onClick={() => {
              onStop();
              onClose();
            }}
            aria-label="Stop playback"
            className="min-h-[46px] min-w-[46px] rounded-full border flex items-center justify-center cursor-pointer"
            style={{ borderColor: 'var(--danger)', color: 'var(--danger)' }}
          >
            <Square className="w-4 h-4" />
          </button>
        </div>

        <label className="block space-y-1">
          <span className="text-xs font-mono-tabular" style={{ color: 'var(--dim)' }}>
            Receiver Gain: {Math.round(player.gain * 100)}%
          </span>
          <input
            type="range"
            min={0}
            max={2}
            step={0.05}
            value={player.gain}
            onChange={(e) => onGainChange(Number(e.target.value))}
            className="w-full accent-[var(--accent)]"
          />
        </label>

        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={onToggleBandpass}
            className="min-h-[42px] rounded-xl border text-xs font-semibold cursor-pointer"
            style={{
              borderColor: player.bandpassEnabled ? 'var(--accent2)' : 'var(--line)',
              color: player.bandpassEnabled ? 'var(--accent2)' : 'var(--dim)',
            }}
          >
            Voice Bandpass: {player.bandpassEnabled ? 'ON' : 'OFF'}
          </button>
          <button
            type="button"
            onClick={onToggleCompressor}
            className="min-h-[42px] rounded-xl border text-xs font-semibold cursor-pointer"
            style={{
              borderColor: player.compressorEnabled ? 'var(--accent2)' : 'var(--line)',
              color: player.compressorEnabled ? 'var(--accent2)' : 'var(--dim)',
            }}
          >
            Compressor: {player.compressorEnabled ? 'ON' : 'OFF'}
          </button>
        </div>

        <div className="space-y-1.5">
          <p className="text-xs font-semibold" style={{ color: 'var(--dim)' }}>Sleep Timer</p>
          <div className="flex flex-wrap gap-2">
            {[null, 15, 30, 60].map((m) => (
              <button
                key={m ?? 'off'}
                type="button"
                onClick={() => onSetSleepTimer(m)}
                className="min-h-[36px] px-3 rounded-lg border text-xs font-mono-tabular font-semibold cursor-pointer"
                style={{
                  borderColor: player.sleepTimerMinutes === m ? 'var(--accent)' : 'var(--line)',
                  backgroundColor: player.sleepTimerMinutes === m ? 'var(--accent)' : 'transparent',
                  color: player.sleepTimerMinutes === m ? 'var(--on-accent)' : 'var(--dim)',
                }}
              >
                {m ? `${m}m` : 'Off'}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
