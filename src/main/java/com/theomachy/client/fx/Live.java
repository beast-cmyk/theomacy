package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.theomachy.net.FxMsg;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** One effect going on in the world, for as long as it lasts. */
abstract class Live {
    final FxMsg m;
    final ClientLevel level;
    final RandomSource r;
    final Vec3 a, b;
    final float size;
    int age, life;

    Live(FxMsg m, ClientLevel level) {
        this.m = m;
        this.level = level;
        this.r = RandomSource.create(m.seed());
        this.a = m.a();
        this.b = m.b();
        this.size = m.size();
        this.life = Math.max(1, m.life());
    }

    /** Once, when it begins. */
    void start() {
    }

    void tick() {
    }

    /** Light and see-through things. */
    void draw(Pen g, float pt) {
    }

    /** Things with a surface, lit like anything else. The camera is at the origin of poses. */
    void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
    }

    /** How far through it is. */
    float at(float pt) {
        return Math.min(1, (this.age + pt) / this.life);
    }

    double gauss() {
        return this.r.nextGaussian();
    }

    double rnd(double lo, double hi) {
        return lo + this.r.nextDouble() * (hi - lo);
    }

    /** A direction at random. */
    Vec3 dir() {
        return new Vec3(gauss(), gauss(), gauss()).normalize();
    }

    void add(Bit b) {
        FxEngine.add(b);
    }

    Entity who() {
        return this.m.x() == 0 ? null : this.level.getEntity(this.m.x());
    }

    /** The top of the ground near this height, or NaN if there's none. */
    double top(double x, double y, double z) {
        return top(this.level, x, y, z);
    }

    static double top(ClientLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y) + 4, Mth.floor(z));
        boolean free = !solid(level, p);
        for (int i = 0; i < 14; i++) {
            p.setY(p.getY() - 1);
            boolean s = solid(level, p);
            if (s && free) {
                return p.getY() + 1;
            }
            free = !s;
        }
        return Double.NaN;
    }

    static boolean solid(ClientLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !s.isAir() && s.isCollisionShapeFullBlock(level, p);
    }

    BlockState ground(double x, double y, double z) {
        return this.level.getBlockState(BlockPos.containing(x, y - 0.5, z));
    }

    /** The colour of the dust that comes off the ground here. */
    int dust(double x, double y, double z) {
        for (int i = 0; i < 4; i++) {
            BlockPos p = BlockPos.containing(x, y - 0.4 - i, z);
            BlockState s = this.level.getBlockState(p);
            if (!s.isAir()) {
                int c = s.getMapColor(this.level, p).col;
                return Pen.mix(Pen.mix(c, 0xC8BCA8, 0.55f), 0xFFFFFF, 0.12f);
            }
        }
        return 0xC8BCA8;
    }

    /** How light it is there, from 0.12 to 1. */
    float lit(double x, double y, double z) {
        return FxEngine.lit(this.level, x, y, z);
    }

    static float ease(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }
}
