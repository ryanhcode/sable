package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematicannon;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;

import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SchematicannonBlockEntity.class)
public class SchematicannonBlockEntityMixin {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Redirect(
        method = "initializePrinter",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"
        )
    )
    private boolean onCloserThan(
        BlockPos anchor,
        Vec3i blockPos,
        double distance
    ) {
        LOGGER.info("[Init Printer Inject] Works!");

        // Obviously temporary
        return true;
    }
}
