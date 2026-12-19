package com.oreminedimension;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * OreMine Dimension - adds the Beacon Vector item and the Mars / Moon dimensions.
 */
@Mod(OreMineDimension.MODID)
public class OreMineDimension {
    public static final String MODID = "oremine_dimension";
    public static final Logger LOGGER = LogUtils.getLogger();

    public OreMineDimension(IEventBus modEventBus, ModContainer modContainer) {
        ModComponents.COMPONENTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModDimensions.CHUNK_GENERATORS.register(modEventBus);
        modEventBus.addListener(OreMineDimension::registerPayloads);
        modEventBus.addListener(OreMineDimension::addCreativeTabItems);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ModPayloads.PLANET_SELECT, ModPayloads.PlanetSelectPayload.STREAM_CODEC,
                ModPayloads::handlePlanetSelect);
        registrar.playToServer(ModPayloads.LEAVE_PLANET, ModPayloads.LeavePlanetPayload.STREAM_CODEC,
                ModPayloads::handleLeavePlanet);
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.BEACON_VECTOR);
        }
    }
}
