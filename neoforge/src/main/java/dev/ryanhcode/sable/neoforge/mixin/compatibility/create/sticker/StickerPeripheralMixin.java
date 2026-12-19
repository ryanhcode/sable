package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.sticker;

import com.simibubi.create.compat.computercraft.implementation.peripherals.StickerPeripheral;
import com.simibubi.create.compat.computercraft.implementation.peripherals.SyncedPeripheral;
import com.simibubi.create.content.contraptions.chassis.StickerBlockEntity;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.StickerBlockEntityExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StickerPeripheral.class)
public abstract class StickerPeripheralMixin extends SyncedPeripheral<StickerBlockEntity> {
    public StickerPeripheralMixin(final StickerBlockEntity blockEntity) {
        super(blockEntity);
    }

    @Inject(method = "isAttachedToBlock", at = @At("RETURN"), cancellable = true)
    private void sable$subLevelAttachment(final CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && this.blockEntity instanceof final StickerBlockEntityExtension extension && extension.sable$hasConstraint()) {
            cir.setReturnValue(true);
        }
    }
}
