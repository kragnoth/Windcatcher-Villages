package com.kragnoth.windcatcher.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Shipping container steel. Remembers on which sides the same container goes on, so its frame runs only along the outer edges. */
public class ContainerBlock extends Block {
    final String colour;

    public ContainerBlock(Properties properties, String colour) {
        super(properties);
        this.colour = colour;
        BlockState state = stateDefinition.any();
        for (Direction d : Direction.values()) state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), false);
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new ContainerBlock(p, colour));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction d : Direction.values()) builder.add(PipeBlock.PROPERTY_BY_DIRECTION.get(d));
    }

    /** With its frame fitted to what is on each side. */
    public static BlockState joined(BlockState state, java.util.function.Function<Direction, BlockState> beside) {
        if (!(state.getBlock() instanceof ContainerBlock steel)) return state;
        for (Direction d : Direction.values()) {
            BlockState next = beside.apply(d);
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), next != null && steel.goesOn(next));
        }
        return state;
    }

    private boolean goesOn(BlockState neighbour) {
        return neighbour.getBlock() instanceof ContainerBlock other && other.colour.equals(colour);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockState state = defaultBlockState();
        for (Direction d : Direction.values()) state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), goesOn(level.getBlockState(context.getClickedPos().relative(d))));
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), goesOn(neighbour));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction d : Direction.Plane.HORIZONTAL) turned = turned.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(rotation.rotate(d)), state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d)));
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction d : Direction.Plane.HORIZONTAL) turned = turned.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(mirror.mirror(d)), state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d)));
        return turned;
    }

    /** The end of the box: a shut door leaf with its locking rods on the front. */
    public static class Doors extends ContainerBlock {
        private static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

        public Doors(Properties properties, String colour) {
            super(properties, colour);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return simpleCodec(p -> new Doors(p, colour));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return super.getStateForPlacement(context).setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return super.rotate(state, rotation).setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return super.mirror(state, mirror).setValue(FACING, mirror.mirror(state.getValue(FACING)));
        }
    }
}
