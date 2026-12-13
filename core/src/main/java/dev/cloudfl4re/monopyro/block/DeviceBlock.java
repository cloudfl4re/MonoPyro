package dev.cloudfl4re.monopyro.block;

import com.mojang.serialization.MapCodec;
import dev.cloudfl4re.monopyro.api.DeviceKind;
import dev.cloudfl4re.monopyro.server.Stages;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DeviceBlock extends BaseEntityBlock {
    private static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final VoxelShape shape;
    private final DeviceKind kind;
    private final MapCodec<DeviceBlock> codec;

    public DeviceBlock(DeviceKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        shape = box(1, 0, 1, 15, kind.blockHeight, 15);
        codec = simpleCodec(props -> new DeviceBlock(kind, props));
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected MapCodec<DeviceBlock> codec() {
        return codec;
    }

    public DeviceKind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos source, boolean moved) {
        if (!(level instanceof ServerLevel server)) return;
        boolean now = server.hasNeighborSignal(pos);
        if (state.getValue(POWERED) == now) return;
        server.setBlock(pos, state.setValue(POWERED, now), Block.UPDATE_CLIENTS);
        if (now && server.getBlockEntity(pos) instanceof DeviceEntity device) {
            Stages.of(server).cues().queue(device, device.settings());
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel server
                && server.getBlockEntity(pos) instanceof DeviceEntity device) {
            Stages.of(server).removed(device);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public DeviceEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeviceEntity(pos, state);
    }
}
