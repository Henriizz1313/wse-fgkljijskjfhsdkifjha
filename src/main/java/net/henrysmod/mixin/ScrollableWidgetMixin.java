package net.henrysmod.mixin;

import net.henrysmod.SlotGlide;
import net.minecraft.client.gui.widget.ScrollableWidget;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wechsel-Animation: Listen (Server, Welten, Optionen …) gleiten beim Drehen am Mausrad. */
@Mixin(ScrollableWidget.class)
public abstract class ScrollableWidgetMixin {
	@Shadow
	private double scrollY;

	@Shadow
	public abstract void setScrollY(double y);

	@Shadow
	public abstract int getMaxScrollY();

	@Shadow
	protected abstract double getDeltaYPerScroll();

	@Unique
	private boolean henrys$run, henrys$busy;
	@Unique
	private double henrys$goal;
	@Unique
	private long henrys$ms;

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true, require = 0)
	private void henrys$wheel(double x, double y, double h, double v, CallbackInfoReturnable<Boolean> cir) {
		if (!SlotGlide.lists() || !((ScrollableWidget) (Object) this).visible) return;
		henrys$goal = Math.max(0, Math.min(getMaxScrollY(), (henrys$run ? henrys$goal : scrollY) - v * getDeltaYPerScroll()));
		henrys$run = true;
		henrys$ms = Util.getMeasuringTimeMs();
		cir.setReturnValue(true);
	}

	@Inject(method = "getScrollY", at = @At("HEAD"), require = 0)
	private void henrys$step(CallbackInfoReturnable<Double> cir) {
		if (!henrys$run || henrys$busy) return;
		long now = Util.getMeasuringTimeMs();
		double dt = Math.min(0.1, (now - henrys$ms) / 1000.0);
		if (dt <= 0) return;
		henrys$ms = now;
		double goal = Math.min(henrys$goal, getMaxScrollY()), y = goal + (scrollY - goal) * Math.exp(-dt * 15);
		if (Math.abs(y - goal) < 0.4) {
			y = goal;
			henrys$run = false;
		}
		henrys$busy = true;
		setScrollY(y);
		henrys$busy = false;
	}

	/** Leiste ziehen oder zu einem Eintrag springen beendet das Gleiten. */
	@Inject(method = "setScrollY", at = @At("HEAD"), require = 0)
	private void henrys$stop(double y, CallbackInfo ci) {
		if (!henrys$busy && y != scrollY) henrys$run = false;
	}
}
