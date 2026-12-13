package xyz.sirsnaryo.fancyhologramsfabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Transformation;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.util.Brightness;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.BlockDisplayAccessor;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.DisplayAccessor;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.ItemDisplayAccessor;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.TextDisplayAccessor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.CompletableFuture;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class HologramCommands {
    private static final String TAG_PREFIX = "fh_";
    private static final byte ALIGNMENT_MASK = Display.TextDisplay.FLAG_ALIGN_LEFT | Display.TextDisplay.FLAG_ALIGN_RIGHT;
    private static final Pattern MINI_TAG = Pattern.compile("<(/?)(red|green|blue|yellow|gold|aqua|cyan|white|black|gray|grey|dark_red|dark_green|dark_blue|dark_aqua|dark_purple|light_purple|dark_gray|dark_grey|bold|italic|underlined|strikethrough|obfuscated|reset|#[0-9a-fA-F]{6})>");

    private HologramCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                CommandBuildContext context,
                                Commands.CommandSelection environment) {
        var editName = argument("name", StringArgumentType.word());
        editName.then(literal("addLine").then(argument("text", StringArgumentType.greedyString())
                .executes(ctx -> addLine(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "text")))));
        editName.then(literal("setLine").then(argument("line", IntegerArgumentType.integer(1))
                .then(argument("text", StringArgumentType.greedyString())
                        .executes(ctx -> setLine(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "line"), StringArgumentType.getString(ctx, "text"))))));
        editName.then(literal("insertBefore").then(argument("line", IntegerArgumentType.integer(1))
                .then(argument("text", StringArgumentType.greedyString())
                        .executes(ctx -> insertLine(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "line"), StringArgumentType.getString(ctx, "text"), false)))));
        editName.then(literal("insertAfter").then(argument("line", IntegerArgumentType.integer(1))
                .then(argument("text", StringArgumentType.greedyString())
                        .executes(ctx -> insertLine(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "line"), StringArgumentType.getString(ctx, "text"), true)))));
        editName.then(literal("removeLine").then(argument("line", IntegerArgumentType.integer(1))
                .executes(ctx -> removeLine(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "line")))));
        editName.then(literal("moveHere").executes(ctx -> moveHere(ctx.getSource(), name(ctx)))
                .then(literal("position").executes(ctx -> moveHere(ctx.getSource(), name(ctx)))));
        editName.then(literal("moveTo").then(argument("x", DoubleArgumentType.doubleArg())
                .then(argument("y", DoubleArgumentType.doubleArg())
                        .then(argument("z", DoubleArgumentType.doubleArg())
                                .executes(ctx -> moveTo(ctx.getSource(), name(ctx), DoubleArgumentType.getDouble(ctx, "x"),
                                        DoubleArgumentType.getDouble(ctx, "y"), DoubleArgumentType.getDouble(ctx, "z")))))));
        editName.then(literal("scale").then(argument("value", DoubleArgumentType.doubleArg(0.01, 10.0))
                .executes(ctx -> scale(ctx.getSource(), name(ctx), (float) DoubleArgumentType.getDouble(ctx, "value")))));
        editName.then(literal("rotate").then(argument("degrees", DoubleArgumentType.doubleArg())
                .executes(ctx -> rotate(ctx.getSource(), name(ctx), (float) DoubleArgumentType.getDouble(ctx, "degrees")))));
        editName.then(literal("rotatepitch").then(argument("degrees", DoubleArgumentType.doubleArg())
                .executes(ctx -> rotatePitch(ctx.getSource(), name(ctx), (float) DoubleArgumentType.getDouble(ctx, "degrees")))));
        editName.then(literal("shadowRadius").then(argument("value", DoubleArgumentType.doubleArg(0.0, 10.0))
                .executes(ctx -> shadowProperty(ctx.getSource(), name(ctx), (float) DoubleArgumentType.getDouble(ctx, "value"), true))));
        editName.then(literal("shadowStrength").then(argument("value", DoubleArgumentType.doubleArg(0.0, 1.0))
                .executes(ctx -> shadowProperty(ctx.getSource(), name(ctx), (float) DoubleArgumentType.getDouble(ctx, "value"), false))));
        editName.then(literal("billboard").then(argument("mode", StringArgumentType.word())
                .suggests((ctx, builder) -> {
                    builder.suggest("fixed"); builder.suggest("center"); builder.suggest("horizontal"); builder.suggest("vertical");
                    return builder.buildFuture();
                })
                .executes(ctx -> billboard(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "mode")))));
        editName.then(literal("textShadow").then(argument("enabled", BoolArgumentType.bool())
                .executes(ctx -> textFlag(ctx.getSource(), name(ctx), Display.TextDisplay.FLAG_SHADOW, BoolArgumentType.getBool(ctx, "enabled"), "text shadow"))));
        editName.then(literal("seeThrough").then(argument("enabled", BoolArgumentType.bool())
                .executes(ctx -> textFlag(ctx.getSource(), name(ctx), Display.TextDisplay.FLAG_SEE_THROUGH, BoolArgumentType.getBool(ctx, "enabled"), "see-through"))));
        editName.then(literal("textAlignment").then(argument("alignment", StringArgumentType.word())
                .suggests((ctx, builder) -> {
                    builder.suggest("center"); builder.suggest("left"); builder.suggest("right");
                    return builder.buildFuture();
                })
                .executes(ctx -> textAlignment(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "alignment")))));
        editName.then(literal("background").then(argument("color", StringArgumentType.word())
                .executes(ctx -> background(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "color")))));
        editName.then(literal("textOpacity").then(argument("opacity", IntegerArgumentType.integer(0, 255))
                .executes(ctx -> textOpacity(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "opacity")))));
        editName.then(literal("visibilityDistance").then(argument("range", DoubleArgumentType.doubleArg(0.1, 10.0))
                .executes(ctx -> visibilityDistance(ctx.getSource(), name(ctx), (float) DoubleArgumentType.getDouble(ctx, "range")))));
        editName.then(literal("brightness").then(argument("block", IntegerArgumentType.integer(0, 15))
                .then(argument("sky", IntegerArgumentType.integer(0, 15))
                        .executes(ctx -> brightness(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "block"), IntegerArgumentType.getInteger(ctx, "sky"))))));
        editName.then(literal("glowing").then(argument("enabled", BoolArgumentType.bool())
                .executes(ctx -> glowing(ctx.getSource(), name(ctx), BoolArgumentType.getBool(ctx, "enabled")))));
        editName.then(literal("glowColor").then(argument("color", StringArgumentType.word())
                .executes(ctx -> glowColor(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "color")))));
        editName.then(literal("fileContent").then(argument("path", StringArgumentType.greedyString())
                .executes(ctx -> fileContent(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "path")))));
        editName.then(literal("page")
                .then(literal("list").executes(ctx -> pageList(ctx.getSource(), name(ctx))))
                .then(literal("add").then(argument("text", StringArgumentType.greedyString())
                        .executes(ctx -> pageAdd(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "text")))))
                .then(literal("remove").then(argument("page", IntegerArgumentType.integer(1))
                        .executes(ctx -> pageRemove(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "page")))))
                .then(literal("set").then(argument("page", IntegerArgumentType.integer(1))
                        .executes(ctx -> pageSet(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "page")))))
                .then(literal("next").executes(ctx -> pageStep(ctx.getSource(), name(ctx), true)))
                .then(literal("previous").executes(ctx -> pageStep(ctx.getSource(), name(ctx), false)))
                .then(literal("auto").then(argument("ticks", IntegerArgumentType.integer(0))
                        .then(argument("mode", StringArgumentType.word())
                                .executes(ctx -> pageAuto(ctx.getSource(), name(ctx), IntegerArgumentType.getInteger(ctx, "ticks"), StringArgumentType.getString(ctx, "mode")))))));
        editName.then(literal("interact").then(argument("side", StringArgumentType.word())
                .then(argument("action", StringArgumentType.word())
                        .executes(ctx -> setInteraction(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "side"), StringArgumentType.getString(ctx, "action"), ""))
                        .then(argument("value", StringArgumentType.greedyString())
                                .executes(ctx -> setInteraction(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "side"), StringArgumentType.getString(ctx, "action"), StringArgumentType.getString(ctx, "value")))))));
        editName.then(literal("linkWithNpc").then(argument("target", StringArgumentType.word())
                .executes(ctx -> linkWithNpc(ctx.getSource(), name(ctx), StringArgumentType.getString(ctx, "target")))));
        editName.then(literal("unlinkWithNpc").executes(ctx -> unlinkWithNpc(ctx.getSource(), name(ctx))));
        editName.then(literal("item").executes(ctx -> setItem(ctx.getSource(), name(ctx))));
        editName.then(literal("block").then(argument("block", BlockStateArgument.block(context))
                .executes(ctx -> setBlock(ctx.getSource(), name(ctx), BlockStateArgument.getBlock(ctx, "block").getState()))));

        dispatcher.register(literal("hologram")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(literal("create").then(argument("type", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            builder.suggest("text"); builder.suggest("item"); builder.suggest("block");
                            return builder.buildFuture();
                        })
                        .then(argument("name", StringArgumentType.word())
                                .executes(ctx -> create(ctx.getSource(), StringArgumentType.getString(ctx, "type"), StringArgumentType.getString(ctx, "name"))))))
                .then(literal("copy").then(argument("source", StringArgumentType.word())
                        .then(argument("newName", StringArgumentType.word())
                                .executes(ctx -> copy(ctx.getSource(), StringArgumentType.getString(ctx, "source"), StringArgumentType.getString(ctx, "newName"))))))
                .then(literal("info").then(argument("name", StringArgumentType.word())
                        .executes(ctx -> info(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(literal("nearby").then(argument("range", DoubleArgumentType.doubleArg(1.0, 256.0))
                        .executes(ctx -> nearby(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "range")))))
                .then(literal("backup").then(argument("name", StringArgumentType.word())
                        .executes(ctx -> createBackup(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(literal("restoreBackup").then(argument("name", StringArgumentType.word())
                        .executes(ctx -> restoreBackup(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(literal("convertNearby").then(argument("range", DoubleArgumentType.doubleArg(1.0, 128.0))
                        .executes(ctx -> convertNearby(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "range")))))
                .then(literal("remove").then(argument("name", StringArgumentType.word())
                        .executes(ctx -> remove(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(literal("list").executes(ctx -> list(ctx.getSource())))
                .then(literal("edit").then(editName)));
    }

    private static String name(com.mojang.brigadier.context.CommandContext<CommandSourceStack> context) {
        return StringArgumentType.getString(context, "name");
    }

    private static int create(CommandSourceStack source, String rawType, String rawName) {
        String name = cleanName(rawName);
        if (name.isBlank()) return fail(source, "Name must not be empty.");
        if (!find(source.getServer().getAllLevels(), name).isEmpty()) return fail(source, "A hologram named '" + name + "' already exists.");
        String type = rawType.toLowerCase(Locale.ROOT);
        ServerLevel level = source.getLevel();
        Entity entity;
        switch (type) {
            case "text" -> {
                Display.TextDisplay text = HologramCommands.<Display.TextDisplay>entityType("text_display").create(level, EntitySpawnReason.COMMAND);
                if (text == null) return 0;
                TextDisplayAccessor accessor = (TextDisplayAccessor) text;
                accessor.fancyHolograms$setText(Component.literal("New hologram"));
                accessor.fancyHolograms$setFlags(Display.TextDisplay.FLAG_SHADOW);
                entity = text;
            }
            case "item" -> {
                Display.ItemDisplay item = HologramCommands.<Display.ItemDisplay>entityType("item_display").create(level, EntitySpawnReason.COMMAND);
                if (item == null) return 0;
                ((ItemDisplayAccessor) item).fancyHolograms$setItemStack(new ItemStack(Items.DIAMOND));
                entity = item;
            }
            case "block" -> {
                Display.BlockDisplay block = HologramCommands.<Display.BlockDisplay>entityType("block_display").create(level, EntitySpawnReason.COMMAND);
                if (block == null) return 0;
                ((BlockDisplayAccessor) block).fancyHolograms$setBlockState(Blocks.STONE.defaultBlockState());
                entity = block;
            }
            default -> { return fail(source, "Type must be text, item or block."); }
        }
        entity.setPos(source.getPosition());
        entity.setNoGravity(true);
        entity.addTag(tag(name));
        level.addFreshEntity(entity);
        if (entity instanceof Display.TextDisplay) HologramActions.createHitbox(level, name, entity.getX(), entity.getY(), entity.getZ());
        source.sendSuccess(() -> Component.literal("Created " + type + " hologram '" + name + "'."), true);
        return 1;
    }

    private static int remove(CommandSourceStack source, String name) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        matches.forEach(Entity::discard);
        source.sendSuccess(() -> Component.literal("Removed hologram '" + name + "'."), true);
        return matches.size();
    }

    private static int list(CommandSourceStack source) {
        List<String> names = new ArrayList<>();
        for (ServerLevel level : source.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                entity.entityTags().stream().filter(t -> t.startsWith(TAG_PREFIX)).map(t -> t.substring(TAG_PREFIX.length())).forEach(names::add);
            }
        }
        names = names.stream().distinct().sorted(Comparator.naturalOrder()).toList();
        if (names.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No holograms in loaded chunks."), false);
            return 0;
        }
        String result = String.join(", ", names);
        source.sendSuccess(() -> Component.literal("Holograms: " + result), false);
        return names.size();
    }

    private static int addLine(CommandSourceStack source, String name, String text) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        TextDisplayAccessor accessor = (TextDisplayAccessor) display;
        String current = accessor.fancyHolograms$getText().getString();
        HologramPages.setCurrentText(display, current.isEmpty() ? text : current + "\n" + text);
        source.sendSuccess(() -> Component.literal("Added a line to '" + name + "'."), true);
        return 1;
    }

    private static int setLine(CommandSourceStack source, String name, int line, String text) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        List<String> lines = lines((TextDisplayAccessor) display);
        if (line > lines.size()) return fail(source, "Line " + line + " does not exist.");
        lines.set(line - 1, text);
        HologramPages.setCurrentText(display, String.join("\n", lines));
        source.sendSuccess(() -> Component.literal("Updated line " + line + " on '" + name + "'."), true);
        return 1;
    }

    private static int insertLine(CommandSourceStack source, String name, int line, String text, boolean after) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        List<String> lines = lines((TextDisplayAccessor) display);
        if (line > lines.size()) return fail(source, "Line " + line + " does not exist.");
        lines.add(line - 1 + (after ? 1 : 0), text);
        HologramPages.setCurrentText(display, String.join("\n", lines));
        source.sendSuccess(() -> Component.literal("Inserted a line on '" + name + "'."), true);
        return 1;
    }

    private static int removeLine(CommandSourceStack source, String name, int line) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        List<String> lines = lines((TextDisplayAccessor) display);
        if (line > lines.size()) return fail(source, "Line " + line + " does not exist.");
        lines.remove(line - 1);
        HologramPages.setCurrentText(display, String.join("\n", lines));
        source.sendSuccess(() -> Component.literal("Removed line " + line + " from '" + name + "'."), true);
        return 1;
    }

    private static int moveHere(CommandSourceStack source, String name) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        matches.forEach(e -> e.teleportTo(source.getPosition().x, source.getPosition().y, source.getPosition().z));
        source.sendSuccess(() -> Component.literal("Moved '" + name + "' here."), true);
        return 1;
    }

    private static int moveTo(CommandSourceStack source, String name, double x, double y, double z) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        matches.forEach(e -> e.teleportTo(x, y, z));
        source.sendSuccess(() -> Component.literal("Moved '" + name + "'."), true);
        return 1;
    }

    private static int scale(CommandSourceStack source, String name, float factor) {
        return modifyDisplay(source, name, display -> ((DisplayAccessor) display).fancyHolograms$setTransformation(
                new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(factor), new Quaternionf())));
    }

    private static int rotate(CommandSourceStack source, String name, float degrees) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        matches.forEach(e -> e.setYRot(degrees));
        source.sendSuccess(() -> Component.literal("Rotated '" + name + "'."), true);
        return matches.size();
    }

    private static int billboard(CommandSourceStack source, String name, String mode) {
        Display.BillboardConstraints constraints = switch (mode.toLowerCase(Locale.ROOT)) {
            case "fixed" -> Display.BillboardConstraints.FIXED;
            case "center" -> Display.BillboardConstraints.CENTER;
            case "horizontal" -> Display.BillboardConstraints.HORIZONTAL;
            case "vertical" -> Display.BillboardConstraints.VERTICAL;
            default -> null;
        };
        if (constraints == null) return fail(source, "Billboard must be fixed, center, horizontal or vertical.");
        return modifyDisplay(source, name, display -> ((DisplayAccessor) display).fancyHolograms$setBillboard(constraints));
    }

    private static int textFlag(CommandSourceStack source, String name, byte flag, boolean enabled, String label) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        TextDisplayAccessor accessor = (TextDisplayAccessor) display;
        byte flags = accessor.fancyHolograms$getFlags();
        accessor.fancyHolograms$setFlags(enabled ? (byte) (flags | flag) : (byte) (flags & ~flag));
        source.sendSuccess(() -> Component.literal("Updated " + label + " for '" + name + "'."), true);
        return 1;
    }

    private static int textAlignment(CommandSourceStack source, String name, String alignment) {
        byte bits = switch (alignment.toLowerCase(Locale.ROOT)) {
            case "left" -> Display.TextDisplay.FLAG_ALIGN_LEFT;
            case "right" -> Display.TextDisplay.FLAG_ALIGN_RIGHT;
            case "center" -> 0;
            default -> -1;
        };
        if (bits < 0) return fail(source, "Alignment must be center, left or right.");
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        TextDisplayAccessor accessor = (TextDisplayAccessor) display;
        byte flags = accessor.fancyHolograms$getFlags();
        accessor.fancyHolograms$setFlags((byte) ((flags & ~ALIGNMENT_MASK) | bits));
        source.sendSuccess(() -> Component.literal("Updated alignment for '" + name + "'."), true);
        return 1;
    }

    private static int background(CommandSourceStack source, String name, String rawColor) {
        int color;
        try {
            if (rawColor.equalsIgnoreCase("transparent") || rawColor.equalsIgnoreCase("none")) color = -1;
            else if (rawColor.startsWith("#")) {
                String hex = rawColor.substring(1);
                long parsed = Long.parseLong(hex, 16);
                color = (int) (hex.length() == 6 ? 0xFF000000L | parsed : parsed);
                if (hex.length() != 6 && hex.length() != 8) throw new NumberFormatException("Color must be RRGGBB or AARRGGBB");
            } else color = Integer.decode(rawColor);
        } catch (NumberFormatException ex) {
            return fail(source, "Use a color like #RRGGBB, a decimal value, or 'transparent'.");
        }
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        ((TextDisplayAccessor) display).fancyHolograms$setBackgroundColor(color);
        source.sendSuccess(() -> Component.literal("Updated background for '" + name + "'."), true);
        return 1;
    }

    private static int textOpacity(CommandSourceStack source, String name, int opacity) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        ((TextDisplayAccessor) display).fancyHolograms$setTextOpacity((byte) opacity);
        source.sendSuccess(() -> Component.literal("Updated text opacity for '" + name + "'."), true);
        return 1;
    }

    private static int visibilityDistance(CommandSourceStack source, String name, float range) {
        return modifyDisplay(source, name, display -> ((DisplayAccessor) display).fancyHolograms$setViewRange(range));
    }

    private static int brightness(CommandSourceStack source, String name, int block, int sky) {
        return modifyDisplay(source, name, display -> ((DisplayAccessor) display).fancyHolograms$setBrightness(new Brightness(block, sky)));
    }

    private static int glowing(CommandSourceStack source, String name, boolean enabled) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        matches.forEach(entity -> entity.setGlowingTag(enabled));
        source.sendSuccess(() -> Component.literal("Updated glowing for '" + name + "'."), true);
        return matches.size();
    }

    private static int glowColor(CommandSourceStack source, String name, String rawColor) {
        try {
            int color = rawColor.startsWith("#") ? Integer.parseInt(rawColor.substring(1), 16) : Integer.decode(rawColor);
            return modifyDisplay(source, name, display -> ((DisplayAccessor) display).fancyHolograms$setGlowColor(color));
        } catch (NumberFormatException ex) {
            return fail(source, "Use a color like #RRGGBB or a decimal value.");
        }
    }

    private static int fileContent(CommandSourceStack source, String name, String relativePath) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        Path root = source.getServer().getWorldPath(LevelResource.ROOT).resolve("FancyHolograms").normalize();
        Path file = root.resolve(relativePath).normalize();
        if (!file.startsWith(root)) return fail(source, "File must be inside the world's FancyHolograms folder.");
        source.sendSuccess(() -> Component.literal("Loading " + relativePath + "..."), false);
        CompletableFuture.supplyAsync(() -> {
            try {
                Files.createDirectories(root);
                Path realRoot = root.toRealPath();
                Path realFile = file.toRealPath();
                if (!realFile.startsWith(realRoot) || Files.size(realFile) > 1_048_576) return null;
                return Files.readString(realFile);
            } catch (Exception exception) {
                return null;
            }
        }).thenAccept(content -> source.getServer().execute(() -> {
            if (content == null) {
                source.sendFailure(Component.literal("Could not read that file. Check its path and keep it under 1 MB."));
                return;
            }
            Display.TextDisplay current = textDisplay(source, name);
            if (current != null) {
                HologramPages.setCurrentText(current, content);
                source.sendSuccess(() -> Component.literal("Loaded file content into '" + name + "'."), true);
            }
        }));
        return 1;
    }

    private static int linkWithNpc(CommandSourceStack source, String hologramName, String targetName) {
        Entity target = null;
        for (Entity entity : source.getLevel().getAllEntities()) {
            if (entity instanceof Display || entity instanceof net.minecraft.world.entity.Interaction) continue;
            if (entity.getUUID().toString().equalsIgnoreCase(targetName)
                    || (entity.getCustomName() != null && entity.getCustomName().getString().equalsIgnoreCase(targetName))) {
                target = entity;
                break;
            }
        }
        if (target == null) return fail(source, "No loaded named entity or UUID matched that target.");
        List<Entity> group = find(List.of(source.getLevel()), hologramName);
        if (group.isEmpty()) return missing(source, hologramName);
        int linked = 0;
        for (Entity entity : group) if (entity.startRiding(target, true, true)) linked++;
        if (linked == 0) return fail(source, "This entity cannot carry the hologram as a passenger.");
        String targetLabel = target.getCustomName() == null ? target.getUUID().toString() : target.getCustomName().getString();
        source.sendSuccess(() -> Component.literal("Linked '" + hologramName + "' to vanilla entity '" + targetLabel + "'."), true);
        return linked;
    }

    private static int unlinkWithNpc(CommandSourceStack source, String name) {
        List<Entity> group = find(List.of(source.getLevel()), name);
        if (group.isEmpty()) return missing(source, name);
        int unlinked = 0;
        for (Entity entity : group) {
            if (entity.getVehicle() != null) {
                entity.stopRiding();
                unlinked++;
            }
        }
        int result = unlinked;
        source.sendSuccess(() -> Component.literal(result == 0 ? "Hologram was not linked." : "Unlinked '" + name + "'."), true);
        return unlinked;
    }

    private static int copy(CommandSourceStack source, String from, String to) {
        String newName = cleanName(to);
        if (find(source.getServer().getAllLevels(), newName).size() > 0) return fail(source, "A hologram named '" + newName + "' already exists.");
        int copied = HologramBackups.copy(source.getLevel(), from, newName);
        if (copied == 0) return missing(source, from);
        source.sendSuccess(() -> Component.literal("Copied '" + from + "' to '" + newName + "'."), true);
        return copied;
    }

    private static int info(CommandSourceStack source, String name) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        Entity main = matches.stream().filter(e -> !(e instanceof net.minecraft.world.entity.Interaction)).findFirst().orElse(matches.get(0));
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(main.getType()).toString();
        String detail = "Hologram '" + name + "': " + type + " at " + String.format(Locale.ROOT, "%.2f, %.2f, %.2f", main.getX(), main.getY(), main.getZ());
        if (main instanceof Display.TextDisplay text) detail += ", pages " + HologramPages.count(text) + " (current " + HologramPages.current(text) + ")";
        String finalDetail = detail;
        source.sendSuccess(() -> Component.literal(finalDetail), false);
        return 1;
    }

    private static int nearby(CommandSourceStack source, double range) {
        double distanceSquared = range * range;
        List<String> names = new ArrayList<>();
        for (Entity entity : source.getLevel().getAllEntities()) {
            if (!(entity instanceof Display) || entity.distanceToSqr(source.getPosition().x, source.getPosition().y, source.getPosition().z) > distanceSquared) continue;
            entity.entityTags().stream().filter(tag -> tag.startsWith(TAG_PREFIX)).map(tag -> tag.substring(TAG_PREFIX.length())).forEach(names::add);
        }
        String listing = names.stream().distinct().sorted().reduce((a, b) -> a + ", " + b).orElse("No nearby holograms.");
        source.sendSuccess(() -> Component.literal(listing), false);
        return names.size();
    }

    private static int rotatePitch(CommandSourceStack source, String name, float degrees) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        matches.forEach(entity -> entity.setXRot(degrees));
        return matches.size();
    }

    private static int shadowProperty(CommandSourceStack source, String name, float value, boolean radius) {
        return modifyDisplay(source, name, display -> {
            DisplayAccessor accessor = (DisplayAccessor) display;
            if (radius) accessor.fancyHolograms$setShadowRadius(value);
            else accessor.fancyHolograms$setShadowStrength(value);
        });
    }

    private static int createBackup(CommandSourceStack source, String name) {
        source.sendSuccess(() -> Component.literal("Writing hologram backup '" + name + "'..."), false);
        return HologramBackups.create(source.getLevel(), name,
                message -> source.sendSuccess(() -> Component.literal(message), true));
    }

    private static int restoreBackup(CommandSourceStack source, String name) {
        source.sendSuccess(() -> Component.literal("Restoring hologram backup '" + name + "'..."), false);
        return HologramBackups.restore(source.getLevel(), name, message -> {
            if (message.startsWith("Could not") || message.startsWith("Backup failed")) source.sendFailure(Component.literal(message));
            else source.sendSuccess(() -> Component.literal(message), true);
        });
    }

    private static int convertNearby(CommandSourceStack source, double range) {
        double limit = range * range;
        int converted = 0;
        for (Entity entity : source.getLevel().getAllEntities()) {
            if (!(entity instanceof Display display)) continue;
            if (entity.entityTags().stream().anyMatch(tag -> tag.startsWith(TAG_PREFIX))) continue;
            if (entity.distanceToSqr(source.getPosition().x, source.getPosition().y, source.getPosition().z) > limit) continue;
            String rawName = entity.getCustomName() == null ? "" : entity.getCustomName().getString();
            String name = cleanName(rawName);
            if (name.isBlank() || !find(source.getServer().getAllLevels(), name).isEmpty()) {
                name = "imported_" + entity.getUUID().toString().substring(0, 8);
            }
            entity.addTag(tag(name));
            if (display instanceof Display.TextDisplay) {
                HologramActions.createHitbox(source.getLevel(), name, entity.getX(), entity.getY(), entity.getZ());
            }
            converted++;
        }
        int imported = converted;
        source.sendSuccess(() -> Component.literal("Imported " + imported + " nearby display entities."), true);
        return converted;
    }

    private static int setInteraction(CommandSourceStack source, String name, String side, String action, String value) {
        String clickSide = side.toLowerCase(Locale.ROOT);
        String clickAction = action.toLowerCase(Locale.ROOT);
        if (!clickSide.equals("left") && !clickSide.equals("right")) return fail(source, "Side must be left or right.");
        if (!List.of("message", "playercommand", "consolecommand", "nextpage", "previouspage", "none").contains(clickAction)) {
            return fail(source, "Action must be message, playerCommand, consoleCommand, nextPage, previousPage or none.");
        }
        if ((clickAction.equals("message") || clickAction.endsWith("command")) && value.isBlank()) {
            return fail(source, "Enter the message or command after the action.");
        }
        if (find(source.getServer().getAllLevels(), name).stream().noneMatch(Display.TextDisplay.class::isInstance)) return missing(source, name);
        HologramActions.setAction(source.getLevel(), name, clickSide, clickAction, value);
        source.sendSuccess(() -> Component.literal("Set " + clickSide + " click action for '" + name + "'."), true);
        return 1;
    }

    private static int pageList(CommandSourceStack source, String name) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        source.sendSuccess(() -> Component.literal("Page " + HologramPages.current(display) + "/" + HologramPages.count(display)), false);
        return HologramPages.count(display);
    }

    private static int pageAdd(CommandSourceStack source, String name, String text) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        HologramPages.add(display, text);
        source.sendSuccess(() -> Component.literal("Added page " + HologramPages.count(display) + " to '" + name + "'."), true);
        return HologramPages.count(display);
    }

    private static int pageRemove(CommandSourceStack source, String name, int page) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        if (page > HologramPages.count(display)) return fail(source, "That page does not exist.");
        HologramPages.remove(display, page - 1);
        source.sendSuccess(() -> Component.literal("Removed page " + page + " from '" + name + "'."), true);
        return HologramPages.count(display);
    }

    private static int pageSet(CommandSourceStack source, String name, int page) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        if (page > HologramPages.count(display)) return fail(source, "That page does not exist.");
        HologramPages.select(display, page - 1);
        source.sendSuccess(() -> Component.literal("Showing page " + page + " of '" + name + "'."), true);
        return page;
    }

    private static int pageStep(CommandSourceStack source, String name, boolean forward) {
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        if (forward) HologramPages.next(display); else HologramPages.previous(display);
        return pageList(source, name);
    }

    private static int pageAuto(CommandSourceStack source, String name, int ticks, String mode) {
        if (!List.of("loop", "once", "pingpong").contains(mode.toLowerCase(Locale.ROOT))) {
            return fail(source, "Mode must be loop, once or pingpong.");
        }
        Display.TextDisplay display = textDisplay(source, name);
        if (display == null) return 0;
        HologramPages.setAutoCycle(display, ticks, mode);
        source.sendSuccess(() -> Component.literal(ticks == 0 ? "Automatic page changes stopped." : "Automatic page changes set."), true);
        return 1;
    }

    private static int setItem(CommandSourceStack source, String name) throws CommandSyntaxException {
        ItemStack stack = source.getPlayerOrException().getMainHandItem().copy();
        if (stack.isEmpty()) return fail(source, "Hold an item in your main hand.");
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        for (Entity entity : matches) {
            if (entity instanceof Display.ItemDisplay item) ((ItemDisplayAccessor) item).fancyHolograms$setItemStack(stack.copy());
        }
        source.sendSuccess(() -> Component.literal("Updated item for '" + name + "'."), true);
        return matches.size();
    }

    private static int setBlock(CommandSourceStack source, String name, BlockState state) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        for (Entity entity : matches) {
            if (entity instanceof Display.BlockDisplay block) ((BlockDisplayAccessor) block).fancyHolograms$setBlockState(state);
        }
        source.sendSuccess(() -> Component.literal("Updated block for '" + name + "'."), true);
        return matches.size();
    }

    private static int modifyDisplay(CommandSourceStack source, String name, Consumer<Display> change) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        if (matches.isEmpty()) return missing(source, name);
        matches.stream().filter(Display.class::isInstance).map(Display.class::cast).forEach(change);
        source.sendSuccess(() -> Component.literal("Updated '" + name + "'."), true);
        return matches.size();
    }

    private static Display.TextDisplay textDisplay(CommandSourceStack source, String name) {
        List<Entity> matches = find(source.getServer().getAllLevels(), name);
        for (Entity entity : matches) if (entity instanceof Display.TextDisplay display) return display;
        if (matches.isEmpty()) missing(source, name);
        else fail(source, "Hologram '" + name + "' is not a text hologram.");
        return null;
    }

    private static List<String> lines(TextDisplayAccessor display) {
        return new ArrayList<>(List.of(display.fancyHolograms$getText().getString().split("\n", -1)));
    }

    private static int missing(CommandSourceStack source, String name) {
        return fail(source, "Hologram not found in loaded chunks: " + name);
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private static List<Entity> find(Iterable<ServerLevel> levels, String name) {
        String target = tag(name);
        List<Entity> matches = new ArrayList<>();
        for (ServerLevel level : levels) {
            for (Entity entity : level.getAllEntities()) {
                if (entity.entityTags().contains(target)) matches.add(entity);
            }
        }
        return matches;
    }

    private static String cleanName(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> EntityType<T> entityType(String path) {
        return (EntityType<T>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(path));
    }

    private static String tag(String name) { return TAG_PREFIX + cleanName(name); }

    static Component parseFormatted(String text) {
        Matcher matcher = MINI_TAG.matcher(text);
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;
        int cursor = 0;
        while (matcher.find()) {
            if (matcher.start() > cursor) result = result.append(Component.literal(text.substring(cursor, matcher.start())).withStyle(style));
            boolean closing = !matcher.group(1).isEmpty();
            String tag = matcher.group(2).toLowerCase(Locale.ROOT);
            if (tag.equals("reset")) {
                style = Style.EMPTY;
            } else if (tag.startsWith("#")) {
                style = style.withColor(Integer.parseInt(tag.substring(1), 16));
            } else {
                String enumName = switch (tag) {
                    case "grey" -> "GRAY";
                    case "dark_grey" -> "DARK_GRAY";
                    case "underlined" -> "UNDERLINE";
                    default -> tag.toUpperCase(Locale.ROOT);
                };
                try {
                    ChatFormatting color = ChatFormatting.valueOf(enumName);
                    boolean isColor = switch (tag) {
                        case "red", "green", "blue", "yellow", "gold", "aqua", "cyan", "white", "black", "gray", "grey",
                                "dark_red", "dark_green", "dark_blue", "dark_aqua", "dark_purple", "light_purple", "dark_gray", "dark_grey" -> true;
                        default -> false;
                    };
                    if (isColor) style = closing ? style.withColor((Integer) null) : style.withColor(color);
                    else style = withDecoration(style, tag, !closing);
                } catch (IllegalArgumentException ignored) {
                    style = withDecoration(style, tag, !closing);
                }
            }
            cursor = matcher.end();
        }
        if (cursor < text.length()) result = result.append(Component.literal(text.substring(cursor)).withStyle(style));
        return result;
    }

    private static Style withDecoration(Style style, String tag, boolean enabled) {
        return switch (tag) {
            case "bold" -> style.withBold(enabled);
            case "italic" -> style.withItalic(enabled);
            case "underlined" -> style.withUnderlined(enabled);
            case "strikethrough" -> style.withStrikethrough(enabled);
            case "obfuscated" -> style.withObfuscated(enabled);
            default -> style;
        };
    }
}
