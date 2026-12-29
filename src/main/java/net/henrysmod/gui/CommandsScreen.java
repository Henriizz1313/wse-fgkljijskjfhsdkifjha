package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.Util;

/** App „Commands“: beliebig viele Befehle speichern, ein Klick führt sie sofort aus. */
public class CommandsScreen extends BaseScreen {
	private static final int ROW = 40;
	private Config.Cmd edit;
	private boolean fresh;
	private TextFieldWidget name;
	private float scroll;
	private int target;
	private String done = "";
	private long doneMs;

	public CommandsScreen(Screen parent) {
		super("Commands", parent);
		pw = 224;
		ph = cfg.phone ? 404 : 330;
	}

	@Override
	protected void setup() {
		name = null;
		if (edit == null) return;
		name = makeField(px + 20, py + 92, pw - 40, 18, Lang.t("Name (z. B. Nach Hause)"));
		name.setText(edit.name);
		name.setMaxLength(24);
		name.setFocused(false);
		TextFieldWidget f = makeField(px + 20, py + 134, pw - 40, 18, "/home");
		f.setMaxLength(256);
		f.setText(edit.cmd);
	}

	private void open(Config.Cmd c, boolean isNew) {
		edit = c;
		fresh = isNew;
		clearAndInit();
	}

	private void finish(boolean save) {
		String cmd = field.getText().strip();
		if (save) {
			if (cmd.isEmpty()) return;
			edit.cmd = cmd;
			edit.name = name.getText().strip();
			if (fresh) {
				cfg.cmds.add(edit);
				target = 99999;
			}
			Config.save();
		}
		edit = null;
		clearAndInit();
	}

	/** Mit / am Anfang als Befehl, sonst ganz normal in den Chat. */
	public static boolean run(String cmd) {
		var nh = net.minecraft.client.MinecraftClient.getInstance().getNetworkHandler();
		cmd = cmd.strip();
		if (nh == null || cmd.isEmpty() || cmd.equals("/")) return false;
		if (cmd.startsWith("/")) nh.sendChatCommand(cmd.substring(1).strip());
		else nh.sendChatMessage(cmd);
		return true;
	}

	@Override
	protected void onScroll(double v) {
		target -= (int) Math.round(v * 34);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Commands");
		int x = px + 12, w = pw - 24, y0 = py + 40, h = ph - 40 - 36;
		if (edit != null) {
			centered(c, fresh ? "Neuer Befehl" : "Befehl ändern", px + pw / 2, py + 52, 0xFFFFFFFF);
			text(c, "Name", px + 20, py + 80, 0xFFB8B8CC);
			name.render(c, mx, my, delta);
			text(c, "Befehl", px + 20, py + 122, 0xFFB8B8CC);
			field.render(c, mx, my, delta);
			btn(c, px + 20, py + 166, 88, 20, "Abbrechen", () -> finish(false));
			primary(c, px + pw - 108, py + 166, 88, 20, "Speichern", () -> finish(true));
			return;
		}
		int max = Math.max(0, cfg.cmds.size() * ROW - h);
		target = Math.max(0, Math.min(max, target));
		scroll = glide(scroll, target);
		long now = Util.getMeasuringTimeMs();
		if (cfg.cmds.isEmpty()) {
			centeredFit(c, "Noch keine Befehle gespeichert.", px + pw / 2, y0 + 60, w, 0xFFD0D0DC);
			centeredFit(c, "Zum Beispiel /home, /spawn oder /ec", px + pw / 2, y0 + 74, w, 0xFF9C9CB0);
		}
		c.enableScissor(px + 2, y0 - 2, px + pw - 2, y0 + h);
		for (int i = 0; i < cfg.cmds.size(); i++) {
			Config.Cmd m = cfg.cmds.get(i);
			int y = y0 + i * ROW - Math.round(scroll);
			if (y + ROW < y0 || y > y0 + h) continue;
			int vy = Math.max(y, y0), vh = Math.min(y + ROW - 5, y0 + h) - vy;
			boolean in = my >= y0 && my < y0 + h;
			float hv = in ? hover(x, y, w, ROW - 5) : 0;
			boolean ran = now - doneMs < 900 && done.equals(m.cmd);
			Ui.card(c, x, y, w, ROW - 5, 10, hv);
			int col = ran ? 0xFF34C759 : cfg.accent();
			Ui.dot(c, x + 18, y + 17, Math.round(24 + 3 * hv), Ui.lerp(col, 0xFF000000, 0.25f));
			c.drawCenteredTextWithShadow(textRenderer, ran ? "✔" : "▶", x + 18, y + 13, 0xFFFFFFFF);
			boolean named = !m.name.isEmpty();
			textFit(c, named ? m.name : m.cmd, x + 36, named ? y + 8 : y + 13, w - 76, 0xFFFFFFFF);
			if (named) textFit(c, m.cmd, x + 36, y + 20, w - 76, 0xFFA8A8BC);
			if (vh <= 0) continue;
			addSelf(x, vy, w, vh, () -> {
				if (run(m.cmd)) {
					done = m.cmd;
					doneMs = Util.getMeasuringTimeMs();
				}
			});
			if (y < y0 - 8 || y + ROW > y0 + h + 12) continue;
			c.drawTextWithShadow(textRenderer, "✎", x + w - 34, y + 13, 0xFFC8C8D8);
			addSelf(x + w - 39, y + 6, 17, 22, () -> open(m, false));
			c.drawTextWithShadow(textRenderer, "×", x + w - 15, y + 13, 0xFFFF7A7A);
			addSelf(x + w - 21, y + 6, 17, 22, () -> {
				cfg.cmds.remove(m);
				Config.save();
			});
		}
		c.disableScissor();
		scrollbar(c, px + pw - 8, y0, h, scroll, max);
		primary(c, x, py + ph - 28, w, 21, "+ Befehl hinzufügen", () -> open(new Config.Cmd(), true));
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		boolean first = name != null && hit(px + 20, py + 92, pw - 40, 18), was = edit != null;
		boolean r = super.mouseClicked(click, doubled);
		if (was && edit != null && name != null) {
			name.setFocused(first);
			if (first) setFocused(name);
		}
		return r;
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (edit != null) {
			if (in.key() == 256) {
				finish(false);
				return true;
			}
			if (in.key() == 258) {
				boolean n = !name.isFocused();
				name.setFocused(n);
				field.setFocused(!n);
				setFocused(n ? name : field);
				return true;
			}
			if (in.key() == 257 || in.key() == 335) {
				finish(true);
				return true;
			}
		}
		return super.keyPressed(in);
	}
}
