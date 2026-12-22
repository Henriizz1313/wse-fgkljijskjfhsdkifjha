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
	@Inject(method = "render", at = @At("HEAD"))
	private void henrys$ghosts(EntityRenderState st, CameraRenderState cam, double x, double y, double z, MatrixStack m, OrderedRenderCommandQueue q, CallbackInfo ci) {
		if (Afterimage.preview != null && Afterimage.preview == st) Afterimage.menu((EntityRenderManager) (Object) this, st, cam, x, y, z, m, q);
	}
}
