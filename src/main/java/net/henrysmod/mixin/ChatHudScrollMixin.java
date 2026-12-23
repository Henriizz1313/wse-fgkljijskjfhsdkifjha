package net.henrysmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.henrysmod.SlotGlide;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Wechsel-Animation: der Chat gleitet beim Scrollen, statt zeilenweise zu springen. */
@Mixin(ChatHud.class)
public abstract class ChatHudScrollMixin {
	@Shadow
	private int scrolledLines;

	@Shadow
	private int getLineHeight() {
		throw new AssertionError();
	}

	@Shadow
	private double getChatScale() {
		throw new AssertionError();
	}

	@Shadow
	public abstract int getVisibleLineCount();

	@Unique
	private float henrys$pos;
	@Unique
	private long henrys$ms;
	/** Während des Gleitens eine Zeile mehr zeichnen, damit oben keine Lücke entsteht. */
	@Unique
	private boolean henrys$more;

	@WrapMethod(method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V", require = 0)
	private void henrys$glide(DrawContext c, TextRenderer font, int tick, int mouseX, int mouseY, boolean focused, boolean other, Operation<Void> original) {
		long now = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (now - henrys$ms) / 1000f);
		henrys$ms = now;
		int real = scrolledLines;
		if (!focused || !SlotGlide.chat() || dt <= 0) henrys$pos = dt <= 0 && focused ? henrys$pos : real;
		else henrys$pos = real + (henrys$pos - real) * (float) Math.exp(-dt * 15);
		if (Math.abs(henrys$pos - real) < 0.015f || Math.abs(henrys$pos - real) > 60) henrys$pos = real;
		if (henrys$pos == real) {
			original.call(c, font, tick, mouseX, mouseY, focused, other);
			return;
		}
		double scale = getChatScale();
		int base = (int) Math.floor(henrys$pos), bottom = (int) Math.round(Math.floor((c.getScaledWindowHeight() - 40) / scale) * scale);
		float line = (float) (getLineHeight() * scale), part = henrys$pos - base;
		c.enableScissor(0, bottom - Math.round(getVisibleLineCount() * line), c.getScaledWindowWidth(), bottom);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(0, part * line);
		scrolledLines = Math.max(0, base);
		henrys$more = true;
		try {
			original.call(c, font, tick, mouseX, mouseY, focused, other);
		} finally {
			henrys$more = false;
			scrolledLines = real;
			c.getMatrices().popMatrix();
			c.disableScissor();
		}
	}

	@ModifyReturnValue(method = "getVisibleLineCount", at = @At("RETURN"), require = 0)
	private int henrys$count(int n) {
		return henrys$more ? n + 1 : n;
	}

	/** Neue Nachricht, während man oben liest: die Zeilen bleiben stehen. */
	@WrapMethod(method = "addVisibleMessage", require = 0)
	private void henrys$keep(ChatHudLine message, Operation<Void> original) {
		int before = scrolledLines;
		original.call(message);
		henrys$pos += scrolledLines - before;
	}
}
