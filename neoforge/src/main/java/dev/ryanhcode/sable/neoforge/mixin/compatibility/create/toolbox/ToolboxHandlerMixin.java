package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.toolbox;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.equipment.toolbox.ToolboxBlockEntity;
import com.simibubi.create.content.equipment.toolbox.ToolboxHandler;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Fixes the range check in Create's {@link ToolboxHandler} handling to account for sub-levels.
 */
@Mixin(ToolboxHandler.class)
public abstract class ToolboxHandlerMixin {
    @Unique
    private static final ThreadLocal<Level> SABLE$LEVEL = new ThreadLocal<>();

    @WrapOperation(method = "withinRange", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/equipment/toolbox/ToolboxHandler;distance(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;)D"))
    private static double sable$captureLevelWithinRange(final Vec3 location, final BlockPos p, final Operation<Double> original, final Player player) {
        SABLE$LEVEL.set(player.level());
        final double result = original.call(location, p);
        SABLE$LEVEL.remove();
        return result;
    }
    
    @WrapMethod(method = "getNearest")
    private static List<ToolboxBlockEntity> sable$captureLevelGetNearest(final LevelAccessor world, final Player player, final int maxAmount, final Operation<List<ToolboxBlockEntity>> original) {
        SABLE$LEVEL.set(player.level());
        final List<ToolboxBlockEntity> result = original.call(world, player, maxAmount);
        SABLE$LEVEL.remove();
        return result;
    }

    @WrapOperation(method = "distance", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(DDD)D"))
    private static double sable$distanceWithSubLevels(final Vec3 instance, final double x, final double y, final double z, final Operation<Double> original) {
        final Level level = SABLE$LEVEL.get();
        if (level != null) {
            return Sable.HELPER.distanceSquaredWithSubLevels(level, instance, x, y, z);
        } else {
            return original.call(instance, x, y, z);
        }
    }
}
