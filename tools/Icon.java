import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.File;

/** Malt das Mod-Icon: sechseckiges Abzeichen mit einem H, dessen Querstrich ein Blitz ist. java tools/Icon.java */
public class Icon {
	static final int N = 1024;

	static Graphics2D g(BufferedImage i) {
		Graphics2D g = i.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		return g;
	}

	static BufferedImage img(int w, int h) {
		return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
	}

	/** Sechseck mit runden Ecken um die Mitte. */
	static Shape hex(double r, double round) {
		Path2D p = new Path2D.Double();
		double k = r - round;
		for (int i = 0; i < 6; i++) {
			double a = Math.PI / 3 * i - Math.PI / 2, x = 512 + Math.cos(a) * k, y = 512 + Math.sin(a) * k;
			if (i == 0) p.moveTo(x, y);
			else p.lineTo(x, y);
		}
		p.closePath();
		Area o = new Area(p);
		o.add(new Area(new BasicStroke((float) round * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(p)));
		return o;
	}

	static Shape poly(double... c) {
		Path2D p = new Path2D.Double();
		p.moveTo(c[0], c[1]);
		for (int i = 2; i < c.length; i += 2) p.lineTo(c[i], c[i + 1]);
		p.closePath();
		return p;
	}

	/** Zwei Balken, oben und unten schräg geschnitten, dazwischen der Blitz. */
	static Area letter() {
		Area h = new Area(poly(282, 300, 412, 236, 412, 724, 282, 788));
		h.add(new Area(poly(612, 300, 742, 236, 742, 724, 612, 788)));
		h.add(new Area(poly(412, 560, 540, 400, 540, 486, 612, 470, 612, 470, 484, 632, 484, 546, 412, 562)));
		return h;
	}

	static BufferedImage small(BufferedImage i, int s) {
		while (i.getWidth() > s) {
			int w = Math.max(s, i.getWidth() / 2);
			BufferedImage o = img(w, w);
			Graphics2D g = g(o);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(i, 0, 0, w, w, null);
			g.dispose();
			i = o;
		}
		return i;
	}

	static BufferedImage blur(BufferedImage i, int r) {
		float[] k = new float[r * 2 + 1];
		float s = 0;
		for (int a = -r; a <= r; a++) s += k[a + r] = (float) Math.exp(-a * a * 4.5 / r / r);
		for (int a = 0; a < k.length; a++) k[a] /= s;
		return new ConvolveOp(new Kernel(1, k.length, k)).filter(new ConvolveOp(new Kernel(k.length, 1, k)).filter(i, null), null);
	}

	static Color c(int rgb, int a) {
		return new Color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, a);
	}

	/** Abzeichen ohne Buchstabe; top/bot = Verlauf, edge = Rand, hi = Kante innen. */
	static BufferedImage body(int top, int bot, int edge, int hi) {
		BufferedImage o = img(N, N);
		Graphics2D g = g(o);
		g.setColor(c(edge, 255));
		g.fill(hex(472, 90));
		Shape in = hex(412, 62);
		g.setPaint(new GradientPaint(300, 110, c(top, 255), 720, 920, c(bot, 255)));
		g.fill(in);
		g.setClip(in);
		// geschliffene Flächen wie bei einem Edelstein
		g.setColor(new Color(255, 255, 255, 38));
		g.fill(poly(512, 512, 512, 60, 905, 286));
		g.fill(poly(512, 512, 512, 60, 119, 286));
		g.setColor(new Color(255, 255, 255, 18));
		g.fill(poly(512, 512, 119, 286, 119, 738));
		g.setColor(new Color(0, 0, 0, 34));
		g.fill(poly(512, 512, 905, 286, 905, 738));
		g.setColor(new Color(0, 0, 0, 62));
		g.fill(poly(512, 512, 905, 738, 512, 964));
		g.fill(poly(512, 512, 119, 738, 512, 964));
		g.setClip(null);
		g.setStroke(new BasicStroke(20));
		g.setPaint(new GradientPaint(0, 90, c(hi, 235), 0, 800, c(hi, 40)));
		g.draw(hex(398, 54));
		g.dispose();
		return o;
	}

