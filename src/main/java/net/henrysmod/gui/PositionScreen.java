package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Verschiebe das kleine Giveaway-Fenster mit der Maus. */
public class PositionScreen extends Screen {
	private final Screen parent;
	private boolean dragging;
	private int offX, offY, lmx, lmy;

	public PositionScreen(Screen parent) {
		super(Text.literal("Position"));
		this.parent = parent;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		lmx = mouseX;
		lmy = mouseY;
		Config cfg = Config.get();
		if (dragging) {
			cfg.gaX = mouseX - offX;
			cfg.gaY = mouseY - offY;
		}
		GiveawayHud.render(c, true);
		int x = GiveawayHud.rx, y = GiveawayHud.ry, w = GiveawayHud.rw;
		Ui.outline(c, x - 3, y - 3, w + 6, GiveawayHud.rh + 6, Ui.alpha(cfg.accent(), 0xCC));
		c.drawTextWithShadow(textRenderer, "✎", x + w - 10, y - 12, cfg.accent());
		c.drawCenteredTextWithShadow(textRenderer, "Ziehe das Fenster an die gewünschte Stelle · Esc = fertig", width / 2, height - 24, 0xFFFFFFFF);
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 0 && lmx >= GiveawayHud.rx && lmx < GiveawayHud.rx + GiveawayHud.rw
			&& lmy >= GiveawayHud.ry && lmy < GiveawayHud.ry + GiveawayHud.rh) {
			dragging = true;
			offX = lmx - GiveawayHud.rx;
			offY = lmy - GiveawayHud.ry;
			Ui.click();
		}
		return true;
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (dragging) {
			dragging = false;
			Config.save();
		}
		return true;
	}

	@Override
	public void close() {
		Config.save();
		client.setScreen(parent);
	}
}
