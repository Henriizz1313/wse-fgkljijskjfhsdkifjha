package net.henrysmod.mixin;

import net.henrysmod.CosmeticFeature;
import net.henrysmod.NameIcon;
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
	/** Eigenes Namensschild in F5, wenn du es im Icon-Menü eingeschaltet hast. */
	@Inject(method = "hasLabel(Lnet/minecraft/entity/PlayerLikeEntity;D)Z", at = @At("HEAD"), cancellable = true)
	private void henrys$ownTag(net.minecraft.entity.PlayerLikeEntity e, double dist, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
		if (e == net.minecraft.client.MinecraftClient.getInstance().player && NameIcon.ownTag()) cir.setReturnValue(true);
	}

	/** Ich-Ansicht: Arm der 3D-Figur statt des Skin-Arms. */
	@Inject(method = "renderArm", at = @At("HEAD"), cancellable = true)
	private void henrys$figureArm(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Identifier skinTexture,
								  ModelPart arm, boolean sleeveVisible, CallbackInfo ci) {
		boolean right = arm == ((net.minecraft.client.render.entity.model.BipedEntityModel<?>) ((PlayerEntityRenderer) (Object) this).getModel()).rightArm;
		if (!net.henrysmod.FigureFeature.arm(queue, matrices, light, arm, right)) return;
		CosmeticFeature.firstPersonArm(queue, matrices, arm, right);
		ci.cancel();
	}

	/** Ich-Ansicht mit leerer Hand: das gewählte Overlay auch auf den Arm legen. */
	@Inject(method = "renderArm", at = @At("TAIL"))
	private void henrys$overlayArm(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Identifier skinTexture,
								   ModelPart arm, boolean sleeveVisible, CallbackInfo ci) {
		CosmeticFeature.firstPersonArm(queue, matrices, arm, arm == ((net.minecraft.client.render.entity.model.BipedEntityModel<?>) ((PlayerEntityRenderer) (Object) this).getModel()).rightArm);
	}
}
