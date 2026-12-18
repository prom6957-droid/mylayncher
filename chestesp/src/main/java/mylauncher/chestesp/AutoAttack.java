package mylauncher.chestesp;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

/** Бьёт моба под прицелом. Только мобы — игроков не бьёт никогда. На серверах — только если включено. */
public final class AutoAttack {
    private static int wait = 0;

    private static boolean isWeapon(ItemStack s) {
        return s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem;
    }

    private static boolean validTarget(Entity e) {
        if (e instanceof net.minecraft.entity.player.PlayerEntity) return false; // игроков — никогда
        if (!(e instanceof MobEntity mob) || !mob.isAlive()) return false;
        boolean hostile = e instanceof Monster;
        if (hostile ? !ClickGui.AA_HOSTILE.value : !ClickGui.AA_PASSIVE.value) return false;
        if (e instanceof TameableEntity t && t.isTamed() && !ClickGui.AA_TAMED.value) return false;
        if (e.hasCustomName() && !ClickGui.AA_NAMED.value) return false;
        if (mob.isBaby() && !ClickGui.AA_BABY.value) return false;
        if (e instanceof MerchantEntity && !ClickGui.AA_VILLAGER.value) return false;
        return mob.getHealth() <= ClickGui.AA_MAXHP.val;
    }

    private static boolean canCrit(ClientPlayerEntity p) {
        return p.fallDistance > 0f && !p.isOnGround() && !p.isClimbing()
                && !p.isTouchingWater() && !p.hasVehicle();
    }

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (!ClickGui.AUTO_ATTACK.enabled || p == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;
        if (!mc.isInSingleplayer() && !ClickGui.AA_SERVERS.value) return;
        if (wait > 0) { wait--; return; }

        if (ClickGui.AA_EAT.value && p.isUsingItem()) return;
        if (p.getHealth() < ClickGui.AA_MINHP.val) return;

        if (!(mc.crosshairTarget instanceof EntityHitResult hit)) return;
        Entity e = hit.getEntity();
        if (!validTarget(e)) return;

        if (ClickGui.AA_SWITCH.value && !isWeapon(p.getMainHandStack())) {
            for (int i = 0; i < 9; i++) {
                if (isWeapon(p.getInventory().getStack(i))) { p.getInventory().selectedSlot = i; break; }
            }
        }
        if (ClickGui.AA_WEAPON.value && !isWeapon(p.getMainHandStack())) return;
        if (ClickGui.AA_COOLDOWN.value && p.getAttackCooldownProgress(0.5f) < 1f) return;
        if (ClickGui.AA_CRIT.value && !canCrit(p)) return;

        mc.interactionManager.attackEntity(p, e);
        if (ClickGui.AA_SWING.value) p.swingHand(Hand.MAIN_HAND);
        wait = Math.max(0, ClickGui.AA_DELAY.val / 50 - 1); // 1 тик = 50 мс
    }
}
