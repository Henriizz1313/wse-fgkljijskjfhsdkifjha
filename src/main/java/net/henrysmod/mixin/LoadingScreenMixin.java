package net.henrysmod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.henrysmod.gui.Loading;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.ReconfiguringScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Ladebildschirm beim Verbinden, beim Serverwechsel und beim Betreten oder Speichern einer Welt. */
@Mixin(Screen.class)
public class LoadingScreenMixin {
	@Unique
	private static boolean henrys$mine(Screen s) {
		return (s instanceof ConnectScreen || s instanceof LevelLoadingScreen || s instanceof MessageScreen || s instanceof ReconfiguringScreen) && Loading.active();
	}

	@WrapOperation(method = "renderWithTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;renderBackground(Lnet/minecraft/client/gui/DrawContext;IIF)V"))
	private void henrys$background(Screen s, DrawContext c, int mx, int my, float delta, Operation<Void> op) {
		if (henrys$mine(s)) try {
			Text title = s.getTitle();
			float p = -1;
			if (s instanceof ConnectScreen cs) title = cs.status;
			else if (s instanceof LevelLoadingScreen ls) {
				title = Text.literal(net.henrysmod.Lang.t("Welt wird geladen"));
				if (ls.chunkLoadProgress != null && ls.chunkLoadProgress.hasProgress()) p = ls.loadProgress;
			}
			Loading.full(c, s.width, s.height, title, p, true);
			return;
		} catch (RuntimeException e) {
			Loading.fail(e);
		}
		op.call(s, c, mx, my, delta);
	}

	@WrapOperation(method = "renderWithTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;render(Lnet/minecraft/client/gui/DrawContext;IIF)V"))
	private void henrys$content(Screen s, DrawContext c, int mx, int my, float delta, Operation<Void> op) {
		if (!henrys$mine(s)) {
			op.call(s, c, mx, my, delta);
			return;
		}
		// nur die Knöpfe (Abbrechen, Trennen); Text und Fortschritt zeigt der Ladebildschirm
		for (var b : Screens.getButtons(s)) if (b instanceof ButtonWidget) {
			b.setPosition((s.width - b.getWidth()) / 2, s.height - 32);
			b.render(c, mx, my, delta);
		}
	}
}
