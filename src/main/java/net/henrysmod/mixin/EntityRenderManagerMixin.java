package net.henrysmod.mixin;

import net.henrysmod.Afterimage;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sprint-Nachbild: im Menü stehen die Nachbilder hinter der Vorschaufigur. */
@Mixin(EntityRenderManager.class)
public class EntityRenderManagerMixin {
	/** Emotes: nur Spieler in der Welt, nicht die Figuren in Menüs. */
	@Inject(method = "getAndUpdateRenderState", at = @At("RETURN"))
	private void henrys$emote(net.minecraft.entity.Entity e, float td, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<EntityRenderState> cir) {
		net.henrysmod.Emotes.world(e, cir.getReturnValue(), td);
	}

	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void henrys$emoteVisible(net.minecraft.entity.Entity e, net.minecraft.client.render.Frustum f, double x, double y, double z, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
		if (net.henrysmod.Emotes.visible(e)) cir.setReturnValue(true);
	}

	@Inject(method = "render", at = @At("HEAD"))
	private void henrys$ghosts(EntityRenderState st, CameraRenderState cam, double x, double y, double z, MatrixStack m, OrderedRenderCommandQueue q, CallbackInfo ci) {
		if (Afterimage.preview != null && Afterimage.preview == st) Afterimage.menu((EntityRenderManager) (Object) this, st, cam, x, y, z, m, q);
	}
}
