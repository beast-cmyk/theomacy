package com.theomachy.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What Olympus floats on. You go through it, but slowly. */
public class CloudBlock extends HalfTransparentBlock {
    public CloudBlock(Properties p) {
        super(p);
    }

    @Override
    public void entityInside(BlockState s, Level level, BlockPos p, Entity e) {
        if (e.getDeltaMovement().y < -0.5) {
            e.setDeltaMovement(e.getDeltaMovement().multiply(0.98, 0.93, 0.98));
        }
        e.resetFallDistance();
    }

    @Override
    public float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) {
        return 1;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) {
        return true;
    }

    @Override
    public boolean skipRendering(BlockState s, BlockState by, Direction d) {
        return by.is(this) || super.skipRendering(s, by, d);
    }
}
