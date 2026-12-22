package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Cosmetics;
import net.henrysmod.Online;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** Liste aller Mod-Nutzer: wer gerade online ist und wer die Mod schon einmal benutzt hat. */
public class OnlineScreen extends BaseScreen {
	private int scroll;

	public OnlineScreen(Screen parent) {
		super("Online", parent);
		pw = 420;
		ph = 280;
	}

	@Override
	protected void setup() {
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double h, double v) {
		scroll = Math.max(0, scroll - (int) Math.signum(v));
		return true;
	}

	private static String ago(long ms) {
		long m = ms / 60000;
		if (m < 60) return "vor " + Math.max(1, m) + " Min.";
		long h = m / 60;
		if (h < 48) return "vor " + h + " Std.";
		return "vor " + (h / 24) + " Tagen";
	}

	private static String cosText(Cosmetics.Profile p) {
		List<String> s = new ArrayList<>();
		add(s, Cosmetics.CAPES, p.cosCape);
		add(s, Cosmetics.WINGS, p.cosWings);
		add(s, Cosmetics.HEAD, p.cosHead);
		add(s, Cosmetics.EYES, p.cosEyes);
		add(s, Cosmetics.AURA, p.cosAura);
		add(s, Cosmetics.PETS, p.cosPet);
		add(s, Cosmetics.OVERLAYS, p.cosOverlay);
		for (Cosmetics.Item it : Cosmetics.accessories(p.cosAcc)) s.add(it.name());
		return s.isEmpty() ? "keine Cosmetics" : String.join(", ", s);
	}

	private static void add(List<String> s, Cosmetics.Item[] items, String id) {
		Cosmetics.Item it = Cosmetics.find(items, id);
		if (it != null) s.add(it.name());
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Mod-Nutzer");
		Config cfg = Config.get();
		toggle(c, px + 20, py + 38, 190, 20, "Cosmetics teilen", cfg.onlineCos, () -> {
			cfg.onlineCos = !cfg.onlineCos;
			Config.save();
		});
		List<Online.Player> all = Online.all();
		long on = all.stream().filter(Online::isOnline).count();
		text(c, on + " online, " + all.size() + " insgesamt", px + 224, py + 44, 0xFFAAAAB8);
		String st = Online.status();
		if (!st.isEmpty()) text(c, st, px + 20, py + 66, 0xFFFF9060);
		if (!cfg.onlineCos) {
			text(c, "Aus: Du siehst keine Cosmetics anderer und andere sehen deine nicht.", px + 20, py + 80, 0xFF777788);
			return;
		}
		List<Online.Player> sorted = new ArrayList<>(all);
		sorted.sort((a, b) -> Boolean.compare(Online.isOnline(b), Online.isOnline(a)));
		int rowH = 30, y0 = py + 82, vis = (py + ph - 12 - y0) / rowH;
		scroll = Math.min(scroll, Math.max(0, sorted.size() - vis));
		for (int i = 0; i < vis && i + scroll < sorted.size(); i++) {
			Online.Player p = sorted.get(i + scroll);
			int y = y0 + i * rowH;
			boolean onl = Online.isOnline(p);
			Ui.rrad(c, px + 16, y, pw - 32, rowH - 4, 6, 0xE616161E);
			Ui.rrad(c, px + 24, y + 9, 8, 8, 4, onl ? 0xFF4ADE80 : 0xFF55556A);
			text(c, p.name(), px + 40, y + 5, 0xFFFFFFFF);
			String right = onl ? "online" : ago(Online.agoMs(p));
			text(c, right, px + pw - 24 - textRenderer.getWidth(right), y + 5, onl ? 0xFF4ADE80 : 0xFF777788);
			String ct = cosText(p.cos());
			int max = pw - 72;
			if (textRenderer.getWidth(ct) > max) ct = textRenderer.trimToWidth(ct, max - 8) + "…";
			text(c, ct, px + 40, y + 15, 0xFF9999AA);
		}
	}
}
