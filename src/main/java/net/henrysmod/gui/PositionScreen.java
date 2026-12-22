package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Verschiebe das kleine Giveaway- oder Auktions-Fenster mit der Maus. */
public class PositionScreen extends Screen {
	private final Screen parent;
	private boolean dragging;
	private int offX, offY, lmx, lmy;
	private final boolean auction;

	public PositionScreen(Screen parent) {
		this(parent, false);
	}

	public PositionScreen(Screen parent, boolean auction) {
		super(Text.literal("Position"));
		this.auction = auction;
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
			int nx = Math.max(0, mouseX - offX), ny = Math.max(0, mouseY - offY);
			if (auction) {
				cfg.auX = nx;
				cfg.auY = ny;
			} else {
				cfg.gaX = nx;
				cfg.gaY = ny;
			}
		}
		if (auction) AuctionHud.render(c, true);
		else GiveawayHud.render(c, true);
		int x = rx(), y = ry(), w = rw();
		Ui.outline(c, x - 3, y - 3, w + 6, rh() + 6, Ui.alpha(cfg.accent(), 0xCC));
		c.drawTextWithShadow(textRenderer, "✎", x + w - 10, y - 12, cfg.accent());
		c.drawCenteredTextWithShadow(textRenderer, "Ziehe das Fenster an die gewünschte Stelle · Esc = fertig", width / 2, height - 24, 0xFFFFFFFF);
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 0 && lmx >= rx() && lmx < rx() + rw() && lmy >= ry() && lmy < ry() + rh()) {
			dragging = true;
			offX = lmx - rx();
			offY = lmy - ry();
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

	private int rx() {
		return auction ? AuctionHud.rx : GiveawayHud.rx;
	}

	private int ry() {
		return auction ? AuctionHud.ry : GiveawayHud.ry;
	}

	private int rw() {
		return auction ? AuctionHud.rw : GiveawayHud.rw;
	}

	private int rh() {
		return auction ? AuctionHud.rh : GiveawayHud.rh;
	}
}
