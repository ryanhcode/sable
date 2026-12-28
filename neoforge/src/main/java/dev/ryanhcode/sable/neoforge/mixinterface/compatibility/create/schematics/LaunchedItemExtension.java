package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics;

import net.minecraft.world.level.Level;

public interface LaunchedItemExtension {
    Level sable$getLevel();
    void sable$setLevel(Level level);
}
