export interface Vec3 {
  x: number;
  y: number;
  z: number;
}

export interface ProjectedPoint {
  x: number;
  y: number;
  depth: number;
  visible: boolean;
}

export class PerspectiveCamera {
  constructor(
    public yaw = 0,
    public pitch = 0.35,
    public distance = 6,
    public focalLength = 700
  ) {}

  project(point: Vec3, centerX: number, centerY: number): ProjectedPoint {
    const cy = Math.cos(this.yaw);
    const sy = Math.sin(this.yaw);
    const rotatedX = point.x * cy + point.z * sy;
    const rotatedZ = -point.x * sy + point.z * cy;
    const cp = Math.cos(this.pitch);
    const sp = Math.sin(this.pitch);
    const rotatedY = point.y * cp - rotatedZ * sp;
    const cameraZ = point.y * sp + rotatedZ * cp + this.distance;
    if (cameraZ <= 0.05) return { x: centerX, y: centerY, depth: cameraZ, visible: false };
    const scale = this.focalLength / cameraZ;
    return {
      x: centerX + rotatedX * scale,
      y: centerY - rotatedY * scale,
      depth: cameraZ,
      visible: true,
    };
  }
}

export class Spring2D {
  constructor(
    public value: number,
    public velocity = 0,
    private stiffness = 170,
    private damping = 20
  ) {}

  update(target: number, deltaSeconds: number): number {
    const dt = Math.min(Math.max(deltaSeconds, 0.001), 0.05);
    const acceleration = (target - this.value) * this.stiffness - this.velocity * this.damping;
    this.velocity += acceleration * dt;
    this.value += this.velocity * dt;
    return this.value;
  }
}

export class BounceBody2D {
  constructor(
    public x: number,
    public y: number,
    public vx = 0,
    public vy = 0,
    private floor = 1,
    private ceiling = -1,
    private gravity = 5.5,
    private restitution = 0.72
  ) {}

  update(deltaSeconds: number): void {
    const dt = Math.min(Math.max(deltaSeconds, 0.001), 0.033);
    this.vy += this.gravity * dt;
    this.x += this.vx * dt;
    this.y += this.vy * dt;
    if (this.y >= this.floor) {
      this.y = this.floor;
      this.vy = -Math.abs(this.vy) * this.restitution;
      this.vx *= 0.985;
      if (Math.abs(this.vy) < 0.35) this.vy = 0;
    } else if (this.y <= this.ceiling) {
      this.y = this.ceiling;
      this.vy = Math.abs(this.vy) * this.restitution;
    }
    if (this.x < -1.4 || this.x > 1.4) this.vx = -this.vx;
  }
}

export class BouncingCuffsPhysics {
  x: number;
  y: number;
  vx: number;
  vy: number;
  colorIndex = 0;
  bounceCount = 0;
  readonly colorCount: number;

  constructor(initialX = 24, initialY = 48, initialVx = 155, initialVy = 128, colorCount = 7) {
    this.x = initialX;
    this.y = initialY;
    this.vx = initialVx;
    this.vy = initialVy;
    this.colorCount = colorCount;
  }

  step(deltaSeconds: number, boundsWidth: number, boundsHeight: number, itemWidth: number, itemHeight: number): boolean {
    const dt = Math.min(Math.max(deltaSeconds, 0), 0.05);
    const maxX = Math.max(boundsWidth - itemWidth, 0);
    const maxY = Math.max(boundsHeight - itemHeight, 0);

    this.x += this.vx * dt;
    this.y += this.vy * dt;

    let bounced = false;
    if (this.x <= 0) {
      this.x = 0;
      if (this.vx < 0) this.vx = -this.vx;
      bounced = true;
    } else if (this.x >= maxX) {
      this.x = maxX;
      if (this.vx > 0) this.vx = -this.vx;
      bounced = true;
    }

    if (this.y <= 0) {
      this.y = 0;
      if (this.vy < 0) this.vy = -this.vy;
      bounced = true;
    } else if (this.y >= maxY) {
      this.y = maxY;
      if (this.vy > 0) this.vy = -this.vy;
      bounced = true;
    }

    if (bounced && this.colorCount > 0) {
      this.colorIndex = (this.colorIndex + 1) % this.colorCount;
      this.bounceCount++;
    }
    return bounced;
  }
}

export function truckWheelRotationDegrees(distancePx: number, wheelRadiusPx: number): number {
  if (wheelRadiusPx <= 0.001) return 0;
  return (distancePx / wheelRadiusPx) * (180 / Math.PI);
}

export function normalizeBearing(degrees: number): number {
  const n = degrees % 360;
  return n < 0 ? n + 360 : n;
}

export function metersPerSecondToMph(v: number): number {
  return v * 2.2369363;
}

export function metersPerSecondToKph(v: number): number {
  return v * 3.6;
}

