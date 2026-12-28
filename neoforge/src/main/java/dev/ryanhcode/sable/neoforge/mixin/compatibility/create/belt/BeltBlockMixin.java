package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.belt;

import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import dev.ryanhcode.sable.api.block.BlockSubLevelDynamicCollider;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.api.physics.collider.DynamicVoxelColliderData;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BeltBlock.class)
public class BeltBlockMixin implements BlockSubLevelDynamicCollider {

    @Unique
    private static final Vector3d sable$DOWN = new Vector3d(0.0, -1.0, 0.0);

    @Override
    public void sable$buildDynamicCollider(final ServerLevel level, final int x, final int y, final int z, final BlockState state, final DynamicVoxelColliderData dynamicColliderData) {
        final BlockEntity blockEntity = level.getBlockEntity(new BlockPos(x, y, z));

        if (!(blockEntity instanceof final BeltBlockEntity belt)) {
            return;
        }

        final Direction facing = state.getValue(BeltBlock.HORIZONTAL_FACING);
        final BeltSlope slope = state.getValue(BeltBlock.SLOPE);

        if (slope == BeltSlope.SIDEWAYS) {
            return;
        }

        float speed = belt.getBeltMovementSpeed() * 20.0f;
        if (speed == 0.0f) {
            return;
        }

        final Vec3i normal = Direction.get(Direction.AxisDirection.POSITIVE, facing.getAxis()).getNormal();
        if (facing.getAxis() == Direction.Axis.X) {
            speed = -speed;
        }

        final Vector3d motion = new Vector3d(normal.getX() * speed, normal.getY() * speed, normal.getZ() * speed);

        if (slope == BeltSlope.HORIZONTAL) {
            dynamicColliderData.addMovingSurface(OrientedBoundingBox3d.UP, 0.5, motion);
            dynamicColliderData.addMovingSurface(sable$DOWN,  -0.5, motion.negate());
        } else {
            dynamicColliderData.addMovingSurface(JOMLConversion.ZERO, 0.0, motion);
        }
    }
}
