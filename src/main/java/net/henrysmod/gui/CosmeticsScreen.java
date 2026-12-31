package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Cosmetics;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

/**
 * HENRIIZZ Cosmetics im Styles-Look: Kategorien links, Suche oben, große Karten in der Mitte,
 * rechts dein Skin in 3D mit allem, was du trägst, plus die Einstellungen der Kategorie.
 */
public class CosmeticsScreen extends BaseScreen {
	private static final String[] TABS = {"Capes", "Flügel", "Kopf", "Auren", "Pets", "Overlays", "Accessoires", "Avatare"};
	private static final int SIDE = 148, RW = 178, CW = 82, CH = 118, GAP = 8;
	private static final int[] PALETTE = {0, 0xFF3B3B, 0xFF8A1A, 0xFFD21A, 0x7CFF4A, 0x1ED27A, 0x1AD6C8, 0x3DB7FF, 0x2F5BFF, 0x9B4DFF, 0xFF3DD2, 0xFF8AB8, 0xFFFFFF, 0x2A2A30};
	private static int tab;
	private static String query = "";
	private float rot = 150f; // leicht von hinten, damit Cape und Flügel sofort sichtbar sind
	private int lastMx;
	private int bx, by, bw, bh;
	private int scroll, maxScroll;
	private float scrollAnim;
	private TextFieldWidget search;
	/** Avatar-Karten, die nach dem Zeichnen eine 3D-Figur bekommen: {x, y, w, h, index}. */
	private final java.util.List<int[]> avatarSlots = new java.util.ArrayList<>();

	/** Karte mit deinem Skin in 3D: Fläche der Karte, Cosmetic und Art (0 = ganze Figur, 1 = Kopf nah, 2 = Rücken). */
	private record Live(int x, int y, int w, int h, Cosmetics.Item it, int kind, int cat) {}

	private final java.util.List<Live> live = new java.util.ArrayList<>(), tabLive = new java.util.ArrayList<>();
	/** Cape-Bilder, die schon geladen sind. Pro Bild wird höchstens eins neu geladen, damit nichts ruckelt. */
	private static final java.util.Set<String> LOADED = new java.util.HashSet<>();
	private int loadBudget;
	private float partScale = 1f;
	/** Höhe der Themen-Überschrift und der Themen-Leiste. */
	private static final int HEAD_H = 24, CHIP_H = 25;
	private int jumped = -1;

	public CosmeticsScreen(Screen parent) {
		super("Cosmetics", parent);
		pw = 600;
		ph = 352;
	}

	@Override
	protected void init() {
		pw = 600;
		ph = 352;
		super.init();
		fill();
		search = makeField(px + pw - 190, py + 9, 150, 16, "Suchen ... (z.B. Drache)");
		search.setText(query);
		search.setChangedListener(t -> {
			query = t;
			scroll = 0;
		});
	}

