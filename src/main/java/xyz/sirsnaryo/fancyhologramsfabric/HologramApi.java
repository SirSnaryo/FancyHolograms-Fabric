package xyz.sirsnaryo.fancyhologramsfabric;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.BlockDisplayAccessor;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.ItemDisplayAccessor;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.TextDisplayAccessor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Public helpers for other Fabric mods that want to create or manage holograms. */
public final class HologramApi {
    private static final String TAG_PREFIX = "fh_";

    private HologramApi() {}

    public static Display.TextDisplay createText(ServerLevel level, String name, double x, double y, double z, Component text) {
        Display.TextDisplay display = HologramApi.<Display.TextDisplay>entityType("text_display").create(level, EntitySpawnReason.COMMAND);
        if (display == null) return null;
        ((TextDisplayAccessor) display).fancyHolograms$setText(text);
        ((TextDisplayAccessor) display).fancyHolograms$setFlags(Display.TextDisplay.FLAG_SHADOW);
        prepare(display, name, x, y, z);
        level.addFreshEntity(display);
        HologramActions.createHitbox(level, name, x, y, z);
        return display;
    }

    public static Display.ItemDisplay createItem(ServerLevel level, String name, double x, double y, double z, ItemStack item) {
        Display.ItemDisplay display = HologramApi.<Display.ItemDisplay>entityType("item_display").create(level, EntitySpawnReason.COMMAND);
        if (display == null) return null;
        ((ItemDisplayAccessor) display).fancyHolograms$setItemStack(item.copy());
        prepare(display, name, x, y, z);
        level.addFreshEntity(display);
        return display;
    }

    public static Display.BlockDisplay createBlock(ServerLevel level, String name, double x, double y, double z, BlockState block) {
        Display.BlockDisplay display = HologramApi.<Display.BlockDisplay>entityType("block_display").create(level, EntitySpawnReason.COMMAND);
        if (display == null) return null;
        ((BlockDisplayAccessor) display).fancyHolograms$setBlockState(block);
        prepare(display, name, x, y, z);
        level.addFreshEntity(display);
        return display;
    }

    public static List<Entity> find(ServerLevel level, String name) {
        String tag = tag(name);
        List<Entity> matches = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity.entityTags().contains(tag)) matches.add(entity);
        }
        return List.copyOf(matches);
    }

    public static boolean remove(ServerLevel level, String name) {
        List<Entity> matches = find(level, name);
        matches.forEach(Entity::discard);
        return !matches.isEmpty();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> EntityType<T> entityType(String path) {
        return (EntityType<T>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(path));
    }

    private static void prepare(Entity entity, String name, double x, double y, double z) {
        entity.setPos(x, y, z);
        entity.setNoGravity(true);
        entity.addTag(tag(name));
    }

    private static String tag(String name) {
        return TAG_PREFIX + name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
    }
}
