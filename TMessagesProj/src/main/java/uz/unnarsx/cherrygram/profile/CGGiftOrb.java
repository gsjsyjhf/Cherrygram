/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

// [Meerogram transfer] Reconstructed from the official Cherrygram 11.7.0
// release build. Spring/orbit physics for a single gift orb around the
// profile avatar. 1:1 port of the release implementation.

package uz.unnarsx.cherrygram.profile;

public class CGGiftOrb {

    public float heldTargetX;
    public float targetSize;
    public final float rotationOffset;
    public final float phase;
    public float targetEllipseX;
    public float ellipseX;
    public float homeX;
    public float nudgeVelX;
    public float spin;
    public float targetOrbitY;
    public float spinPhase;
    public float velY;
    public float releaseTime;
    public float targetOrbitAngle;
    public float pull;
    public float posY;
    public float nudgeX;
    public float posX;
    public float orbitX;
    public float nudgeY;
    public float nudgeVelY;
    public float orbitY;
    public final float[] shapeX = new float[16];
    public final float[] shapeY = new float[16];
    public float heldTargetY;
    public float orbitSize;
    public float scaleSpring = 1.0f;
    public boolean initialized;
    public float squish;
    public float sizeVelocity;
    public float inflate;
    public float targetPull;
    public float orbitAngle;
    public float homeY;
    public float targetOrbitPhase;
    public boolean held;
    public float targetEllipseY;
    public float velX;
    public float baseSize;
    public float hitAngle;
    public float currentOrbitPhase;

