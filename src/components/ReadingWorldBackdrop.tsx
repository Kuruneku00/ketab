import React, { useEffect, useRef, useState } from 'react';
import { AnimationIntensity, EnvironmentTimePhase, ReadingWorldId } from '../types';
import { isRainyNightState } from '../utils/environmentTime';

interface ReadingWorldBackdropProps {
  worldId: ReadingWorldId | null;
  timePhase: EnvironmentTimePhase;
  animationIntensity: AnimationIntensity;
  particlesEnabled: boolean;
  lightingEffectsEnabled: boolean;
  rainIntensity: number;
  rainLightningEnabled: boolean;
  pageTurnTrigger?: number;
}

interface LayeredDust {
  x: number;
  y: number;
  r: number;
  speedY: number;
  drift: number;
  alpha: number;
  layer: number;
}

interface LayeredRainDrop {
  x: number;
  y: number;
  len: number;
  speed: number;
  alpha: number;
  layer: number;
}

interface GlassDroplet {
  x: number;
  y: number;
  r: number;
  speed: number;
  wobble: number;
}

interface StarPoint {
  x: number;
  y: number;
  r: number;
  phase: number;
  speed: number;
  layer: number;
}

/**
 * Non-interactive app-wide atmospheric layer driven strictly by each world's fixed
 * identity and local environmental time state (never altered by global Light/Dark mode).
 */
