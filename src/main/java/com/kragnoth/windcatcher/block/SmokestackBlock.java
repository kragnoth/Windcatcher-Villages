package com.kragnoth.windcatcher.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Chimney segment that stacks. The open top smokes while something burns under the stack; ruins hold some that never went out. */
public class SmokestackBlock extends Block {
    /** Another segment goes on above, so no rim here. */
    public static final BooleanProperty UP = BlockStateProperties.UP;
    /** Smokes without a fire. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final int TALLEST = 24;
    private static final VoxelShape COLUMN = box(2, 0, 2, 14, 16, 14), RIM = box(1, 0, 1, 15, 16, 15);

    public SmokestackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(UP, false).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(SmokestackBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(UP, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(UP) ? COLUMN : RIM;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(UP, context.getLevel().getBlockState(context.getClickedPos().above()).getBlock() instanceof SmokestackBlock);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return side == Direction.UP ? state.setValue(UP, neighbour.getBlock() instanceof SmokestackBlock) : state;
    }

    private static boolean burning(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(LIT)) return true;
        BlockPos.MutableBlockPos p = pos.mutable();
        for (int i = 0; i < TALLEST; i++) {
            BlockState below = level.getBlockState(p.move(Direction.DOWN));
            if (!(below.getBlock() instanceof SmokestackBlock)) {
                return below.getLightEmission() > 0 && (below.is(net.minecraft.tags.BlockTags.FIRE) || below.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)
                    || below.hasProperty(LIT) && below.getValue(LIT) && !below.is(net.minecraft.tags.BlockTags.CANDLES));
            }
        }
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(UP) || random.nextInt(3) == 0 || level.getBlockState(pos.above()).canOcclude() || !burning(state, level, pos)) return;
        level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 1.1,
            pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.07, 0);
        level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0, 0.05, 0);
    }
}
