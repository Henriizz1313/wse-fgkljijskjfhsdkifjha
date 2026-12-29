package net.henrysmod.gui;

import net.henrysmod.Lang;
import net.henrysmod.Messages;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.OrderedText;

import java.util.ArrayList;
import java.util.List;

/** Kleines Chatfenster mit einem Spieler: unten steht schon /msg Name, neue Nachrichten kommen direkt hier an. */
public class MsgChatScreen extends BaseScreen {
	private final String name;
	private float scroll;
	private int target;

	public MsgChatScreen(Screen parent, String name) {
		super("Chat", parent);
		this.name = name;
		pw = 224;
		ph = cfg.phone ? 404 : 206;
	}

	public boolean with(String n) {
		return n.equalsIgnoreCase(name);
	}

	private String start() {
		return "/msg " + name + " ";
	}

	@Override
	protected void setup() {
		if (!cfg.phone) {
			px = cfg.msgSide == 0 ? 8 : vw - pw - 8;
			py = Math.max(6, Math.min(vh - ph - 30, 26));
		}
		field = makeField(px + 10, py + ph - 27, pw - 48, 19, Lang.t("Nachricht"));
		field.setMaxLength(256);
		field.setText(start());
	}

	private void send() {
		if (Messages.send(field.getText())) {
			field.setText(start());
			target = 0;
		}
	}

	@Override
	protected void onScroll(double v) {
		target += (int) Math.round(v * 24);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		Messages.UNREAD.remove(name);
		btn(c, px + 8, py + 8, 20, 17, "‹", this::close);
		Messages.head(c, name, px + 34, py + 8, 17);
		c.drawTextWithShadow(textRenderer, name, px + 57, py + 13, 0xFFFFFFFF);
		btn(c, px + pw - 26, py + 8, 18, 17, "×", () -> client.setScreen(null));
		int y0 = py + 36, h = ph - 36 - 34, max = 142;
		List<Messages.Line> l = Messages.CHATS.getOrDefault(name, List.of());
		// von unten nach oben: die neueste Nachricht steht direkt über dem Feld
		int total = 0;
		List<List<OrderedText>> rows = new ArrayList<>();
		for (Messages.Line m : l) {
			List<OrderedText> t = textRenderer.wrapLines(styled(m.text(), cfg.font), max);
			rows.add(t);
			total += t.size() * 10 + 13;
		}
		int over = Math.max(0, total - h);
		target = Math.max(0, Math.min(over, target));
		scroll = glide(scroll, target);
		c.enableScissor(px + 2, y0, px + pw - 2, y0 + h);
		int y = y0 + h + Math.round(scroll);
		for (int i = l.size() - 1; i >= 0; i--) {
			Messages.Line m = l.get(i);
			int bh = rows.get(i).size() * 10 + 7, bw = 14;
			for (OrderedText t : rows.get(i)) bw = Math.max(bw, textRenderer.getWidth(t) + 14);
			y -= bh + 6;
			if (y > y0 + h || y + bh < y0) continue;
			int x = m.mine() ? px + pw - 10 - bw : px + 10;
			if (m.mine()) Ui.rgrad(c, x, y, bw, bh, 8, 0xFF3D9BFF, 0xFF2B78F0);
			else Ui.rrad(c, x, y, bw, bh, 8, 0xFF43434F);
			for (int k = 0; k < rows.get(i).size(); k++) c.drawText(textRenderer, rows.get(i).get(k), x + 7, y + 4 + k * 10, 0xFFFFFFFF, false);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(m.mine() ? x - 4 - textRenderer.getWidth(m.time()) * 0.7f : x + bw + 4, y + bh - 8);
			c.getMatrices().scale(0.7f, 0.7f);
			c.drawText(textRenderer, m.time(), 0, 0, 0xFF9A9AAC, false);
			c.getMatrices().popMatrix();
		}
		c.disableScissor();
		field.render(c, mx, my, delta);
		primary(c, px + pw - 33, py + ph - 27, 23, 19, "➤", 0xFF2B78F0, this::send);
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (in.key() == 257 || in.key() == 335) {
			send();
			return true;
		}
		return super.keyPressed(in);
	}
}
