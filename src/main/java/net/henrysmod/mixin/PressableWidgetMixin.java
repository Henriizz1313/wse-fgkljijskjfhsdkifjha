package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.gui.RoundedUi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public class PressableWidgetMixin {
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void henrys$round(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Config cfg = Config.get();
		if (!Config.on("rounded") || cfg.roundRadius < 0.5f) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		boolean ok = mc.currentScreen != null
			&& ((cfg.roundAllButtons) || (cfg.roundMenu && mc.currentScreen instanceof GameMenuScreen));
		if (!ok) return;
		PressableWidget self = (PressableWidget) (Object) this;
		if (!(self instanceof ButtonWidget)) return;
		RoundedUi.button(ctx, mc.textRenderer, self.getX(), self.getY(), self.getWidth(), self.getHeight(),
			self.getMessage(), self.isHovered(), self.active, cfg.roundRadius);
		ci.cancel();
	}
}
