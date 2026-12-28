package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;

public interface SchematicPrinterExtension {
    SchematicLevel sable$getSchematicLevel();
    BlockPos sable$getSchematicAnchor();
}
