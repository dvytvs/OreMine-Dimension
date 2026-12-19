package com.oreminedimension;

import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.Vec3;

import com.oreminedimension.world.CraterChunkGenerator;
import com.oreminedimension.world.CraterTerrain;

/**
 * Server side logic of the expedition: launching to Mars / Moon, the 25 minute timer, the warnings,
 * the forced evacuation and the cooldown (3 minutes after a short trip, 10 minutes after a long one).
 */
public final class ExpeditionManager {
    /** 25 minutes of real time. */
    public static final int EXPEDITION_TICKS = 25 * 60 * 20;
    /** Trips of 5 minutes or less only cost a short cooldown. */
    public static final int SHORT_TRIP_TICKS = 5 * 60 * 20;
    public static final int SHORT_COOLDOWN_TICKS = 3 * 60 * 20;
    public static final int LONG_COOLDOWN_TICKS = 10 * 60 * 20;
    /** Warning thresholds (time left, not time elapsed). */
    private static final int WARN_5_MIN_TICKS = 5 * 60 * 20;
    private static final int WARN_3_MIN_TICKS = 3 * 60 * 20;

    /** The new landing spot is shifted by 15000..30000 blocks from the previous one. */
    private static final double MIN_SHIFT = 15000.0;
    private static final double MAX_SHIFT = 30000.0;
    private static final int INITIAL_RADIUS = 6000;

    private static final String K_COOLDOWN = "oremine.cooldown";
    private static final String K_START_AT = "oremine.start_at";
    private static final String K_RETURN_AT = "oremine.return_at";
    private static final String K_HOME_DIM = "oremine.home_dim";
    private static final String K_HOME_X = "oremine.home_x";
    private static final String K_HOME_Y = "oremine.home_y";
    private static final String K_HOME_Z = "oremine.home_z";
    private static final String K_PLANET_DIM = "oremine.planet_dim";
    private static final String K_WARNED_5 = "oremine.warned5";
    private static final String K_WARNED_3 = "oremine.warned3";
    private static final String K_LAST = "oremine.last_";

