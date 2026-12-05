package com.burge.flowery.mixin;

import com.burge.flowery.client.FloweryEffects;
import com.burge.flowery.client.OmegaSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wears the skin picked in the config for as long as Omega Flowery runs. The player's own skin is
 * never touched, so the moment Omega Flowery ends the vanilla skin is back without any cleanup.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class OmegaSkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void flowery$wearOmegaSkin(CallbackInfoReturnable<PlayerSkin> callback) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        if (!FloweryEffects.isOmega(player.getId())) {
            return;
        }

        PlayerSkin base = callback.getReturnValue();
        if (base == null) {
            return;
        }

        ResourceLocation skin = OmegaSkins.texture();
        if (skin.equals(base.texture())) {
            return;
        }
        // Cape, elytra and body shape stay the player's own; only the skin itself is swapped.
        callback.setReturnValue(new PlayerSkin(skin, null, base.capeTexture(), base.elytraTexture(),
                base.model(), false));
    }
}
