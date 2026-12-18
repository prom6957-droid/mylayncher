package mylauncher.chestesp.mixin;

import mylauncher.chestesp.ClickGui;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ViewModel: сдвиг и размер рук/предмета в руке. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void mylauncher$vmStart(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                    float swing, ItemStack item, float equip, MatrixStack matrices,
                                    VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        matrices.push();
        if (!ClickGui.VIEW_MODEL.enabled) return;
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1f : -1f;
        matrices.translate(side * ClickGui.VM_X.val * 0.05f, ClickGui.VM_Y.val * 0.05f, ClickGui.VM_Z.val * 0.05f);
        float s = ClickGui.VM_SCALE.val / 100f;
        matrices.scale(s, s, s);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void mylauncher$vmEnd(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                  float swing, ItemStack item, float equip, MatrixStack matrices,
                                  VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        matrices.pop();
    }
}
