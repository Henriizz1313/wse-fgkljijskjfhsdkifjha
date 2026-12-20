package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Optional;

/** Icon vor deinem Namen (Chat und Tab-Liste). Kommt aus der Pixel-Schrift assets/henrysmod/font/name_icons.json. */
public final class NameIcon {
	public static final String[] DESIGNS = {"Stern", "Krone", "Herz", "Blitz", "Diamant", "Flamme", "Mond", "Schwert", "Totenkopf", "Schild",
		"Rabe", "Pfote", "Blatt", "Schneeflocke", "Note", "Blüte", "Auge", "Flügel", "Anker", "Block", "Pilz", "Kleeblatt", "Sonne", "Planet"};
	public static final int[] COLORS = {0xFFFFC21A, 0xFFFF8A1A, 0xFFFF3B3B, 0xFFFF5CC0, 0xFFB055FF, 0xFF6A7CFF,
		0xFF3DB7FF, 0xFF3CE6D8, 0xFF4AFF7A, 0xFFB8FF3D, 0xFFFFFFFF, 0xFF8A8A9A, 0xFFFFB7D5, 0xFFC8A2FF, 0xFFE8C88A, 0xFF5A5A6A};
	private static final StyleSpriteSource FONT = new StyleSpriteSource.Font(Identifier.of("henrysmod", "name_icons"));

	private NameIcon() {
	}

	/** Nur das Icon-Zeichen in der gewählten Farbe. */
	public static MutableText icon(int design, int color) {
		return icon(design, color, Config.get().iconGlow);
	}

	public static MutableText icon(int design, int color, boolean glow) {
		char ch = (char) ((glow ? 0xE100 : 0xE120) + Math.floorMod(design, DESIGNS.length));
		return Text.literal(String.valueOf(ch)).setStyle(Style.EMPTY.withFont(FONT).withColor(color & 0xFFFFFF).withBold(false).withItalic(false).withoutShadow());
	}

	public static MutableText icon() {
		Config c = Config.get();
		return icon(c.iconDesign, c.iconColor);
	}

	/** In F5: Icon und Name über dem eigenen Kopf (Minecraft zeigt den eigenen Namen sonst nicht). */
	public static void renderF5(net.minecraft.client.gui.DrawContext c, float partial) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cf = Config.get();
		if (!cf.iconOn || !cf.iconF5 || mc.player == null || mc.options.hudHidden || mc.options.getPerspective().isFirstPerson() || !License.ok()) return;
		if (mc.player.isInvisible() || mc.player.isSneaking() && false) return;
		net.minecraft.util.math.Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
		float yawDeg = mc.gameRenderer.getCamera().getYaw(), pitchDeg = mc.gameRenderer.getCamera().getPitch();
		double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
		double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		net.minecraft.util.math.Vec3d pos = mc.player.getLerpedPos(partial);
		double tx = pos.x, ty = pos.y + mc.player.getHeight() + 0.5, tz = pos.z;
		double dx = tx - cam.x, dy = ty - cam.y, dz = tz - cam.z;
		double zc = dx * fx + dy * fy + dz * fz;
		if (zc < 0.3) return;
		double xc = dx * rx + dz * rz, yc = dx * ux + dy * uy + dz * uz;
		int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
		double tanV = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0), tanH = tanV * w / (double) h;
		double sx = w / 2.0 + xc / (zc * tanH) * w / 2.0, sy = h / 2.0 - yc / (zc * tanV) * h / 2.0;
		float scale = (float) Math.max(0.5, Math.min(2.2, 0.025 / (zc * tanV) * h * 1.6));
		Text line = Text.empty().append(icon()).append(Text.literal(" " + myName()));
		var tr = mc.textRenderer;
		int tw = tr.getWidth(line);
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate((float) sx, (float) sy);
		m.scale(scale, scale);
		c.fill(-tw / 2 - 2, -1, tw / 2 + 2, 9, 0x40000000);
		c.drawText(tr, line, -tw / 2, 0, 0xFFFFFFFF, false);
		m.popMatrix();
	}

	private static String myName() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc == null || mc.getSession() == null ? null : mc.getSession().getUsername();
	}

	/** Setzt vor jedes Vorkommen deines Namens das Icon. Gibt den Text unverändert zurück, wenn aus oder nicht enthalten. */
	public static Text decorate(Text msg) {
		if (msg == null || !Config.get().iconOn || !License.ok()) return msg;
		String name = myName();
		if (name == null || name.isEmpty() || !msg.getString().contains(name)) return msg;
		MutableText out = Text.empty();
		MutableText ic = icon();
		msg.visit((style, s) -> {
			int from = 0, at;
			while ((at = s.indexOf(name, from)) >= 0) {
				if (at > from) out.append(Text.literal(s.substring(from, at)).setStyle(style));
				out.append(ic.copy());
				out.append(Text.literal(" ").setStyle(style));
				out.append(Text.literal(name).setStyle(style));
				from = at + name.length();
			}
			if (from < s.length()) out.append(Text.literal(s.substring(from)).setStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}
}
