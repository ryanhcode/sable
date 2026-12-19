package dev.ryanhcode.sable.api.physics.callback;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public interface BlockSubLevelCollisionCallback {

    /**
     * Called when a collision occurs between two blocks, from JNI / pipeline implementations
     */
    @ApiStatus.Internal
    @SuppressWarnings("unused")
    default void onCollision(final int x,
                                 final int y,
                                 final int z,
                                 final int otherX,
                                 final int otherY,
                                 final int otherZ,
                                 final double x1,
                                 final double y1,
                                 final double z1,
                                 final double impactVelocity,
                                 final boolean hasOtherBlock) {
        this.sable$onCollision(new BlockPos(x, y, z), hasOtherBlock ? new BlockPos(otherX, otherY, otherZ) : null, new Vector3d(x1, y1, z1), impactVelocity);
    }

    /**
     * Called when a collision occurs between two blocks
     * @param hitBlockPos the block that was hit (the block this callback is on)
     * @param otherHitBlockPos the other block that was hit (if the other body is a sub-level)
     * @param impactPosition the impact position, in the plot of the sub-level that was hit (or in global coordinates if a sub-level does not contain the block)
     * @param impactVelocity the velocity of the impact along the normal
     */
    void sable$onCollision(BlockPos hitBlockPos, @Nullable BlockPos otherHitBlockPos, Vector3d impactPosition, double impactVelocity);

    /**
     * @return if the callback should only be evaluated above a certain impact velocity
     */
    boolean sable$hasVelocityThreshold();

    /**
     * @return the minimum impact velocity, if {@link sable$hasVelocityThreshold} is true
     */
    double sable$getVelocityThreshold();

    /**
     * @return if the contact should be removed, given that the velocity threshold is met if {@link sable$hasVelocityThreshold} is true.
     */
    boolean sable$shouldRemoveContacts();

}
