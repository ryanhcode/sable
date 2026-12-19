package dev.ryanhcode.sable.physics.callback;

import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public class FragileBlockCallback implements BlockSubLevelCollisionCallback {

    public static final FragileBlockCallback INSTANCE = new FragileBlockCallback();

    protected FragileBlockCallback() {}

    @Override
    public double sable$getVelocityThreshold() {
        return 4.0;
    }

    @Override
    public boolean sable$hasVelocityThreshold() {
        return true;
    }

    @Override
    public boolean sable$shouldRemoveContacts() {
        return true;
    }

    @Override
    public void sable$onCollision(final BlockPos pos, @Nullable final BlockPos otherHitBlockPos, final Vector3d pos1, final double impactVelocity) {
        final double triggerVelocity = this.sable$getVelocityThreshold();

        // ...this shouldn't happen anymore. i hope it doesn't
        if (Math.abs(impactVelocity) < triggerVelocity) {
            return;
        }

        final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.getCurrentlySteppingSystem();
        final ServerLevel level = system.getLevel();

        // Double check that we're actually fragile before breaking (in-case pipeline gave us a slightly off collision position)
        final BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof LeavesBlock && state.getValue(LeavesBlock.PERSISTENT))
            return;

        if (this.shouldTriggerFor(state)) {
            this.onHit(level, pos, state, pos1);
        }
    }

    public boolean shouldTriggerFor(final BlockState state) {
        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.FRAGILE.get());
    }

    public void onHit(final ServerLevel level, final BlockPos pos, final BlockState state, final Vector3d hitPos) {
        level.destroyBlock(pos, true);

        // Melt ice on destruction
        if (state.getBlock() instanceof IceBlock) {
            final BlockState belowState = level.getBlockState(pos.below());

            if (belowState.blocksMotion() || belowState.liquid()) {
                level.setBlockAndUpdate(pos, IceBlock.meltsInto());
            }
        }
    }
}
