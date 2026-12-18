// Java 21, Fabric client mod, Minecraft 1.21.11
package dev.antiesptest;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class EspScreen extends Screen {
    private static final int PER_PAGE = 8;
    private int page = 0;

    public EspScreen() {
        super(Text.literal("ESP Test"));
    }

    @Override
    protected void init() {
        EspConfig c = EspConfig.I;
        int left = width / 2 - 154, top = 30, w = 150, h = 20, gap = 24;

        toggle(left, top, w, h, "ESP", () -> c.master, v -> c.master = v);
        toggle(left, top + gap, w, h, "Players", () -> c.players, v -> c.players = v);
        toggle(left, top + gap * 2, w, h, "Hostile mobs", () -> c.hostiles, v -> c.hostiles = v);
        toggle(left, top + gap * 3, w, h, "Passive mobs", () -> c.passives, v -> c.passives = v);
        toggle(left, top + gap * 4, w, h, "Dropped items", () -> c.items, v -> c.items = v);
        toggle(left, top + gap * 5, w, h, "Blocks", () -> c.blocks, v -> c.blocks = v);
        toggle(left, top + gap * 6, w, h, "Stats overlay", () -> c.showStats, v -> c.showStats = v);

        addDrawableChild(ButtonWidget.builder(Text.literal("Block radius: " + c.block_radius), b -> {
            c.block_radius = c.block_radius >= 64 ? 8 : c.block_radius + 8;
            b.setMessage(Text.literal("Block radius: " + c.block_radius));
        }).dimensions(left, top + gap * 7, w, h).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Scan every: " + c.block_scan_ticks + "t"), b -> {
            int[] steps = {1, 5, 10, 20, 40, 100};
            int next = steps[0];
            for (int s : steps) if (s > c.block_scan_ticks) { next = s; break; }
            c.block_scan_ticks = next;
            b.setMessage(Text.literal("Scan every: " + c.block_scan_ticks + "t"));
        }).dimensions(left, top + gap * 8, w, h).build());

        List<String> ids = new ArrayList<>(c.block_toggles.keySet());
        int right = width / 2 + 4;
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < ids.size(); i++) {
            String id = ids.get(start + i);
            String shown = id.replace("minecraft:", "");
            toggle(right, top + gap * i, w, h, shown,
                () -> c.block_toggles.getOrDefault(id, false), v -> c.block_toggles.put(id, v));
        }
        int pages = (ids.size() + PER_PAGE - 1) / PER_PAGE;
        addDrawableChild(ButtonWidget.builder(Text.literal("< Prev"), b -> {
            page = (page - 1 + pages) % pages; clearAndInit();
        }).dimensions(right, top + gap * PER_PAGE, 72, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Next >"), b -> {
            page = (page + 1) % pages; clearAndInit();
        }).dimensions(right + 78, top + gap * PER_PAGE, 72, h).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
            .dimensions(width / 2 - 50, height - 28, 100, h).build());
    }

    private void toggle(int x, int y, int w, int h, String label, BooleanSupplier get, Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(label_text(label, get.getAsBoolean()), b -> {
            boolean now = !get.getAsBoolean();
            set.accept(now);
            b.setMessage(label_text(label, now));
        }).dimensions(x, y, w, h).build());
    }

    private static Text label_text(String label, boolean on) {
        return Text.literal(label + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "ESP Test  (blocks page " + (page + 1) + ")", width / 2, 10, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        EspConfig.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
