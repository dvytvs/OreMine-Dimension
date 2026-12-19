package com.oreminedimension;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * All items of the mod. The Beacon Vector is a pure item - it is never placed in the world.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OreMineDimension.MODID);

    public static final DeferredItem<BeaconVectorItem> BEACON_VECTOR = ITEMS.registerItem(
            "beacon_vector",
            BeaconVectorItem::new,
            properties -> properties.stacksTo(1).rarity(Rarity.RARE).fireResistant()
    );

    private ModItems() {
    }
}
