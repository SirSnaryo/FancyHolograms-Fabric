package xyz.sirsnaryo.fancyhologramsfabric;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class HologramBackups {
    private static final String TAG_PREFIX = "fh_";
    private static final String FILE_VERSION = "fancyholograms-fabric-v1";

    private HologramBackups() {}

    public static int create(ServerLevel level, String rawName, java.util.function.Consumer<String> result) {
        String name = safeName(rawName);
        if (name.isBlank()) {
            result.accept("Backup name must contain letters or numbers.");
            return 0;
        }
        CompoundTag root = new CompoundTag();
        root.putString("format", FILE_VERSION);
        root.putString("dimension", level.dimension().identifier().toString());
        ListTag entities = new ListTag();
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity.entityTags().stream().noneMatch(tag -> tag.startsWith(TAG_PREFIX))) continue;
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            entity.saveWithoutId(output);
            CompoundTag data = output.buildResult();
            data.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
            entities.add(entities.size(), data);
            count++;
        }
        root.put("entities", entities);
        Path path = backupPath(level.getServer(), level, name);
        int savedCount = count;
        MinecraftServer server = level.getServer();
        CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(path.getParent());
                NbtIo.writeCompressed(root, path);
                server.execute(() -> result.accept("Saved " + savedCount + " hologram entities to backup '" + name + "'."));
            } catch (Exception exception) {
                server.execute(() -> result.accept("Backup failed: " + exception.getMessage()));
            }
        });
        return count;
    }

    public static int copy(ServerLevel level, String sourceName, String destinationName) {
        String oldTag = safeTag(sourceName);
        String newTag = safeTag(destinationName);
        List<Entity> originals = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) if (entity.entityTags().contains(oldTag)) originals.add(entity);
        int copied = 0;
        for (Entity original : originals) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            original.saveWithoutId(output);
            CompoundTag data = output.buildResult();
            data.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(original.getType()).toString());
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(BuiltInRegistries.ENTITY_TYPE.getKey(original.getType()));
            var input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data);
            Entity clone = EntityType.create(type, input, level, EntitySpawnReason.LOAD).orElse(null);
            if (clone == null) continue;
            clone.setUUID(UUID.randomUUID());
            clone.removeTag(oldTag);
            clone.addTag(newTag);
            if (level.addFreshEntity(clone)) copied++;
        }
        return copied;
    }

    public static int restore(ServerLevel level, String rawName, java.util.function.Consumer<String> result) {
        String name = safeName(rawName);
        if (name.isBlank()) {
            result.accept("Backup name must contain letters or numbers.");
            return 0;
        }
        Path path = backupPath(level.getServer(), level, name);
        CompletableFuture.supplyAsync(() -> {
            try {
                return NbtIo.readCompressed(path, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            } catch (Exception exception) {
                return null;
            }
        }).thenAccept(root -> level.getServer().execute(() -> {
            if (root == null || !root.getStringOr("format", "").equals(FILE_VERSION)) {
                result.accept("Could not read that backup.");
                return;
            }
            List<Entity> previous = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity.entityTags().stream().anyMatch(tag -> tag.startsWith(TAG_PREFIX))) previous.add(entity);
            }
            previous.forEach(Entity::discard);
            ListTag entities = root.getList("entities").filter(ListTag.class::isInstance).map(ListTag.class::cast).orElse(new ListTag());
            int restored = 0;
            for (int i = 0; i < entities.size(); i++) {
                CompoundTag data = entities.getCompoundOrEmpty(i);
                String id = data.getStringOr("id", "");
                if (id.isEmpty()) continue;
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
                var input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data);
                Entity entity = EntityType.create(type, input, level, EntitySpawnReason.LOAD).orElse(null);
                if (entity != null && level.addFreshEntity(entity)) restored++;
            }
            result.accept("Restored " + restored + " hologram entities from backup '" + name + "'.");
        }));
        return 1;
    }

    private static Path backupPath(MinecraftServer server, ServerLevel level, String name) {
        String dimension = level.dimension().identifier().toString().replace(':', '_').replace('/', '_');
        return server.getWorldPath(LevelResource.ROOT).resolve("FancyHolograms").resolve("backups")
                .resolve(dimension).resolve(name + ".nbt").normalize();
    }

    private static String safeName(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
    }

    private static String safeTag(String name) {
        return "fh_" + safeName(name);
    }
}
