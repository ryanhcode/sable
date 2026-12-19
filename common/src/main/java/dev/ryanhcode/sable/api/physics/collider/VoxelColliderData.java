package dev.ryanhcode.sable.api.physics.collider;

import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3dc;

public interface VoxelColliderData {
    /**
     * Adds a collision box to the block physics data entry.
     * Coordinates are expected to be within a single voxel space of the block, 0-1.
     *
     * @param min the minimum corner of the box
     * @param max the maximum corner of the box
     */
    void addBox(Vector3dc min, Vector3dc max);

    /**
     * Sets a callback and velocity condition for the voxel collider
     *
     * @param callback a callback called after the physics tick is complete with all of the collected contacts
     * @param hasVelocityCondition if the callback should only be called if a velocity threshold is met
     * @param velocityThreshold the velocity threshold that has to be met
     * @param removeContacts if the contacts that meet the velocity condition should be removed
     */
    void setContactEvents(@NotNull BlockSubLevelCollisionCallback callback, boolean hasVelocityCondition, double velocityThreshold, boolean removeContacts);

    /**
     * Clears all collision boxes
     */
    void clearBoxes();
}
