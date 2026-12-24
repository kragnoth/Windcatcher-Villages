package com.kragnoth.windcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Household clutter that stands on, hangs on or hangs from something. {@code facing} is its front, away from any wall that holds it. */
public class DecorBlock extends HorizontalDirectionalBlock {
    public enum Mount { FLOOR, WALL, CEILING, FREE }

    public final Mount mount;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    private final MapCodec<DecorBlock> codec;

    /** The box is given for a block that faces north. */
    public DecorBlock(Properties properties, Mount mount, double x0, double y0, double z0, double x1, double y1, double z1) {
        super(properties);
        this.mount = mount;
        this.codec = simpleCodec(p -> new DecorBlock(p, mount, x0, y0, z0, x1, y1, z1));
        shapes.put(Direction.NORTH, Block.box(x0, y0, z0, x1, y1, z1));
        shapes.put(Direction.SOUTH, Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0));
        shapes.put(Direction.EAST, Block.box(16 - z1, y0, x0, 16 - z0, y1, x1));
        shapes.put(Direction.WEST, Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends DecorBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    /** From this block toward whatever holds it, or null when it needs nothing. */
    public Direction holder(BlockState state) {
        return switch (mount) {
            case FLOOR -> Direction.DOWN;
            case WALL -> state.getValue(FACING).getOpposite();
            case CEILING -> Direction.UP;
            case FREE -> null;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction to = holder(state);
        if (to == null) return true;
        BlockPos at = pos.relative(to);
        return mount == Mount.WALL ? level.getBlockState(at).isFaceSturdy(level, at, to.getOpposite()) : canSupportCenter(level, at, to.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return side == holder(state) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        Direction facing = mount == Mount.WALL && side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }
}