    private static final Identifier GRAVITY_MOD = Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "planet_gravity");
    private static final Identifier SAFE_FALL_MOD = Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "planet_safe_fall");
    private static final Identifier FALL_DAMAGE_MOD = Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "planet_fall_damage");
    private static final Identifier JUMP_MOD = Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "planet_jump");

    private ExpeditionManager() {
    }

    /** The NBT tag that NeoForge attaches to every entity and stores with the player. */
    private static CompoundTag persistentData(ServerPlayer player) {
        return player.getPersistentData();
    }
    // ------------------------------------------------------------------------------------------------
    // Launching
    // ------------------------------------------------------------------------------------------------

    public static void startExpedition(ServerPlayer player, String planetId) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        CompoundTag data = persistentData(player);
        ServerLevel homeLevel = player.level();
        long now = homeLevel.getGameTime();

        ResourceKey<Level> targetKey = switch (planetId) {
            case "mars" -> ModDimensions.MARS;
            case "moon" -> ModDimensions.MOON;
            default -> null;
        };
        if (targetKey == null) {
            return;
        }

        // The beacon has to be in one of the player's hands and must still be red (unbound).
        ItemStack beacon = findBeaconInHands(player);
        if (beacon == null || BeaconVectorItem.isBound(beacon)) {
            return;
        }

        if (ModDimensions.isPlanet(homeLevel.dimension()) || data.getLongOr(K_RETURN_AT, 0L) > 0L) {
            player.sendSystemMessage(Component.translatable("message.oremine_dimension.already_on_planet")
                    .withStyle(ChatFormatting.RED));
            return;
        }

        long cooldownEnd = data.getLongOr(K_COOLDOWN, 0L);
        if (cooldownEnd > now) {
            player.sendSystemMessage(Component.translatable("message.oremine_dimension.on_cooldown",
                            formatDuration(cooldownEnd - now)).withStyle(ChatFormatting.RED));
            homeLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.8F);
            return;
        }

        ServerLevel planetLevel = server.getLevel(targetKey);
        if (planetLevel == null) {
            OreMineDimension.LOGGER.warn("Dimension {} is not present on this server", targetKey.identifier());
            return;
        }

        // --- Pick the new landing spot -----------------------------------------------------------
        RandomSource random = player.getRandom();
        double lastX = data.getDoubleOr(K_LAST + planetId + "_x", Double.NaN);
        double lastZ = data.getDoubleOr(K_LAST + planetId + "_z", 0.0);
        double landingX;
        double landingZ;
        if (Double.isNaN(lastX)) {
            // First flight to this planet: somewhere close to the origin.
            landingX = random.nextInt(INITIAL_RADIUS * 2) - INITIAL_RADIUS;
            landingZ = random.nextInt(INITIAL_RADIUS * 2) - INITIAL_RADIUS;
        } else {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double shift = MIN_SHIFT + random.nextDouble() * (MAX_SHIFT - MIN_SHIFT);
            landingX = lastX + Math.cos(angle) * shift;
            landingZ = lastZ + Math.sin(angle) * shift;
        }
        int blockX = Mth.floor(landingX);
        int blockZ = Mth.floor(landingZ);

        // Make sure the chunk exists before we touch it.
        planetLevel.getChunk(blockX >> 4, blockZ >> 4);

        ChunkGenerator generator = planetLevel.getChunkSource().getGenerator();
        int groundY;
        int lavaLevel;
        BlockState platformBlock = Blocks.NETHERRACK.defaultBlockState();
        if (generator instanceof CraterChunkGenerator craterGenerator) {
            groundY = craterGenerator.terrain().surfaceHeight(blockX, blockZ);
            lavaLevel = craterGenerator.terrain().settings().lavaLevel();
            if (!craterGenerator.terrain().settings().strata().isEmpty()) {
                platformBlock = craterGenerator.terrain().settings().strata().get(0);
            }
        } else {
            groundY = planetLevel.getHeight(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ) - 1;
            lavaLevel = CraterTerrain.MIN_Y;
        }
        int platformY = Math.max(groundY, lavaLevel) + 1;
        platformY = Math.clamp(platformY, CraterTerrain.MIN_Y + 2, CraterTerrain.MAX_Y - 3);

        // Small safe landing platform (3x3).
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                planetLevel.setBlock(new BlockPos(blockX + dx, platformY - 1, blockZ + dz), platformBlock, 3);
                planetLevel.setBlock(new BlockPos(blockX + dx, platformY, blockZ + dz), Blocks.AIR.defaultBlockState(), 3);
                planetLevel.setBlock(new BlockPos(blockX + dx, platformY + 1, blockZ + dz), Blocks.AIR.defaultBlockState(), 3);
                planetLevel.setBlock(new BlockPos(blockX + dx, platformY + 2, blockZ + dz), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        // --- Remember everything -----------------------------------------------------------------
        data.putLong(K_START_AT, now);
        data.putLong(K_RETURN_AT, now + EXPEDITION_TICKS);
        data.putString(K_HOME_DIM, homeLevel.dimension().identifier().toString());
        data.putDouble(K_HOME_X, player.getX());
        data.putDouble(K_HOME_Y, player.getY());
        data.putDouble(K_HOME_Z, player.getZ());
        data.putString(K_PLANET_DIM, targetKey.identifier().toString());
        data.putBoolean(K_WARNED_5, false);
        data.putBoolean(K_WARNED_3, false);
        data.putDouble(K_LAST + planetId + "_x", blockX);
        data.putDouble(K_LAST + planetId + "_z", blockZ);

        // --- Teleport ------------------------------------------------------------------------------
        player.teleportTo(planetLevel, blockX + 0.5, platformY, blockZ + 0.5, Set.of(), player.getYRot(), 0.0F, false);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();

        // The red lantern in the inventory becomes the blue (bound) one.
        updateBeaconItems(player, true);
        updatePhysics(player);

        Component planetName = planetName(planetId);
        player.sendSystemMessage(Component.translatable("message.oremine_dimension.arrived", planetName)
                .withStyle(ChatFormatting.GOLD));
        sendTitle(player, Component.translatable("message.oremine_dimension.arrived", planetName)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        planetLevel.playSound(null, blockX + 0.5, platformY, blockZ + 0.5,
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    // ------------------------------------------------------------------------------------------------
    // Leaving the planet
    // ------------------------------------------------------------------------------------------------

    /** Called when the player presses "Yes"/"No" in the "leave the planet" GUI. */
    public static void leavePlanet(ServerPlayer player, boolean leave) {
        if (!leave) {
            return;
        }
        endExpedition(player, false);
    }

    /** Ends the expedition, turns the lantern red again and puts the player back where he left. */
    public static void endExpedition(ServerPlayer player, boolean forced) {
        CompoundTag data = persistentData(player);
        if (data.getLongOr(K_RETURN_AT, 0L) <= 0L) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }

        long now = player.level().getGameTime();
        long startedAt = data.getLongOr(K_START_AT, now);
        long elapsed = Math.max(0L, now - startedAt);
        long cooldown = elapsed <= SHORT_TRIP_TICKS ? SHORT_COOLDOWN_TICKS : LONG_COOLDOWN_TICKS;

        String homeDimStr = data.getStringOr(K_HOME_DIM, "");
        double homeX = data.getDoubleOr(K_HOME_X, 0.0);
        double homeY = data.getDoubleOr(K_HOME_Y, 64.0);
        double homeZ = data.getDoubleOr(K_HOME_Z, 0.0);

        // Reset the expedition state and start the cooldown.
        data.putLong(K_START_AT, 0L);
        data.putLong(K_RETURN_AT, 0L);
        data.putString(K_PLANET_DIM, "");
        data.putString(K_HOME_DIM, "");
        data.putBoolean(K_WARNED_5, false);
        data.putBoolean(K_WARNED_3, false);
        data.putLong(K_COOLDOWN, now + cooldown);

        // The blue lantern becomes red again.
        updateBeaconItems(player, false);

        // Teleport back to the exact place where the expedition was started.
        ServerLevel homeLevel = homeDimStr.isEmpty() ? null
                : server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(homeDimStr)));
        if (homeLevel != null) {
            player.teleportTo(homeLevel, homeX, homeY, homeZ, Set.of(), player.getYRot(), player.getXRot(), false);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
        }

        updatePhysics(player);

        if (forced) {
            Component message = Component.translatable("message.oremine_dimension.evacuated").withStyle(ChatFormatting.RED);
            sendTitle(player, message);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.7F);
        } else {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        player.sendSystemMessage(Component.translatable("message.oremine_dimension.left_planet",
                formatDuration(cooldown)).withStyle(ChatFormatting.GOLD));
    }
    // ------------------------------------------------------------------------------------------------
    // Per tick logic
    // ------------------------------------------------------------------------------------------------

    public static void tick(ServerPlayer player) {
        updatePhysics(player);
        tickExpedition(player);
    }

    private static void tickExpedition(ServerPlayer player) {
        CompoundTag data = persistentData(player);
        long returnAt = data.getLongOr(K_RETURN_AT, 0L);
        if (returnAt <= 0L) {
            return;
        }

        String planetDimStr = data.getStringOr(K_PLANET_DIM, "");
        ResourceKey<Level> planetKey = planetDimStr.isEmpty() ? null
                : ResourceKey.create(Registries.DIMENSION, Identifier.parse(planetDimStr));
        if (planetKey == null || !player.level().dimension().equals(planetKey)) {
            // The player is no longer on the planet (died / was teleported away): clean everything up.
            endExpedition(player, false);
            return;
        }

        long remaining = returnAt - player.level().getGameTime();
        if (remaining <= 0L) {
            endExpedition(player, true);
            return;
        }

        if (player.tickCount % 10 == 0) {
            player.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable(
                    "message.oremine_dimension.actionbar", planetNameFromKey(planetKey), formatDuration(remaining))
                    .withStyle(ChatFormatting.YELLOW)));
        }
        if (remaining <= WARN_5_MIN_TICKS && !data.getBooleanOr(K_WARNED_5, false)) {
            data.putBoolean(K_WARNED_5, true);
            warn(player, "message.oremine_dimension.warn5");
        }
        if (remaining <= WARN_3_MIN_TICKS && !data.getBooleanOr(K_WARNED_3, false)) {
            data.putBoolean(K_WARNED_3, true);
            warn(player, "message.oremine_dimension.warn3");
        }
    }

    private static void warn(ServerPlayer player, String translationKey) {
        Component message = Component.translatable(translationKey).withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        player.sendSystemMessage(message);
        sendTitle(player, message);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5F, 0.7F);
    }

    private static void sendTitle(ServerPlayer player, Component text) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
        player.connection.send(new ClientboundSetTitleTextPacket(text));
    }

    // ------------------------------------------------------------------------------------------------
    // The Beacon Vector item
    // ------------------------------------------------------------------------------------------------

    /** @return the Beacon Vector stack in the player's hands, or {@code null}. */
    private static ItemStack findBeaconInHands(ServerPlayer player) {
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(ModItems.BEACON_VECTOR.get())) {
            return mainHand;
        }
        ItemStack offHand = player.getOffhandItem();
        if (offHand.is(ModItems.BEACON_VECTOR.get())) {
            return offHand;
        }
        return null;
    }

    /** Switches every Beacon Vector in the inventory between the red and the blue (bound) look. */
    private static void updateBeaconItems(ServerPlayer player, boolean bound) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.is(ModItems.BEACON_VECTOR.get())) {
                continue;
            }
            if (bound) {
                BeaconVectorItem.bind(stack);
            } else {
                BeaconVectorItem.unbind(stack);
            }
        }
        // Push the changed stacks to the client so the sprite switches immediately.
        player.inventoryMenu.broadcastChanges();
    }
    // ------------------------------------------------------------------------------------------------
    // Planet physics (weak gravity, soft landings)
    // ------------------------------------------------------------------------------------------------

    /** Adds / removes the attribute modifiers that create the low gravity of Mars and the Moon. */
    public static void updatePhysics(ServerPlayer player) {
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity == null) {
            return;
        }
        ResourceKey<Level> dimension = player.level().dimension();
        boolean mars = ModDimensions.MARS.equals(dimension);
        boolean moon = ModDimensions.MOON.equals(dimension);
        AttributeModifier existing = gravity.getModifier(GRAVITY_MOD);

        if (!mars && !moon) {
            if (existing != null) {
                removeModifier(player, Attributes.GRAVITY, GRAVITY_MOD);
                removeModifier(player, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_MOD);
                removeModifier(player, Attributes.FALL_DAMAGE_MULTIPLIER, FALL_DAMAGE_MOD);
                removeModifier(player, Attributes.JUMP_STRENGTH, JUMP_MOD);
            }
            return;
        }

        double gravityAmount = mars ? -0.55 : -0.72;
        if (existing != null && Math.abs(existing.amount() - gravityAmount) < 1.0E-6) {
            return;
        }

        double safeFall = mars ? 12.0 : 20.0;
        double fallDamage = mars ? -0.6 : -0.8;
        double jump = mars ? 0.05 : 0.12;

        setModifier(player, Attributes.GRAVITY, GRAVITY_MOD, gravityAmount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        setModifier(player, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_MOD, safeFall, AttributeModifier.Operation.ADD_VALUE);
        setModifier(player, Attributes.FALL_DAMAGE_MULTIPLIER, FALL_DAMAGE_MOD, fallDamage, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        setModifier(player, Attributes.JUMP_STRENGTH, JUMP_MOD, jump, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void setModifier(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount,
                                    AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static void removeModifier(ServerPlayer player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------------------

    /** Formats ticks as MM:SS. */
    public static String formatDuration(long ticks) {
        long totalSeconds = Math.max(0L, ticks / 20L);
        return String.format("%02d:%02d", totalSeconds / 60L, totalSeconds % 60L);
    }

    private static Component planetName(String planetId) {
        return Component.translatable("dimension.oremine_dimension." + planetId);
    }

    private static Component planetNameFromKey(ResourceKey<Level> key) {
        return ModDimensions.MARS.equals(key)
                ? Component.translatable("dimension.oremine_dimension.mars")
                : Component.translatable("dimension.oremine_dimension.moon");
    }
}
