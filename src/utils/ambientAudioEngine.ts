import { AmbientSoundId } from '../types';

interface ChannelRuntime {
  gain: GainNode;
  cleanup: () => void;
}

export interface AmbientSyncPayload {
  playing: boolean;
  muted: boolean;
  masterVolume: number;
  channelEnabled: Record<AmbientSoundId, boolean>;
  channelVolume: Record<AmbientSoundId, number>;
}

/**
 * Pure offline Web Audio API synthesizer generating gentle, loopable ambient textures
 * for all 8 reading room sound channels without external network calls or audio files.
 */
class AmbientAudioEngine {
  private ctx: AudioContext | null = null;
  private masterGain: GainNode | null = null;
  private channels = new Map<AmbientSoundId, ChannelRuntime>();
  private lastPayload: AmbientSyncPayload | null = null;
  private isHidden = false;

  private ensureContext(): AudioContext | null {
    if (typeof window === 'undefined') return null;
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return null;

    if (!this.ctx) {
      this.ctx = new AudioCtx();
      this.masterGain = this.ctx.createGain();
      this.masterGain.gain.value = 0;
      this.masterGain.connect(this.ctx.destination);
      this.buildAllChannels();
    }
    return this.ctx;
  }

  private createNoiseBuffer(ctx: AudioContext, seconds = 3, tint: 'pink' | 'brown' | 'white' = 'pink'): AudioBuffer {
    const length = Math.floor(ctx.sampleRate * seconds);
    const buffer = ctx.createBuffer(1, length, ctx.sampleRate);
    const data = buffer.getChannelData(0);

    let b0 = 0;
    let b1 = 0;
    let b2 = 0;
    let lastOut = 0;
    for (let i = 0; i < length; i++) {
      const white = Math.random() * 2 - 1;
      if (tint === 'white') {
        data[i] = white * 0.45;
      } else if (tint === 'brown') {
        lastOut = (lastOut + 0.02 * white) / 1.02;
        data[i] = Math.max(-1, Math.min(1, lastOut * 3.1));
      } else {
        b0 = 0.99765 * b0 + white * 0.099046;
        b1 = 0.963 * b1 + white * 0.2965164;
        b2 = 0.57 * b2 + white * 1.0526913;
        data[i] = (b0 + b1 + b2 + white * 0.1848) * 0.16;
      }
    }
    return buffer;
  }

  private buildAllChannels(): void {
    const ctx = this.ctx;
    const master = this.masterGain;
    if (!ctx || !master) return;

    const allIds: AmbientSoundId[] = [
      'library_quiet',
      'rain',
      'thunder',
      'fireplace',
      'wind',
      'page_turn',
      'clock_tick',
      'instrumental',
    ];

    for (const id of allIds) {
      this.channels.set(id, this.createChannel(ctx, master, id));
    }
  }