export const ReadingWorldBackdrop: React.FC<ReadingWorldBackdropProps> = ({
  worldId,
  timePhase,
  animationIntensity,
  particlesEnabled,
  lightingEffectsEnabled,
  rainIntensity,
  rainLightningEnabled,
  pageTurnTrigger = 0,
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const pageTurnStartRef = useRef<number>(0);
  const [reducedMotion, setReducedMotion] = useState(false);

  useEffect(() => {
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    setReducedMotion(mq.matches);
    const handler = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, []);

  useEffect(() => {
    if (pageTurnTrigger > 0) {
      pageTurnStartRef.current = performance.now();
    }
  }, [pageTurnTrigger]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    if (!worldId) {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      return;
    }

    const active = animationIntensity !== 'off' && !reducedMotion;
    const intensityScale = animationIntensity === 'off' ? 0 : animationIntensity === 'subtle' ? 0.55 : 1.0;
    const clampedRain = Math.max(0.25, Math.min(1, rainIntensity));
    const rainyIsNight = isRainyNightState(timePhase);
    let rafId = 0;
    let hidden = document.hidden;

    const resize = () => {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = Math.floor(window.innerWidth * dpr);
      canvas.height = Math.floor(window.innerHeight * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();
    window.addEventListener('resize', resize);

    const dust: LayeredDust[] = Array.from({ length: 34 }, (_, idx) => {
      const layer = idx % 3;
      return {
        x: Math.random() * window.innerWidth,
        y: Math.random() * window.innerHeight,
        r: 0.9 + layer * 0.75 + Math.random() * 0.6,
        speedY: 0.08 + layer * 0.09 + Math.random() * 0.08,
        drift: Math.random() * Math.PI * 2,
        alpha: (0.14 + layer * 0.08 + Math.random() * 0.1) * intensityScale,
        layer,
      };
    });

    const sparkles = Array.from({ length: 7 }, (_, idx) => ({
      x: (0.1 + ((idx * 17) % 80) / 100) * window.innerWidth,
      y: (0.1 + ((idx * 23) % 68) / 100) * window.innerHeight,
      phase: idx * 1.4,
      r: 3 + (idx % 3),
    }));

    const drops: LayeredRainDrop[] = Array.from({ length: Math.round(78 * clampedRain) }, (_, idx) => {
      const layer = idx % 3;
      return {
        x: Math.random() * (window.innerWidth + 140),
        y: Math.random() * window.innerHeight,
        len: 10 + layer * 7 + Math.random() * 8,
        speed: 3.4 + layer * 2.2 + Math.random() * 2.0,
        alpha: (0.07 + layer * 0.045 + Math.random() * 0.04) * intensityScale * clampedRain,
        layer,
      };
    });

    const glassDroplets: GlassDroplet[] = Array.from({ length: Math.round(14 * clampedRain) }, () => ({
      x: Math.random() * window.innerWidth,
      y: Math.random() * window.innerHeight,
      r: 1.5 + Math.random() * 1.8,
      speed: 0.25 + Math.random() * 0.35,
      wobble: Math.random() * Math.PI * 2,
    }));

    const stars: StarPoint[] = Array.from({ length: 64 }, (_, idx) => {
      const layer = idx % 3;
      return {
        x: Math.random() * window.innerWidth,
        y: Math.random() * window.innerHeight * 0.78,
        r: 0.7 + layer * 0.55 + Math.random() * 0.4,
        phase: Math.random() * Math.PI * 2,
        speed: 0.008 + layer * 0.004 + Math.random() * 0.01,
        layer,
      };
    });

    let lightningAlpha = 0;
    let nextLightningAt = performance.now() + 10000 + Math.random() * 11000;
    let shootingStarProgress = -1;
    let nextShootingStarAt = performance.now() + 7000 + Math.random() * 8000;

    const drawFrame = (now: number) => {
      const w = window.innerWidth;
      const h = window.innerHeight;
      ctx.clearRect(0, 0, w, h);

      if (!active || hidden) return;

      if (worldId === 'magical') {
        // Fixed warm antique gold candlelight & dust regardless of global Light/Dark
        const rgb = '198, 161, 91';
        if (lightingEffectsEnabled) {
          const flicker = 0.86 + 0.09 * Math.sin(now * 0.0032) + 0.05 * Math.cos(now * 0.0071);
          const rayDrift = Math.sin(now * 0.0004) * w * 0.03;
          ctx.save();
          ctx.beginPath();
          ctx.moveTo(w * 0.56 + rayDrift, 0);
          ctx.lineTo(w * 0.92 + rayDrift, 0);
          ctx.lineTo(w * 0.45 + rayDrift, h * 0.74);
          ctx.lineTo(w * 0.14 + rayDrift, h * 0.74);
          ctx.closePath();
          const rayGrad = ctx.createLinearGradient(w * 0.76, 0, w * 0.3, h * 0.74);
          rayGrad.addColorStop(0, `rgba(${rgb}, ${0.09 * flicker * intensityScale})`);
          rayGrad.addColorStop(1, 'rgba(0,0,0,0)');
          ctx.fillStyle = rayGrad;
          ctx.fill();
          ctx.restore();
        }

        if (particlesEnabled) {
          const maxDust = animationIntensity === 'subtle' ? 18 : dust.length;
          for (let i = 0; i < maxDust; i++) {
            const p = dust[i];
            p.y -= p.speedY;
            p.drift += 0.01 + p.layer * 0.004;
            p.x += Math.sin(p.drift) * (0.12 + p.layer * 0.06);
            if (p.y < -10) {
              p.y = h + 10;
              p.x = Math.random() * w;
            }
            ctx.beginPath();
            ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
            ctx.fillStyle = `rgba(${rgb}, ${p.alpha})`;
            ctx.fill();
          }

          if (animationIntensity === 'full') {
            for (const sp of sparkles) {
              const pulse = Math.sin(now * 0.0018 + sp.phase);
              if (pulse > 0.78) {
                const a = ((pulse - 0.78) / 0.22) * 0.28;
                ctx.strokeStyle = `rgba(${rgb}, ${a})`;
                ctx.lineWidth = 1;
                ctx.beginPath();
                ctx.moveTo(sp.x - sp.r, sp.y);
                ctx.lineTo(sp.x + sp.r, sp.y);
                ctx.moveTo(sp.x, sp.y - sp.r);
                ctx.lineTo(sp.x, sp.y + sp.r);
                ctx.stroke();
              }
            }
          }
        }

        if (pageTurnStartRef.current > 0) {
          const elapsed = now - pageTurnStartRef.current;
          if (elapsed < 900) {
            const t = elapsed / 900;
            const alpha = Math.sin(t * Math.PI) * 0.16;
            const cx = w * (1 - t);
            const grad = ctx.createRadialGradient(cx, h * 0.42, 8, cx, h * 0.42, w * 0.38);
            grad.addColorStop(0, `rgba(${rgb}, ${alpha})`);
            grad.addColorStop(1, 'rgba(0,0,0,0)');
            ctx.fillStyle = grad;
            ctx.fillRect(0, 0, w, h);
          } else {
            pageTurnStartRef.current = 0;
          }
        }
      } else if (worldId === 'rainy') {
        // Automatic Day State (cloudy gray-blue + hidden sun) vs Night State (dark clouds + moon)
        const rainRgb = rainyIsNight ? '159, 187, 216' : '147, 179, 208';
        if (lightingEffectsEnabled) {
          const cloudShift = Math.sin(now * 0.00035) * w * 0.08;
          const celestialX = w * 0.28 + cloudShift * 0.35;
          const celestialGrad = ctx.createRadialGradient(celestialX, h * 0.12, 8, celestialX, h * 0.12, w * 0.34);
          celestialGrad.addColorStop(
            0,
            rainyIsNight
              ? `rgba(214, 229, 247, ${0.11 * intensityScale})`
              : `rgba(243, 231, 200, ${0.13 * intensityScale})`
          );
          celestialGrad.addColorStop(1, 'rgba(0,0,0,0)');
          ctx.fillStyle = celestialGrad;
          ctx.fillRect(0, 0, w, h);

          if (rainyIsNight) {
            ctx.beginPath();
            ctx.arc(celestialX, h * 0.12, 15, 0, Math.PI * 2);
            ctx.fillStyle = `rgba(231, 239, 250, ${0.12 * intensityScale})`;
            ctx.fill();
          }

          const cloudGrad = ctx.createRadialGradient(w * 0.38 + cloudShift, h * 0.13, 12, w * 0.38 + cloudShift, h * 0.13, w * 0.72);
          cloudGrad.addColorStop(0, `rgba(${rainRgb}, ${(rainyIsNight ? 0.1 : 0.14) * intensityScale})`);
          cloudGrad.addColorStop(1, 'rgba(0,0,0,0)');
          ctx.fillStyle = cloudGrad;
          ctx.fillRect(0, 0, w, h);
        }

        if (particlesEnabled) {
          const maxDrops = animationIntensity === 'subtle' ? Math.round(drops.length * 0.55) : drops.length;
          for (let i = 0; i < maxDrops; i++) {
            const d = drops[i];
            d.y += d.speed;
            d.x -= d.speed * 0.21;
            if (d.y > h + 20 || d.x < -40) {
              d.y = -20;
              d.x = Math.random() * (w + 140);
            }
            ctx.lineWidth = 0.7 + d.layer * 0.3;
            ctx.beginPath();
            ctx.moveTo(d.x, d.y);
            ctx.lineTo(d.x - d.len * 0.21, d.y + d.len);
            ctx.strokeStyle = `rgba(${rainRgb}, ${d.alpha})`;
            ctx.stroke();
          }

          for (const g of glassDroplets) {
            g.y += g.speed;
            g.wobble += 0.03;
            g.x += Math.sin(g.wobble) * 0.15;
            if (g.y > h + 10) {
              g.y = -10;
              g.x = Math.random() * w;
            }
            ctx.beginPath();
            ctx.arc(g.x, g.y, g.r, 0, Math.PI * 2);
            ctx.fillStyle = `rgba(${rainRgb}, ${0.13 * intensityScale})`;
            ctx.fill();
          }

          if (rainLightningEnabled) {
            if (now >= nextLightningAt) {
              lightningAlpha = 0.09 * intensityScale;
              nextLightningAt = now + 13000 + Math.random() * 14000;
            }
            if (lightningAlpha > 0.002) {
              ctx.fillStyle = `rgba(218, 232, 248, ${lightningAlpha})`;
              ctx.fillRect(0, 0, w, h);
              lightningAlpha *= 0.89;
            }
          }
        }
      } else if (worldId === 'classic') {
        if (lightingEffectsEnabled) {
          const pulse = (0.06 + Math.sin(now * 0.0011) * 0.015) * intensityScale;
          const shiftX = w * (0.84 + Math.cos(now * 0.00045) * 0.03);
          const lampRgb = timePhase === 'day' ? '221, 200, 162' : timePhase === 'evening' ? '216, 160, 84' : '190, 141, 75';
          const lampStrength = timePhase === 'evening' ? 2.1 : timePhase === 'day' ? 1.55 : 1.7;
          const grad = ctx.createRadialGradient(shiftX, h * 0.16, 10, shiftX, h * 0.16, Math.max(w, h) * 0.65);
          grad.addColorStop(0, `rgba(${lampRgb}, ${pulse * lampStrength})`);
          grad.addColorStop(1, 'rgba(0,0,0,0)');
          ctx.fillStyle = grad;
          ctx.fillRect(0, 0, w, h);

          const woodGrad = ctx.createLinearGradient(0, h * 0.72, 0, h);
          woodGrad.addColorStop(0, 'rgba(0,0,0,0)');
          woodGrad.addColorStop(1, `rgba(140, 115, 91, ${0.07 * intensityScale})`);
          ctx.fillStyle = woodGrad;
          ctx.fillRect(0, h * 0.72, w, h * 0.28);
        }
      } else if (worldId === 'observatory') {
        // Always night starry observatory regardless of clock or global theme
        if (lightingEffectsEnabled) {
          const nebulaX = w * (0.48 + Math.sin(now * 0.0003) * 0.08);
          const nebGrad = ctx.createRadialGradient(nebulaX, h * 0.22, 12, nebulaX, h * 0.22, w * 0.68);
          nebGrad.addColorStop(0, `rgba(157, 142, 214, ${0.12 * intensityScale})`);
          nebGrad.addColorStop(1, 'rgba(0,0,0,0)');
          ctx.fillStyle = nebGrad;
          ctx.fillRect(0, 0, w, h);
        }

        if (particlesEnabled) {
          const starRgb = '226, 232, 255';
          const goldRgb = '217, 186, 115';
          const maxStars = animationIntensity === 'subtle' ? 32 : stars.length;
          for (let i = 0; i < maxStars; i++) {
            const s = stars[i];
            s.phase += s.speed;
            s.x = (s.x + 0.015 * (1 + s.layer * 0.4)) % w;
            const a = (0.16 + (Math.sin(s.phase) + 1) * 0.14) * intensityScale;
            ctx.beginPath();
            ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2);
            ctx.fillStyle = `rgba(${s.layer === 2 ? goldRgb : starRgb}, ${a})`;
            ctx.fill();
          }

          if (animationIntensity === 'full') {
            if (shootingStarProgress < 0 && now >= nextShootingStarAt) {
              shootingStarProgress = 0;
              nextShootingStarAt = now + 11000 + Math.random() * 12000;
            }
            if (shootingStarProgress >= 0) {
              shootingStarProgress += 0.022;
              if (shootingStarProgress <= 1) {
                const sx = w * (0.8 - shootingStarProgress * 0.34);
                const sy = h * (0.08 + shootingStarProgress * 0.13);
                const alpha = Math.sin(shootingStarProgress * Math.PI) * 0.36;
                const tailGrad = ctx.createLinearGradient(sx, sy, sx + 48, sy - 20);
                tailGrad.addColorStop(0, `rgba(${goldRgb}, ${alpha})`);
                tailGrad.addColorStop(1, 'rgba(0,0,0,0)');
                ctx.strokeStyle = tailGrad;
                ctx.lineWidth = 1.4;
                ctx.beginPath();
                ctx.moveTo(sx, sy);
                ctx.lineTo(sx + 48, sy - 20);
                ctx.stroke();
              } else {
                shootingStarProgress = -1;
              }
            }
          }
        }
      }

      rafId = window.requestAnimationFrame(drawFrame);
    };

    const onVisChange = () => {
      hidden = document.hidden;
      if (!hidden && active) {
        rafId = window.requestAnimationFrame(drawFrame);
      }
    };
    document.addEventListener('visibilitychange', onVisChange);

    if (active && !hidden) {
      rafId = window.requestAnimationFrame(drawFrame);
    } else {
      ctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
    }

    return () => {
      window.cancelAnimationFrame(rafId);
      window.removeEventListener('resize', resize);
      document.removeEventListener('visibilitychange', onVisChange);
    };
  }, [worldId, timePhase, animationIntensity, particlesEnabled, lightingEffectsEnabled, rainIntensity, rainLightningEnabled, reducedMotion]);

  if (!worldId) {
    return null;
  }

  return (
    <div aria-hidden="true" className="pointer-events-none fixed inset-0 z-0 overflow-hidden">
      <div
        className="absolute inset-0 transition-all duration-500"
        style={{
          opacity: lightingEffectsEnabled ? 1 : 0,
          background:
            'radial-gradient(circle at 82% 10%, var(--world-glow), transparent 48%), radial-gradient(circle at 15% 86%, var(--world-secondary-glow), transparent 52%)',
        }}
      />
      <canvas ref={canvasRef} className="h-full w-full" />
    </div>
  );
};

interface HeroAtmosphereOverlayProps {
  worldId: ReadingWorldId | null;
  timePhase: EnvironmentTimePhase;
  animationIntensity: AnimationIntensity;
  particlesEnabled: boolean;
  lightingEffectsEnabled: boolean;
  rainIntensity: number;
}

export const HeroAtmosphereOverlay: React.FC<HeroAtmosphereOverlayProps> = ({
  worldId,
  timePhase,
  animationIntensity,
  particlesEnabled,
  lightingEffectsEnabled,
  rainIntensity,
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    if (!worldId || animationIntensity === 'off' || mq.matches) {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      return;
    }

    const scale = animationIntensity === 'subtle' ? 0.55 : 1;
    const clampedRain = Math.max(0.25, Math.min(1, rainIntensity));
    const rainyIsNight = isRainyNightState(timePhase);
    let rafId = 0;

    const resize = () => {
      const rect = canvas.getBoundingClientRect();
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = Math.max(1, Math.floor(rect.width * dpr));
      canvas.height = Math.max(1, Math.floor(rect.height * dpr));
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();

    const particles = Array.from({ length: 18 }, (_, i) => ({
      x: Math.random() * (canvas.clientWidth || 600),
      y: Math.random() * (canvas.clientHeight || 180),
      speed: 0.25 + (i % 4) * 0.2,
      phase: i * 0.9,
    }));

    const draw = (now: number) => {
      const w = canvas.clientWidth || 600;
      const h = canvas.clientHeight || 180;
      ctx.clearRect(0, 0, w, h);

      if (worldId === 'magical' && particlesEnabled) {
        for (const p of particles) {
          p.y -= p.speed * 0.65;
          if (p.y < -5) p.y = h + 5;
          const x = p.x + Math.sin(now * 0.0014 + p.phase) * 5;
          ctx.beginPath();
          ctx.arc(x, p.y, 1.4, 0, Math.PI * 2);
          ctx.fillStyle = `rgba(214, 178, 108, ${0.3 * scale})`;
          ctx.fill();
        }
      } else if (worldId === 'rainy') {
        if (lightingEffectsEnabled) {
          const haloRgb = rainyIsNight ? '213, 228, 247' : '243, 231, 200';
          const grad = ctx.createRadialGradient(w * 0.25, h * 0.22, 6, w * 0.25, h * 0.22, w * 0.42);
          grad.addColorStop(0, `rgba(${haloRgb}, ${(rainyIsNight ? 0.11 : 0.14) * scale})`);
          grad.addColorStop(1, 'rgba(0,0,0,0)');
          ctx.fillStyle = grad;
          ctx.fillRect(0, 0, w, h);
        }
        if (particlesEnabled) {
          const count = Math.round(18 * clampedRain);
          for (let i = 0; i < count; i++) {
            const p = particles[i];
            p.y += (3.2 + p.speed * 2) * 1.1;
            p.x -= 0.9;
            if (p.y > h + 12 || p.x < -12) {
              p.y = -10;
              p.x = Math.random() * (w + 40);
            }
            ctx.strokeStyle = `rgba(210, 228, 245, ${0.22 * scale * clampedRain})`;
            ctx.lineWidth = 0.9;
            ctx.beginPath();
            ctx.moveTo(p.x, p.y);
            ctx.lineTo(p.x - 2.4, p.y + 10);
            ctx.stroke();
          }
        }
      } else if (worldId === 'classic' && lightingEffectsEnabled) {
        const pulse = 0.09 + Math.sin(now * 0.0016) * 0.03;
        const rgb = timePhase === 'day' ? '231, 216, 188' : timePhase === 'evening' ? '216, 160, 84' : '190, 141, 75';
        const cx = timePhase === 'day' ? w * 0.24 : w * 0.78;
        const grad = ctx.createRadialGradient(cx, h * 0.24, 6, cx, h * 0.24, w * 0.45);
        grad.addColorStop(0, `rgba(${rgb}, ${pulse * scale})`);
        grad.addColorStop(1, 'rgba(0,0,0,0)');
        ctx.fillStyle = grad;
        ctx.fillRect(0, 0, w, h);
      } else if (worldId === 'observatory' && particlesEnabled) {
        for (const p of particles) {
          const a = (0.14 + 0.16 * (0.5 + 0.5 * Math.sin(now * 0.0024 + p.phase))) * scale;
          ctx.beginPath();
          ctx.arc(p.x, p.y * 0.78, 1.15, 0, Math.PI * 2);
          ctx.fillStyle = `rgba(232, 238, 255, ${a})`;
          ctx.fill();
        }
      }

      rafId = window.requestAnimationFrame(draw);
    };

    rafId = window.requestAnimationFrame(draw);
    window.addEventListener('resize', resize);
    return () => {
      window.cancelAnimationFrame(rafId);
      window.removeEventListener('resize', resize);
    };
  }, [worldId, timePhase, animationIntensity, particlesEnabled, lightingEffectsEnabled, rainIntensity]);

  if (!worldId) return null;

  return (
    <canvas
      ref={canvasRef}
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 h-full w-full"
    />
  );
};
