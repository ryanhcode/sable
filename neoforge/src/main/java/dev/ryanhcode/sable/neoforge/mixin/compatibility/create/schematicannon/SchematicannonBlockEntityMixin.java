package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematicannon;

import com.simibubi.create.content.schematics.cannon.LaunchedItem.ForBlockState;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics.LaunchedItemExtension;
import foundry.veil.api.util.FastNoiseLite.Vector3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SchematicannonBlockEntity.class)
public abstract class SchematicannonBlockEntityMixin {

    // private static final Logger LOGGER = LogUtils.getLogger();

    @Redirect(
        method = "initializePrinter",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"
        )
    )
    private boolean closerThan(
        BlockPos anchor,
        Vec3i blockPos,
        double distance
    ) {
        Vector3dc anchorVector = new Vector3d(
            anchor.getX(),
            anchor.getY(),
            anchor.getZ()
        );
        Vector3dc blockVector = new Vector3d(
            blockPos.getX(),
            blockPos.getY(),
            blockPos.getZ()
        );

        double otherDistance = Sable.HELPER.distanceSquaredWithSubLevels(
            ((BlockEntity) (Object) this).getLevel(),
            anchorVector,
            blockVector
        );

        return otherDistance < Mth.square(distance);
    }

    @Redirect(
        method = "launchBlock",
        at = @At(
            value = "NEW",
            target = "com/simibubi/create/content/schematics/cannon/LaunchedItem$ForBlockState"
        )
    )
    private ForBlockState createLaunchedBlockState(
        BlockPos start,
        BlockPos target,
        ItemStack stack,
        BlockState state,
        CompoundTag data
    ) {
        ForBlockState instance = new ForBlockState(
            start,
            target,
            stack,
            state,
            data
        );

        Level level = ((BlockEntity) (Object) this).getLevel();

        Vector3dc startVector = new Vector3d(
            start.getX(),
            start.getY(),
            start.getZ()
        );
        Vector3dc targetVector = new Vector3d(
            target.getX(),
            target.getY(),
            target.getZ()
        );

        Vector3d globalStart = Sable.HELPER.projectOutOfSubLevel(
            level,
            startVector,
            new Vector3d()
        );
        Vector3d globalTarget = Sable.HELPER.projectOutOfSubLevel(
            level,
            targetVector,
            new Vector3d()
        );

        ((LaunchedItemExtension) (Object) instance).sable$setLevel(level);

        int ticksForDistance = LaunchedItemInvoker.invokeTicksForDistance(
            BlockPos.containing(globalStart.x, globalStart.y, globalStart.z),
            BlockPos.containing(globalTarget.x, globalStart.y, globalStart.z)
        );

        instance.totalTicks = ticksForDistance;
        instance.ticksRemaining = ticksForDistance;

        // LOGGER.info("[Schematicannon Block Entity Mixin] ForBlockState factory works!");

        return instance;
    }
}
