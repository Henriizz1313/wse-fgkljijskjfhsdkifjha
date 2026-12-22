package net.henrysmod.mixin;

import net.henrysmod.LootInfo;
import net.henrysmod.PickupAnim;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ersetzt die Flugbahn aufgehobener Items durch die gewählte Animation. */
@Mixin(targets = "net.minecraft.client.particle.ItemPickupParticleRenderer$Instance")
public abstract class PickupInstanceMixin {
	@Unique
	private static PickupAnim.Pose henrysmod$pose;

	@Inject(method = "create", at = @At("HEAD"))
	private static void henrysmod$path(ItemPickupParticle particle, Camera camera, float tickDelta, CallbackInfoReturnable<?> cir) {
		henrysmod$pose = null;
		if (!PickupAnim.active()) return;
		EntityRenderState st = ((ItemPickupParticleAccessor) particle).henrysmod$state();
		if (st == null) return;
		// eigene Pose pro Item, weil erst später gezeichnet wird
		PickupAnim.Pose o = new PickupAnim.Pose();
		float p = PickupAnim.pose((ItemPickupParticleAccessor) particle, tickDelta, o);
		henrysmod$pose = o;
		if (st instanceof LootInfo.Holder h) {
			h.henrysmod$loot().pickup = o;
			h.henrysmod$loot().pickupP = p;
		}
	}

	@ModifyVariable(method = "create", at = @At("STORE"), index = 10)
	private static double henrysmod$x(double v) {
		return henrysmod$pose != null ? henrysmod$pose.x : v;
	}

	@ModifyVariable(method = "create", at = @At("STORE"), index = 12)
	private static double henrysmod$y(double v) {
		return henrysmod$pose != null ? henrysmod$pose.y : v;
	}

	@ModifyVariable(method = "create", at = @At("STORE"), index = 14)
	private static double henrysmod$z(double v) {
		return henrysmod$pose != null ? henrysmod$pose.z : v;
	}
}
