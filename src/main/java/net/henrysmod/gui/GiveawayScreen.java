package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Giveaway;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;

import java.util.List;

public class GiveawayScreen extends BaseScreen {
	private TextFieldWidget fee;

	public GiveawayScreen(Screen parent) {
		super("Giveaways", parent);
		ph = 306;
	}

	@Override
	protected void setup() {
		if (!cfg.gaItem.isEmpty()) {
			fee = makeField(px + 20, py + 128, 200, 18, "Gebühr, z.B. 5k oder 2.5m");
			fee.setText(cfg.gaFee);
			fee.setChangedListener(t -> cfg.gaFee = t);
		} else fee = null;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Giveaways");
		if (cfg.gaItem.isEmpty()) {
			int gx = px + pw / 2 - 40, gy = py + 70;
			boolean hv = hit(gx - 10, gy - 10, 100, 100);
			if (hv) Ui.rr(c, gx - 12, gy - 12, 104, 104, Ui.alpha(cfg.accent(), 0x55));
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(gx, gy);
			c.getMatrices().scale(5f, 5f);
			Ui.gift(c, 0, 0);
			c.getMatrices().popMatrix();
			add(gx - 10, gy - 10, 100, 100, () -> client.setScreen(new InvItemPickerScreen(this)));
			centered(c, "Klicke auf das Geschenk und wähle ein Item aus deinem Inventar", px + pw / 2, py + 190, 0xFFAAAAB8);
			btn(c, px + pw / 2 - 90, py + 216, 180, 20, "Giveaway simulieren", this::simulate);
			return;
		}
		ItemStack prize = Giveaway.prize();
		c.drawItem(prize, px + 20, py + 38);
		c.drawStackOverlay(textRenderer, prize, px + 20, py + 38);
		if (hit(px + 20, py + 38, 16, 16)) tooltipStack = prize;
		text(c, "Preis: " + prize.getName().getString() + " x" + cfg.gaCount, px + 42, py + 42, 0xFFFFFFFF);
		btn(c, px + pw - 90, py + 38, 70, 18, "Ändern", () -> client.setScreen(new InvItemPickerScreen(this)));

		slider(c, "dur", px + 20, py + 68, 200, "Zeit zum Bezahlen", 10f, 900f, cfg.gaDuration,
			v -> cfg.gaDuration = Math.round(v), v -> (Math.round(v) / 60) + ":" + String.format("%02d", Math.round(v) % 60) + " min");
		slider(c, "min", px + 240, py + 68, 200, "Minimum Entries", 1f, 50f, cfg.gaMin,
			v -> cfg.gaMin = Math.round(v), v -> String.valueOf(Math.round(v)));

		text(c, "Gebühr zum Mitmachen", px + 20, py + 114, 0xFFDDDDEE);
		fee.render(c, mx, my, delta);
		toggle(c, px + 240, py + 112, 200, 18, "Name bei Klick kopieren", cfg.gaCopy, () -> cfg.gaCopy = !cfg.gaCopy);
		toggle(c, px + 240, py + 134, 200, 18, "Overlay anzeigen", cfg.gaHud, () -> cfg.gaHud = !cfg.gaHud);
		btn(c, px + 20, py + 160, 200, 20, "Overlay-Position  ✎", () -> client.setScreen(new PositionScreen(this)));
		btn(c, px + 20, py + 186, 200, 20, "Giveaway simulieren", this::simulate);

		if (Giveaway.active) {
			btn(c, px + 240, py + 160, 200, 22, "Zum laufenden Giveaway", () -> client.setScreen(new GiveawayRunScreen()));
			btn(c, px + 240, py + 186, 200, 20, "Giveaway stoppen", Giveaway::stop);
		} else if (net.henrysmod.Auction.live()) {
			text(c, "Erst die laufende Auktion beenden.", px + 240, py + 168, 0xFFFFB060);
		} else {
			btn(c, px + 240, py + 160, 200, 26, "Giveaway starten", () -> {
				Config.save();
				Giveaway.start();
				client.setScreen(new GiveawayRunScreen());
			});
		}
		text(c, "Zahlungen werden im Chat erkannt: \"Du hast $1 von Name erhalten.\"", px + 20, py + 226, 0xFF777788);
		text(c, "Anderes Format? Das Muster 'gaRegex' steht in config/henrysmod.json.", px + 20, py + 240, 0xFF777788);
		text(c, "Klick auf das Overlay im Spiel öffnet das große Giveaway-Fenster.", px + 20, py + 254, 0xFF777788);
	}

	private void simulate() {
		java.util.List<String> names = new java.util.ArrayList<>(List.of("Steve", "Alex", "Notch", "Dream", "Technoblade", "Jeb_", "Dinnerbone", "Grumm"));
		if (client.player != null) names.add(client.player.getName().getString());
		client.setScreen(new WinnerScreen(names, this));
	}
}
