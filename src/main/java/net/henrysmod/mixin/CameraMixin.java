package net.henrysmod.mixin;

import net.henrysmod.PhoneCam;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Handy-Kamera: setzt die Kamera nach der normalen Berechnung um. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private net.minecraft.util.math.Vec3d pos;

	@Shadow
	private float yaw;

	@Shadow
	private float pitch;

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	protected abstract void setPos(double x, double y, double z);

	@Inject(method = "update", at = @At("TAIL"))
	private void henrys$phone(World world, Entity e, boolean third, boolean inverse, float td, CallbackInfo ci) {
		double[] c = third ? PhoneCam.camera(td) : null;
		if (c == null) {
			double[] up = third ? net.henrysmod.Emotes.camera(e, pos, yaw, pitch, td) : null;
			if (up != null) setRotation((float) up[0], (float) up[1]);
			if (up != null && up.length > 2) setPos(up[2], up[3], up[4]);
			return;
		}
		setRotation((float) c[3], (float) c[4]);
		setPos(c[0], c[1], c[2]);
	}
}