    public CGGiftOrb(long seed, int index, int count) {
        this.spinPhase = hashToFloat(mixHash(25214903917L ^ seed)) * 6.2831855f;
        setup(seed, index, count);
        updateOrbitTargets(0.0f, true);
        float hash = (((seed >>> 29) ^ seed) ^ (seed << 17)) & 65535L;
        hash /= 65535.0f;
        this.phase = 6.2831855f * hash;
        this.rotationOffset = (hash - 0.5f) * 1.1f;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static long mixHash(long seed) {
        long a = (seed ^ (seed >>> 30)) * (-4658895280553007687L);
        long b = (a ^ (a >>> 27)) * (-7723592293110705685L);
        return b ^ (b >>> 31);
    }

    private static float hashToFloat(long hash) {
        return (hash >>> 40) / 16777216.0f;
    }

    public void updatePull() {
        if (this.held) {
            this.pull = 2.0f;
            return;
        }
        float min = Math.min(1.0f, this.releaseTime / 0.35f);
        this.pull = this.squish + ((this.targetPull - this.squish) * min);
    }

    public void clampVelocity(float max) {
        float hypot = (float) Math.hypot(this.velX, this.velY);
        if (hypot > max && hypot > 0.0f) {
            float factor = max / hypot;
            this.velX *= factor;
            this.velY *= factor;
        }
    }

    public void updateOrbit(float time, float carouselVelocity, float radiusXMax, float radiusYMax) {
        double angle = this.currentOrbitPhase + (0.28f * time) + carouselVelocity;
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        float radiusX = cos * radiusXMax * this.ellipseX * (((float) Math.sin((0.8f * time) + this.spinPhase)) * 0.02f + 1.0f);
        float radiusY = sin * radiusYMax * this.orbitX;
        float sinAngle = (float) Math.sin(this.orbitAngle);
        float cosAngle = (float) Math.cos(this.orbitAngle);
        this.squish = sin;
        float squishInv = 1.0f / (1.0f - (this.squish * 0.11f));
        this.homeX = (radiusX * cosAngle - radiusY * sinAngle) * squishInv;
        this.homeY = (radiusX * sinAngle + radiusY * cosAngle) * squishInv + this.orbitY * radiusYMax + (float) Math.sin((time * 1.1f) + this.spinPhase) * radiusYMax * 0.025f;
        this.orbitSize = this.baseSize * ((this.squish * 0.16f) + 0.86f);
    }

    public void resetRelease() {
        this.initialized = false;
        this.held = false;
        this.releaseTime = 0.0f;
    }

    public void bumpRelease(float strength) {
        if (this.releaseTime <= 0.0f || this.held) {
            this.targetPull = clamp(this.pull, -1.0f, 1.0f);
        }
        this.releaseTime = Math.max(this.releaseTime, strength * 0.95f + 0.45f);
    }

    public void release(float vx, float vy, float max) {
        this.held = false;
        this.velX = vx;
        this.velY = vy;
        clampVelocity(max);
        this.targetPull = clamp(this.pull, -1.0f, 1.0f);
        bumpRelease(Math.min(1.0f, (float) Math.hypot(this.velX, this.velY) / Math.max(1.0f, max)));
    }

    public void collide(CGGiftOrb other, float radius1, float radius2, float radMax) {
        if (radius1 <= 0.0f || radius2 <= 0.0f) {
            return;
        }
        if (this.held && other.held) {
            return;
        }
        float pull1 = this.pull;
        if (pull1 >= -0.15f || other.pull <= 0.15f) {
            if (pull1 <= 0.15f || other.pull >= -0.15f) {
                float dx = other.posX - this.posX;
                float dy = other.posY - this.posY;
                float sum = radius1 + radius2;
                float distSq = dx * dx + dy * dy;
                if (distSq < sum * sum) {
                    float dist = (float) Math.sqrt(distSq);
                    float nx = dist > 0.001f ? dx / dist : 1.0f;
                    float ny = dist > 0.001f ? dy / dist : 0.0f;
                    float invMass1 = this.held ? 0.0f : 1.0f / (radius1 * radius1);
                    float invMass2 = other.held ? 0.0f : 1.0f / (radius2 * radius2);
                    float invMassSum = invMass1 + invMass2;
                    if (invMassSum > 0.0f) {
                        float correction = (Math.max(0.0f, (sum - dist) - (0.01f * sum)) * 0.85f) / invMassSum;
                        float corrX = nx * correction;
                        this.posX -= corrX * invMass1;
                        float corrY = ny * correction;
                        this.posY -= corrY * invMass1;
                        other.posX += corrX * invMass2;
                        other.posY += corrY * invMass2;
                        float otherVelX = other.velX;
                        float thisVelX = this.velX;
                        float otherVelY = other.velY;
                        float thisVelY = this.velY;
                        float relVelX = otherVelX - thisVelX;
                        float relVelY = otherVelY - thisVelY;
                        float relSpeed = (relVelX * nx) + (relVelY * ny);
                        if (relSpeed < 0.0f) {
                            float impulse = ((-1.8f * relSpeed) / invMassSum);
                            float impX = nx * impulse;
                            this.velX = thisVelX - (impX * invMass1);
                            float impY = impulse * ny;
                            this.velY = thisVelY - (invMass1 * impY);
                            other.velX += impX * invMass2;
                            other.velY += impY * invMass2;
                            clampVelocity(radMax);
                            other.clampVelocity(radMax);
                            float impact = -relSpeed;
                            if (impact > sum * 0.75f) {
                                float strength = Math.min(1.0f, impact / Math.max(1.0f, radMax * 0.65f));
                                if (!this.held) {
                                    bumpRelease(strength);
                                }
                                if (!other.held) {
                                    other.bumpRelease(strength);
                                }
                                float inflate = (strength * 0.16f) + 0.08f;
                                this.inflate = Math.max(this.inflate, inflate);
                                other.inflate = Math.max(other.inflate, inflate);
                                float angle = (float) Math.atan2(ny, nx);
                                this.hitAngle = angle;
                                other.hitAngle = angle + 3.1415927f;
                            }
                        }
                    }
                }
            }
        }
    }

    public void grab(float x, float y) {
        if (!this.held) {
            this.releaseTime = 0.0f;
        }
        this.heldTargetX = x;
        this.heldTargetY = y;
        this.held = true;
    }

    public void computeShape(float time) {
        float pulse = (((float) Math.sin((time * 0.8f) + this.phase)) * 0.012f) + 1.0f;
        for (int i = 0; i < 16; i++) {
            float fi = i;
            float wobble = 1.0f + (((float) Math.sin((2.0f * fi) + time)) * 0.035f) + (((float) Math.sin(((3.0f * fi) - (0.7f * time)) + this.phase)) * 0.009f);
            double angle = (i * Math.PI) * 2.0 / 16.0;
            this.shapeX[i] = ((float) Math.sin(angle)) * wobble * pulse;
            this.shapeY[i] = (-((float) Math.cos(angle)) * wobble) / pulse;
        }
    }

    public void integrate(float dt, float radius, boolean invalidate) {
        if (!this.initialized) {
            this.posX = this.homeX;
            this.posY = this.homeY;
            this.nudgeVelY = 0.0f;
            this.nudgeVelX = 0.0f;
            this.nudgeY = 0.0f;
            this.nudgeX = 0.0f;
            this.velY = 0.0f;
            this.velX = 0.0f;
            this.orbitSize = 1.0f;
            this.scaleSpring = 1.0f;
            this.spin = 0.0f;
            this.inflate = 0.0f;
            this.sizeVelocity = 0.0f;
            boolean wasHeld = this.held;
            if (!wasHeld) {
                this.releaseTime = 0.0f;
            }
            this.initialized = true;
            if (!wasHeld) {
                return;
            }
        }
        float remaining = Math.max(0.0f, Math.min(dt, 0.05f));
        while (remaining > 0.0f) {
            float step = Math.min(remaining, 0.008333334f);
            remaining -= step;
            boolean held = this.held;
            float targetX = held ? this.heldTargetX : this.homeX;
            float targetY = held ? this.heldTargetY : this.homeY;
            float release = Math.max(0.0f, this.releaseTime - step);
            this.releaseTime = release;
            float releaseFactor = 1.0f - Math.min(1.0f, release / 0.65f);
            float stiffness = held ? 190.0f : (30.0f * releaseFactor) + 8.0f;
            float damping = held ? 23.0f : (releaseFactor * 5.7f) + 1.8f;
            float vx;
            float vy;
            if (!invalidate || held) {
                vx = this.velX;
                float px = this.posX;
                vx = (((targetX - px) * stiffness) - (vx * damping)) * step + vx;
                this.velX = vx;
                vy = this.velY;
                float py = this.posY;
                vy = vy + ((((targetY - py) * stiffness) - (damping * vy)) * step);
                this.velY = vy;
                this.posX = px + (vx * step);
                this.posY = py + (vy * step);
            } else {
                float ease = 1.0f - ((float) Math.exp((-step) / 0.03f));
                float px = this.posX;
                float nx = ((targetX - px) * ease) + px;
                float py = this.posY;
                float ny = ((targetY - py) * ease) + py;
                vx = (nx - px) / step;
                this.velX = vx;
                vy = (ny - py) / step;
                this.velY = vy;
                this.posX = nx;
                this.posY = ny;
            }
            float sizeVel = this.sizeVelocity;
            float sizeTarget = this.held ? 1.7f : 1.0f;
            float size = this.scaleSpring;
            float newSizeVel = sizeVel + ((((sizeTarget - size) * 100.0f) * step) - ((13.0f * sizeVel) * step));
            this.sizeVelocity = newSizeVel;
            this.scaleSpring = size + (newSizeVel * step);
            float velHypot = (float) Math.hypot(vx, vy);
            float inflateTarget = Math.min(0.28f, velHypot / Math.max(1.0f, 42.0f * radius));
            this.inflate += (inflateTarget - this.inflate) * Math.min(1.0f, step * 14.0f);
            if (velHypot > 0.15f * radius) {
                this.hitAngle = (float) Math.atan2(this.velY, this.velX);
            }
            float nudgeMin = -radius * 0.2f;
            float nudgeMax = 0.2f * radius;
            float nudgeTargetX = clamp(-this.velX * 0.013f, nudgeMin, nudgeMax);
            float nudgeTargetY = clamp(-this.velY * 0.013f, nudgeMin, nudgeMax);
            float nudgeVelX = this.nudgeVelX;
            float nudgeX = this.nudgeX;
            float newNudgeVelX = nudgeVelX + ((((nudgeTargetX - nudgeX) * 85.0f) - (nudgeVelX * 12.0f)) * step);
            this.nudgeVelX = newNudgeVelX;
            float nudgeVelY = this.nudgeVelY;
            float nudgeY = this.nudgeY;
            float newNudgeVelY = nudgeVelY + ((((nudgeTargetY - nudgeY) * 85.0f) - (12.0f * nudgeVelY)) * step);
            this.nudgeVelY = newNudgeVelY;
            this.nudgeX = nudgeX + (newNudgeVelX * step);
            this.nudgeY = nudgeY + (newNudgeVelY * step);
            this.spin += (clamp(-this.velX / Math.max(1.0f, 2.0f * radius), -14.0f, 14.0f) - this.spin) * Math.min(1.0f, step * 10.0f);
        }
    }

    public float getRotation(float time) {
        float base = this.rotationOffset + (((float) Math.sin((time * 0.38f) + this.phase)) * 0.16f);
        float hitFactor = Math.max(0.0f, Math.min(1.0f, (this.inflate - 0.055f) / 0.225f));
        double diff = (this.hitAngle + 1.5707964f) - base;
        return (float) Math.toDegrees(base + (((float) Math.atan2(Math.sin(diff), Math.cos(diff))) * hitFactor));
    }

    public void applyBounds(float minX, float maxX, float minY, float maxY) {
        if (minX > maxX || minY > maxY) {
            return;
        }
        float x = this.posX;
        if (x < minX || x > maxX) {
            this.posX = clamp(x, minX, maxX);
            this.velX *= -0.35f;
        }
        float y = this.posY;
        if (y < minY || y > maxY) {
            this.posY = clamp(y, minY, maxY);
            this.velY *= -0.35f;
        }
        if (this.held) {
            this.heldTargetX = clamp(this.heldTargetX, minX, maxX);
            this.heldTargetY = clamp(this.heldTargetY, minY, maxY);
        }
    }

    public void setup(long seed, int index, int count) {
        long hash = mixHash(seed ^ (index * (-7046029254386353131L)));
        this.targetOrbitPhase = (float) (((index * Math.PI) * 2.0 / Math.max(1, count)) - 1.5707963267948966);
        int variant = index % 3;
        float tx, ty, ox, oy;
        if (variant == 0) {
            tx = 1.14f; ty = 0.96f; ox = -0.12f; oy = 0.04f;
        } else if (variant == 1) {
            tx = 0.88f; ty = 0.86f; ox = 0.08f; oy = -0.22f;
        } else {
            tx = 0.98f; ty = 1.06f; ox = -0.04f; oy = 0.16f;
        }
        long h1 = mixHash(hash);
        this.targetEllipseX = tx + ((hashToFloat(h1) - 0.5f) * 0.06f);
        long h2 = mixHash(h1);
        this.targetEllipseY = ty + ((hashToFloat(h2) - 0.5f) * 0.06f);
        long h3 = mixHash(h2);
        this.targetOrbitY = oy + ((hashToFloat(h3) - 0.5f) * 0.04f);
        long h4 = mixHash(h3);
        this.targetOrbitAngle = ox + ((hashToFloat(h4) - 0.5f) * 0.04f);
        this.targetSize = (hashToFloat(mixHash(h4)) * 0.14f) + 0.88f;
    }

    public void impulse(float dx, float dy, float power, float strength) {
        this.velX += dx * power;
        this.velY += dy * power;
        this.sizeVelocity += strength * 2.0f;
    }

    public void updateOrbitTargets(float dt, boolean instant) {
        float ease = instant ? 1.0f : 1.0f - ((float) Math.exp((-dt) / 0.35f));
        this.currentOrbitPhase += (float) Math.atan2(Math.sin(this.targetOrbitPhase - this.currentOrbitPhase), Math.cos(this.targetOrbitPhase - this.currentOrbitPhase)) * ease;
        float ex = this.ellipseX;
        this.ellipseX = ex + ((this.targetEllipseX - ex) * ease);
        float ox = this.orbitX;
        this.orbitX = ox + ((this.targetEllipseY - ox) * ease);
        float angle = this.orbitAngle;
        this.orbitAngle = angle + ((this.targetOrbitAngle - angle) * ease);
        float oy = this.orbitY;
        this.orbitY = oy + ((this.targetOrbitY - oy) * ease);
        float size = this.baseSize;
        this.baseSize = size + ((this.targetSize - size) * ease);
    }
}
