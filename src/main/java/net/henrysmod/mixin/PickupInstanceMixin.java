package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.PickupAnim;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Berechnet die Flugbahn aufgehobener Items neu (Spirale, Bogen, Hüpfer ...). */
@Mixin(targets = "net.minecraft.client.particle.ItemPickupParticleRenderer$Instance")
public abstract class PickupInstanceMixin {
	@Unique
	private static final double[] HENRYSMOD_OUT = new double[3];

	@Inject(method = "create", at = @At("HEAD"))
	private static void henrysmod$path(ItemPickupParticle particle, Camera camera, float tickDelta, CallbackInfoReturnable<?> cir) {
		PickupAnim.has = false;
		if (!PickupAnim.active()) return;
		ItemPickupParticleAccessor a = (ItemPickupParticleAccessor) particle;
		EntityRenderState st = a.henrysmod$state();
		if (st == null) return;
		double tx = MathHelper.lerp(tickDelta, a.henrysmod$ltx(), a.henrysmod$tx());
		double ty = MathHelper.lerp(tickDelta, a.henrysmod$lty(), a.henrysmod$ty());
		double tz = MathHelper.lerp(tickDelta, a.henrysmod$ltz(), a.henrysmod$tz());
		double p = (a.henrysmod$ticks() + tickDelta) / PickupAnim.life();
		PickupAnim.pos(Config.get().pickupAnim, p, st.x, st.y, st.z, tx, ty, tz, HENRYSMOD_OUT);
		PickupAnim.ox = HENRYSMOD_OUT[0];
		PickupAnim.oy = HENRYSMOD_OUT[1];
		PickupAnim.oz = HENRYSMOD_OUT[2];
		PickupAnim.has = true;
	}

	@ModifyVariable(method = "create", at = @At("STORE"), index = 10)
	private static double henrysmod$x(double v) {
		return PickupAnim.has ? PickupAnim.ox : v;
	}

	@ModifyVariable(method = "create", at = @At("STORE"), index = 12)
	private static double henrysmod$y(double v) {
		return PickupAnim.has ? PickupAnim.oy : v;
	}

	@ModifyVariable(method = "create", at = @At("STORE"), index = 14)
	private static double henrysmod$z(double v) {
		return PickupAnim.has ? PickupAnim.oz : v;
	}
}
