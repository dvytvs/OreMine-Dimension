package com.oreminedimension;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Network payloads of the mod. Only server-bound packets are needed: the beacon screens are opened
 * by the client itself, the server validates everything when a button is pressed.
 */
public final class ModPayloads {
    public static final CustomPacketPayload.Type<PlanetSelectPayload> PLANET_SELECT = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "planet_select"));
    public static final CustomPacketPayload.Type<LeavePlanetPayload> LEAVE_PLANET = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "leave_planet"));

    private ModPayloads() {
    }

    /** Sent when the player chooses Mars or Moon in the "select planet" GUI. */
    public record PlanetSelectPayload(String planet) implements CustomPacketPayload {
        public static final StreamCodec<RegistryFriendlyByteBuf, PlanetSelectPayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PlanetSelectPayload::planet,
                        PlanetSelectPayload::new);

        @Override
        public CustomPacketPayload.Type<PlanetSelectPayload> type() {
            return PLANET_SELECT;
        }
    }

    /** Sent when the player presses "Yes"/"No" on the "leave the planet" GUI. */
    public record LeavePlanetPayload(boolean leave) implements CustomPacketPayload {
        public static final StreamCodec<RegistryFriendlyByteBuf, LeavePlanetPayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, LeavePlanetPayload::leave,
                        LeavePlanetPayload::new);

        @Override
        public CustomPacketPayload.Type<LeavePlanetPayload> type() {
            return LEAVE_PLANET;
        }
    }

    public static void handlePlanetSelect(PlanetSelectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ExpeditionManager.startExpedition(player, payload.planet());
            }
        });
    }

    public static void handleLeavePlanet(LeavePlanetPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ExpeditionManager.leavePlanet(player, payload.leave());
            }
        });
    }
}
