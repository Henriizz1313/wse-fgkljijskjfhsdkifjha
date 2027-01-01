package net.henrysmod.gui;

import net.henrysmod.Advert;
import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;

import java.util.List;

/** Werbe-Nachricht für Giveaway oder Auktion selbst schreiben, mit Vorschau. */
public class AdvertScreen extends BaseScreen {
	private static final int GREY = 0xFFA6A6B8, GREEN = 0xFF7CF08C;
	private final boolean auction;
	private TextFieldWidget msg;

	public AdvertScreen(Screen parent, boolean auction) {
		super("Werbung", parent);
		this.auction = auction;
		pw = 480;
		ph = 250;
	}

	@Override
	protected void setup() {
		msg = makeField(px + 28, py + 66, pw - 56, 20, "Deine Nachricht");
		msg.setMaxLength(Advert.MAX);
		msg.setText(Advert.raw(auction));
		msg.setChangedListener(t -> Advert.set(auction, t));
	}

	private void insert(String k) {
		msg.write(k);
		msg.setFocused(true);
		setFocused(msg);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, auction ? "Werbung für Auktionen" : "Werbung für Giveaways");
		int x = px + 28, w = pw - 56;
		Ui.card(c, px + 14, py + 40, pw - 28, 92, 10, 0f);
		text(c, "Deine Nachricht", x, py + 51, 0xFFDDDDEE);
		msg.render(c, mx, my, delta);
		text(c, "Einfügen:", x, py + 106, GREY);
		String[] keys = Advert.keys(auction);
		int kx = x + textRenderer.getWidth(tx("Einfügen:")) + 8, kw = (x + w - kx - 6 * (keys.length - 1)) / keys.length;
		for (int i = 0; i < keys.length; i++) {
			String k = keys[i];
			btn(c, kx + i * (kw + 6), py + 101, kw, 18, k, () -> insert(k));
		}

		Ui.card(c, px + 14, py + 140, pw - 28, 62, 10, 0f);
		String t = Advert.text(auction), n = t.length() + " / " + Advert.MAX;
		text(c, t.startsWith("/") ? "So wird der Befehl gesendet" : "So steht es im Chat", x, py + 149, cfg.accent());
		text(c, n, x + w - textRenderer.getWidth(n), py + 149, t.length() >= Advert.MAX ? 0xFFFF6A6A : GREY);
		List<OrderedText> lines = textRenderer.wrapLines(styled(t, cfg.font), w);
		for (int i = 0; i < Math.min(3, lines.size()); i++) c.drawTextWithShadow(textRenderer, lines.get(i), x, py + 163 + i * 11, 0xFFFFFFFF);

		int by = py + ph - 38, bw = (pw - 28 - 16) / 3;
		btn(c, px + 14, by, bw, 24, "Zurücksetzen", () -> {
			Advert.set(auction, "");
			clearAndInit();
		});
		boolean sent = Advert.waiting();
		if (client.player != null) primary(c, px + 22 + bw, by, bw, 24, sent ? "Gesendet!" : "Jetzt senden", sent ? 0xFF2FA85A : 0xFF3A4A7A, () -> Advert.send(auction));
		primary(c, px + 30 + bw * 2, by, bw, 24, "Fertig", () -> {
			Config.save();
			close();
		});
	}
}
