package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematicannon;

import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LaunchedItem.class)
public interface LaunchedItemInvoker {
    @Invoker("ticksForDistance")
    static int invokeTicksForDistance(BlockPos start, BlockPos target) {
        throw new AssertionError();
    }
}
