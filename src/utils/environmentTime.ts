import { EnvironmentTimePhase, ReadingWorldId } from '../types';

/**
 * Fully offline local-time environmental state resolver.
 * Uses local device Date and a seasonal sunrise/sunset curve without requiring network access.
 */
export function resolveEnvironmentTimePhase(now: Date = new Date()): EnvironmentTimePhase {
  const startOfYear = new Date(now.getFullYear(), 0, 1);
  const dayOfYear = Math.max(
    1,
    Math.min(366, Math.floor((now.getTime() - startOfYear.getTime()) / 86400000) + 1)
  );
  const minuteOfDay = now.getHours() * 60 + now.getMinutes();
  return resolvePhaseForMinuteOfDay(dayOfYear, minuteOfDay);
}

export function resolvePhaseForMinuteOfDay(dayOfYear: number, minuteOfDay: number): EnvironmentTimePhase {
  const clampedDay = Math.max(1, Math.min(366, dayOfYear));
  const clampedMin = Math.max(0, Math.min(1439, minuteOfDay));

  const winterFactor = Math.cos((2 * Math.PI * (clampedDay + 10)) / 365);
  const sunriseMin = Math.round(375 + winterFactor * 45); // ~05:30 to ~07:00
  const sunsetMin = Math.round(1100 - winterFactor * 75); // ~17:05 to ~19:35
  const eveningStartMin = sunsetMin - 65;
  const nightStartMin = sunsetMin + 35;

  if (clampedMin < sunriseMin) return 'night';
  if (clampedMin < eveningStartMin) return 'day';
  if (clampedMin < nightStartMin) return 'evening';
  return 'night';
}

export function isRainyNightState(phase: EnvironmentTimePhase): boolean {
  return phase === 'night';
}

export function describeWorldTimeStateFa(worldId: ReadingWorldId | null, phase: EnvironmentTimePhase): string {
  if (!worldId) return 'حالت عادی برنامه';
  switch (worldId) {
    case 'magical':
      return 'گرگ‌ومیش جادویی همیشگی';
    case 'rainy':
      if (phase === 'day') return 'حالت خودکار روز بارانی';
      if (phase === 'evening') return 'غروب ابری و بارانی';
      return 'حالت خودکار شب بارانی';
    case 'classic':
      if (phase === 'day') return 'نور ملایم پنجره روز';
      if (phase === 'evening') return 'نور گرم چراغ مطالعه عصر';
      return 'نور آرام و کهربایی شب';
    case 'observatory':
      return 'شب همیشگی رصدخانه';
  }
}
