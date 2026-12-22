package net.henrysmod.mixin;

import net.henrysmod.CleanHit;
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
	private boolean henrys$reentry;

	@Shadow
	public abstract void renderFirstPersonItem(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
											   float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
											   OrderedRenderCommandQueue queue, int light);

	/** Clean Hit: der Schwung-Bogen entfällt, die Bewegung kommt komplett aus CleanHit. */
	@Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
	private void henrys$clean(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
							  float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
							  OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		if (henrys$reentry || hand != Hand.MAIN_HAND) return;
		CleanHit.update(swingProgress, item);
		if (!Config.isCleanHit(item) || player.isUsingItem()) return;
		henrys$reentry = true;
		matrices.push();
		try {
			CleanHit.apply(matrices, item, player.getMainArm() == Arm.RIGHT);
			renderFirstPersonItem(player, tickProgress, pitch, hand, 0f, item, CleanHit.equip(equipProgress), matrices, queue, light);
		} finally {
			matrices.pop();
			henrys$reentry = false;
		}
		ci.cancel();
	}

	@Unique
	private boolean henrys$itemReentry;

	@Shadow
	public abstract void renderItem(LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, MatrixStack matrices,
									OrderedRenderCommandQueue queue, int light);

	/** Handgröße und Waffen-Tricks: der Aufruf wird umschlossen, damit push/pop immer ausgeglichen sind. */
	@Inject(method = HENRYS_RENDER_ITEM, at = @At("HEAD"), cancellable = true)
	private void henrys$head(LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, MatrixStack matrices,
							 OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		if (henrys$itemReentry) return;
		Config cfg = Config.get();
		if (!ctx.isFirstPerson()) return;
		boolean left = ctx.isLeftHand();
		MinecraftClient mc = MinecraftClient.getInstance();
		boolean mainIsLeft = mc.player != null && mc.player.getMainArm() == Arm.LEFT;
		boolean main = left == mainIsLeft;
		float s = !Config.on("hand") ? 1f : main ? cfg.handMain : cfg.handOff;
		boolean trick = main && net.henrysmod.WeaponTricks.active(stack);
		if (Math.abs(s - 1f) < 0.001f && !trick) return;
		henrys$itemReentry = true;
		matrices.push();
		try {
			if (trick) net.henrysmod.WeaponTricks.apply(matrices, !left, s);
			matrices.scale(s, s, s);
			renderItem(entity, stack, ctx, matrices, queue, light);
		} finally {
			matrices.pop();
			henrys$itemReentry = false;
		}
		ci.cancel();
	}
}
