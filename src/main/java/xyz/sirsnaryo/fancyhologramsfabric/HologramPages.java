package xyz.sirsnaryo.fancyhologramsfabric;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import xyz.sirsnaryo.fancyhologramsfabric.mixins.TextDisplayAccessor;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class HologramPages {
    private static final String PREFIX = "fhpages:v1:";
    private static final Gson GSON = new Gson();

    private HologramPages() {}

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(HologramPages::tick);
    }

    public static int count(Display.TextDisplay display) {
        return read(display).pages.size();
    }

    public static int current(Display.TextDisplay display) {
        return read(display).current + 1;
    }

    public static void add(Display.TextDisplay display, String text) {
        PageData data = read(display);
        data.pages.add(text);
        write(display, data);
    }

    public static void remove(Display.TextDisplay display, int index) {
        PageData data = read(display);
        if (index < 0 || index >= data.pages.size()) return;
        data.pages.remove(index);
        if (data.pages.isEmpty()) data.pages.add("");
        if (data.current >= data.pages.size()) data.current = data.pages.size() - 1;
        write(display, data);
    }

    public static void select(Display.TextDisplay display, int index) {
        PageData data = read(display);
        if (index < 0 || index >= data.pages.size()) return;
        data.current = index;
        write(display, data);
    }

    public static void next(Display.TextDisplay display) {
        PageData data = read(display);
        advance(data, 1);
        write(display, data);
    }

    public static void previous(Display.TextDisplay display) {
        PageData data = read(display);
        advance(data, -1);
        write(display, data);
    }

    public static void setAutoCycle(Display.TextDisplay display, int ticks, String mode) {
        PageData data = read(display);
        data.interval = Math.max(0, ticks);
        data.mode = mode.toLowerCase();
        data.direction = 1;
        write(display, data);
    }

    public static void setCurrentText(Display.TextDisplay display, String content) {
        PageData data = read(display);
        data.pages.set(data.current, content);
        write(display, data);
    }

    public static List<String> pageLines(Display.TextDisplay display) {
        return List.copyOf(read(display).pages);
    }

    private static void tick(ServerLevel level) {
        long time = level.getGameTime();
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof Display.TextDisplay display)) continue;
            if (!display.entityTags().stream().anyMatch(tag -> tag.startsWith("fh_"))) continue;
            PageData data = read(display);
            if (data.interval <= 0 || data.pages.size() < 2 || time % data.interval != 0) continue;
            advance(data, 1);
            write(display, data);
        }
    }

    private static void advance(PageData data, int step) {
        if (data.pages.size() < 2) return;
        switch (data.mode) {
            case "once" -> data.current = Math.min(data.current + 1, data.pages.size() - 1);
            case "pingpong" -> {
                int next = data.current + data.direction;
                if (next >= data.pages.size()) {
                    data.direction = -1;
                    next = Math.max(0, data.current - 1);
                } else if (next < 0) {
                    data.direction = 1;
                    next = Math.min(data.pages.size() - 1, data.current + 1);
                }
                data.current = next;
            }
            default -> data.current = Math.floorMod(data.current + step, data.pages.size());
        }
    }

    private static PageData read(Display.TextDisplay display) {
        String stored = display.getCustomName() == null ? "" : display.getCustomName().getString();
        if (stored.startsWith(PREFIX)) {
            try {
                String json = new String(Base64.getDecoder().decode(stored.substring(PREFIX.length())), StandardCharsets.UTF_8);
                PageData data = GSON.fromJson(json, PageData.class);
                if (data != null && data.pages != null && !data.pages.isEmpty()) {
                    data.current = Math.max(0, Math.min(data.current, data.pages.size() - 1));
                    return data;
                }
            } catch (IllegalArgumentException | JsonParseException ignored) {
            }
        }
        PageData data = new PageData();
        data.pages.add(((TextDisplayAccessor) display).fancyHolograms$getText().getString());
        return data;
    }

    private static void write(Display.TextDisplay display, PageData data) {
        if (data.pages.isEmpty()) data.pages.add("");
        data.current = Math.max(0, Math.min(data.current, data.pages.size() - 1));
        String json = GSON.toJson(data);
        String encoded = PREFIX + Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        display.setCustomName(Component.literal(encoded));
        display.setCustomNameVisible(false);
        ((TextDisplayAccessor) display).fancyHolograms$setText(HologramCommands.parseFormatted(data.pages.get(data.current)));
    }

    private static final class PageData {
        private List<String> pages = new ArrayList<>();
        private int current;
        private int interval;
        private String mode = "loop";
        private int direction = 1;
    }
}