	static BufferedImage text(Paint p, int shadow) {
		BufferedImage o = img(N, N);
		Graphics2D g = g(o);
		Area h = letter();
		if (shadow > 0) {
			g.setColor(new Color(10, 4, 24, shadow));
			g.setStroke(new BasicStroke(52, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(h);
			g.fill(h);
		}
		g.setPaint(p);
		g.setStroke(new BasicStroke(14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(h);
		g.fill(h);
		g.dispose();
		return o;
	}

	static BufferedImage glow(Color c, int r) {
		BufferedImage o = img(N, N);
		Graphics2D g = g(o);
		g.setColor(c);
		g.fill(hex(400, 90));
		g.dispose();
		return blur(small(o, 256), r);
	}

	public static void main(String[] a) throws Exception {
		String d = "src/main/resources/assets/henrysmod/";
		BufferedImage grey = body(0xFFFFFF, 0xB4B4B4, 0x2C2C2C, 0xFFFFFF), white = text(Color.WHITE, 150), glow = glow(new Color(255, 255, 255, 235), 24);
		for (int s : new int[]{48, 192}) {
			BufferedImage o = img(s * 3, s);
			Graphics2D g = g(o);
			int m = Math.round(s * .06f), in = s - 2 * m;
			g.drawImage(small(grey, in), m, m, null);
			g.drawImage(small(white, in), s + m, m, null);
			g.drawImage(glow, 2 * s, 0, s, s, null);
			g.dispose();
			// fast unsichtbarer Punkt am rechten Rand: alle drei Zeichen sind für Minecraft genau gleich breit
			for (int i = 1; i <= 3; i++) if (o.getRGB(i * s - 1, 0) >>> 24 == 0) o.setRGB(i * s - 1, 0, 0x01FFFFFF);
			ImageIO.write(o, "png", new File(d + (s == 48 ? "textures/font/mod_icon.png" : "textures/gui/icon_big.png")));
		}
		// großes Icon für Mod-Liste und Pakete
		BufferedImage o = img(256, 256);
		Graphics2D g = g(o);
		g.setComposite(AlphaComposite.SrcOver.derive(.55f));
		g.drawImage(glow(new Color(150, 70, 255), 24), 0, 0, 256, 256, null);
		g.setComposite(AlphaComposite.SrcOver);
		g.drawImage(small(body(0xB06CFF, 0x3A1FD0, 0x140A33, 0xE7D2FF), 240), 8, 8, null);
		g.drawImage(small(text(new GradientPaint(0, 240, Color.WHITE, 0, 790, new Color(0xCFE6FF)), 150), 240), 8, 8, null);
		g.dispose();
		ImageIO.write(o, "png", new File(d + "icon.png"));
		// Probebild
		BufferedImage p = img(760, 260);
		g = g(p);
		g.setColor(new Color(0x6FA8DC));
		g.fillRect(0, 0, 760, 260);
		g.drawImage(o, 0, 0, null);
		BufferedImage f = ImageIO.read(new File(d + "textures/font/mod_icon.png"));
		int x = 270;
		for (int s : new int[]{96, 48, 33, 22, 11}) {
			for (int l : new int[]{2, 0, 1}) {
				BufferedImage t = img(48, 48);
				for (int y = 0; y < 48; y++) for (int q = 0; q < 48; q++) {
					int v = f.getRGB(l * 48 + q, y), col = l == 1 ? 0xFFFFFF : 0x9B5CFF;
					t.setRGB(q, y, v & 0xFF000000 | (v >> 16 & 255) * (col >> 16 & 255) / 255 << 16 | (v >> 8 & 255) * (col >> 8 & 255) / 255 << 8 | (v & 255) * (col & 255) / 255);
				}
				g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
				g.drawImage(t, x, 80, s, s, null);
			}
			x += s + 20;
		}
		g.dispose();
		ImageIO.write(p, "png", new File("build/icon/probe.png"));
	}
}
