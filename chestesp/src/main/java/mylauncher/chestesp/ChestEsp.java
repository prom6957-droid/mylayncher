package mylauncher.chestesp;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.entity.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.util.math.Box;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class ChestEsp implements ClientModInitializer {
    private static KeyBinding toggleKey, guiKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Chest ESP вкл/выкл", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "Chest ESP"));

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть ClickGUI", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Chest ESP"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.wasPressed()) client.setScreen(new ClickGui());
            AutoAttack.tick(client);
            Extras.tick(client);
            Visuals.tick(client);
            Visuals.critTick(client);
            while (toggleKey.wasPressed()) {
                ClickGui.CHEST_ESP.enabled = !ClickGui.CHEST_ESP.enabled;
                ClickGui.save();
                if (client.player != null)
                    client.player.sendMessage(Text.literal("Chest ESP: " + (ClickGui.CHEST_ESP.enabled ? "§aвкл" : "§cвыкл")), true);
            }
        });

        HudRenderCallback.EVENT.register((ctx, tick) -> Visuals.hud(ctx));

        ClickGui.load();
        Extras.init();
        Commands.init();
        WorldRenderEvents.LAST.register(ChestEsp::render);
    }

    private static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        if (!ClickGui.CHEST_ESP.enabled && !ClickGui.MOB_ESP.enabled && !ClickGui.TRACERS.enabled
                && !ClickGui.SPAWNER_ESP.enabled && !ClickGui.CHINA_HAT.enabled
                && !(ClickGui.FRIENDS.enabled && ClickGui.FR_GLOW.value)) return;

        Vec3d cam = ctx.camera().getPos();
        Matrix4f mat = ctx.matrixStack().peek().getPositionMatrix();

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.lineWidth(2.0f);

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        boolean any = false;

        int r = mc.options.getViewDistance().getValue();
        int pcx = mc.player.getChunkPos().x, pcz = mc.player.getChunkPos().z;
        if (ClickGui.CHEST_ESP.enabled || ClickGui.SPAWNER_ESP.enabled) for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    float[] c = colorFor(be);
                    if (c == null) continue;
                    BlockPos p = be.getPos();
                    box(buf, mat,
                            (float) (p.getX() - cam.x + 0.06), (float) (p.getY() - cam.y),
                            (float) (p.getZ() - cam.z + 0.06),
                            (float) (p.getX() - cam.x + 0.94), (float) (p.getY() - cam.y + 0.88),
                            (float) (p.getZ() - cam.z + 0.94), c);
                    any = true;
                }
            }
        }

        float td = ctx.tickCounter().getTickDelta(true);
        Vec3d look = mc.player.getRotationVec(td);
        for (Entity en : mc.world.getEntities()) {
            if (en != mc.player && ClickGui.FRIENDS.enabled && ClickGui.FR_GLOW.value && ClickGui.isFriend(en)) {
                Vec3d fp = en.getLerpedPos(td);
                Box fb = en.getBoundingBox().offset(fp.subtract(en.getPos())).offset(-cam.x, -cam.y, -cam.z);
                box(buf, mat, (float) fb.minX, (float) fb.minY, (float) fb.minZ,
                        (float) fb.maxX, (float) fb.maxY, (float) fb.maxZ, new float[]{0.2f, 1f, 0.3f});
                any = true;
                continue;
            }
            boolean isPlayer = en instanceof net.minecraft.entity.player.PlayerEntity && en != mc.player;
            if (!isPlayer && (!(en instanceof MobEntity) || !en.isAlive())) continue;
            boolean hostile = en instanceof Monster;
            boolean espOk = !isPlayer && (hostile ? ClickGui.ME_HOSTILE.value : ClickGui.ME_PASSIVE.value);
            boolean tracerOk = isPlayer ? ClickGui.TR_PLAYERS.value : tracerAllows(en, hostile);
            if (!espOk && !tracerOk) continue;
            float[] col = isPlayer ? new float[]{1f, 0.9f, 0.2f}
                    : hostile ? new float[]{1f, 0.25f, 0.25f} : new float[]{0.3f, 1f, 0.4f};
            Vec3d lp = en.getLerpedPos(td);
            Box bb = en.getBoundingBox().offset(lp.subtract(en.getPos())).offset(-cam.x, -cam.y, -cam.z);
            if (ClickGui.MOB_ESP.enabled && espOk)
                box(buf, mat, (float) bb.minX, (float) bb.minY, (float) bb.minZ,
                        (float) bb.maxX, (float) bb.maxY, (float) bb.maxZ, col);
            if (ClickGui.TRACERS.enabled && tracerOk)
                line(buf, mat, (float) look.x, (float) look.y, (float) look.z,
                        (float) ((bb.minX + bb.maxX) / 2), (float) ((bb.minY + bb.maxY) / 2),
                        (float) ((bb.minZ + bb.maxZ) / 2), col);
            any = true;
        }

        // CritIndicator: короткая красная подсветка цели вместо частиц
        if (Visuals.critGlow > 0 && Visuals.critTarget != null && Visuals.critTarget.isAlive()) {
            Vec3d tp = Visuals.critTarget.getLerpedPos(td);
            Box tb = Visuals.critTarget.getBoundingBox().offset(tp.subtract(Visuals.critTarget.getPos()))
                    .offset(-cam.x, -cam.y, -cam.z);
            box(buf, mat, (float) tb.minX, (float) tb.minY, (float) tb.minZ,
                    (float) tb.maxX, (float) tb.maxY, (float) tb.maxZ, new float[]{1f, 0.15f, 0.15f});
            any = true;
        }

        // China Hat — конус над головой (вид от 3-го лица)
        if (ClickGui.CHINA_HAT.enabled && !mc.options.getPerspective().isFirstPerson()) {
            Vec3d pp = mc.player.getLerpedPos(td);
            float hx = (float) (pp.x - cam.x), hz = (float) (pp.z - cam.z);
            float hy = (float) (pp.y + mc.player.getHeight() + 0.05 - cam.y);
            int seg = 36; float rad = 0.6f, tip = 0.3f;
            for (int i = 0; i < seg; i++) {
                double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
                float k = (float) (0.5 + 0.5 * Math.sin(a1 * 2));
                int hc = Visuals.mix(ClickGui.acc1(), ClickGui.acc2(), k);
                float[] col = {((hc >> 16) & 255) / 255f, ((hc >> 8) & 255) / 255f, (hc & 255) / 255f};
                float x1 = hx + (float) Math.cos(a1) * rad, z1 = hz + (float) Math.sin(a1) * rad;
                float x2 = hx + (float) Math.cos(a2) * rad, z2 = hz + (float) Math.sin(a2) * rad;
                line(buf, mat, x1, hy, z1, x2, hy, z2, col);
                line(buf, mat, x1, hy, z1, hx, hy + tip, hz, col);
            }
            any = true;
        }

        if (any) BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    // Цвета: сундук — жёлтый, эндер-сундук — фиолетовый, шалкер — розовый, бочка — оранжевый
    private static boolean tracerAllows(Entity en, boolean hostile) {
        if (!hostile) return ClickGui.TR_PASSIVE.value;
        String id = net.minecraft.registry.Registries.ENTITY_TYPE.getId(en.getType()).getPath();
        return switch (id) {
            case "zombie", "husk", "drowned", "zombie_villager" -> ClickGui.TR_ZOMBIE.value;
            case "skeleton", "stray", "wither_skeleton" -> ClickGui.TR_SKELETON.value;
            case "creeper" -> ClickGui.TR_CREEPER.value;
            case "spider", "cave_spider" -> ClickGui.TR_SPIDER.value;
            case "enderman" -> ClickGui.TR_ENDERMAN.value;
            case "witch" -> ClickGui.TR_WITCH.value;
            default -> ClickGui.TR_OTHER_HOSTILE.value;
        };
    }

    private static float[] colorFor(BlockEntity be) {
        if (be instanceof MobSpawnerBlockEntity) return ClickGui.SPAWNER_ESP.enabled ? new float[]{0.2f, 0.9f, 1f} : null;
        if (!ClickGui.CHEST_ESP.enabled) return null;
        if (be instanceof TrappedChestBlockEntity) return ClickGui.TRAPPED.value ? new float[]{1f, 0.2f, 0.2f} : null;
        if (be instanceof ChestBlockEntity) return ClickGui.CHEST.value ? new float[]{1f, 0.85f, 0.1f} : null;
        if (be instanceof EnderChestBlockEntity) return ClickGui.ENDER.value ? new float[]{0.6f, 0.2f, 1f} : null;
        if (be instanceof ShulkerBoxBlockEntity) return ClickGui.SHULKER.value ? new float[]{1f, 0.4f, 0.8f} : null;
        if (be instanceof BarrelBlockEntity) return ClickGui.BARREL.value ? new float[]{1f, 0.55f, 0.1f} : null;
        return null;
    }

    private static void line(BufferBuilder b, Matrix4f m, float x1, float y1, float z1,
                             float x2, float y2, float z2, float[] c) {
        b.vertex(m, x1, y1, z1).color(c[0], c[1], c[2], 1f);
        b.vertex(m, x2, y2, z2).color(c[0], c[1], c[2], 1f);
    }

    private static void box(BufferBuilder b, Matrix4f m, float x1, float y1, float z1,
                            float x2, float y2, float z2, float[] c) {
        line(b, m, x1, y1, z1, x2, y1, z1, c); line(b, m, x2, y1, z1, x2, y1, z2, c);
        line(b, m, x2, y1, z2, x1, y1, z2, c); line(b, m, x1, y1, z2, x1, y1, z1, c);
        line(b, m, x1, y2, z1, x2, y2, z1, c); line(b, m, x2, y2, z1, x2, y2, z2, c);
        line(b, m, x2, y2, z2, x1, y2, z2, c); line(b, m, x1, y2, z2, x1, y2, z1, c);
        line(b, m, x1, y1, z1, x1, y2, z1, c); line(b, m, x2, y1, z1, x2, y2, z1, c);
        line(b, m, x2, y1, z2, x2, y2, z2, c); line(b, m, x1, y1, z2, x1, y2, z2, c);
    }
}
