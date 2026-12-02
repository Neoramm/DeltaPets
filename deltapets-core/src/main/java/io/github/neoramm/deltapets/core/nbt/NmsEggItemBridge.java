package io.github.neoramm.deltapets.core.nbt;

import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.Consumer;

final class NmsEggItemBridge {

    private NmsEggItemBridge() {
    }

    static ItemStack writeToBukkitItem(
            final ItemStack bukkitItem,
            final SerializedPetData data,
            final @Nullable SerializerRegistry activeSerializers
    ) {
        final ItemStack target = bukkitItem instanceof CraftItemStack
                ? bukkitItem
                : CraftItemStack.asCraftCopy(bukkitItem);
        final var nmsStack = CraftItemStack.unwrap(target);
        if (nmsStack.isEmpty()) throw new IllegalArgumentException("Cannot encode pet egg onto an empty ItemStack");
        final Consumer<CompoundTag> writer = tag -> PetEggCodec.writeToTag(tag, data, activeSerializers);
        CustomData.update(DataComponents.CUSTOM_DATA, nmsStack, writer);
        return target;
    }

    static @Nullable SerializedPetData readFromBukkitItem(
            final ItemStack bukkitItem,
            final @Nullable Set<String> activeModules
    ) {
        final var nmsStack = CraftItemStack.unwrap(bukkitItem);
        if (nmsStack.isEmpty()) return null;
        final CustomData customData = nmsStack.get(DataComponents.CUSTOM_DATA);
        if (customData == null || customData.isEmpty()) return null;
        return PetEggCodec.decodeFromCustomData(customData, activeModules);
    }
}
