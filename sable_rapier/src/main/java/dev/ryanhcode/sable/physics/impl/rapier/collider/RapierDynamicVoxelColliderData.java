package dev.ryanhcode.sable.physics.impl.rapier.collider;

import dev.ryanhcode.sable.api.physics.collider.DynamicVoxelColliderData;
import dev.ryanhcode.sable.physics.impl.rapier.Rapier3D;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Vector3dc;

@ApiStatus.Internal
public record RapierDynamicVoxelColliderData(long sceneHandle, int x, int y,
                                             int z) implements DynamicVoxelColliderData {

    @Override
    public void addBox(final Vector3dc min, final Vector3dc max) {
        Rapier3D.addDynamicColliderBox(this.sceneHandle, this.x, this.y, this.z, min.x(), min.y(), min.z(), max.x(), max.y(), max.z());
    }

    @Override
    public void clearBoxes() {
        Rapier3D.clearDynamicColliderBoxes(this.sceneHandle, this.x, this.y, this.z);
    }


    @Override
    public void addMovingSurface(final Vector3dc normal, final double distance, final Vector3dc motion) {
        Rapier3D.addDynamicColliderMovingSurface(this.sceneHandle, this.x, this.y, this.z, normal.x(), normal.y(), normal.z(), distance, motion.x(), motion.y(), motion.z());
    }

    @Override
    public void clearMovingSurfaces() {
        Rapier3D.clearDynamicColliderMovingSurfaces(this.sceneHandle, this.x, this.y, this.z);
    }

    @Override
    public void clear() {
        Rapier3D.clearDynamicColliderInfo(this.sceneHandle, this.x, this.y, this.z);
    }
}