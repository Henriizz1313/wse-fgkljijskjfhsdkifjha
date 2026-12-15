package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
	@Unique
	private static final String HENRYS_RENDER_ITEM =
		"renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;"
			+ "Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;"
			+ "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V";

	@Unique
	private boolean henrys$pushed;
	@Unique
	private boolean henrys$reentry;

	@Shadow
	public abstract void renderFirstPersonItem(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
											   float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
											   OrderedRenderCommandQueue queue, int light);

	/** Clean Hit: kein Schwing-Bogen, stattdessen ein kurzer Stoß nach vorne (wie Bedrock). */
	@Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
	private void henrys$clean(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
							  float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
							  OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		if (henrys$reentry || swingProgress <= 0f || hand != Hand.MAIN_HAND || !Config.isCleanHit(item)) return;
		henrys$reentry = true;
		float thrust = (float) Math.sin(swingProgress * Math.PI) * 0.25f;
		matrices.push();
		matrices.translate(0f, -thrust * 0.1f, -thrust);
		renderFirstPersonItem(player, tickProgress, pitch, hand, 0f, item, equipProgress, matrices, queue, light);
		matrices.pop();
		henrys$reentry = false;
		ci.cancel();
	}

	@Inject(method = HENRYS_RENDER_ITEM, at = @At("HEAD"))
	private void henrys$head(LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, MatrixStack matrices,
							 OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		Config cfg = Config.get();
		if (!cfg.enabled || !ctx.isFirstPerson()) return;
		boolean left = ctx.isLeftHand();
		MinecraftClient mc = MinecraftClient.getInstance();
		boolean mainIsLeft = mc.player != null && mc.player.getMainArm() == Arm.LEFT;
		float s = (left == mainIsLeft) ? cfg.handMain : cfg.handOff;
		if (Math.abs(s - 1f) < 0.001f) return;
		matrices.push();
		matrices.scale(s, s, s);
		henrys$pushed = true;
	}

	@Inject(method = HENRYS_RENDER_ITEM, at = @At("RETURN"))
	private void henrys$tail(LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, MatrixStack matrices,
							 OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		if (henrys$pushed) {
			matrices.pop();
			henrys$pushed = false;
		}
	}
}