  private createChannel(ctx: AudioContext, master: AudioNode, id: AmbientSoundId): ChannelRuntime {
    const channelGain = ctx.createGain();
    channelGain.gain.value = 0;
    channelGain.connect(master);

    const stopCallbacks: (() => void)[] = [];

    if (id === 'library_quiet') {
      const src = ctx.createBufferSource();
      src.buffer = this.createNoiseBuffer(ctx, 4, 'brown');
      src.loop = true;
      const filter = ctx.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.value = 260;
      src.connect(filter);
      filter.connect(channelGain);
      src.start();
      stopCallbacks.push(() => src.stop());
    } else if (id === 'rain') {
      const src = ctx.createBufferSource();
      src.buffer = this.createNoiseBuffer(ctx, 4, 'pink');
      src.loop = true;
      const hp = ctx.createBiquadFilter();
      hp.type = 'highpass';
      hp.frequency.value = 450;
      const lp = ctx.createBiquadFilter();
      lp.type = 'lowpass';
      lp.frequency.value = 3400;
      src.connect(hp);
      hp.connect(lp);
      lp.connect(channelGain);
      src.start();
      stopCallbacks.push(() => src.stop());
    } else if (id === 'thunder') {
      const src = ctx.createBufferSource();
      src.buffer = this.createNoiseBuffer(ctx, 6, 'brown');
      src.loop = true;
      const lp = ctx.createBiquadFilter();
      lp.type = 'lowpass';
      lp.frequency.value = 140;
      const rumbleGain = ctx.createGain();
      rumbleGain.gain.value = 0.25;
      src.connect(lp);
      lp.connect(rumbleGain);
      rumbleGain.connect(channelGain);
      src.start();

      const interval = window.setInterval(() => {
        if (!this.ctx || this.ctx.state !== 'running') return;
        const now = this.ctx.currentTime;
        rumbleGain.gain.cancelScheduledValues(now);
        rumbleGain.gain.setValueAtTime(0.25, now);
        rumbleGain.gain.linearRampToValueAtTime(1.15, now + 0.6);
        rumbleGain.gain.exponentialRampToValueAtTime(0.22, now + 4.2);
      }, 9500);

      stopCallbacks.push(() => {
        window.clearInterval(interval);
        src.stop();
      });
    } else if (id === 'fireplace') {
      const src = ctx.createBufferSource();
      src.buffer = this.createNoiseBuffer(ctx, 4, 'brown');
      src.loop = true;
      const lp = ctx.createBiquadFilter();
      lp.type = 'lowpass';
      lp.frequency.value = 380;
      src.connect(lp);
      lp.connect(channelGain);
      src.start();

      // Subtle random wood crackle pulses
      const crackleBuf = this.createNoiseBuffer(ctx, 0.08, 'white');
      const interval = window.setInterval(() => {
        if (!this.ctx || this.ctx.state !== 'running') return;
        if (Math.random() > 0.55) return;
        const pop = this.ctx.createBufferSource();
        pop.buffer = crackleBuf;
        const bp = this.ctx.createBiquadFilter();
        bp.type = 'bandpass';
        bp.frequency.value = 1800 + Math.random() * 1400;
        const g = this.ctx.createGain();
        const now = this.ctx.currentTime;
        g.gain.setValueAtTime(0.18, now);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.07);
        pop.connect(bp);
        bp.connect(g);
        g.connect(channelGain);
        pop.start(now);
      }, 420);

      stopCallbacks.push(() => {
        window.clearInterval(interval);
        src.stop();
      });
    } else if (id === 'wind') {
      const src = ctx.createBufferSource();
      src.buffer = this.createNoiseBuffer(ctx, 5, 'pink');
      src.loop = true;
      const bp = ctx.createBiquadFilter();
      bp.type = 'bandpass';
      bp.frequency.value = 420;
      bp.Q.value = 1.6;
      const lfo = ctx.createOscillator();
      lfo.frequency.value = 0.11;
      const lfoGain = ctx.createGain();
      lfoGain.gain.value = 160;
      lfo.connect(lfoGain);
      lfoGain.connect(bp.frequency);
      src.connect(bp);
      bp.connect(channelGain);
      src.start();
      lfo.start();
      stopCallbacks.push(() => {
        src.stop();
        lfo.stop();
      });
    } else if (id === 'page_turn') {
      const swishBuf = this.createNoiseBuffer(ctx, 0.22, 'pink');
      const interval = window.setInterval(() => {
        if (!this.ctx || this.ctx.state !== 'running') return;
        const swish = this.ctx.createBufferSource();
        swish.buffer = swishBuf;
        const bp = this.ctx.createBiquadFilter();
        bp.type = 'bandpass';
        bp.frequency.value = 1600;
        const g = this.ctx.createGain();
        const now = this.ctx.currentTime;
        g.gain.setValueAtTime(0.001, now);
        g.gain.linearRampToValueAtTime(0.32, now + 0.05);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.21);
        swish.connect(bp);
        bp.connect(g);
        g.connect(channelGain);
        swish.start(now);
      }, 6400);
      stopCallbacks.push(() => window.clearInterval(interval));
    } else if (id === 'clock_tick') {
      let odd = false;
      const interval = window.setInterval(() => {
        if (!this.ctx || this.ctx.state !== 'running') return;
        odd = !odd;
        const osc = this.ctx.createOscillator();
        const g = this.ctx.createGain();
        const now = this.ctx.currentTime;
        osc.type = 'triangle';
        osc.frequency.value = odd ? 920 : 760;
        g.gain.setValueAtTime(0.18, now);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.032);
        osc.connect(g);
        g.connect(channelGain);
        osc.start(now);
        osc.stop(now + 0.04);
      }, 1000);
      stopCallbacks.push(() => window.clearInterval(interval));
    } else if (id === 'instrumental') {
      // Warm gentle fifth-interval drone pad (D4 + A4 + F#4 subtle)
      const freqs = [220, 329.63, 440];
      const oscs = freqs.map((f, idx) => {
        const osc = ctx.createOscillator();
        osc.type = 'sine';
        osc.frequency.value = f;
        const g = ctx.createGain();
        g.gain.value = idx === 0 ? 0.08 : 0.045;
        osc.connect(g);
        g.connect(channelGain);
        osc.start();
        return osc;
      });
      stopCallbacks.push(() => oscs.forEach((o) => o.stop()));
    }

    return {
      gain: channelGain,
      cleanup: () => stopCallbacks.forEach((fn) => fn()),
    };
  }

  private suspendTimer: number | null = null;

  public sync(payload: AmbientSyncPayload): void {
    this.lastPayload = payload;
    const shouldPlay = payload.playing && !this.isHidden;

    if (!shouldPlay && !this.ctx) {
      // Never initialize Web Audio context until user explicitly initiates playback
      return;
    }

    const ctx = shouldPlay ? this.ensureContext() : this.ctx;
    if (!ctx || !this.masterGain) return;

    if (this.suspendTimer !== null) {
      window.clearTimeout(this.suspendTimer);
      this.suspendTimer = null;
    }

    const now = ctx.currentTime;
    if (shouldPlay) {
      if (ctx.state === 'suspended') {
        void ctx.resume();
      }
      const targetMaster = !payload.muted ? Math.max(0, Math.min(1, payload.masterVolume)) : 0;
      this.masterGain.gain.setTargetAtTime(targetMaster, now, 0.16);

      for (const [id, runtime] of this.channels.entries()) {
        const enabled = payload.channelEnabled[id] ?? false;
        const vol = payload.channelVolume[id] ?? 0;
        const target = enabled ? Math.max(0, Math.min(1, vol)) * 0.65 : 0;
        // Slower crossfade time constant prevents abrupt jumps on world switch
        runtime.gain.gain.setTargetAtTime(target, now, 0.22);
      }
    } else {
      // Smooth fade out before suspending AudioContext
      this.masterGain.gain.setTargetAtTime(0, now, 0.12);
      for (const runtime of this.channels.values()) {
        runtime.gain.gain.setTargetAtTime(0, now, 0.12);
      }
      this.suspendTimer = window.setTimeout(() => {
        if (this.ctx && this.ctx.state === 'running' && (!this.lastPayload?.playing || this.isHidden)) {
          void this.ctx.suspend();
        }
      }, 360);
    }
  }

  public setDocumentHidden(hidden: boolean): void {
    this.isHidden = hidden;
    if (this.lastPayload) {
      this.sync(this.lastPayload);
    }
  }

  public dispose(): void {
    for (const runtime of this.channels.values()) {
      try {
        runtime.cleanup();
      } catch {
        // Ignore teardown errors
      }
    }
    this.channels.clear();
    if (this.ctx) {
      void this.ctx.close();
      this.ctx = null;
      this.masterGain = null;
    }
  }
}

export const ambientAudioEngine = new AmbientAudioEngine();
