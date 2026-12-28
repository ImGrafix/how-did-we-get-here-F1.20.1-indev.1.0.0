package com.ancient;
import net.minecraft.block.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class TotemHeadBlock extends HorizontalFacingBlock {
    public TotemHeadBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (world.isClient) return;
        for (Direction side : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            BlockPos chest = pos.down();
            BlockPos[] body = {chest, chest.down(), chest.offset(side), chest.offset(side.getOpposite())};
            boolean ok = true;
            for (BlockPos b : body) ok &= world.getBlockState(b).isOf(Blocks.COBBLESTONE);
            if (!ok) continue;
            world.breakBlock(pos, false);
            for (BlockPos b : body) world.breakBlock(b, false);
            AncientGolemEntity golem = ModContent.GOLEM.create(world);
            if (golem == null) return;
            BlockPos feet = pos.down(2);
            golem.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY() + 0.05, feet.getZ() + 0.5, 0, 0);
            golem.setPersistent();
            world.spawnEntity(golem);
            return;
        }
    }
}
