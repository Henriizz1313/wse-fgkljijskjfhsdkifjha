package net.henrysmod.mixin;

import net.henrysmod.HandyFeature;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hat ein anderer Spieler das Mod-Menü offen, hält er ein Handy: Arme und Kopf (auch bei der Rüstung) passend bewegen. */
@Mixin(BipedEntityModel.class)
public class HandyPoseMixin {
	@Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
	private void henrys$handy(BipedEntityRenderState state, CallbackInfo ci) {
		net.henrysmod.Emotes.pose((BipedEntityModel<?>) (Object) this, state);
		HandyFeature.pose((BipedEntityModel<?>) (Object) this, state);
	}
}
