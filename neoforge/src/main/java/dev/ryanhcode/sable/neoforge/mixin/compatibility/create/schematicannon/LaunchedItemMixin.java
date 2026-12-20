package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematicannon;

import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics.LaunchedItemExtension;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LaunchedItem.class)
public abstract class LaunchedItemMixin implements LaunchedItemExtension {

    @Unique
    public Level level;

    @Unique
    public Level sable$getLevel() {
        return this.level;
    }

    @Unique
    public void sable$setLevel(Level level) {
        this.level = level;
    }
}
