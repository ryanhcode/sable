package dev.ryanhcode.sable.mixin.compatibility.computercraft;

import com.llamalad7.mixinextras.sugar.Local;
import dan200.computercraft.api.network.PacketReceiver;
import dan200.computercraft.shared.peripheral.modem.wireless.WirelessNetwork;
import dev.ryanhcode.sable.Sable;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WirelessNetwork.class)
public class WirelessNetworkMixin {

    @Redirect(remap = false, method = "tryTransmit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
    private static double getPosition(final Vec3 a, final Vec3 b, @Local(ordinal = 0, argsOnly = true) final PacketReceiver packetReceiver) {

        var level = packetReceiver.getLevel();

        final Vector3dc globalA = Sable.HELPER.projectOutOfSubLevelLastPose(level, a, new Vector3d());
        final Vector3dc globalB = Sable.HELPER.projectOutOfSubLevelLastPose(level, b, new Vector3d());
        System.out.println("calculated distance: " + globalA.distanceSquared(globalB));
        return globalA.distanceSquared(globalB);

        // return Sable.HELPER.distanceSquaredWithSubLevels(packetReceiver.getLevel(), a, b);
    }

}
