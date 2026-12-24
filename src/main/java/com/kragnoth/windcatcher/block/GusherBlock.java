package com.kragnoth.windcatcher.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Oil thrown up out of the ground. The jet carries whoever steps in, and what falls back only drips. */
public class GusherBlock extends Block {
    private final boolean rising;

    public GusherBlock(Properties properties, boolean rising) {
        super(properties);
        this.rising = rising;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new GusherBlock(p, rising));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        Vec3 v = entity.getDeltaMovement();
        if (rising) entity.setDeltaMovement(v.x, Math.min(0.9, v.y + 0.12), v.z);
        // The spray is thick enough to come down in one piece.
        else entity.setDeltaMovement(v.x, Math.max(-0.35, v.y), v.z);
        entity.resetFallDistance();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + random.nextDouble(), y = pos.getY() + random.nextDouble(), z = pos.getZ() + random.nextDouble();
        if (rising) level.addParticle(ParticleTypes.SQUID_INK, x, y, z, (random.nextDouble() - 0.5) * 0.1, 0.35, (random.nextDouble() - 0.5) * 0.1);
        else if (random.nextInt(3) == 0) level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.BLACK_CONCRETE_POWDER.defaultBlockState()), x, y, z, 0, 0, 0);
    }
}
