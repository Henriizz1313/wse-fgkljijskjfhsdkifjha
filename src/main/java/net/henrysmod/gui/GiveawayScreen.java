package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Giveaway;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class GiveawayScreen extends BaseScreen {
	private TextFieldWidget fee;

	public GiveawayScreen(Screen parent) {
		super("Giveaways", parent);
		ph = 300;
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
			int gx = px + pw / 2 - 36, gy = py + 70;
			boolean hv = hit(gx - 10, gy - 10, 92, 92);
			if (hv) Ui.rr(c, gx - 12, gy - 12, 96, 96, Ui.alpha(cfg.accent(), 0x55));
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(gx, gy);
			c.getMatrices().scale(6f, 6f);
			Ui.gift(c, 0, 0);
			c.getMatrices().popMatrix();
			add(gx - 10, gy - 10, 92, 92, () -> client.setScreen(new InvItemPickerScreen(this)));
			centered(c, "Klicke auf das Geschenk und wähle ein Item aus deinem Inventar", px + pw / 2, py + 180, 0xFFAAAAB8);
			return;
		}
		Item item = Registries.ITEM.get(Identifier.of(cfg.gaItem));
		ItemStack prize = new ItemStack(item, Math.max(1, cfg.gaCount));
		c.drawItem(prize, px + 20, py + 38);
		c.drawStackOverlay(textRenderer, prize, px + 20, py + 38);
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

		if (Giveaway.active) {
			btn(c, px + 240, py + 160, 200, 22, "Giveaway stoppen", Giveaway::stop);
			long s = Giveaway.remainingMs() / 1000;
			centered(c, "Läuft: " + (s / 60) + ":" + String.format("%02d", s % 60) + " · Teilnehmer: " + Giveaway.entrants.size() + "/" + cfg.gaMin, px + pw / 2, py + 202, cfg.accent());
		} else {
			btn(c, px + 240, py + 160, 200, 22, "Giveaway starten", () -> {
				Config.save();
				Giveaway.start();
				client.setScreen(null);
			});
		}
		text(c, "Zahlungen werden im Chat erkannt (Muster 'gaRegex' in config/henrysmod.json).", px + 20, py + 232, 0xFF777788);
		text(c, "Die Überschrift-Fenster siehst du auch ohne offene Menüs als kleines Overlay.", px + 20, py + 246, 0xFF777788);
	}
}
