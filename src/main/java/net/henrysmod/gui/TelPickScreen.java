package net.henrysmod.gui;

import net.henrysmod.Skins;
import net.henrysmod.Tel;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Kontakte anklicken und mit „Hinzufügen“ übernehmen: für Gruppen und für den laufenden Anruf. */
public class TelPickScreen extends BaseScreen {
	private final Supplier<List<Tel.Contact>> from;
	private final Consumer<List<Tel.Contact>> then;
	private final List<Tel.Contact> sel = new ArrayList<>();
	private int scroll;

	public TelPickScreen(Screen parent, Supplier<List<Tel.Contact>> from, Consumer<List<Tel.Contact>> then) {
		super("Hinzufügen", parent);
		this.from = from;
		this.then = then;
		pw = 224;
		ph = 404;
	}

	@Override
	protected void onScroll(double amount) {
		scroll -= (int) Math.signum(amount);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Hinzufügen");
		List<Tel.Contact> l = from.get();
		sel.retainAll(l);
		int cx = px + pw / 2, x = px + 12, w = pw - 24, max = Math.max(0, l.size() - 8);
		centeredFit(c, l.isEmpty() ? "Keine weiteren Kontakte" : "Klick deine Kontakte an", cx, py + 40, w, 0xFFA0A0B4);
		if (l.isEmpty()) centeredFit(c, "Speichere die Person zuerst als Kontakt.", cx, py + 54, w, 0xFFA0A0B4);
		scroll = Math.max(0, Math.min(max, scroll));
		for (int i = 0; i < Math.min(8, l.size()); i++) {
			Tel.Contact o = l.get(i + scroll);
			boolean on = sel.contains(o);
			int y = py + 56 + i * 33;
			Ui.card(c, x, y, w, 29, 8, on ? 1 : hover(x, y, w, 29) * 0.5f);
			Skins.head(c, o.name, x + 6, y + 6, 16);
			TelScreen.online(c, o.number, x + 21, y + 21);
			textFit(c, o.name, x + 28, y + 5, w - 56, 0xFFFFFFFF);
			textFit(c, Tel.pretty(o.number), x + 28, y + 16, w - 56, 0xFFA0A0B4);
			Ui.dot(c, x + w - 15, y + 14, 13, on ? 0xFF34C759 : 0xFF4A4A5A);
			if (on) c.drawCenteredTextWithShadow(textRenderer, "✔", x + w - 15, y + 10, 0xFFFFFFFF);
			addSelf(x, y, w, 29, () -> {
				if (!sel.remove(o)) sel.add(o);
			});
		}
		if (max > 0) scrollbar(c, px + pw - 9, py + 56, 260, scroll, max);
		if (!l.isEmpty()) primary(c, px + 30, py + ph - 72, pw - 60, 24, net.henrysmod.Lang.t("Hinzufügen") + (sel.isEmpty() ? "" : " (" + sel.size() + ")"), sel.isEmpty() ? 0xFF5A5A68 : 0xFF34C759, () -> {
			if (sel.isEmpty()) return;
			then.accept(List.copyOf(sel));
			close();
		});
	}
}