export function compassLabel(degrees: number): string {
  const d = normalizeBearing(degrees);
  if (d >= 337.5 || d < 22.5) return 'N';
  if (d < 67.5) return 'NE';
  if (d < 112.5) return 'E';
  if (d < 157.5) return 'SE';
  if (d < 202.5) return 'S';
  if (d < 247.5) return 'SW';
  if (d < 292.5) return 'W';
  return 'NW';
}

export function distanceMeters(lat1: number, lon1: number, lat2: number, lon2: number): number {
  const R = 6_371_000;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLon / 2) ** 2;
  return 2 * R * Math.atan2(Math.sqrt(Math.min(1, a)), Math.sqrt(Math.max(0, 1 - a)));
}

export function bearingBetween(lat1: number, lon1: number, lat2: number, lon2: number): number {
  const rLat1 = (lat1 * Math.PI) / 180;
  const rLat2 = (lat2 * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const y = Math.sin(dLon) * Math.cos(rLat2);
  const x = Math.cos(rLat1) * Math.sin(rLat2) - Math.sin(rLat1) * Math.cos(rLat2) * Math.cos(dLon);
  return normalizeBearing((Math.atan2(y, x) * 180) / Math.PI);
}

export interface LocationFix {
  latitude: number;
  longitude: number;
  speedMps: number | null;
  bearingDegrees: number | null;
  accuracyMeters: number | null;
  timestampEpochMs: number;
}

export interface MotionTelemetry {
  speedMps: number;
  headingDegrees: number;
  hasSpeed: boolean;
  hasHeading: boolean;
  accuracyMeters: number | null;
  latitude: number;
  longitude: number;
  updatedAtEpochMs: number;
  isStationary: boolean;
}

export const INITIAL_TELEMETRY: MotionTelemetry = {
  speedMps: 0,
  headingDegrees: 0,
  hasSpeed: false,
  hasHeading: false,
  accuracyMeters: null,
  latitude: 35.1595,
  longitude: -84.8765,
  updatedAtEpochMs: 0,
  isStationary: true,
};

export class MotionTelemetryReducer {
  private previousFix: LocationFix | null = null;
  private smoothedSpeed = 0;
  private hasSpeedEstimate = false;

  update(fix: LocationFix): MotionTelemetry {
    const prev = this.previousFix;
    const elapsedSeconds = prev
      ? Math.min(Math.max((fix.timestampEpochMs - prev.timestampEpochMs) / 1000, 0.1), 10)
      : null;
    const distance = prev
      ? distanceMeters(prev.latitude, prev.longitude, fix.latitude, fix.longitude)
      : 0;
    const calculatedSpeed =
      prev && elapsedSeconds !== null && distance > 1.5 ? distance / elapsedSeconds : null;
    const rawSpeed =
      fix.speedMps !== null && Number.isFinite(fix.speedMps)
        ? Math.max(0, fix.speedMps)
        : calculatedSpeed;
    const alpha = elapsedSeconds === null ? 1 : Math.min(0.18 + elapsedSeconds * 0.12, 0.65);

    if (rawSpeed !== null) {
      this.smoothedSpeed = this.hasSpeedEstimate
        ? this.smoothedSpeed + (rawSpeed - this.smoothedSpeed) * alpha
        : rawSpeed;
      this.hasSpeedEstimate = true;
    } else if (prev && distance < 0.5) {
      this.smoothedSpeed = 0;
      this.hasSpeedEstimate = true;
    }

    const calculatedBearing =
      prev && distance > 2
        ? bearingBetween(prev.latitude, prev.longitude, fix.latitude, fix.longitude)
        : null;
    const heading =
      fix.bearingDegrees !== null && Number.isFinite(fix.bearingDegrees)
        ? normalizeBearing(fix.bearingDegrees)
        : calculatedBearing;

    const speedMps = this.hasSpeedEstimate ? Math.max(0, this.smoothedSpeed) : 0;
    const hasSpeed = this.hasSpeedEstimate && (rawSpeed !== null || distance < 0.5);

    this.previousFix = fix;
    return {
      speedMps,
      headingDegrees: heading ?? 0,
      hasSpeed,
      hasHeading: heading !== null,
      accuracyMeters: fix.accuracyMeters,
      latitude: fix.latitude,
      longitude: fix.longitude,
      updatedAtEpochMs: fix.timestampEpochMs,
      isStationary: !hasSpeed || speedMps < 0.25,
    };
  }

  reset(): void {
    this.previousFix = null;
    this.smoothedSpeed = 0;
    this.hasSpeedEstimate = false;
  }
}

export function formatSpeed(speedMps: number, kilometersPerHour: boolean): string {
  const val = kilometersPerHour ? speedMps * 3.6 : speedMps * 2.2369363;
  return val < 10 ? val.toFixed(1) : val.toFixed(0);
}
