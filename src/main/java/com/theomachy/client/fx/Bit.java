package com.theomachy.client.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** One small thing in the air: a spark, a puff, a petal, a tongue of flame. */
final class Bit {
    /** Where each kind of picture is on the sheet, and how many there are of it. */
    enum Look {
        FIRE(0, 0, 128, 128, 8, 64), SMOKE(1024, 0, 128, 128, 8, 64), PLAIN(0, 2048, 128, 128, 8, 64), FLAME(0, 1024, 96, 144, 8, 40), SOUL(768, 1024, 96, 144, 8, 40), TONGUE(1024, 2048, 96, 144, 8, 40), CELL(1536, 1024, 64, 64, 8, 16);

        final int x, y, w, h, cols, n;

        Look(int x, int y, int w, int h, int cols, int n) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.cols = cols;
            this.n = n;
        }
    }

    static final int SPARK = 0, EMBER = 1, DROP = 2, SPLASH = 3, PETAL = 4, WINE = 5, DOVE = 6, PEACOCK = 7, LEAF = 8, AUTUMN = 9, VINE = 10, SNOW = 11, SOUL = 12, GLINT = 13, CRUMB = 14, WISP = 15;

    final Look look;
    int cell, age, life, colour = 0xFFFFFF, to = -1;
    double x, y, z, ox, oy, oz;
    float vx, vy, vz, size = 0.2f, grow, roll, oroll, spin, fall, drag = 0.96f, alpha = 1, fadeIn = 0.1f, fadeOut = 0.4f, glow, flutter, dim = 1;
    boolean stretch, hits, stuck;

    Bit(Look look, double x, double y, double z, int life) {
        this.look = look;
        this.x = this.ox = x;
        this.y = this.oy = y;
        this.z = this.oz = z;
        this.life = Math.max(2, life);
    }

    /** What each small picture is like in the air. */
    static Bit cell(int cell, double x, double y, double z, int life, int tint) {
        Bit b = new Bit(Look.CELL, x, y, z, life);
        b.cell = cell;
        b.colour = tint;
        switch (cell) {
            case SPARK, GLINT -> {
                b.size = 0.13f;
                b.glow = 1.4f;
                b.drag = 0.93f;
                b.fall = cell == SPARK ? 0.012f : -0.002f;
            }
            case EMBER -> {
                b.size = 0.09f;
                b.glow = 1;
                b.fall = 0.022f;
                b.drag = 0.975f;
                b.hits = true;
            }
            case DROP, SPLASH -> {
                b.size = cell == DROP ? 0.11f : 0.3f;
                b.fall = 0.05f;
                b.drag = 0.985f;
                b.alpha = 0.85f;
            }
            case PETAL, WINE, DOVE, PEACOCK, LEAF, AUTUMN, VINE -> {
                b.size = cell == DOVE || cell == PEACOCK ? 0.26f : 0.15f;
                b.fall = 0.006f;
                b.drag = 0.93f;
                b.flutter = 0.02f;
                b.fadeIn = 0.02f;
                b.fadeOut = 0.2f;
                b.hits = true;
            }
            case SNOW -> {
                b.size = 0.12f;
                b.fall = 0.004f;
                b.drag = 0.95f;
                b.flutter = 0.008f;
            }
            case SOUL -> {
                b.size = 0.34f;
                b.fall = -0.004f;
                b.drag = 0.95f;
                b.flutter = 0.014f;
                b.glow = 0.5f;
                b.alpha = 0.85f;
            }
            case CRUMB -> {
                b.size = 0.1f;
                b.fall = 0.045f;
                b.drag = 0.985f;
                b.hits = true;
                b.fadeIn = 0;
                b.fadeOut = 0.1f;
            }
            default -> {
                b.size = 0.3f;
                b.fall = -0.003f;
                b.alpha = 0.6f;
            }
        }
        return b;
    }

    Bit go(double vx, double vy, double vz) {
        this.vx = (float) vx;
        this.vy = (float) vy;
        this.vz = (float) vz;
        return this;
    }

    Bit big(double size, double grow) {
        this.size = (float) size;
        this.grow = (float) grow;
        return this;
    }

    Bit turn(double roll, double spin) {
        this.roll = this.oroll = (float) roll;
        this.spin = (float) spin;
        return this;
    }

    Bit air(double fall, double drag) {
        this.fall = (float) fall;
        this.drag = (float) drag;
        return this;
    }

    Bit paint(int colour, double alpha) {
        this.colour = colour;
        this.alpha = (float) alpha;
        return this;
    }

    boolean tick(Level level) {
        this.ox = this.x;
        this.oy = this.y;
        this.oz = this.z;
        this.oroll = this.roll;
        if (++this.age >= this.life) {
            return false;
        }
        if (this.stuck) {
            return true;
        }
        if (this.flutter > 0) {
            double t = this.age * 0.21 + this.life * 7;
            this.vx += (float) (Math.sin(t) * this.flutter);
            this.vz += (float) (Math.cos(t * 0.83) * this.flutter);
        }
        this.vy -= this.fall;
        this.vx *= this.drag;
        this.vy *= this.drag;
        this.vz *= this.drag;
        this.roll += this.spin;
        if (this.hits && this.vy < 0) {
            BlockPos p = BlockPos.containing(this.x, this.y + this.vy - 0.02, this.z);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                if (this.vy < -0.16f && this.look == Look.CELL && (this.cell == EMBER || this.cell == CRUMB)) {
                    this.vy *= -0.35f;
                    this.vx *= 0.6f;
                    this.vz *= 0.6f;
                } else {
                    this.y = p.getY() + 1.02;
                    this.stuck = true;
                    this.spin = 0;
                    return true;
                }
            }
        }
        this.x += this.vx;
        this.y += this.vy;
        this.z += this.vz;
        this.size += this.grow;
        this.grow *= 0.93f;
        return true;
    }

    void draw(Pen g, float pt) {
        float t = (this.age + pt) / this.life;
        if (t >= 1) {
            return;
        }
        double px = Mth.lerp(pt, this.ox, this.x), py = Mth.lerp(pt, this.oy, this.y), pz = Mth.lerp(pt, this.oz, this.z);
        float a = this.alpha * (t < this.fadeIn ? t / this.fadeIn : t > 1 - this.fadeOut ? (1 - t) / this.fadeOut : 1), s = this.size + this.grow * pt;
        int f = switch (this.look) {
            case FIRE, SMOKE, PLAIN -> Math.min(63, (int) (t * 64));
            case CELL -> this.cell;
            default -> Math.floorMod(this.cell + this.age, this.look.n);
        };
        if (this.look == Look.CELL && this.cell == SPLASH) {
            s *= 0.5f + t;
        }
        int c = this.to >= 0 ? Pen.mix(this.colour, this.to, t) : this.colour;
        if (this.dim < 1) {
            c = Pen.dim(c, this.dim);
        }
        Look l = this.look;
        float u0 = (l.x + f % l.cols * l.w + 0.5f) / 2048f, v0 = (l.y + f / l.cols * l.h + 0.5f) / 3072f, u1 = u0 + (l.w - 1) / 2048f, v1 = v0 + (l.h - 1) / 3072f;
        if (l.h > l.w) {
            // a flame stands on its foot
            float h = s * 1.5f;
            double sx = g.lx * s, sz = g.lz * s;
            int k = Pen.argb(c, a);
            g.quad(Pen.Tex.SPRITES, px + sx, py + h * 1.7, pz + sz, u0, v0, k, px + sx, py - h * 0.3, pz + sz, u0, v1, k, px - sx, py - h * 0.3, pz - sz, u1, v1, k, px - sx, py + h * 1.7, pz - sz, u1, v0, k);
        } else if (this.stretch) {
            float v = Mth.sqrt(this.vx * this.vx + this.vy * this.vy + this.vz * this.vz);
            float k = Math.max(s, v * 1.4f) / Math.max(1.0E-4f, v);
            int q = Pen.argb(c, a);
            g.strip(Pen.Tex.BEAM, px - this.vx * k, py - this.vy * k, pz - this.vz * k, px, py, pz, s * 0.15f, s * 0.6f, 0, 1, Pen.argb(c, 0), q);
        } else {
            if (s > 0.8f) {
                // the big ones come forward a little, so that the ground doesn't slice them flat
                double dx = g.cx - px, dy = g.cy - py, dz = g.cz - pz, d = Math.sqrt(dx * dx + dy * dy + dz * dz), k = d < 0.2 ? 0 : Math.min(s * 0.7, d * 0.45) / d;
                px += dx * k;
                py += dy * k;
                pz += dz * k;
                s *= (float) (1 - k);
            }
            g.sprite(Pen.Tex.SPRITES, px, py, pz, s, Mth.lerp(pt, this.oroll, this.roll), u0, v0, u1, v1, Pen.argb(c, a));
        }
        if (this.glow > 0) {
            g.glow(px, py, pz, s * 2.6f, c, a * 0.45f * this.glow);
        }
    }
}