	@Override
	protected void onScroll(double amount) {
		scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.round(amount * 40)));
	}

	private static Cosmetics.Item[] listOf(int t) {
		return switch (t) {
			case 0 -> Cosmetics.CAPES;
			case 1 -> Cosmetics.WINGS;
			case 2 -> Cosmetics.HEAD;
			case 3 -> Cosmetics.AURA;
			case 4 -> Cosmetics.PETS;
			case 5 -> Cosmetics.OVERLAYS;
			case 6 -> Cosmetics.ACCESSORIES;
			default -> new Cosmetics.Item[0];
		};
	}

	private java.util.List<Cosmetics.Item> list() {
		java.util.List<Cosmetics.Item> out = new java.util.ArrayList<>();
		String q = query.trim().toLowerCase();
		for (Cosmetics.Item it : listOf(tab))
			if (q.isEmpty() || net.henrysmod.Lang.t(it.name()).toLowerCase().contains(q) || it.name().toLowerCase().contains(q) || groupName(net.henrysmod.CosGroups.of(tab, it.id())).toLowerCase().contains(q)) out.add(it);
		return out;
	}

	private static String groupName(int g) {
		return net.henrysmod.Lang.t(net.henrysmod.CosGroups.ALL[g].name());
	}

	private String currentOf(int t) {
		return switch (t) {
			case 0 -> cfg.cosCape;
			case 1 -> cfg.cosWings;
			case 2 -> cfg.cosHead;
			case 3 -> cfg.cosAura;
			case 4 -> cfg.cosPet;
			case 5 -> cfg.cosOverlay;
			case 6 -> cfg.cosAcc;
			default -> "";
		};
	}

	private void setOf(int t, String id) {
		switch (t) {
			case 0 -> cfg.cosCape = id;
			case 1 -> cfg.cosWings = id;
			case 2 -> cfg.cosHead = id;
			case 3 -> cfg.cosAura = id;
			case 4 -> cfg.cosPet = id;
			case 5 -> cfg.cosOverlay = id;
			case 6 -> cfg.cosAcc = id;
			default -> {
			}
		}
		Config.save();
	}

	/** Liegt das Teil gerade an? Bei Accessoires können es mehrere sein. */
	private boolean worn(int t, String id) {
		return t == 6 ? Cosmetics.accessories(cfg.cosAcc).stream().anyMatch(i -> i.id().equals(id)) : id.equals(currentOf(t));
	}

	private void small(DrawContext c, String s, int cx, int y, int maxW, int color) {
		net.minecraft.text.Text t = fit(s, maxW);
		c.drawCenteredTextWithShadow(textRenderer, t, cx, y, color);
	}

	private int gridX() {
		return px + SIDE + 16;
	}

	private int gridW() {
		return pw - SIDE - RW - 34;
	}

	private int cols() {
		return Math.max(1, (gridW() + GAP) / (CW + GAP));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		int acc = cfg.accent();
		avatarSlots.clear();
		live.clear();
		tabLive.clear();
		loadBudget = 1;
		if (cfg.phone) {
			phone(c, delta);
			return;
		}
		bob = 0;
		// ---- Kopfzeile ----
		btn(c, px + 10, py + 8, 54, 18, "‹ Zurück", this::close);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + 74, py + 10);
		c.getMatrices().scale(1.5f, 1.5f);
		c.drawTextWithShadow(textRenderer, "HENRIIZZ", 0, 0, acc);
		c.drawTextWithShadow(textRenderer, " Cosmetics", textRenderer.getWidth("HENRIIZZ"), 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		search.render(c, mx, my, delta);
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));

		// ---- Kategorien links ----
		int sx = px + 8, sy = py + 38, sh = ph - 38 - 40;
		Ui.card(c, sx, sy, SIDE, sh, 9, 0f);
		c.drawCenteredTextWithShadow(textRenderer, tx("KATEGORIEN"), sx + SIDE / 2, sy + 6, Ui.alpha(acc, 0xEE));
		// Knöpfe so hoch wie möglich, damit die Vorschauen gut zu sehen sind
		int row = Math.max(20, Math.min(38, (sh - 38) / TABS.length - 3));
		for (int i = 0; i < TABS.length; i++) {
			final int ti = i;
			int y = sy + 20 + i * (row + 3), iw = Math.max(26, row + 4);
			boolean sel = tab == i, hv = hit(sx + 4, y, SIDE - 8, row);
			if (sel) Ui.rgrad(c, sx + 4, y, SIDE - 8, row, 7, Ui.alpha(acc, 0xE0), Ui.alpha(acc, 0x88));
			else Ui.rrad(c, sx + 4, y, SIDE - 8, row, 7, hv ? 0x26FFFFFF : 0x10FFFFFF);
			Ui.glowDot(c, sx + 7 + iw / 2, y + row / 2, row + 14, sel ? 0x50FFFFFF : Ui.alpha(acc, hv ? 0x60 : 0x38));
			tabIcon(c, i, sx + 7, y, iw, row);
			String cnt = String.valueOf(i == 7 ? cfg.avatars.size() : listOf(i).length);
			int cw = textRenderer.getWidth(cnt), lx = sx + 12 + iw, ly = y + row / 2 - 4;
			c.drawTextWithShadow(textRenderer, fit(TABS[i], sx + SIDE - 24 - cw - lx), lx, ly, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, cnt, sx + SIDE - 10 - cw, ly, sel ? 0xFFE8E8F2 : 0xFF9999AA);
			if (i < 7 && !currentOf(i).isEmpty()) Ui.rrad(c, sx + SIDE - 18 - cw, ly + 2, 5, 5, 2, 0xFF5EE6B4);
			add(sx + 4, y, SIDE - 8, row, () -> {
				tab = ti;
				scroll = 0;
			});
		}
		int total = 0;
		for (int i = 0; i < 7; i++) total += listOf(i).length;
		c.drawCenteredTextWithShadow(textRenderer, tx(total + " Cosmetics"), sx + SIDE / 2, sy + sh - 14, 0xFF777788);

		// ---- Karten in der Mitte ----
		int gx = gridX(), gy = py + 58, gw = gridW(), gh = ph - 58 - 40;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(gx, py + 38);
		c.getMatrices().scale(1.3f, 1.3f);
		c.drawTextWithShadow(textRenderer, tx(TABS[tab]), 0, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		java.util.List<Cosmetics.Item> items = list();
		String badge = tab == 7 ? cfg.avatars.size() + " gespeichert" : items.size() + " Stück";
		int bdx = gx + (int) (textRenderer.getWidth(tx(TABS[tab])) * 1.3f) + 8;
		Ui.rrad(c, bdx, py + 37, textRenderer.getWidth(badge) + 10, 13, 6, Ui.alpha(acc, 0x88));
		c.drawTextWithShadow(textRenderer, badge, bdx + 5, py + 40, 0xFFFFFFFF);
		String hint = tab == 7 ? "Klick = anlegen  ·  × = löschen" : tab == 6 ? "Du kannst mehrere gleichzeitig tragen" : "Klick = anlegen  ·  nochmal = ablegen";
		if (bdx + textRenderer.getWidth(badge) + 20 + textRenderer.getWidth(tx(hint)) < gx + gw) c.drawTextWithShadow(textRenderer, tx(hint), gx + gw - textRenderer.getWidth(tx(hint)), py + 40, 0xFF9999AA);
		if (tab == 7) avatars(c, gx, gy, gw, gh);
		else {
			java.util.List<net.henrysmod.CosGroups.Section> secs = net.henrysmod.CosGroups.sections(tab, items);
			int cols = cols(), cw = Math.min(CW + 34, (gw - (cols - 1) * GAP) / cols);
			// jedes Thema: Überschrift, darunter seine Karten
			int[] top = new int[secs.size() + 1];
			for (int i = 0; i < secs.size(); i++) top[i + 1] = top[i] + HEAD_H + (secs.get(i).items().size() + cols - 1) / cols * (CH + GAP) + 4;
			// Leiste mit allen Themen: Klick springt dorthin
			chips(c, secs, top, gx, gy, gw);
			gy += CHIP_H;
			gh -= CHIP_H;
			maxScroll = Math.max(0, top[secs.size()] - GAP - 4 - gh);
			scroll = Math.max(0, Math.min(maxScroll, scroll));
			scrollAnim = glide(scrollAnim, scroll);
			int off = Math.round(scrollAnim);
			if (items.isEmpty()) text(c, "Nichts gefunden für \"" + query + "\".", gx, gy + 6, 0xFFAAAABB);
			c.enableScissor(gx - 2, gy - 2, gx + gw + 2, gy + gh);
			for (int g = 0; g < secs.size(); g++) heading(c, secs.get(g), gx, gy + top[g] - off, gw, gy, gh);
			for (int g = 0; g < secs.size(); g++) for (int i = 0; i < secs.get(g).items().size(); i++) {
				Cosmetics.Item it = secs.get(g).items().get(i);
				int x = gx + (i % cols) * (cw + GAP), y = gy + top[g] + HEAD_H + (i / cols) * (CH + GAP) - off;
				if (y + CH < gy || y > gy + gh) continue;
				card(c, it, x, y, cw, gy, gh);
			}
			c.disableScissor();
		}
		if (maxScroll > 0) {
			int tx0 = gx + gw + 4, kh = Math.max(20, gh * gh / (gh + maxScroll)), ky = gy + Math.round((gh - kh) * Math.min(1f, scrollAnim / maxScroll));
			Ui.rrad(c, tx0, gy, 4, gh, 2, 0x30000000);
			Ui.rgrad(c, tx0, ky, 4, kh, 2, Ui.lerp(acc, 0xFFFFFFFF, 0.3f), acc);
		}

		// ---- Fußzeile ----
		int fy = py + ph - 30;
		btn(c, px + 10, fy, 130, 20, "Alles ausziehen", this::undress);
		btn(c, px + 146, fy, 130, 20, "Als Avatar speichern", () -> saveAvatar(Cosmetics.Profile.of(cfg)));
		share(c, px + 286, fy, 20, pw - 296);

		// ---- Avatar rechts ----
		bx = px + pw - RW - 10;
		by = py + 38;
		bw = RW;
		bh = ph - 38 - 40;
		Ui.card(c, bx, by, bw, bh, 9, 0f);
		int stageH = stageH();
		c.enableScissor(bx + 2, by + 2, bx + bw - 2, by + stageH);
		int rs = stageH * 7 / 5;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(bx + bw / 2f, by + stageH * 0.48f);
		c.getMatrices().rotate((float) (net.minecraft.util.Util.getMeasuringTimeMs() / 9000.0));
		Ui.tex(c, Ui.RAYS, -rs / 2, -rs / 2, rs, rs, 256, 256, Ui.alpha(acc, 0x38));
		c.getMatrices().popMatrix();
		Ui.glowDot(c, bx + bw / 2, by + stageH / 2, stageH, Ui.alpha(acc, 0x44));
		c.disableScissor();
		if (client.player == null) {
			GlintPreview.drawSkin(c, bx + bw / 2 - 30, by + 30, 60, 120);
			centered(c, "3D-Vorschau im Spiel", bx + bw / 2, by + stageH - 30, 0xFF9999AA);
		} else small(c, "Ziehen = drehen", bx + bw / 2, by + stageH - 10, bw - 10, 0xFF9999AA);
		if (hit(bx, by, bw, stageH) && HenrysMod.leftDown(client)) rot = (rot + (mx - lastMx) * 1.5f) % 360f;
		lastMx = mx;
		settings(c, bx + 8, by + stageH + 6, bw - 16, by + bh - 6);
	}

	/** Was auf den Kategorie-Knöpfen zu sehen ist: ein echtes Teil aus der Kategorie. */
	private static final String[] SHOW = {"galaxy", "phoenix", "bandana_classic", "glow_rings", "fox", "hearts", "katana_violet", ""};

	private void tabIcon(DrawContext c, int cat, int x, int y, int w, int h) {
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		Cosmetics.Item it = cat == 7 ? null : Cosmetics.find(listOf(cat), SHOW[cat]);
		int size = h - 2;
		if (cat == 0 || cat == 1) {
			float k = cat == 0 ? (h - 5) / 80f : w / 114f;
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + w / 2f, y + h / 2f + (cat == 1 ? 1 : 0));
			c.getMatrices().scale(k, k);
			if (cat == 0) capeIcon(c, it, 0, 0, t);
			else wingIcon(c, it, 0, 0, 118, t);
			c.getMatrices().popMatrix();
		} else if (cat == 4) {
			java.util.List<net.henrysmod.Models.Box> bx = new java.util.ArrayList<>();
			for (net.henrysmod.PetModels.Box b : net.henrysmod.PetModels.get(it.id()).boxes())
				bx.add(new net.henrysmod.Models.Box(b.group(), b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.color(), 0));
			IsoIcon.draw(c, "p:" + it.id() + ":0", bx, x + (w - size) / 2, y + 1, size);
		} else if (cat == 6) IsoIcon.draw(c, "s:" + it.id(), net.henrysmod.Models.sword(it.id()).model().boxes(), x + (w - size) / 2, y + 1, size, false, -140);
		else if (client.player != null) tabLive.add(new Live(x, y, w, h, it, cat == 2 ? 1 : 0, cat));
		else GlintPreview.drawSkin(c, x + w / 2 - h / 4, y + 1, h / 2, h - 2);
	}

	/** Leiste über den Karten: ein Symbol pro Thema, Klick springt dorthin. */
	private void chips(DrawContext c, java.util.List<net.henrysmod.CosGroups.Section> secs, int[] top, int x, int y, int w) {
		if (secs.isEmpty()) return;
		int now = 0;
		for (int i = 0; i < secs.size(); i++) if (scrollAnim >= top[i] - 40) now = i;
		if (scroll >= maxScroll && maxScroll > 0) for (int i = 0; i < secs.size(); i++) if (jumped == secs.get(i).group() && top[i] >= scroll) now = i;
		float step = Math.min(24f, w / (float) secs.size());
		int size = Math.min(20, (int) step - 1);
		for (int i = 0; i < secs.size(); i++) {
			net.henrysmod.CosGroups.Group g = net.henrysmod.CosGroups.ALL[secs.get(i).group()];
			int bx = x + Math.round(i * step), to = top[i], id = secs.get(i).group();
			boolean hv = hit(bx, y, size, 20);
			Ui.rrad(c, bx, y, size, 20, 6, i == now ? Ui.alpha(g.color(), 0xC0) : hv ? 0x40FFFFFF : 0x24FFFFFF);
			float k = Math.min(1f, (size - 2) / 16f);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(bx + size / 2f - 8 * k, y + 10 - 8 * k);
			c.getMatrices().scale(k, k);
			c.drawItem(new ItemStack(g.icon()), 0, 0);
			c.getMatrices().popMatrix();
			add(bx, y, size, 20, () -> {
				scroll = Math.min(maxScroll, to);
				jumped = id;
			});
		}
	}

	private void heading(DrawContext c, net.henrysmod.CosGroups.Section sec, int x, int y, int w, int gy, int gh) {
		if (y + HEAD_H < gy || y > gy + gh) return;
		net.henrysmod.CosGroups.Group g = net.henrysmod.CosGroups.ALL[sec.group()];
		Ui.rgrad(c, x, y, w, HEAD_H - 5, 7, Ui.alpha(g.color(), 0x70), Ui.alpha(g.color(), 0x18));
		c.drawItem(new ItemStack(g.icon()), x + 5, y + 1);
		String n = groupName(sec.group()), cnt = String.valueOf(sec.items().size());
		c.drawTextWithShadow(textRenderer, fit(n, w - 50), x + 26, y + 6, 0xFFFFFFFF);
		c.drawTextWithShadow(textRenderer, cnt, x + w - 8 - textRenderer.getWidth(cnt), y + 6, 0xFFD8D8E4);
	}

	private void card(DrawContext c, Cosmetics.Item it, int x, int y, int cw, int gy, int gh) {
		int acc = cfg.accent();
		boolean sel = worn(tab, it.id());
		boolean hv = hit(x, y, cw, CH) && my >= gy && my < gy + gh;
		int col = it.color() | 0xFF000000;
		Ui.card(c, x, y, cw, CH, 9, sel ? 0f : hover(x, y, cw, CH));
		if (sel) {
			Ui.rgrad(c, x - 1, y - 1, cw + 2, CH + 2, 10, 0xFF5EE6B4, 0xFF2A9A78);
			Ui.rgrad(c, x, y, cw, CH, 9, 0xFF1C3A34, 0xFF101A1C);
		}
		// Bühne: farbiges Licht hinter dem Teil
		Ui.glowDot(c, x + cw / 2, y + (CH - 20) / 2, Math.min(cw, CH - 20) + 14, Ui.alpha(col, hv || sel ? 0x58 : 0x34));
		icon(c, it, x + cw / 2, y + (CH - 20) / 2, x, y, cw);
		Ui.hline(c, x + 8, y + CH - 20, cw - 16, col, col, 0x90);
		centeredFit(c, it.name(), x + cw / 2, y + CH - 14, cw - 8, sel ? 0xFF5EE6B4 : 0xFFFFFFFF);
		if (tab == 3 && "3d".equals(it.tex())) {
			Ui.rrad(c, x + 5, y + 5, 18, 10, 4, Ui.alpha(acc, 0xDD));
			c.drawTextWithShadow(textRenderer, "3D", x + 8, y + 6, 0xFFFFFFFF);
		}
		if (sel) {
			Ui.rrad(c, x + cw - 14, y + 4, 10, 10, 5, 0xFF5EE6B4);
			c.drawCenteredTextWithShadow(textRenderer, "✔", x + cw - 9, y + 5, 0xFF103020);
		}
		int ay = Math.max(y, gy), ah = Math.min(y + CH, gy + gh) - ay;
		if (ah > 0) add(x, ay, cw, ah, () -> setOf(tab, tab == 6 ? Cosmetics.toggleAccessory(cfg.cosAcc, it.id()) : sel ? "" : it.id()));
	}

	/** Handy: rechts die Einstellungen statt der Karten. */
	private static boolean panel;
	private int bob;

	/** Handy-Modus: dein Skin schwebt in der Mitte, die Cosmetics liegen links und rechts, unten die Kategorien. */
	private void phone(DrawContext c, float delta) {
		int acc = cfg.accent(), stage = 180;
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		btn(c, px + 10, py + 7, 24, 18, "‹", this::close);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + 42, py + 10);
		c.getMatrices().scale(1.4f, 1.4f);
		c.drawTextWithShadow(textRenderer, tx(TABS[tab]), 0, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		search.render(c, mx, my, delta);
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));
		share(c, px + 134, py + 8, 17, pw - 330);
		int gy = py + 58, gh = ph - 58 - 52, side = (pw - stage - 32) / 2;
		bw = stage;
		bx = tab == 7 ? px + pw - stage - 10 : px + (pw - stage) / 2;
		by = py + 36;
		bh = ph - 36 - 52;
		bob = (int) Math.round(Math.sin(t * 1.5) * 5);
		// Bühne: Lichtkranz, leuchtende Scheibe am Boden, Skin schwebt darüber
		int sh = stageH(), mx0 = bx + bw / 2, rs = sh * 6 / 5;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(mx0, by + sh * 0.5f);
		c.getMatrices().rotate((float) (t / 9));
		Ui.tex(c, Ui.RAYS, -rs / 2, -rs / 2, rs, rs, 256, 256, Ui.alpha(acc, 0x34));
		c.getMatrices().popMatrix();
		Ui.glowDot(c, mx0, by + sh / 2, sh, Ui.alpha(acc, 0x50));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(mx0, by + sh - 12);
		c.getMatrices().scale(1, 0.24f);
		for (int i = 0; i < 3; i++) {
			int d = 118 - i * 30 - bob;
			Ui.glowDot(c, 0, 0, d + 26, Ui.alpha(acc, 0x58));
			Ui.dot(c, 0, 0, d, Ui.alpha(Ui.lerp(acc, 0xFFFFFFFF, 0.25f * i), 0x30));
		}
		c.getMatrices().popMatrix();
		if (client.player == null) GlintPreview.drawSkin(c, mx0 - 40, by + 24 + bob, 80, 160);
		if (hit(bx, by, bw, sh) && HenrysMod.leftDown(client)) rot = (rot + (mx - lastMx) * 1.5f) % 360f;
		lastMx = mx;
		int ky = by + sh + 4, kw = (bw - 12) / 3;
		btn(c, bx + 2, ky, kw, 18, "Ausziehen", this::undress);
		btn(c, bx + 6 + kw, ky, kw, 18, "Speichern", () -> saveAvatar(Cosmetics.Profile.of(cfg)));
		if (tab != 7) btn(c, bx + 10 + 2 * kw, ky, kw, 18, panel ? "Karten" : "Optionen", () -> panel = !panel);
		if (tab == 7) avatars(c, px + 12, py + 38, pw - stage - 34, gh + 20);
		else {
			java.util.List<net.henrysmod.CosGroups.Section> secs = net.henrysmod.CosGroups.sections(tab, list());
			java.util.List<Cosmetics.Item> items = new java.util.ArrayList<>();
			int cols = Math.max(1, (side + GAP) / (CW + GAP)), cw = (side - (cols - 1) * GAP) / cols, per = panel ? cols : cols * 2;
			int[] top = new int[secs.size() + 1];
			for (int i = 0; i < secs.size(); i++) {
				top[i] = items.size() / per * (CH + GAP);
				items.addAll(secs.get(i).items());
			}
			chips(c, secs, top, px + 12, py + 32, side);
			maxScroll = Math.max(0, (items.size() + per - 1) / per * (CH + GAP) - GAP - gh);
			scroll = Math.max(0, Math.min(maxScroll, scroll));
			scrollAnim = glide(scrollAnim, scroll);
			if (items.isEmpty()) text(c, "Nichts gefunden für \"" + query + "\".", px + 14, gy + 6, 0xFFAAAABB);
			c.enableScissor(px + 4, gy - 2, px + pw - 4, gy + gh);
			for (int i = 0; i < items.size(); i++) {
				int k = i % per, y = gy + i / per * (CH + GAP) - Math.round(scrollAnim);
				if (y + CH < gy || y > gy + gh) continue;
				int x = k < cols ? px + 12 + k * (cw + GAP) : bx + bw + 8 + (k - cols) * (cw + GAP);
				card(c, items.get(i), x, y, cw, gy, gh);
			}
			c.disableScissor();
			if (panel) {
				Ui.card(c, bx + bw + 8, gy, side - 4, gh, 10, 0);
				settings(c, bx + bw + 18, gy + 10, side - 24, gy + gh - 8);
			}
			scrollbar(c, px + pw - 8, gy, gh, scrollAnim, maxScroll);
		}
		// Kategorien wie das Dock vom Handy
		int n = TABS.length, step = 46, dx = px + (pw - n * step) / 2, dy = py + ph - 46;
		Ui.rrad(c, dx - 8, dy, n * step + 16, 42, 14, 0x40FFFFFF);
		for (int i = 0; i < n; i++) {
			int k = i, x = dx + i * step + 4;
			boolean sel = tab == i;
			float hv = hover(x, dy + 2, 38, 38);
			Ui.rgrad(c, x + 2, dy + 3, 34, 28, 9, sel ? Ui.lerp(acc, 0xFFFFFFFF, 0.25f) : Ui.lerpA(0x40FFFFFF, 0x70FFFFFF, hv), sel ? acc : 0x22FFFFFF);
			tabIcon(c, i, x + 3, dy + 4, 32, 26);
			if (i < 7 && !currentOf(i).isEmpty()) Ui.dot(c, x + 35, dy + 5, 6, 0xFF34C759);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + 19, dy + 33);
			c.getMatrices().scale(0.62f, 0.62f);
			c.drawCenteredTextWithShadow(textRenderer, fit(TABS[i], 70), 0, 0, 0xFFFFFFFF);
			c.getMatrices().popMatrix();
			add(x - 2, dy, 42, 42, () -> {
				tab = k;
				scroll = 0;
			});
		}
	}

	/** Schalter für das gegenseitige Sehen. */
	private void share(DrawContext c, int x, int y, int h, int room) {
		int a = Math.min(178, room * 3 / 5), b = Math.min(116, room - a - 6);
		toggle(c, x, y, a, h, "Meine Cosmetics zeigen", cfg.onlineCos, () -> {
			cfg.onlineCos = !cfg.onlineCos;
			Config.save();
		});
		toggle(c, x + a + 6, y, b, h, "Andere sehen", cfg.onlineSee, () -> {
			cfg.onlineSee = !cfg.onlineSee;
			Config.save();
		});
	}

	private void undress() {
		Cosmetics.Profile keep = Cosmetics.Profile.of(cfg);
		new Cosmetics.Profile().apply(cfg);
		cfg.cosAuraColor = keep.cosAuraColor;
		cfg.cosAuraSize = keep.cosAuraSize;
		cfg.cosPetColor = keep.cosPetColor;
		cfg.cosPetSize = keep.cosPetSize;
		cfg.cosOvSpeed = keep.cosOvSpeed;
		cfg.cosOvStrength = keep.cosOvStrength;
		Config.save();
	}

	private int stageH() {
		if (cfg.phone) return bh - 26;
		return Math.min(210, bh - (tab == 3 ? 142 : 118));
	}

	/** Einstellungen der aktuellen Kategorie und Liste der angelegten Sachen (rechts unter der Figur). */
	private void settings(DrawContext c, int x, int y, int w, int bottom) {
		int acc = cfg.accent();
		switch (tab) {
			case 2 -> {
				toggle(c, x, y, w, 18, "Kopf-Sachen drehen", cfg.cosHeadSpin, () -> {
					cfg.cosHeadSpin = !cfg.cosHeadSpin;
					Config.save();
				});
				y += 24;
			}
			case 3, 4 -> {
				boolean aura = tab == 3;
				text(c, aura ? "Aura-Farbe" : "Pet-Farbe", x, y, 0xFFDDDDEE);
				y += 11;
				int cur = aura ? cfg.cosAuraColor : cfg.cosPetColor;
				int sw = (w - 6 * 2) / 7;
				for (int i = 0; i < PALETTE.length; i++) {
					int cx = x + (i % 7) * (sw + 2), cy = y + (i / 7) * (sw + 2);
					int pc = PALETTE[i];
					boolean sel = pc == cur;
					Ui.rrad(c, cx - 1, cy - 1, sw + 2, sw + 2, 4, sel ? 0xFFFFFFFF : 0x40FFFFFF);
					if (pc == 0) {
						Ui.rrad(c, cx, cy, sw, sw, 3, 0xFF2A2A34);
						c.drawCenteredTextWithShadow(textRenderer, "A", cx + sw / 2, cy + sw / 2 - 4, 0xFFDDDDEE);
					} else Ui.rrad(c, cx, cy, sw, sw, 3, 0xFF000000 | pc);
					add(cx, cy, sw, sw, () -> {
						if (aura) cfg.cosAuraColor = pc;
						else cfg.cosPetColor = pc;
						Config.save();
					});
				}
				y += 2 * (sw + 2) + 4;
				textFit(c, aura ? "A = Originalfarbe · Farbe gilt für 3D-Auren" : "A = Originalfarbe", x, y, w, 0xFF9999AA);
				y += 12;
				slider(c, aura ? "auraSize" : "petSize", x, y, w, "Größe", 0.5f, aura ? 2f : 1.8f, aura ? cfg.cosAuraSize : cfg.cosPetSize, v -> {
					if (aura) cfg.cosAuraSize = v;
					else cfg.cosPetSize = v;
				}, BaseScreen::pct);
				y += 26;
				if (aura) {
					int hw = (w - 4) / 2;
					// 3D-Auren gibt es nur in F5, die Funken auch in der Ich-Ansicht
					Cosmetics.Item it = Cosmetics.find(Cosmetics.AURA, cfg.cosAura);
					boolean f5 = it != null && "3d".equals(it.tex());
					toggle(c, x, y, f5 ? w : hw, 18, "In F5", cfg.cosAuraF5, () -> {
						cfg.cosAuraF5 = !cfg.cosAuraF5;
						Config.save();
					});
					if (!f5) toggle(c, x + hw + 4, y, hw, 18, "Ich-Ansicht", cfg.cosAuraFP, () -> {
						cfg.cosAuraFP = !cfg.cosAuraFP;
						Config.save();
					});
					y += 24;
				}
			}
			case 5 -> {
				slider(c, "ovSpeed", x, y, w, "Schimmer-Tempo", 0.1f, 3f, cfg.cosOvSpeed, v -> {
					cfg.cosOvSpeed = v;
				}, BaseScreen::pct);
				y += 26;
				slider(c, "ovStrength", x, y, w, "Schimmer-Stärke", 0.1f, 2f, cfg.cosOvStrength, v -> {
					cfg.cosOvStrength = v;
				}, BaseScreen::pct);
				y += 26;
			}
			case 6 -> {
				btn(c, x, y, w, 18, "Schwert: " + (cfg.cosSwordSide ? "an der Seite (kurz)" : "auf dem Rücken"), () -> {
					cfg.cosSwordSide = !cfg.cosSwordSide;
					Config.save();
				});
				y += 24;
			}
			default -> {
			}
		}
		// angelegte Sachen als Chips (× = ablegen)
		if (y + 14 > bottom) return;
		text(c, "Angelegt", x, y, Ui.alpha(acc, 0xEE));
		y += 12;
		boolean any = false;
		record Worn(int cat, Cosmetics.Item it) {}
		java.util.List<Worn> worn = new java.util.ArrayList<>();
		// in der offenen Kategorie zuerst, Accessoires einzeln
		for (int i = -1; i < 7; i++) {
			int t = i < 0 ? tab : i;
			if (t > 6 || i == tab) continue;
			if (t == 6) for (Cosmetics.Item a : Cosmetics.accessories(cfg.cosAcc)) worn.add(new Worn(t, a));
			else {
				Cosmetics.Item it = Cosmetics.find(listOf(t), currentOf(t));
				if (it != null) worn.add(new Worn(t, it));
			}
		}
		for (int k = 0; k < worn.size(); k++) {
			int t = worn.get(k).cat();
			Cosmetics.Item it = worn.get(k).it();
			if (y + 13 > bottom || k < worn.size() - 1 && y + 28 > bottom) {
				if (y + 10 <= bottom) text(c, "+ " + (worn.size() - k) + " weitere", x + 3, y + 2, 0xFF9999AA);
				any = true;
				break;
			}
			any = true;
			final int ft = t;
			Ui.rrad(c, x, y, w, 13, 5, 0x40000000);
			Ui.rrad(c, x + 3, y + 4, 5, 5, 2, it.color() | 0xFF000000);
			c.drawTextWithShadow(textRenderer, fit((t == 6 ? "" : TABS[t] + ": ") + net.henrysmod.Lang.t(it.name()), w - 26), x + 11, y + 3, 0xFFDDDDEE);
			boolean dh = hit(x + w - 13, y, 13, 13);
			c.drawTextWithShadow(textRenderer, "×", x + w - 9, y + 3, dh ? 0xFFFF6A6A : 0xFF9999AA);
			add(x + w - 13, y, 13, 13, () -> setOf(ft, ft == 6 ? Cosmetics.toggleAccessory(cfg.cosAcc, it.id()) : ""));
			y += 15;
		}
		if (!any) text(c, "noch nichts", x, y, 0xFF777788);
	}

	// ------------------------------------------------------------ Avatare
	/** Avatare: gespeicherte Zusammenstellungen mit deinem Skin in 3D. Klick = anlegen, × = löschen. */
	private void avatars(DrawContext c, int gx, int gy, int gw, int gh) {
		java.util.List<Cosmetics.Profile> av = cfg.avatars;
		Cosmetics.Profile now = Cosmetics.Profile.of(cfg);
		int aw = 110, ah = 150;
		int cols = Math.max(1, (gw + GAP) / (aw + GAP));
		int n = av.size() + 1;
		int rows = (n + cols - 1) / cols;
		maxScroll = Math.max(0, rows * (ah + GAP) - GAP - gh);
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		scrollAnim = glide(scrollAnim, scroll);
		int off = Math.round(scrollAnim);
		c.enableScissor(gx - 2, gy - 2, gx + gw + 2, gy + gh);
		for (int i = 0; i < n; i++) {
			int x = gx + (i % cols) * (aw + GAP), y = gy + (i / cols) * (ah + GAP) - off;
			if (y + ah < gy || y > gy + gh) continue;
			int vy = Math.max(y, gy), vh = Math.min(y + ah, gy + gh) - vy;
			boolean hv = hit(x, y, aw, ah) && my >= gy && my < gy + gh;
			if (i == 0) {
				Ui.card(c, x, y, aw, ah, 9, hover(x, y, aw, ah));
				bigCentered(c, "+", x + aw / 2, y + 44, 3f, 0xFF5EE6B4);
				centered(c, "Speichern", x + aw / 2, y + ah - 34, 0xFFFFFFFF);
				centered(c, "aktuelle Cosmetics", x + aw / 2, y + ah - 21, 0xFF9999AA);
				if (vh > 0) add(x, vy, aw, vh, () -> saveAvatar(now));
				continue;
			}
			final int idx = i - 1;
			Cosmetics.Profile a = av.get(idx);
			boolean on = a.same(now);
			Ui.card(c, x, y, aw, ah, 9, hover(x, y, aw, ah));
			if (on) {
				Ui.rgrad(c, x - 1, y - 1, aw + 2, ah + 2, 10, 0xFF5EE6B4, 0xFF2A9A78);
				Ui.rgrad(c, x, y, aw, ah, 9, 0xFF1C3A34, 0xFF101A1C);
			}
			Ui.glowDot(c, x + aw / 2, y + 58, 120, Ui.alpha(cfg.accent(), 0x40));
			if (client.player != null) {
				if (y >= gy && y + ah - 30 <= gy + gh) avatarSlots.add(new int[]{x + 3, y + 3, aw - 6, ah - 34, idx});
			} else GlintPreview.drawSkin(c, x + aw / 2 - 22, y + 14, 44, 88);
			small(c, a.name, x + aw / 2, y + ah - 25, aw - 10, 0xFFFFFFFF);
			int cnt = Cosmetics.accessories(a.cosAcc).size();
			Cosmetics.Item[][] lists = {Cosmetics.CAPES, Cosmetics.WINGS, Cosmetics.HEAD, Cosmetics.AURA, Cosmetics.PETS, Cosmetics.OVERLAYS};
			String[] ids = {a.cosCape, a.cosWings, a.cosHead, a.cosAura, a.cosPet, a.cosOverlay};
			for (int k = 0; k < lists.length; k++) if (Cosmetics.find(lists[k], ids[k]) != null) cnt++;
			small(c, on ? "Angelegt" : cnt + " Teile · Klick = anlegen", x + aw / 2, y + ah - 13, aw - 10, on ? 0xFF5EE6B4 : 0xFF9999AA);
			if (vh > 0) add(x, vy, aw, vh, () -> {
				a.apply(cfg);
				Config.save();
			});
			int dx = x + aw - 16, dy = y + 3;
			if (dy >= gy && dy + 13 <= gy + gh) {
				boolean dh = hit(dx, dy, 13, 13);
				Ui.rrad(c, dx, dy, 13, 13, 4, dh ? 0xFFE0464E : 0x60000000);
				c.drawCenteredTextWithShadow(textRenderer, "×", dx + 7, dy + 3, 0xFFFFFFFF);
				add(dx, dy, 13, 13, () -> {
					av.remove(idx);
					Config.save();
				});
			}
		}
		c.disableScissor();
	}

	private void saveAvatar(Cosmetics.Profile p) {
		int k = 1;
		java.util.Set<String> names = new java.util.HashSet<>();
		for (Cosmetics.Profile a : cfg.avatars) names.add(a.name);
		while (names.contains("Avatar " + k)) k++;
		p.name = "Avatar " + k;
		cfg.avatars.add(p);
		Config.save();
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player == null) return;
		// Avatar-Karten: dein Skin mit den Cosmetics des Avatars
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		for (int[] sl : avatarSlots) {
			if (sl[4] >= cfg.avatars.size()) continue;
			int x1 = real(sl[0]), y1 = real(sl[1]), x2 = real(sl[0] + sl[2]), y2 = real(sl[1] + sl[3]);
			int size = Math.round(sl[3] * 0.4f * s);
			drawSpinning(c, x1, y1, x2, y2, size, (float) (160 + Math.sin(t * 0.6 + sl[4]) * 35), client.player, cfg.avatars.get(sl[4]));
		}
		partScale = s;
		drawLive(c, t);
		int stageH = stageH();
		int x1 = real(bx), y1 = real(by + 6 + bob), x2 = real(bx + bw), y2 = real(by + stageH - 4 + bob);
		Cosmetics.Item aura = Config.on("cosmetics") ? Cosmetics.find(Cosmetics.AURA, cfg.cosAura) : null;
		if (aura != null && "3d".equals(aura.tex())) aura = null; // 3D-Auren zeichnet die Figur selbst
		int size = Math.round(Math.min(cfg.phone ? 100 : 78, stageH * 0.37f) * s);
		float cx = (x1 + x2) / 2f, feet = (y1 + y2) / 2f + size * 0.9f, height = size * 1.9f, radius = size * 0.6f * Math.max(0.5f, cfg.cosAuraSize);
		if (aura != null) auraPreview(c, aura, cx, feet, height, radius, false);
		drawSpinning(c, x1, y1, x2, y2, size, rot, client.player);
		if (aura != null) auraPreview(c, aura, cx, feet, height, radius, true);
	}

	/** Name kürzen, damit er auf die Karte passt. */
	private net.minecraft.text.Text fit(String name, int w) {
		String n = net.henrysmod.Lang.t(name);
		if (textRenderer.getWidth(tx(n)) <= w) return tx(n);
		while (n.length() > 1 && textRenderer.getWidth(tx(n + "…")) > w) n = n.substring(0, n.length() - 1);
		return tx(n + "…");
	}

	private static Identifier ctex(String name) {
		return Identifier.of("henrysmod", "textures/cosmetic/" + name + ".png");
	}

	/** Vorschau auf der Karte: glattes 3D-Modell, Stoff oder dein eigener Skin mit dem Teil. (kx, ky, kw) = Karte. */
	private void icon(DrawContext c, Cosmetics.Item it, int cx, int cy, int kx, int ky, int kw) {
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		int size = Math.min(kw - 6, CH - 24);
		switch (tab) {
			case 0 -> capeIcon(c, it, cx, cy, t);
			case 1 -> wingIcon(c, it, cx, cy, kw, t);
			case 2 -> {
				net.henrysmod.Models.Model hm = net.henrysmod.Models.head(it.id());
				if (hm != null) IsoIcon.draw(c, "h:" + it.id(), hm.boxes(), cx - size / 2, cy - size / 2, size);
				else figure(c, it, kx, ky, kw, 1);
			}
			case 4 -> {
				java.util.List<net.henrysmod.Models.Box> bx = new java.util.ArrayList<>();
				for (net.henrysmod.PetModels.Box b : net.henrysmod.PetModels.get(it.id()).boxes())
					bx.add(new net.henrysmod.Models.Box(b.group(), b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), net.henrysmod.CosmeticFeature.recolor(b.color(), cfg.cosPetColor), 0));
				IsoIcon.draw(c, "p:" + it.id() + ":" + cfg.cosPetColor, bx, cx - size / 2, cy - size / 2, size);
			}
			case 6 -> {
				net.henrysmod.Models.Acc ac = net.henrysmod.Models.acc(it.id());
				net.henrysmod.Models.Sword sw = ac == null && !it.id().startsWith("minime_") ? net.henrysmod.Models.sword(it.id()) : null;
				if (ac != null) IsoIcon.draw(c, "a:" + it.id(), ac.model().boxes(), cx - size / 2, cy - size / 2, size, ac.anchor().equals("back") || ac.anchor().equals("diag"), ac.anchor().equals("diag") ? 35 : 0);
				else if (sw != null) IsoIcon.draw(c, "s:" + it.id(), sw.model().boxes(), cx - size / 2, cy - size / 2, size, false, -140);
				else figure(c, it, kx, ky, kw, 0);
			}
			default -> figure(c, it, kx, ky, kw, 0);
		}
	}

	private void figure(DrawContext c, Cosmetics.Item it, int kx, int ky, int kw, int kind) {
		if (client.player != null) live.add(new Live(kx + 2, ky + 2, kw - 4, CH - 24, it, kind, tab));
		else if (tab == 5) GlintPreview.drawOverlay(c, ctex(it.tex() + "_gui"), kx + kw / 2 - 24, ky, 48, CH - 20);
		else GlintPreview.drawSkin(c, kx + kw / 2 - 24, ky, 48, CH - 20);
	}

	/** Cape als wehender Stoff: feine Streifen mit Welle, Falten-Licht, Leucht-Ebene und Spangen. */
	private void capeIcon(DrawContext c, Cosmetics.Item it, int cx, int cy, double t) {
		if (!LOADED.contains(it.tex())) {
			if (loadBudget-- <= 0) return;
			LOADED.add(it.tex());
		}
		int w = 50, h = 80, y0 = cy - h / 2, n = 40, frame = Cosmetics.capeFrame(t);
		double ph = it.tex().hashCode() % 100 / 16.0;
		Ui.shadow(c, cx - w / 2 + 3, y0 + 6, w - 4, h - 4, 9, 0xA0000000);
		Identifier id = ctex(it.tex()), glow = ctex(it.tex() + "_glow");
		int gl = (Math.round((0.6f + 0.4f * (float) Math.sin(t * 1.8)) * 255) << 24) | 0xFFFFFF;
		int sh = h / n;
		for (int i = 0; i < n; i++) {
			float f = (i + 0.5f) / n, wave = (float) Math.sin(t * 2.1 + ph - f * 4.2);
			float sx = (0.90f + 0.10f * f) * (1f + 0.02f * wave * f), ox = 2.6f * f * wave;
			int g = Math.max(0, Math.min(255, Math.round(255 * (0.86f + 0.14f * (float) Math.cos(t * 2.1 + ph - f * 4.2 + 0.6)))));
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx + ox, y0 + i * sh);
			c.getMatrices().scale(sx, 1f);
			c.drawTexture(RenderPipelines.GUI_TEXTURED, id, -w / 2, 0, 0f, frame * Cosmetics.CAPE_H + Cosmetics.CAPE_H * i / (float) n, w, sh,
				Cosmetics.CAPE_W, Cosmetics.CAPE_H / n, Cosmetics.CAPE_W, Cosmetics.CAPE_H * Cosmetics.CAPE_FRAMES, 0xFF000000 | g << 16 | g << 8 | g);
			c.drawTexture(RenderPipelines.GUI_TEXTURED, glow, -w / 2, 0, 0f, frame * Cosmetics.CAPE_H + Cosmetics.CAPE_H * i / (float) n, w, sh,
				Cosmetics.CAPE_W, Cosmetics.CAPE_H / n, Cosmetics.CAPE_W, Cosmetics.CAPE_H * Cosmetics.CAPE_FRAMES, gl);
			c.getMatrices().popMatrix();
		}
		for (int k = -1; k <= 1; k += 2) {
			Ui.dot(c, cx + k * 18, y0 + 2, 7, 0xFF8A6420);
			Ui.dot(c, cx + k * 18, y0 + 1, 5, 0xFFFFDC80);
		}
	}

	/** Beide Flügel, die ruhig schlagen, mit Schatten und Leuchten. */
	private void wingIcon(DrawContext c, Cosmetics.Item it, int cx, int cy, int kw, double t) {
		Identifier id = ctex(it.tex()), glow = ctex(it.tex() + "_glow");
		float beat = (float) Math.sin(t * 2.4 + it.id().hashCode() % 7), sx = 0.86f + 0.14f * beat;
		int gl = (Math.round((0.65f + 0.35f * (float) Math.sin(t * 1.6)) * 255) << 24) | 0xFFFFFF, z = Math.min(58, kw / 2 - 1);
		for (int pass = 0; pass < 2; pass++)
			for (int side = -1; side <= 1; side += 2) {
				c.getMatrices().pushMatrix();
				c.getMatrices().translate(cx + side + (pass == 0 ? 2 : 0), cy + 4 + (pass == 0 ? 4 : 0));
				c.getMatrices().rotate((float) Math.toRadians(-side * 6 * beat));
				c.getMatrices().scale(sx, 1f);
				// linker Flügel: Bild gespiegelt ablesen
				int x = side > 0 ? 0 : -z, rw = side > 0 ? 128 : -128;
				float u = side > 0 ? 0f : 128f;
				c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, -z * 5 / 8, u, 0f, z, z, rw, 128, 128, 128, pass == 0 ? 0x70000000 : 0xFFFFFFFF);
				if (pass == 1) c.drawTexture(RenderPipelines.GUI_TEXTURED, glow, x, -z * 5 / 8, u, 0f, z, z, rw, 128, 128, 128, gl);
				c.getMatrices().popMatrix();
			}
	}

	/** Karten mit deinem Skin: Overlays, Auren, Bandanas, Halos und Mini-Me. */
	private void drawLive(DrawContext c, double t) {
		int gy = py + 58 + CHIP_H, gh = ph - 58 - 40 - CHIP_H;
		if (cfg.phone) c.enableScissor(real(px + 4), real(py + 56), real(px + pw - 4), real(py + ph - 52));
		else c.enableScissor(real(gridX()), real(gy), real(gridX() + gridW()), real(gy + gh));
		float keep = rot;
		for (Live l : live) drawOne(c, l, t);
		c.disableScissor();
		for (Live l : tabLive) drawOne(c, l, t);
		rot = keep;
		partScale = s;
	}

	private void drawOne(DrawContext c, Live l, double t) {
		Cosmetics.Profile p = new Cosmetics.Profile();
		boolean button = l.cat() == 7 || l.h() < 60;
		if (!button) p.cosAuraColor = cfg.cosAuraColor;
		p.cosAuraSize = 0.95f;
		p.cosHeadSpin = cfg.cosHeadSpin;
		p.cosOvSpeed = cfg.cosOvSpeed;
		p.cosOvStrength = cfg.cosOvStrength;
		String id = l.it() == null ? "" : l.it().id();
		switch (l.cat()) {
			case 2 -> p.cosHead = id;
			case 3 -> p.cosAura = id;
			case 5 -> p.cosOverlay = id;
			case 6 -> p.cosAcc = id;
			default -> p = Cosmetics.Profile.of(cfg);
		}
		int x1 = real(l.x()), y1 = real(l.y()), x2 = real(l.x() + l.w()), y2 = real(l.y() + l.h());
		int size = Math.round(l.h() * (l.kind() == 1 ? 0.88f : 0.40f) * s);
		float yaw = (float) ((l.cat() == 6 ? 150 : 0) + Math.sin(t * 0.8 + id.hashCode() % 13) * 32);
		boolean parts = l.cat() == 3 && !"3d".equals(l.it().tex());
		float cx = (x1 + x2) / 2f, feet = (y1 + y2) / 2f + size * 0.9f;
		rot = yaw;
		partScale = 0.62f * s * Math.min(1f, l.h() / 90f);
		if (parts) auraPreview(c, l.it(), cx, feet, size * 1.9f, size * 0.62f, false);
		drawSpinning(c, x1, y1, x2, y2, size, yaw, client.player, p, l.kind() == 1 ? 1.72f : 0f);
		if (parts) auraPreview(c, l.it(), cx, feet, size * 1.9f, size * 0.62f, true);
	}

	/** Beim Schließen die großen Cape-Bilder und Vorschauen wieder freigeben (das getragene Cape bleibt). */
	@Override
	public void removed() {
		super.removed();
		Cosmetics.Item own = Cosmetics.find(Cosmetics.CAPES, cfg.cosCape);
		for (String n : LOADED) {
			if (own != null && own.tex().equals(n)) continue;
			client.getTextureManager().destroyTexture(ctex(n));
			client.getTextureManager().destroyTexture(ctex(n + "_glow"));
		}
		LOADED.clear();
		IsoIcon.clear();
	}

	/**
	 * Aura in der Vorschau: berechnete Partikel um die Figur (hinten vor der Figur gezeichnet, vorne danach).
	 * Fallende Arten (Schnee, Blüten, Blätter) kommen von oben, die anderen steigen auf.
	 */
	private void auraPreview(DrawContext c, Cosmetics.Item it, float cx, float feet, float height, float radius, boolean front) {
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		String id = it.id();
		boolean falling = id.equals("snow") || id.equals("blizzard") || id.equals("sakura") || id.equals("leaves");
		boolean orbit = id.equals("magic") || id.equals("galaxy") || id.equals("rainbow") || id.equals("blizzard") || id.equals("void");
		int n = 26;
		float k = partScale;
		for (int i = 0; i < n; i++) {
			double seed = i * 2.399;
			double speed = id.equals("embers") ? 0.55 : id.equals("fireflies") ? 0.12 : 0.28;
			double ph = (t * speed + i / (double) n) % 1.0;
			double ang = seed + (orbit ? t * 1.6 : Math.sin(t * 0.5 + i) * 0.3) + Math.toRadians(rot);
			float depth = (float) Math.sin(ang);
			if ((depth > 0) != front) continue;
			float r = radius * (0.75f + 0.35f * (float) ((i * 0.618) % 1.0));
			float px = cx + (float) Math.cos(ang) * r;
			float py = falling ? feet - height * 1.05f + (float) ph * height * 1.05f : feet - (float) ph * height;
			if (id.equals("fireflies")) {
				px += (float) Math.sin(t * 1.3 + i) * radius * 0.3f;
				py = feet - height * (0.2f + 0.6f * (float) ((i * 0.37) % 1.0)) + (float) Math.sin(t * 0.9 + i) * 10 * k;
			}
			if (id.equals("sakura") || id.equals("leaves") || id.equals("snow")) px += (float) Math.sin(t * 2 + i) * 6 * k;
			float life = (float) Math.sin(ph * Math.PI);
			int alpha = Math.round(255 * life * (0.65f + 0.35f * (depth + 1) / 2));
			int col = cfg.cosAuraColor != 0 ? 0xFF000000 | cfg.cosAuraColor : it.color();
			if (id.equals("rainbow")) col = 0xFF000000 | java.awt.Color.HSBtoRGB((float) ((t * 0.15 + i / (double) n) % 1.0), 0.75f, 1f);
			if (id.equals("leaves")) col = new int[]{0xFFFF8A1A, 0xFFE0401A, 0xFFFFC21A}[i % 3];
			if (id.equals("notes")) col = new int[]{0xFF5CE1FF, 0xFFFF7AC8, 0xFFFFE066}[i % 3];
			if (id.equals("fire") && i % 3 == 0) col = 0xFFFFE066;
			int cc = Ui.alpha(col, Math.max(0, Math.min(255, alpha)));
			int sz = Math.max(2, Math.round((3 + (depth + 1) * 1.2f) * k));
			int x = Math.round(px), y = Math.round(py);
			switch (id) {
				case "snow", "blizzard" -> {
					c.fill(x - sz, y, x + sz + 1, y + 1, cc);
					c.fill(x, y - sz, x + 1, y + sz + 1, cc);
					c.fill(x - sz / 2, y - sz / 2, x - sz / 2 + 1, y - sz / 2 + 1, cc);
					c.fill(x + sz / 2, y + sz / 2, x + sz / 2 + 1, y + sz / 2 + 1, cc);
					c.fill(x - sz / 2, y + sz / 2, x - sz / 2 + 1, y + sz / 2 + 1, cc);
					c.fill(x + sz / 2, y - sz / 2, x + sz / 2 + 1, y - sz / 2 + 1, cc);
				}
				case "hearts" -> Ui.tex(c, Ui.HEART, x - sz, y - sz, sz * 2, sz * 2, 64, 64, cc);
				case "notes" -> {
					Ui.dot(c, x - sz / 2, y + sz, Math.max(3, sz), cc);
					c.fill(x, y - sz * 2, x + Math.max(1, sz / 3), y + sz, cc);
					c.fill(x, y - sz * 2, x + sz + 1, y - sz * 2 + Math.max(1, sz / 2), cc);
				}
				case "bubbles", "toxic" -> {
					for (int q = 0; q < 8; q++) {
						double a = q * Math.PI / 4;
						Ui.dot(c, x + (int) Math.round(Math.cos(a) * sz), y + (int) Math.round(Math.sin(a) * sz), Math.max(2, sz / 2), cc);
					}
				}
				case "sakura", "leaves" -> {
					int w = Math.max(2, Math.round(sz * (0.5f + Math.abs((float) Math.sin(t * 3 + i)))));
					// weiches Blatt, das sich beim Fallen dreht und kippt
					c.getMatrices().pushMatrix();
					c.getMatrices().translate(px, py);
					c.getMatrices().rotate((float) (t * 1.2 + i * 1.9));
					Ui.tex(c, Ui.CIRCLE, -w, -Math.max(2, sz / 2), w * 2, Math.max(4, sz), 64, 64, cc);
					c.getMatrices().popMatrix();
				}
				case "star", "glitter", "galaxy", "electric" -> {
					float tw = 0.5f + 0.5f * (float) Math.sin(t * 6 + i);
					int r2 = Math.max(2, Math.round(sz * (0.6f + tw)));
					c.fill(x - r2, y, x + r2 + 1, y + 1, cc);
					c.fill(x, y - r2, x + 1, y + r2 + 1, cc);
					Ui.glowDot(c, x, y, r2 * 4, Ui.alpha(col, alpha / 3));
				}
				default -> {
					Ui.glowDot(c, x, y, sz * 4, Ui.alpha(col, alpha / 4));
					Ui.dot(c, x, y, sz, cc);
				}
			}
		}
	}

	/** Spieler frei um 360° gedreht zeichnen (yaw in Grad, 0 = Blick zu dir). */
	static void drawSpinning(DrawContext c, int x1, int y1, int x2, int y2, int size, float yaw, net.minecraft.entity.LivingEntity e) {
		drawSpinning(c, x1, y1, x2, y2, size, yaw, e, null);
	}

	/** Wie oben, aber mit eigenen Cosmetics (für Avatar-Karten). */
	static void drawSpinning(DrawContext c, int x1, int y1, int x2, int y2, int size, float yaw, net.minecraft.entity.LivingEntity e, Cosmetics.Profile prof) {
		drawSpinning(c, x1, y1, x2, y2, size, yaw, e, prof, 0f);
	}

	/** 3D-Figur für die nächste Vorschau, null = die getragene. */
	static String figure;

	/** focus = Höhe in Blöcken, die in der Mitte des Bildes liegt (0 = Körpermitte). */
	static void drawSpinning(DrawContext c, int x1, int y1, int x2, int y2, int size, float yaw, net.minecraft.entity.LivingEntity e, Cosmetics.Profile prof, float focus) {
		float body = e.bodyYaw, y = e.getYaw(), pitch = e.getPitch(), lastHead = e.lastHeadYaw, head = e.headYaw;
		float a = 180f + yaw;
		e.bodyYaw = a;
		e.setYaw(a);
		e.setPitch(0f);
		e.headYaw = a;
		e.lastHeadYaw = a;
		float sc = e.getScale();
		org.joml.Vector3f off = new org.joml.Vector3f(0f, focus > 0 ? focus * sc : e.getHeight() / 2f + 0.0625f * sc, 0f);
		org.joml.Quaternionf q = new org.joml.Quaternionf().rotateZ((float) Math.PI);
		org.joml.Quaternionf cam = new org.joml.Quaternionf().rotateX((float) Math.toRadians(-8));
		q.mul(cam);
		@SuppressWarnings({"rawtypes", "unchecked"})
		net.minecraft.client.render.entity.EntityRenderer r = net.minecraft.client.MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(e);
		@SuppressWarnings("unchecked")
		net.minecraft.client.render.entity.state.EntityRenderState st = r.getAndUpdateRenderState(e, 1.0f);
		st.light = 0xF000F0;
		if (prof != null) net.henrysmod.CosmeticFeature.PREVIEW.put(st, prof);
		if (figure != null) net.henrysmod.FigureFeature.PREVIEW.put(st, figure);
		c.addEntity(st, size / sc, off, q, cam, x1, y1, x2, y2);
		e.bodyYaw = body;
		e.setYaw(y);
		e.setPitch(pitch);
		e.lastHeadYaw = lastHead;
		e.headYaw = head;
	}
}
