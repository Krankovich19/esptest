// Java 21, Fabric client mod, Minecraft 1.21.11
package dev.antiesptest;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class EspRenderer {
    private record BlockHit(int x, int y, int z, int color) {}

    private static volatile List<BlockHit> block_hits = List.of();
    private static int scan_counter = 0;
    private static int stat_entities = 0, stat_blocks = 0, stat_scan_total = 0;

    private static final int COL_PLAYER = 0xFFFF3030;
    private static final int COL_HOSTILE = 0xFFFF9020;
    private static final int COL_PASSIVE = 0xFF40E060;
    private static final int COL_ITEM = 0xFFFFE040;
    private static final int COL_BLOCK = 0xFF40C0FF;

    private EspRenderer() {}

    public static void tick(MinecraftClient mc) {
        EspConfig c = EspConfig.I;
        if (mc.world == null || mc.player == null || !c.master || !c.blocks) {
            block_hits = List.of();
            return;
        }
        if (++scan_counter < c.block_scan_ticks) return;
        scan_counter = 0;
        scan_blocks(mc.world, mc.player.getBlockPos(), c);
    }

    private static void scan_blocks(ClientWorld world, BlockPos center, EspConfig c) {
        Set<Block> wanted = new HashSet<>();
        for (var e : c.block_toggles.entrySet()) {
            if (!e.getValue()) continue;
            Identifier id = Identifier.tryParse(e.getKey());
            if (id == null) continue;
            Registries.BLOCK.getOptionalValue(id).ifPresent(wanted::add);
        }
        if (wanted.isEmpty()) { block_hits = List.of(); return; }

        int r = c.block_radius;
        int min_y = Math.max(world.getBottomY(), center.getY() - r);
        int max_y = Math.min(world.getBottomY() + world.getHeight() - 1, center.getY() + r);
        List<BlockHit> out = new ArrayList<>();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int checked = 0;

        outer:
        for (int x = center.getX() - r; x <= center.getX() + r; x++) {
            for (int z = center.getZ() - r; z <= center.getZ() + r; z++) {
                for (int y = min_y; y <= max_y; y++) {
                    pos.set(x, y, z);
                    checked++;
                    if (wanted.contains(world.getBlockState(pos).getBlock())) {
                        out.add(new BlockHit(x, y, z, COL_BLOCK));
                        if (out.size() >= c.block_cap) break outer;
                    }
                }
            }
        }
        stat_scan_total = checked;
        block_hits = out;
    }

    public static void render(DrawContext ctx, RenderTickCounter tick_counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        EspConfig c = EspConfig.I;
        if (mc.world == null || mc.player == null || !c.master) return;
        if (mc.options.hudHidden) return;
        if (mc.options.getPerspective() != Perspective.FIRST_PERSON) return;

        float tp = tick_counter.getTickProgress(false);
        PlayerEntity me = mc.player;
        Vec3d eye = me.getLerpedPos(tp).add(0, me.getStandingEyeHeight(), 0);
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        double fov = mc.options.getFov().getValue();
        Projection proj = new Projection(eye, me.getYaw(tp), me.getPitch(tp), fov, sw, sh);

        int drawn_entities = 0;
        double range_sq = (double) c.entity_range * c.entity_range;
        for (Entity e : mc.world.getEntities()) {
            if (e == me || e.isRemoved()) continue;
            int color = classify(e, c);
            if (color == 0) continue;
            Vec3d p = e.getLerpedPos(tp);
            if (p.squaredDistanceTo(eye) > range_sq) continue;
            double hw = e.getWidth() / 2.0;
            double[] r = proj.box_rect(p.x - hw, p.y, p.z - hw, p.x + hw, p.y + e.getHeight(), p.z + hw);
            if (r == null) continue;
            outline(ctx, r, color);
            String label = e.getName().getString() + " " + (int) Math.sqrt(p.squaredDistanceTo(eye)) + "m";
            ctx.drawTextWithShadow(mc.textRenderer, label, (int) r[0], (int) r[1] - 10, color);
            drawn_entities++;
        }

        int drawn_blocks = 0;
        if (c.blocks) {
            for (BlockHit b : block_hits) {
                double[] r = proj.box_rect(b.x, b.y, b.z, b.x + 1, b.y + 1, b.z + 1);
                if (r == null) continue;
                outline(ctx, r, b.color);
                drawn_blocks++;
            }
        }

        stat_entities = drawn_entities;
        stat_blocks = drawn_blocks;
        if (c.showStats) {
            ctx.drawTextWithShadow(mc.textRenderer,
                "ESP entities: " + stat_entities + "  blocks: " + stat_blocks + "/" + block_hits.size()
                    + "  scanned: " + stat_scan_total, 4, 4, 0xFFFFFFFF);
        }
    }

    private static int classify(Entity e, EspConfig c) {
        if (e instanceof PlayerEntity) return c.players ? COL_PLAYER : 0;
        if (e instanceof HostileEntity) return c.hostiles ? COL_HOSTILE : 0;
        if (e instanceof LivingEntity) return c.passives ? COL_PASSIVE : 0;
        if (e instanceof ItemEntity) return c.items ? COL_ITEM : 0;
        return 0;
    }

    private static void outline(DrawContext ctx, double[] r, int color) {
        int x1 = (int) Math.floor(r[0]), y1 = (int) Math.floor(r[1]);
        int x2 = (int) Math.ceil(r[2]), y2 = (int) Math.ceil(r[3]);
        if (x2 < 0 || y2 < 0 || x1 > ctx.getScaledWindowWidth() || y1 > ctx.getScaledWindowHeight()) return;
        if (x2 - x1 > 4000 || y2 - y1 > 4000) return;
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, y2 - 1, x2, y2, color);
        ctx.fill(x1, y1, x1 + 1, y2, color);
        ctx.fill(x2 - 1, y1, x2, y2, color);
    }
}
