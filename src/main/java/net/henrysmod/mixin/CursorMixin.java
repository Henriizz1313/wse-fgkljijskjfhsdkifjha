package net.henrysmod.mixin;

import net.henrysmod.Cursors;
import net.minecraft.client.gui.cursor.Cursor;
import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crosshair Studio: der gewählte Mauszeiger bleibt, auch wenn Minecraft über Knöpfen auf die Hand umschaltet. */
@Mixin(Cursor.class)
public class CursorMixin {
	@Inject(method = "applyTo", at = @At("HEAD"), cancellable = true)
	private void henrys$cursor(Window window, CallbackInfo ci) {
		long h = Cursors.handle();
		if (h == 0) return;
		GLFW.glfwSetCursor(window.getHandle(), h);
		ci.cancel();
	}
}
