package mylauncher.chestesp;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;

import java.util.HashMap;
import java.util.Map;

/** Бинды для всех модулей, AutoSprint и AttackSound. */
public final class Extras {
    private static final Map<ClickGui.Module, Boolean> prev = new HashMap<>();
    private static boolean sprintHeld = false, walkHeld = false, mineHeld = false, mmbPrev = false, fpsApplied = false;
    private static net.minecraft.client.option.ParticlesMode savedParticles;
    private static net.minecraft.client.option.CloudRenderMode savedClouds;

    /** Нажата ли клавиша физически (клавиатура или мышь). */
    private static boolean physical(long win, KeyBinding k) {
        InputUtil.Key key = InputUtil.fromTranslationKey(k.getBoundKeyTranslationKey());
        if (key.getCategory() == InputUtil.Type.MOUSE) return GLFW.glfwGetMouseButton(win, key.getCode()) == GLFW.GLFW_PRESS;
        return key.getCode() >= 0 && InputUtil.isKeyPressed(win, key.getCode());
    }

    public static void init() {
        // Friends: не даём случайно ударить друга
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient && ClickGui.FRIENDS.enabled && ClickGui.FR_PROTECT.value && ClickGui.isFriend(entity)
                        ? ActionResult.FAIL : ActionResult.PASS);

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && ClickGui.ATTACK_SOUND.enabled) {
                SoundEvent s = switch (ClickGui.AS_SOUND.val) {
                    case 2 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
                    case 3 -> SoundEvents.BLOCK_AMETHYST_BLOCK_HIT;
                    case 4 -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
                    default -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
                };
                MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(
                        s, ClickGui.AS_PITCH.val / 100f, ClickGui.AS_VOLUME.val / 100f));
            }
            return ActionResult.PASS;
        });
    }

    public static void tick(MinecraftClient mc) {
        // бинды
        long win = mc.getWindow().getHandle();
        for (ClickGui.Module m : ClickGui.all()) {
            if (m.key < 0) continue;
            boolean down = InputUtil.isKeyPressed(win, m.key);
            if (down && !prev.getOrDefault(m, false) && mc.currentScreen == null) {
                m.enabled = !m.enabled;
                ClickGui.save();
                if (mc.player != null)
                    mc.player.sendMessage(net.minecraft.text.Text.literal(
                            m.name + ": " + (m.enabled ? "§aвкл" : "§cвыкл")), true);
            }
            prev.put(m, down);
        }

        // Friends: СКМ по игроку — добавить/убрать
        boolean mmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        if (mmb && !mmbPrev && mc.currentScreen == null && mc.player != null
                && ClickGui.FRIENDS.enabled && ClickGui.FR_MCF.value
                && mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult eh
                && eh.getEntity() instanceof net.minecraft.entity.player.PlayerEntity pl) {
            String n = pl.getGameProfile().getName();
            boolean added;
            if (ClickGui.FRIEND_LIST.contains(n)) { ClickGui.FRIEND_LIST.remove(n); added = false; }
            else { ClickGui.FRIEND_LIST.add(n); added = true; }
            ClickGui.save();
            mc.player.sendMessage(net.minecraft.text.Text.literal(
                    (added ? "§a+ Друг: " : "§c- Убран из друзей: ") + n), true);
        }
        mmbPrev = mmb;

        // FpsBoost: временно снижает частицы/облака для хода (через SimpleOption — работает на любой сборке 1.21.x)
        if (ClickGui.FPS_BOOST.enabled && !fpsApplied) {
            savedParticles = mc.options.getParticles().getValue();
            savedClouds = mc.options.getCloudRenderMode().getValue();
            mc.options.getParticles().setValue(net.minecraft.client.option.ParticlesMode.MINIMAL);
            mc.options.getCloudRenderMode().setValue(net.minecraft.client.option.CloudRenderMode.OFF);
            fpsApplied = true;
        } else if (!ClickGui.FPS_BOOST.enabled && fpsApplied) {
            if (savedParticles != null) mc.options.getParticles().setValue(savedParticles);
            if (savedClouds != null) mc.options.getCloudRenderMode().setValue(savedClouds);
            fpsApplied = false;
        }

        // AutoWalk
        if (ClickGui.AUTO_WALK.enabled && mc.player != null && mc.currentScreen == null) {
            mc.options.forwardKey.setPressed(true); walkHeld = true;
        } else if (walkHeld) {
            mc.options.forwardKey.setPressed(physical(win, mc.options.forwardKey)); walkHeld = false;
        }

        // AutoMiner — держит ЛКМ, пока смотришь на блок
        boolean mine = ClickGui.AUTO_MINER.enabled && mc.player != null && mc.currentScreen == null
                && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.BLOCK;
        if (mine) {
            mc.options.attackKey.setPressed(true); mineHeld = true;
        } else if (mineHeld) {
            mc.options.attackKey.setPressed(physical(win, mc.options.attackKey)); mineHeld = false;
        }

        // AutoSprint
        if (ClickGui.AUTO_SPRINT.enabled && mc.player != null) {
            mc.options.sprintKey.setPressed(true);
            sprintHeld = true;
        } else if (sprintHeld) {
            mc.options.sprintKey.setPressed(InputUtil.isKeyPressed(win,
                    InputUtil.fromTranslationKey(mc.options.sprintKey.getBoundKeyTranslationKey()).getCode()));
            sprintHeld = false;
        }
    }
}
