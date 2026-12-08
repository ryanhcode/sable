package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematicannon;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.simibubi.create.content.schematics.SchematicPrinter;
import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.simibubi.create.content.schematics.cannon.SchematicannonRenderer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.neoforge.mixin.compatibility.create.behaviour_compatibility.BlockEntityBehaviourMixin;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics.LaunchedItemExtension;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics.SchematicPrinterExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.checkerframework.checker.units.qual.m;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SchematicannonRenderer.class)
public class SchematicannonRendererMixin {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Redirect(
        method = "renderLaunchedBlocks",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private static Vec3 rendererAtCenterOf(
        Vec3i toCopy,
        @Local SchematicannonBlockEntity blockEntity
    ) {
        Vec3 newPos = Vec3.atLowerCornerWithOffset(
            BlockPos.containing(
                Sable.HELPER.projectOutOfSubLevel(
                    blockEntity.getLevel(),
                    new Vec3(toCopy.getX(), toCopy.getY(), toCopy.getZ())
                )
            ),
            0.5,
            0.5,
            0.5
        );

        // LOGGER.info("[Cannon Renderer Mixin] Position: " + newPos.x() + " " + newPos.y() + " " + newPos.z());

        return newPos;
    }

    @Inject(
        method = "renderLaunchedBlocks",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
            shift = At.Shift.AFTER
        )
    )
    private static void onPushPose(
        SchematicannonBlockEntity blockEntity,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        int packedOverlay,
        CallbackInfo ci,
        @Local PoseStack ms
    ) {
        SubLevel subLevel = Sable.HELPER.getContaining(
            blockEntity.getLevel(),
            blockEntity.getBlockPos()
        );

        if (subLevel != null) {
            Quaternionf inverseRotation = new Quaternionf(
                subLevel.logicalPose().orientation()
            ).invert();

            ms.rotateAround(inverseRotation, 0, 0, 0);
        }
    }

    /*
    @Redirect(
        method = "getCannonAngles",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/schematics/SchematicPrinter;getCurrentTarget()Lnet/minecraft/core/BlockPos;"
        )
    )
    private static BlockPos onGetCurrentTarget(
        SchematicPrinter printer,
        @Local SchematicannonBlockEntity blockEntity
    ) {
        if (!printer.isLoaded() || printer.isErrored()) {
            return null;
        }
        BlockPos target = (
            (SchematicPrinterExtension) printer
        ).sable$getSchematicAnchor();

        BlockPos newTarget = BlockPos.containing(
            Sable.HELPER.projectOutOfSubLevel(
                blockEntity.getLevel(),
                new Vec3(target.getX(), target.getY(), target.getZ())
            )
        );

        return newTarget;
    }
    */

    @Overwrite
    public static double[] getCannonAngles(
        SchematicannonBlockEntity blockEntity,
        BlockPos pos,
        float partialTicks
    ) {
        double yaw;
        double pitch;

        BlockPos target = blockEntity.printer.getCurrentTarget();

        BlockPos projectedPos = BlockPos.containing(
            Sable.HELPER.projectOutOfSubLevel(
                blockEntity.getLevel(),
                new Vec3(pos.getX(), pos.getY(), pos.getZ())
            )
        );

        if (target != null) {
            BlockPos projectedTarget = BlockPos.containing(
                Sable.HELPER.projectOutOfSubLevel(
                    blockEntity.getLevel(),
                    new Vec3(target.getX(), target.getY(), target.getZ())
                )
            );

            // Calculate Angle of Cannon
            Vec3 diff = Vec3.atLowerCornerOf(projectedTarget.subtract(projectedPos));
            if (blockEntity.previousTarget != null) {
                BlockPos previousTarget = BlockPos.containing(
                    Sable.HELPER.projectOutOfSubLevel(
                        blockEntity.getLevel(),
                        new Vec3(
                            blockEntity.previousTarget.getX(),
                            blockEntity.previousTarget.getY(),
                            blockEntity.previousTarget.getZ()
                        )
                    )
                );

                LOGGER.info(
                    "Target: {} | Projected Target: {}",
                    target,
                    projectedTarget
                );

                diff = Vec3.atLowerCornerOf(previousTarget)
                    .add(
                        Vec3.atLowerCornerOf(
                            projectedTarget.subtract(previousTarget)
                        ).scale(partialTicks)
                    )
                    .subtract(Vec3.atLowerCornerOf(projectedPos));
            }

            double diffX = diff.x();
            double diffZ = diff.z();
            yaw = Mth.atan2(diffX, diffZ);
            yaw = (yaw / Math.PI) * 180;

            float distance = Mth.sqrt((float) (diffX * diffX + diffZ * diffZ));
            double yOffset = 0 + distance * 2f;
            pitch = Mth.atan2(distance, diff.y() * 3 + yOffset);
            pitch = (pitch / Math.PI) * 180 + 10;
        } else {
            yaw = blockEntity.defaultYaw;
            pitch = 40;
        }

        return new double[] { yaw, pitch };
    }
}
