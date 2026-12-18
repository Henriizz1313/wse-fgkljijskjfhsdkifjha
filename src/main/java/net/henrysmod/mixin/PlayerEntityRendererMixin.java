package net.henrysmod.mixin;

import net.henrysmod.CosmeticFeature;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
	/** Ich-Ansicht mit leerer Hand: das gewählte Overlay auch auf den Arm legen. */
	@Inject(method = "renderArm", at = @At("TAIL"))
	private void henrys$overlayArm(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Identifier skinTexture,
								   ModelPart arm, boolean sleeveVisible, CallbackInfo ci) {
		CosmeticFeature.firstPersonArm(queue, matrices, arm, arm == ((net.minecraft.client.render.entity.model.BipedEntityModel<?>) ((PlayerEntityRenderer) (Object) this).getModel()).rightArm);
	}
}
