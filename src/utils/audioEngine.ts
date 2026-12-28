import type { AlertTone } from '../types/models';

class SoundEffectsEngine {
  private ctx: AudioContext | null = null;
  isMuted = false;

  private ensureContext(): AudioContext | null {
    if (this.isMuted) return null;
    if (typeof window === 'undefined') return null;
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!AudioCtx) return null;
      this.ctx = new AudioCtx();
    }
    if (this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  private playTone(freq: number, endFreq: number, duration: number, type: OscillatorType = 'sine', gainPeak = 0.08): void {
    const ctx = this.ensureContext();
    if (!ctx) return;
    try {
      const now = ctx.currentTime;
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = type;
      osc.frequency.setValueAtTime(freq, now);
      if (endFreq !== freq) {
        osc.frequency.exponentialRampToValueAtTime(Math.max(20, endFreq), now + duration);
      }
      gain.gain.setValueAtTime(0.0001, now);
      gain.gain.linearRampToValueAtTime(gainPeak, now + 0.015);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(now);
      osc.stop(now + duration + 0.02);
    } catch {
      // Ignore autoplay blocks
    }
  }

  playClick(): void {
    this.playTone(720, 420, 0.045, 'triangle', 0.05);
  }

  playWhoosh(): void {
    this.playTone(180, 520, 0.28, 'sine', 0.04);
  }

  playChime(): void {
    this.playTone(587.33, 587.33, 0.14, 'sine', 0.06);
    setTimeout(() => this.playTone(880, 880, 0.26, 'sine', 0.06), 110);
  }

  playCuffBounce(): void {
    this.playTone(260, 140, 0.06, 'triangle', 0.035);
  }

  playAlertTone(tone: AlertTone): void {
    switch (tone) {
      case 'DISPATCH_CHIME':
        this.playTone(880, 880, 0.14, 'sine', 0.1);
        setTimeout(() => this.playTone(1174.66, 1174.66, 0.18, 'sine', 0.1), 160);
        break;
      case 'RADIO_BEEP':
        this.playTone(1040, 1040, 0.16, 'square', 0.06);
        break;
      case 'EMERGENCY_PULSE':
        [0, 180, 360].forEach((delay) => {
          setTimeout(() => this.playTone(980, 620, 0.15, 'sawtooth', 0.07), delay);
        });
        break;
      case 'SOFT_NOTIFICATION':
        this.playTone(523.25, 659.25, 0.2, 'sine', 0.06);
        break;
    }
  }
}

export const soundEffects = new SoundEffectsEngine();
