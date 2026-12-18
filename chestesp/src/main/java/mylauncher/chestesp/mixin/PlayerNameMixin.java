package mylauncher.chestesp.mixin;

import mylauncher.chestesp.ClickGui;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Friends: ник друга над головой — зелёный с пометкой [F]. */
@Mixin(PlayerEntity.class)
public class PlayerNameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void mylauncher$friendName(CallbackInfoReturnable<Text> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (!self.getWorld().isClient || !ClickGui.FRIENDS.enabled || !ClickGui.FR_GLOW.value) return;
        if (!ClickGui.isFriend(self)) return;
        cir.setReturnValue(Text.literal("[F] ").formatted(Formatting.GREEN)
                .append(Text.literal(self.getGameProfile().getName()).formatted(Formatting.GREEN)));
    }
}
