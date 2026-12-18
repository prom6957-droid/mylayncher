package mylauncher.chestesp;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Fullbright, Crosshair и перетаскиваемые визуалы: Watermark, ArrayList, броня, зелья. */
public final class Visuals {
    public static class Hud {
        public final String id, label;
        public int x, y, w, h;
        public int cx = -1, cy = -1; // своя позиция (-1 = по умолчанию)
        Hud(String id, String label) { this.id = id; this.label = label; }
    }
    public static final Hud WM = new Hud("watermark", "Watermark");
    public static final Hud ARR = new Hud("arraylist", "ArrayList");
    public static final Hud ARMOR = new Hud("armor", "Броня");
    public static final Hud POT = new Hud("potions", "Зелья");
    public static final Hud[] ALL = {WM, ARR, ARMOR, POT};
    public static boolean editing = false;

    private static final int SUB = 0xFF8A8AA0;
    private static boolean fbApplied = false;
    private static boolean prevCanCrit = false;

    /** KillAura-индикатор: в момент крита по цели под прицелом — звук и красные частицы на цели. Не бьёт сам. */
    public static void critTick(MinecraftClient mc) {
        if (!ClickGui.KILLAURA_IND.enabled || mc.player == null) { prevCanCrit = false; return; }
        ClientPlayerEntity p = mc.player;
        boolean canCrit = p.fallDistance > 0f && !p.isOnGround() && !p.isClimbing()
                && !p.isTouchingWater() && !p.hasVehicle();
        boolean ready = p.getAttackCooldownProgress(0.5f) >= 1f;
        net.minecraft.entity.Entity targetEntity = mc.crosshairTarget instanceof EntityHitResult eh
                ? eh.getEntity() : null;
        boolean target = targetEntity instanceof net.minecraft.entity.LivingEntity le && le.isAlive() && le != p;
        if (canCrit && ready && target && !prevCanCrit) {
            if (ClickGui.KA_SOUND.value)
                mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                        net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK.value(), 1.4f, 0.6f));
            if (ClickGui.KA_PARTICLES.value && mc.world != null) {
                net.minecraft.util.math.Box bb = targetEntity.getBoundingBox();
                for (int i = 0; i < 10; i++) {
                    double x = bb.minX + mc.world.random.nextDouble() * (bb.maxX - bb.minX);
                    double y = bb.minY + mc.world.random.nextDouble() * (bb.maxY - bb.minY);
                    double z = bb.minZ + mc.world.random.nextDouble() * (bb.maxZ - bb.minZ);
                    mc.world.addParticleClient(net.minecraft.particle.ParticleTypes.DUST.getType()
                                    != null ? dustParticle() : net.minecraft.particle.ParticleTypes.CRIT,
                            x, y, z, 0, 0.05, 0);
                }
            }
        }
        prevCanCrit = canCrit && ready && target;
    }

    private static net.minecraft.particle.DustParticleEffect dustParticle() {
        return new net.minecraft.particle.DustParticleEffect(
                new org.joml.Vector3f(1f, 0.15f, 0.15f), 1.3f);
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) { fbApplied = false; return; }
        if (ClickGui.FULLBRIGHT.enabled) {
            StatusEffectInstance cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 100000, 0, false, false, false));
                fbApplied = true;
            }
        } else if (fbApplied) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            fbApplied = false;
        }
    }

    private static void place(Hud h, int dx, int dy, int sw, int sh) {
        if (h.cx < 0 || h.cy < 0) { h.x = dx; h.y = dy; }
        else {
            h.x = Math.max(0, Math.min(sw - h.w, h.cx));
            h.y = Math.max(0, Math.min(sh - h.h, h.cy));
        }
    }

    private static void panel(DrawContext c, Hud h) {
        for (int i = 3; i >= 1; i--)
            ClickGui.round(c, h.x - i, h.y - i + 1, h.x + h.w + i, h.y + h.h + i + 1, 4 + i, 0x18000000, true, true);
        ClickGui.round(c, h.x, h.y, h.x + h.w, h.y + h.h, 4, 0xE0151520, true, true);
    }

    public static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        TextRenderer tr = mc.textRenderer;

        // ---- Watermark ----
        if (ClickGui.WATERMARK.enabled) {
            String t = "Maksimka | " + mc.getCurrentFps() + " fps";
            WM.w = tr.getWidth(t) + 10; WM.h = 14;
            place(WM, 4, 4, sw, sh);
            panel(c, WM);
            ClickGui.roundGrad(c, WM.x + 2, WM.y, WM.x + WM.w - 2, WM.y + 1, 0, ClickGui.acc1(), ClickGui.acc2(), false);
            c.drawText(tr, t, WM.x + 5, WM.y + 3, 0xFFFFFFFF, true);
        } else WM.w = 0;

        // ---- ArrayList ----
        List<String> on = new ArrayList<>();
        if (ClickGui.ARRAYLIST.enabled) for (ClickGui.Module m : ClickGui.all())
            if (m.enabled && m != ClickGui.ARRAYLIST && m != ClickGui.WATERMARK
                    && m != ClickGui.THEME_MOD && m != ClickGui.FRIENDS && m != ClickGui.ARMOR_HUD && m != ClickGui.POTION_HUD) on.add(m.name);
        on.sort(Comparator.comparingInt((String s) -> tr.getWidth(s)).reversed());
        if (ClickGui.ARRAYLIST.enabled && (!on.isEmpty() || editing)) {
            int mw = 0;
            for (String s : on) mw = Math.max(mw, tr.getWidth(s));
            ARR.w = Math.max(mw + 7, 45); ARR.h = Math.max(on.size() * 11, 11);
            place(ARR, sw - ARR.w - 2, 4, sw, sh);
            if (on.isEmpty()) c.drawText(tr, ARR.label, ARR.x + 2, ARR.y + 2, SUB, false);
            int yy = ARR.y, right = ARR.x + ARR.w;
            for (int i = 0; i < on.size(); i++) {
                String n = on.get(i);
                int lx = right - tr.getWidth(n) - 5;
                int col = mix(ClickGui.acc1(), ClickGui.acc2(), on.size() > 1 ? (float) i / (on.size() - 1) : 0);
                c.fill(lx - 3, yy, right, yy + 11, 0xC0151520);
                c.fill(right - 2, yy, right, yy + 11, col);
                c.drawText(tr, n, lx, yy + 2, col, true);
                yy += 11;
            }
        } else ARR.w = 0;

        // ---- Броня (справа снизу) ----
        ARMOR.w = 0;
        if (ClickGui.ARMOR_HUD.enabled) {
            List<ItemStack> armor = new ArrayList<>();
            for (int i = 3; i >= 0; i--) armor.add(mc.player.getInventory().armor.get(i)); // шлем -> ботинки
            boolean any = armor.stream().anyMatch(s -> !s.isEmpty());
            if (any || editing) {
                ARMOR.w = 4 * 18 + 4; ARMOR.h = 22;
                place(ARMOR, sw - ARMOR.w - 4, sh - ARMOR.h - 4, sw, sh);
                panel(c, ARMOR);
                for (int i = 0; i < 4; i++) {
                    ItemStack s = armor.get(i);
                    int ix = ARMOR.x + 3 + i * 18, iy = ARMOR.y + 3;
                    if (s.isEmpty()) c.fill(ix + 3, iy + 3, ix + 13, iy + 13, 0x30FFFFFF);
                    else { c.drawItem(s, ix, iy); c.drawItemInSlot(tr, s, ix, iy); }
                }
            }
        }

        // ---- Зелья ----
        POT.w = 0;
        if (ClickGui.POTION_HUD.enabled) {
            List<StatusEffectInstance> effects = new ArrayList<>(mc.player.getStatusEffects());
            effects.removeIf(e -> !e.shouldShowIcon()); // скрытые (например, Fullbright)
            if (!effects.isEmpty() || editing) {
                List<String> lines = new ArrayList<>();
                List<Integer> cols = new ArrayList<>();
                for (StatusEffectInstance e : effects) {
                    String name = e.getEffectType().value().getName().getString();
                    if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
                    int sec = e.getDuration() / 20;
                    String time = e.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                    lines.add(name + " §7" + time);
                    cols.add(0xFF000000 | e.getEffectType().value().getColor());
                }
                int mw = 40;
                for (String l : lines) mw = Math.max(mw, tr.getWidth(l));
                POT.w = mw + 12; POT.h = Math.max(lines.size(), 1) * 11 + 4;
                place(POT, 4, 22, sw, sh);
                panel(c, POT);
                if (lines.isEmpty()) c.drawText(tr, POT.label, POT.x + 6, POT.y + 4, SUB, false);
                for (int i = 0; i < lines.size(); i++) {
                    int ly = POT.y + 3 + i * 11;
                    c.fill(POT.x + 3, ly, POT.x + 5, ly + 9, cols.get(i));
                    c.drawText(tr, lines.get(i), POT.x + 8, ly + 1, cols.get(i), true);
                }
            }
        }

        // ---- Crosshair ----
        if (ClickGui.CROSSHAIR.enabled) {
            int s = ClickGui.CH_SIZE.val, cx = sw / 2, cy = sh / 2, col = ClickGui.acc1();
            c.fill(cx - s - 2, cy, cx - 2, cy + 1, col);
            c.fill(cx + 2, cy, cx + s + 2, cy + 1, col);
            c.fill(cx, cy - s - 2, cx + 1, cy - 2, col);
            c.fill(cx, cy + 2, cx + 1, cy + s + 2, col);
            c.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
        }
    }

    static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) + ((((b >> 16) & 255) - ((a >> 16) & 255)) * t));
        int g = (int) (((a >> 8) & 255) + ((((b >> 8) & 255) - ((a >> 8) & 255)) * t));
        int bl = (int) ((a & 255) + (((b & 255) - (a & 255)) * t));
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
