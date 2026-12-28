package dev.ryanhcode.sable.api.physics.collider;

import org.joml.Vector3dc;

/**
 * A dynamic collider for a particular block/voxel.
 */
public interface DynamicVoxelColliderData {

    /**
     * Adds a collision box to the block physics data entry.
     * Coordinates are expected to be within a single voxel space of the block, 0-1.
     *
     * @param min the minimum corner of the box
     * @param max the maximum corner of the box
     */
    void addBox(final Vector3dc min, final Vector3dc max);

    /**
     * Clears all collision boxes
     */
    void clearBoxes();

    /**
     * When a collision is detected with a point past the plane defined by the normal and distance, the motion is used as the surface/tangent motion by the physics pipeline.
     * The motion of the first moving surface added to pass is used.
     *
     * @param normal the normal of the plane collision points must be past
     * @param distance the distance relative to the lowest corner of the block with this collider
     * @param motion the local motion the physics pipeline should use as the surface/tangent motion
     */
    void addMovingSurface(final Vector3dc normal, final double distance, final Vector3dc motion);

    /**
     * Clears all moving surfaces
     */
    void clearMovingSurfaces();

    /**
     * Clears all info
     */
    void clear();

}
