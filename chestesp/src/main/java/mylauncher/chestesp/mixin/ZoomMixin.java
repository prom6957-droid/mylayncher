package mylauncher.chestesp.mixin;

import mylauncher.chestesp.ClickGui;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.lwjgl.glfw.GLFW;

/** Zoom: зажмите C, чтобы приблизить обзор — как подзорная труба OptiFine. */
@Mixin(GameOptions.class)
public class ZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void mylauncher$zoom(CallbackInfoReturnable<Double> cir) {
        if (!ClickGui.ZOOM.enabled) return;
        long win = net.minecraft.client.MinecraftClient.getInstance().getWindow().getHandle();
        if (InputUtil.isKeyPressed(win, GLFW.GLFW_KEY_C)) {
            cir.setReturnValue(ClickGui.ZM_FOV.val * 1.0);
        }
    }
}
