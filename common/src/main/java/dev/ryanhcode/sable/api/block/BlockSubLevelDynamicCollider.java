package dev.ryanhcode.sable.api.block;

import dev.ryanhcode.sable.api.physics.collider.DynamicVoxelColliderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An interface for sub-classes of {@link net.minecraft.world.level.block.Block} to implement that indicates they
 * have a dynamic collider. Whenever the block is processed by the physics pipeline, or {@link dev.ryanhcode.sable.api.physics.PhysicsPipeline#updateBlockDynamicCollider(int, int, int, BlockState)}
 * is called, it is expected that {@link sable$buildDynamicCollider} is called to build the new info.
 */
public interface BlockSubLevelDynamicCollider {

    /**
     * Builds the dynamic collider info for a particular block into {@link data}.
     *
     * @param data the data that should be written to
     */
    void sable$buildDynamicCollider(ServerLevel level, int x, int y, int z, BlockState state, DynamicVoxelColliderData data);

}
