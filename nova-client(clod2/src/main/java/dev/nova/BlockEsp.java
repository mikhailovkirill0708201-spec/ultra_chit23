package dev.nova;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.*;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import java.util.*;

public class BlockEsp extends Module {
    public enum Ore {
        DIAMOND("Алмазы", 0xFF33EEFF, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE),
        NETHERITE("Незерит", 0xFFB45CFF, Blocks.ANCIENT_DEBRIS),
        EMERALD("Изумруды", 0xFF33FF66, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE),
        GOLD("Золото", 0xFFFFD233, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE),
        IRON("Железо", 0xFFE0B090, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE),
        COPPER("Медь", 0xFFFF7A33, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE),
        REDSTONE("Редстоун", 0xFFFF3333, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE),
        LAPIS("Лазурит", 0xFF4466FF, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE),
        COAL("Уголь", 0xFF888888, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE),
        QUARTZ("Кварц", 0xFFFFFFFF, Blocks.NETHER_QUARTZ_ORE);

        final String title;
        final int color;
        final List<Block> blocks;
        boolean on = true;

        Ore(String title, int color, Block... blocks) {
            this.title = title;
            this.color = color;
            this.blocks = List.of(blocks);
        }
    }

    private final Map<BlockPos, Ore> found = new HashMap<>();

    BlockEsp() { super("BlockESP", Category.RENDER, true); }

    private static final int RADIUS = 48;
    private final Map<BlockPos, Ore> scanning = new HashMap<>();
    private BlockPos center;
    private int dx;

    // Скан по частям (8 слоёв за тик), чтобы игра не подвисала
    @Override public void onTick() {
        if (center == null) {
            center = NovaClient.FREECAM.isEnabled() ? BlockPos.ofFloored(NovaClient.FREECAM.pos) : mc.player.getBlockPos();
            dx = -RADIUS;
        }
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int n = 0; n < 8 && dx <= RADIUS; n++, dx++) {
            for (int dy = -RADIUS; dy <= RADIUS; dy++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    if (dx * dx + dy * dy + dz * dz > RADIUS * RADIUS) continue;
                    p.set(center, dx, dy, dz);
                    Block block = mc.world.getBlockState(p).getBlock();
                    for (Ore ore : Ore.values()) {
                        if (ore.on && ore.blocks.contains(block)) scanning.put(p.toImmutable(), ore);
                    }
                }
            }
        }
        if (dx > RADIUS) {
            found.clear();
            found.putAll(scanning);
            scanning.clear();
            center = null;
        }
    }

    @Override public void onDisable() {
        found.clear();
        scanning.clear();
        center = null;
    }

    int count(Ore ore) { return (int) found.values().stream().filter(o -> o == ore).count(); }

    void render(WorldRenderContext context) {
        boolean mobs = NovaClient.MOBS.isEnabled();
        boolean tracers = NovaClient.TRACERS.isEnabled();
        if (!isEnabled() && !mobs && !tracers) return;
        Vec3d cam = context.camera().getPos();
        Matrix4f m = context.matrixStack().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        found.forEach((p, ore) -> box(buf, m, new Box(p).offset(cam.negate()), ore.color));
        if (mobs) {
            for (Entity e : mc.world.getEntities()) {
                if (e == mc.player || !(e instanceof LivingEntity)) continue;
                int color = e instanceof HostileEntity ? 0xFFFF4466 : e instanceof PlayerEntity ? 0xFF44CCFF : 0xFF66FF99;
                box(buf, m, e.getBoundingBox().offset(cam.negate()), color);
            }
        }
        if (tracers) {
            Vec3d start = Vec3d.fromPolar(context.camera().getPitch(), context.camera().getYaw());
            for (Entity e : mc.world.getEntities()) {
                if (e == mc.player || !(e instanceof LivingEntity)) continue;
                Vec3d end = e.getBoundingBox().getCenter().subtract(cam);
                int color = e instanceof HostileEntity ? 0xFFFF4466 : 0xFF44CCFF;
                buf.vertex(m, (float) start.x, (float) start.y, (float) start.z).color(color);
                buf.vertex(m, (float) end.x, (float) end.y, (float) end.z).color(color);
            }
        }
        BuiltBuffer built = buf.endNullable();
        if (built == null) return;
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.enableDepthTest();
    }

    private static void box(BufferBuilder buf, Matrix4f m, Box b, int color) {
        for (int i = 0; i < 8; i++) {
            for (int axis = 1; axis <= 4; axis <<= 1) {
                if ((i & axis) != 0) continue;
                for (int v : new int[]{i, i | axis}) {
                    buf.vertex(m, (float) ((v & 1) == 0 ? b.minX : b.maxX), (float) ((v & 2) == 0 ? b.minY : b.maxY),
                        (float) ((v & 4) == 0 ? b.minZ : b.maxZ)).color(color);
                }
            }
        }
    }
}
