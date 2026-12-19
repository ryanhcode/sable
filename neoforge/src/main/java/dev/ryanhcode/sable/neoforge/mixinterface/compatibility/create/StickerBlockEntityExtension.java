package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create;


import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

public interface StickerBlockEntityExtension {

    boolean sable$hasConstraint();

    void sable$removeConstraint();

    void sable$tickConstraint();

    CompoundTag sable$saveToContraption(HolderLookup.Provider registries);
}
