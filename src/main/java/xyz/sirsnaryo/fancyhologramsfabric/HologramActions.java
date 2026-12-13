package xyz.sirsnaryo.fancyhologramsfabric;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.phys.Vec3;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.InteractionAccessor;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

public final class HologramActions {
    private static final String NAME_TAG_PREFIX = "fh_";
    private static final String HITBOX_TAG = "fh_interaction";
    private static final String DATA_PREFIX = "fhclick:v1:";
    private static final Gson GSON = new Gson();

    private HologramActions() {}

    public static Interaction createHitbox(ServerLevel level, String hologramName, double x, double y, double z) {
        Interaction hitbox = entityType().create(level, EntitySpawnReason.COMMAND);
        if (hitbox == null) return null;
        ((InteractionAccessor) hitbox).fancyHolograms$setWidth(3.0F);
        ((InteractionAccessor) hitbox).fancyHolograms$setHeight(2.0F);
        hitbox.setPos(x, y + 0.8, z);
        hitbox.setNoGravity(true);
        hitbox.addTag(tag(hologramName));
        hitbox.addTag(HITBOX_TAG);
        writeActions(hitbox, new JsonObject());
        level.addFreshEntity(hitbox);
        return hitbox;
    }

    public static void setAction(ServerLevel level, String hologramName, String side, String action, String value) {
        Interaction hitbox = findHitbox(level, hologramName);
        if (hitbox == null) {
            Entity hologram = HologramApi.find(level, hologramName).stream()
                    .filter(Display.TextDisplay.class::isInstance).findFirst().orElse(null);
            if (hologram == null) return;
            hitbox = createHitbox(level, hologramName, hologram.getX(), hologram.getY(), hologram.getZ());
        }
        JsonObject actions = readActions(hitbox);
        if (action.equalsIgnoreCase("none")) actions.remove(side.toLowerCase(Locale.ROOT));
        else {
            JsonObject entry = new JsonObject();
            entry.addProperty("type", action.toLowerCase(Locale.ROOT));
            entry.addProperty("value", value);
            actions.add(side.toLowerCase(Locale.ROOT), entry);
        }
        writeActions(hitbox, actions);
    }

    public static void handle(Interaction hitbox, ServerPlayer player, boolean leftClick) {
        String hologramName = hitbox.entityTags().stream()
                .filter(tag -> tag.startsWith(NAME_TAG_PREFIX) && !tag.equals(HITBOX_TAG))
                .map(tag -> tag.substring(NAME_TAG_PREFIX.length())).findFirst().orElse(null);
        if (hologramName == null) return;
        String side = leftClick ? "left" : "right";
        JsonObject action = readActions(hitbox).getAsJsonObject(side);
        if (action == null) {
            Display.TextDisplay display = HologramApi.find((ServerLevel) hitbox.level(), hologramName).stream()
                    .filter(Display.TextDisplay.class::isInstance).map(Display.TextDisplay.class::cast).findFirst().orElse(null);
            if (display == null) return;
            if (leftClick) HologramPages.previous(display); else HologramPages.next(display);
            return;
        }
        String type = action.has("type") ? action.get("type").getAsString() : "none";
        String value = action.has("value") ? action.get("value").getAsString() : "";
        net.minecraft.server.MinecraftServer server = ((ServerLevel) player.level()).getServer();
        switch (type) {
            case "message" -> player.sendSystemMessage(HologramCommands.parseFormatted(value.replace("{player}", player.getName().getString())));
            case "playercommand" -> server.getCommands().performPrefixedCommand(
                    player.createCommandSourceStack(), value.replace("{player}", player.getName().getString()));
            case "consolecommand" -> server.getCommands().performPrefixedCommand(
                    server.createCommandSourceStack(), value.replace("{player}", player.getName().getString()));
            case "nextpage" -> HologramApi.find((ServerLevel) hitbox.level(), hologramName).stream()
                    .filter(Display.TextDisplay.class::isInstance).map(Display.TextDisplay.class::cast).findFirst().ifPresent(HologramPages::next);
            case "previouspage" -> HologramApi.find((ServerLevel) hitbox.level(), hologramName).stream()
                    .filter(Display.TextDisplay.class::isInstance).map(Display.TextDisplay.class::cast).findFirst().ifPresent(HologramPages::previous);
            default -> { }
        }
    }

    private static Interaction findHitbox(ServerLevel level, String name) {
        String nameTag = tag(name);
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Interaction interaction && interaction.entityTags().contains(nameTag)
                    && interaction.entityTags().contains(HITBOX_TAG)) return interaction;
        }
        return null;
    }

    private static JsonObject readActions(Interaction interaction) {
        Component customName = interaction.getCustomName();
        if (customName == null) return new JsonObject();
        String stored = customName.getString();
        if (!stored.startsWith(DATA_PREFIX)) return new JsonObject();
        try {
            String json = new String(Base64.getDecoder().decode(stored.substring(DATA_PREFIX.length())), StandardCharsets.UTF_8);
            JsonObject result = GSON.fromJson(json, JsonObject.class);
            return result == null ? new JsonObject() : result;
        } catch (IllegalArgumentException | JsonParseException exception) {
            return new JsonObject();
        }
    }

    private static void writeActions(Interaction interaction, JsonObject actions) {
        String json = GSON.toJson(actions);
        String encoded = DATA_PREFIX + Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        interaction.setCustomName(Component.literal(encoded));
        interaction.setCustomNameVisible(false);
    }

    private static String tag(String name) {
        return NAME_TAG_PREFIX + name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
    }

    @SuppressWarnings("unchecked")
    private static EntityType<Interaction> entityType() {
        return (EntityType<Interaction>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("interaction"));
    }
}
