package com.wildwood.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Collections;
import java.util.List;

/**
 * A thin tree branch (6x6 pixels, not a full block). It connects to neighbouring branches and logs,
 * counts as a log for leaf decay, and drops sticks when harvested.
 */
public class BranchBlock extends Block {
    private static final BooleanProperty[] PROPS = {
            BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH,
            BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN};
    private static final Direction[] DIRS = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN};
    private static final VoxelShape NODE = Block.box(5.0D, 5.0D, 5.0D, 11.0D, 11.0D, 11.0D);
    private static final VoxelShape[] ARMS = {
            Block.box(5.0D, 5.0D, 0.0D, 11.0D, 11.0D, 5.0D),
            Block.box(11.0D, 5.0D, 5.0D, 16.0D, 11.0D, 11.0D),
            Block.box(5.0D, 5.0D, 11.0D, 11.0D, 11.0D, 16.0D),
            Block.box(0.0D, 5.0D, 5.0D, 5.0D, 11.0D, 11.0D),
            Block.box(5.0D, 11.0D, 5.0D, 11.0D, 16.0D, 11.0D),
            Block.box(5.0D, 0.0D, 5.0D, 11.0D, 5.0D, 11.0D)};

    public BranchBlock(Properties properties) {
        super(properties);
        BlockState s = this.stateDefinition.any();
        for (BooleanProperty p : PROPS) {
            s = s.setValue(p, false);
        }
        this.registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PROPS);
    }

    private static boolean connectsTo(BlockState s) {
        return s.getBlock() instanceof BranchBlock || s.is(BlockTags.LOGS);
    }

    /** The state with its six connection flags set from the blocks around it. */
    public BlockState connectedState(BlockGetter level, BlockPos pos, BlockState state) {
        for (int i = 0; i < 6; i++) {
            state = state.setValue(PROPS[i], connectsTo(level.getBlockState(pos.relative(DIRS[i]))));
        }
        return state;
    }

    private static boolean anyConnection(BlockState state) {
        for (BooleanProperty p : PROPS) {
            if (state.getValue(p)) return true;
        }
        return false;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = NODE;
        for (int i = 0; i < 6; i++) {
            if (state.getValue(PROPS[i])) {
                shape = Shapes.or(shape, ARMS[i]);
            }
        }
        return shape;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.connectedState(context.getLevel(), context.getClickedPos(), this.defaultBlockState());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction d : DIRS) {
            if (connectsTo(level.getBlockState(pos.relative(d)))) return true;
        }
        return false;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        for (int i = 0; i < 6; i++) {
            if (DIRS[i] == direction) {
                state = state.setValue(PROPS[i], connectsTo(neighborState));
            }
        }
        return anyConnection(state) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return Collections.singletonList(new ItemStack(Items.STICK, 2));
    }
}
