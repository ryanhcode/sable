package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematicannon;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity.CasingType;
import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import com.simibubi.create.content.schematics.cannon.LaunchedItem.ForBelt;
import com.simibubi.create.content.schematics.cannon.LaunchedItem.ForBlockState;
import com.simibubi.create.content.schematics.cannon.LaunchedItem.ForEntity;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics.LaunchedItemExtension;
import foundry.veil.api.util.FastNoiseLite.Vector3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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

    private static void transformLaunchedItemOutOfSubLevel(
        Level level,
        BlockPos start,
        LaunchedItem launched
    ) {
        Vector3dc startVector = new Vector3d(
            start.getX(),
            start.getY(),
            start.getZ()
        );
        Vector3dc targetVector = new Vector3d(
            launched.target.getX(),
            launched.target.getY(),
            launched.target.getZ()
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

        ((LaunchedItemExtension) (Object) launched).sable$setLevel(level);

        int ticksForDistance = LaunchedItemInvoker.invokeTicksForDistance(
            BlockPos.containing(globalStart.x, globalStart.y, globalStart.z),
            BlockPos.containing(globalTarget.x, globalStart.y, globalStart.z)
        );

        launched.totalTicks = ticksForDistance;
        launched.ticksRemaining = ticksForDistance;
    }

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

        transformLaunchedItemOutOfSubLevel(level, start, instance);

        return instance;
    }

    @Redirect(
        method = "launchBelt",
        at = @At(
            value = "NEW",
            target = "com/simibubi/create/content/schematics/cannon/LaunchedItem$ForBelt"
        )
    )
    private ForBelt createLaunchedBelt(
        BlockPos start,
        BlockPos target,
        ItemStack stack,
        BlockState state,
        CasingType[] casings
    ) {
        ForBelt instance = new ForBelt(start, target, stack, state, casings);

        Level level = ((BlockEntity) (Object) this).getLevel();

        transformLaunchedItemOutOfSubLevel(level, start, instance);

        return instance;
    }

    @Redirect(
        method = "launchEntity",
        at = @At(
            value = "NEW",
            target = "com/simibubi/create/content/schematics/cannon/LaunchedItem$ForEntity"
        )
    )
    private ForEntity createLaunchedEntity(
        BlockPos start,
        BlockPos target,
        ItemStack stack,
        Entity entity
    ) {
        ForEntity instance = new ForEntity(start, target, stack, entity);

        Level level = ((BlockEntity) (Object) this).getLevel();

        transformLaunchedItemOutOfSubLevel(level, start, instance);

        return instance;
    }
}
