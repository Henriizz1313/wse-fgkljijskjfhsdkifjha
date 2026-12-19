package net.henrysmod;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static net.henrysmod.Art.*;
import static net.henrysmod.ArtDesigns.*;

/**
 * Zehn weitere Ersatz-Designs pro Kategorie: Halloween, Ostern und andere lustige Gegenstände
 * (z.B. Bratpfanne, Nudelholz, Schneebesen). Motive werden einmal im 32er-Raster gemalt und
 * dann auf Blöcke, Kristalle, Schilde, Gläser usw. gesetzt.
 */
final class ArtMore {
	private ArtMore() {
	}

	static final String H = "halloween gruselig spuk herbst", O = "ostern frühling";

	interface Mo {
		void draw(P p);
	}

	// ================= Silhouetten (32er Raster) =================

	static final Shape GHOST = MINUS(PLUS(E(16, 13, 10, 10), R(6, 13, 20, 14)),
		PLUS(E(9.5f, 27.5f, 2.4f, 2.6f), E(16, 27.5f, 2.4f, 2.6f), E(22.5f, 27.5f, 2.4f, 2.6f)));
	static final Shape BAT = PLUS(E(16, 17, 3.2f, 4.5f), E(16, 12.5f, 2.6f, 2.4f),
		POLY(15, 14, 3, 8, 5, 13, 1, 16, 6, 17, 8, 21, 15, 19), POLY(17, 14, 29, 8, 27, 13, 31, 16, 26, 17, 24, 21, 17, 19),
		POLY(14, 11.5f, 14, 8.5f, 15.6f, 11), POLY(18, 11.5f, 18, 8.5f, 16.4f, 11));
	static final Shape EGG = PLUS(E(16, 19, 9.5f, 10), E(16, 13.5f, 7.6f, 9.5f));
	static final Shape BUNNY = PLUS(E(16, 21, 9, 7.5f), E(12, 9.5f, 3, 8), E(20, 9.5f, 3, 8));
	static final Shape CANDYCORN = POLY(16, 3, 26, 27, 21, 29, 11, 29, 6, 27);
	static final Shape SKULL = PLUS(E(16, 13.5f, 10.5f, 9.5f), RR(10.5f, 17, 11, 10, 3));
	static final Shape CAT = PLUS(E(16, 18, 10, 8.5f), POLY(7, 15, 8, 4, 14, 10), POLY(25, 15, 24, 4, 18, 10));
	static final Shape TULIP = PLUS(E(16, 14, 7.5f, 7), POLY(8.5f, 14, 8.5f, 5, 12.5f, 9, 16, 4, 19.5f, 9, 23.5f, 5, 23.5f, 14));
	static final Shape GEM = POLY(10, 6, 22, 6, 28, 13, 16, 28, 4, 13);
	static final Shape LEAF = leaf();
	static final Shape DROP = PLUS(E(16, 20, 8.5f, 8.5f), POLY(16, 2, 8, 16, 24, 16));
	static final Shape MOON = MINUS(E(16, 16, 12, 12), E(22, 11, 10, 10));
	static final Shape FLOWER = flower();
	static final Shape CROWN = POLY(4, 25, 4, 9, 10.5f, 16, 16, 5, 21.5f, 16, 28, 9, 28, 25);
	static final Shape MUSH = PLUS(MINUS(E(16, 17, 13, 11), R(0, 17, 32, 20)), RR(11.5f, 15, 9, 13, 3));
	static final Shape PAW = PLUS(E(16, 21, 7.5f, 6.5f), E(7.5f, 13, 2.8f, 3.6f), E(12.5f, 7.5f, 2.8f, 3.6f), E(19.5f, 7.5f, 2.8f, 3.6f), E(24.5f, 13, 2.8f, 3.6f));
	static final Shape PUMPKIN = PLUS(E(16, 18, 12, 10), RR(14.5f, 4, 3, 6, 1));

	static Shape leaf() {
		Path2D.Float p = new Path2D.Float();
		p.moveTo(16, 3);
		p.quadTo(30, 16, 16, 29);
		p.quadTo(2, 16, 16, 3);
		p.closePath();
		return p;
	}

	static Shape flower() {
		Area a = new Area(E(16, 16, 4, 4));
		for (int i = 0; i < 5; i++) {
			double ang = i * Math.PI * 2 / 5 - Math.PI / 2;
			a.add(new Area(E(16 + (float) Math.cos(ang) * 7.5f, 16 + (float) Math.sin(ang) * 7.5f, 5.5f, 5.5f)));
		}
		return a;
	}

	/** Silhouette s (32er) mit Mitte (cx, cy) und Größe size. */
	static Shape S(Shape s, float cx, float cy, float size) {
		AffineTransform at = AffineTransform.getTranslateInstance(cx, cy);
		at.scale(size / 32f, size / 32f);
		at.translate(-16, -16);
		return at.createTransformedShape(s);
	}

	static Shape stroked(Shape s, float w) {
		return new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s);
	}

	static Shape ZIG(float x0, float x1, float y, float amp, float step) {
		Path2D.Float p = new Path2D.Float();
		p.moveTo(x0, y);
		boolean up = true;
		for (float x = x0 + step; x <= x1 + 0.01f; x += step) {
			p.lineTo(x, y + (up ? -amp : amp));
			up = !up;
		}
		return p;
	}

	static void at(P p, float x, float y, float size, Mo m) {
		p.place(x, y, size);
		m.draw(p);
		p.unplace();
	}

	// ================= Halloween =================

	static void ghost(P p) {
		p.fill(GHOST, grad(0xFFFFFF, 0xC8D0E8, 3, 27));
		p.fill(E(12.5f, 12, 1.8f, 2.6f), C(0x1A1A2A), false);
		p.fill(E(19.5f, 12, 1.8f, 2.6f), C(0x1A1A2A), false);
		p.fill(E(16, 18.5f, 1.8f, 2.4f), C(0x2A2A3A), false);
		p.fill(E(9.5f, 16, 1.6f, 1f), A(0xFF9AB8, 160), false);
		p.fill(E(22.5f, 16, 1.6f, 1f), A(0xFF9AB8, 160), false);
	}

	static void bat(P p) {
		p.fill(BAT, gradD(0x1E1428, 0x4A3460));
		p.fill(E(14.8f, 12.4f, 0.9f, 0.9f), C(0xFF3A3A), false);
		p.fill(E(17.2f, 12.4f, 0.9f, 0.9f), C(0xFF3A3A), false);
	}

	static void skull(P p) {
		p.fill(SKULL, C(0xF2EEE0));
		p.fill(E(12, 13.5f, 3, 3.4f), C(0x1A1418), false);
		p.fill(E(20, 13.5f, 3, 3.4f), C(0x1A1418), false);
		p.fill(POLY(16, 17, 14.3f, 20.5f, 17.7f, 20.5f), C(0x1A1418), false);
		p.fill(R(12, 22.5f, 8, 3), C(0xFFFFFF), false);
		for (float x : new float[]{14, 16, 18}) p.fill(R(x - 0.4f, 22.5f, 0.8f, 3), C(0x8A8070), false);
	}

	static void witchHat(P p) {
		p.fill(POLY(9, 23, 23, 23, 18.5f, 9, 26, 4, 15, 7), gradD(0x2A1A3A, 0x5A3A7A));
		p.fill(E(16, 24.5f, 13, 3.5f), C(0x2A1A3A));
		p.rect(9.8f, 19, 12.4f, 3, C(0x9A4AFF));
		p.rrect(14, 18.3f, 4, 4.4f, 0.8f, C(0xFFD21A));
	}

	static void candy(P p) {
		p.poly(C(0xB04AFF), 9, 16, 2, 10, 4, 16, 2, 22);
		p.poly(C(0xB04AFF), 23, 16, 30, 10, 28, 16, 30, 22);
		p.oval(16, 16, 8, 6, stripes(0xFF8A1A, 0xFFF4E0, 2.2f));
	}

	static void cauldron(P p) {
		p.rect(8, 25, 3, 4, C(0x1A1A22));
		p.rect(21, 25, 3, 4, C(0x1A1A22));
		p.oval(16, 19, 11.5f, 9, gradD(0x1A1A22, 0x4A4A58));
		p.rrect(3.5f, 9, 25, 4.5f, 2, C(0x3A3A46));
		p.fill(E(16, 11, 10.5f, 2.3f), C(0x5AE03A), false);
		p.oval(11, 8, 2, 2, C(0x8AFF6A));
		p.oval(19, 6.5f, 2.6f, 2.6f, C(0x8AFF6A));
		p.oval(15, 3.5f, 1.4f, 1.4f, C(0xB8FF9A));
	}

	static void tomb(P p) {
		p.fill(PLUS(E(16, 11, 9, 8), R(7, 11, 18, 16)), noise(0x9AA0AA, 0.12f));
		p.fill(R(15, 8, 2, 9), C(0x5A606A), false);
		p.fill(R(12, 10.5f, 8, 2), C(0x5A606A), false);
		p.fill(stroked(CURVE(20, 18, 22, 21, 19, 24), 0.7f), C(0x5A606A), false);
		p.fill(R(3, 26, 26, 4), noise(0x3A9A3A, 0.2f));
	}

	static void spider(P p) {
		p.line(16, 0, 16, 9, 0.8f, C(0xE0E0E8));
		for (int s = -1; s <= 1; s += 2)
			for (int k = 0; k < 4; k++)
				p.strokeFlat(CURVE(16, 17, 16 + s * 8, 9 + k * 3, 16 + s * 13, 14 + k * 4.5f), 1.2f, C(0x1A1A22));
		p.oval(16, 19, 5.5f, 6.5f, C(0x22222C));
		p.oval(16, 11.5f, 3.8f, 3.4f, C(0x2A2A36));
		p.fill(E(14.6f, 11.3f, 0.9f, 0.9f), C(0xFF3A3A), false);
		p.fill(E(17.4f, 11.3f, 0.9f, 0.9f), C(0xFF3A3A), false);
		p.fill(POLY(14.5f, 17, 17.5f, 17, 16, 19.5f), C(0xE0202E), false);
	}

	static void candyCorn(P p) {
		p.fill(CANDYCORN, hcols(3, 8.7f, 0xFFF8E8, 0xFF8A1A, 0xFFD21A));
	}

	static void poison(P p) {
		p.rect(13.5f, 2.5f, 5, 3, C(0x6A4020));
		p.rect(13, 5.5f, 6, 5, A(0xC8F0D8, 210));
		p.oval(16, 20, 10, 9.5f, gradD(0x2AA82A, 0x9AFF6A));
		at(p, 10, 13, 12, ArtMore::skull);
		p.fill(E(10.5f, 17, 1.3f, 3), A(0xE8FFE8, 200), false);
	}

	static void jack(P p) {
		pumpkin(p, 16, 18, 12, 10, true);
	}

	static void blackCat(P p) {
		p.fill(CAT, C(0x1E1E28));
		p.fill(POLY(9, 12, 9.5f, 7, 12.5f, 10.5f), C(0xFF8AB0), false);
		p.fill(POLY(23, 12, 22.5f, 7, 19.5f, 10.5f), C(0xFF8AB0), false);
		p.fill(E(12, 17, 2.4f, 2.8f), C(0xFFD21A), false);
		p.fill(E(20, 17, 2.4f, 2.8f), C(0xFFD21A), false);
		p.fill(R(11.5f, 15, 1, 4), C(0x101010), false);
		p.fill(R(19.5f, 15, 1, 4), C(0x101010), false);
		p.fill(POLY(15, 20.5f, 17, 20.5f, 16, 21.8f), C(0xFF8AB0), false);
	}

	/** Totem der Unsterblichkeit (eigene Zeichnung) mit Weihnachtsmütze in der Farbe hat. */
	static void santaTotem(P p, int hat) {
		int gold = 0xF0C040, dark = 0xB08020, face = 0xF8DC80, green = 0x2AC86A;
		// Flügel/Arme
		p.poly(C(dark), 2, 15, 9, 13, 9, 21, 4, 20);
		p.poly(C(dark), 30, 15, 23, 13, 23, 21, 28, 20);
		p.poly(C(gold), 3, 15.5f, 9, 14, 9, 18, 4, 18);
		p.poly(C(gold), 29, 15.5f, 23, 14, 23, 18, 28, 18);
		// Körper
		p.poly(grad(gold, dark, 16, 31), 10, 16, 22, 16, 24, 30, 8, 30);
		p.rect(9.5f, 21, 13, 2, C(green));
		p.oval(16, 22, 1.3f, 1.3f, C(0x8AFFB8));
		p.rect(13, 25, 6, 1.2f, C(dark));
		// Kopf
		p.rrect(10, 8.5f, 12, 9, 2, C(face));
		p.rect(12, 11.5f, 3, 2.5f, C(green));
		p.rect(17, 11.5f, 3, 2.5f, C(green));
		p.dot(12.6f, 12, 0xFFCFFFE0).dot(17.6f, 12, 0xFFCFFFE0);
		p.rect(14, 15, 4, 1, C(dark));
		// Weihnachtsmütze
		int hatDark = dk(hat, 0.25f);
		p.poly(grad(hat, hatDark, 2, 9), 10, 9, 22, 9, 25, 3.5f, 20, 1, 14, 2.5f);
		p.poly(C(hatDark), 22, 9, 25, 3.5f, 27, 6, 24, 9);
		p.rrect(9, 7.8f, 14, 2.8f, 1.3f, C(0xF8F6F2));
		p.oval(27.2f, 6.6f, 2.3f, 2.3f, C(0xF8F6F2));
		p.dot(26.6f, 6, 0xFFFFFFFF);
	}

	static void mummy(P p) {
		Shape head = E(16, 16, 11, 12);
		p.fill(head, C(0xE8E0C8));
		for (int i = 0; i < 6; i++)
			p.fill(AND(head, stroked(new Line2D.Float(4, 6 + i * 4, 28, 4 + i * 4 + (i % 2) * 3), 0.9f)), C(0xB8AE96), false);
		p.fill(AND(head, R(5, 12, 22, 5)), C(0x1A1418), false);
		p.fill(E(12, 14.5f, 1.9f, 1.9f), C(0xFFFFFF), false);
		p.fill(E(20, 14.5f, 1.9f, 1.9f), C(0xFFFFFF), false);
		p.fill(E(12.4f, 14.7f, 0.9f, 0.9f), C(0xE0202E), false);
		p.fill(E(20.4f, 14.7f, 0.9f, 0.9f), C(0xE0202E), false);
	}

	static void frank(P p) {
		p.rect(3.5f, 17, 3.5f, 3, metal(0xB8BEC8));
		p.rect(25, 17, 3.5f, 3, metal(0xB8BEC8));
		p.rrect(7, 6, 18, 22, 4, C(0x7AC85A));
		p.fill(POLY(6, 5, 26, 5, 26, 11, 23, 9, 20, 11, 17, 9, 14, 11, 11, 9, 8, 11, 6, 10), C(0x1A1A22));
		p.fill(E(12, 15.5f, 2.3f, 2), C(0xFFFFFF), false);
		p.fill(E(20, 15.5f, 2.3f, 2), C(0xFFFFFF), false);
		p.fill(E(12, 15.8f, 1, 1), C(0x111111), false);
		p.fill(E(20, 15.8f, 1, 1), C(0x111111), false);
		p.fill(R(11, 22, 10, 1.3f), C(0x2A4A20), false);
		for (float x : new float[]{12.5f, 15, 17.5f, 20}) p.fill(R(x, 21, 0.7f, 3.3f), C(0x2A4A20), false);
	}

	// ================= Ostern =================

	static void eggZig(P p) {
		p.fill(EGG, C(0x8AD8FF));
		p.fill(AND(EGG, stroked(ZIG(3, 30, 14, 2.2f, 3), 1.8f)), C(0xFF6AA8), false);
		p.fill(AND(EGG, R(4, 20, 24, 2)), C(0xFFE04A), false);
		p.fill(AND(EGG, stroked(ZIG(3, 30, 25, 1.5f, 2.5f), 1.2f)), C(0x6AD06A), false);
		p.fill(E(12, 10, 1.8f, 3), A(0xFFFFFF, 170), false);
	}

	static void eggDots(P p) {
		p.fill(EGG, dots(0xFFB8D8, 0xFFFFFF, 5));
		p.fill(AND(EGG, R(4, 15, 24, 2.5f)), C(0xB04AFF), false);
		p.fill(E(12, 10, 1.8f, 3), A(0xFFFFFF, 150), false);
	}

	static void eggStripes(P p) {
		p.fill(EGG, hcols(4, 3.5f, 0xFFE04A, 0xB8F0A0, 0x8AC8FF, 0xFFB8D8));
		p.fill(E(12, 10, 1.8f, 3), A(0xFFFFFF, 150), false);
	}

	static void eggGold(P p) {
		p.fill(EGG, gradD(0xC8901A, 0xFFF08A));
		p.fill(STAR(11, 11, 3, 1.2f, 4, 0), C(0xFFFFFF), false);
		p.fill(STAR(21, 22, 2.2f, 0.9f, 4, 0), C(0xFFFFF0), false);
	}

	static void eggChoco(P p) {
		p.fill(EGG, gradD(0x5A2E14, 0x9A5A2A));
		p.fill(AND(EGG, R(4, 14.5f, 24, 3.5f)), C(0xE0202E), false);
		p.fill(PLUS(E(13, 16, 3, 2), E(19, 16, 3, 2)), C(0xFF4A5A));
		p.fill(E(12, 9, 1.4f, 2.5f), A(0xFFFFFF, 90), false);
	}

	static void eggChick(P p) {
		p.oval(16, 13, 7, 6.5f, C(0xFFE04A));
		p.fill(E(13.5f, 12, 1, 1.2f), C(0x1A1A22), false);
		p.fill(E(18.5f, 12, 1, 1.2f), C(0x1A1A22), false);
		p.fill(POLY(14.8f, 14, 17.2f, 14, 16, 16), C(0xFF8A1A), false);
		p.fill(AND(EGG, POLY(0, 18, 6, 15, 10, 19, 14, 15, 18, 19, 22, 15, 26, 19, 32, 16, 32, 32, 0, 32)), C(0xF8F4EC));
		p.fill(AND(EGG, R(4, 23, 24, 1.5f)), C(0x8AD8FF), false);
	}

	static void bunny(P p) {
		p.oval(12, 9, 3.2f, 8, C(0xF4F0F4));
		p.oval(20, 9, 3.2f, 8, C(0xF4F0F4));
		p.fill(E(12, 9, 1.5f, 6), C(0xFFB8D0), false);
		p.fill(E(20, 9, 1.5f, 6), C(0xFFB8D0), false);
		p.oval(16, 21, 9.5f, 8, C(0xF8F6F8));
		p.fill(E(12.5f, 20, 1.2f, 1.5f), C(0x1A1A22), false);
		p.fill(E(19.5f, 20, 1.2f, 1.5f), C(0x1A1A22), false);
		p.fill(POLY(15, 22.5f, 17, 22.5f, 16, 23.8f), C(0xFF8AB0), false);
		p.fill(E(10.5f, 23.5f, 1.6f, 1), A(0xFF9AB8, 170), false);
		p.fill(E(21.5f, 23.5f, 1.6f, 1), A(0xFF9AB8, 170), false);
	}

	static void chick(P p) {
		p.line(13, 27, 13, 30, 1, C(0xFF8A1A));
		p.line(19, 27, 19, 30, 1, C(0xFF8A1A));
		p.oval(16, 19, 10, 9.5f, C(0xFFE04A));
		p.fill(E(10.5f, 21, 3, 4.5f), C(0xF0C810), false);
		p.fill(E(13, 16, 1.1f, 1.3f), C(0x1A1A22), false);
		p.fill(E(19, 16, 1.1f, 1.3f), C(0x1A1A22), false);
		p.fill(POLY(14.5f, 18.5f, 17.5f, 18.5f, 16, 21), C(0xFF8A1A), false);
		p.strokeFlat(CURVE(16, 10, 15, 6, 17.5f, 5), 1, C(0xF0C810));
	}

	static void chocoBunny(P p) {
		p.fill(BUNNY, gradD(0x5A2E14, 0xA8703A));
		p.fill(PLUS(E(13, 27, 2.6f, 1.8f), E(19, 27, 2.6f, 1.8f)), C(0xE0202E));
		p.fill(E(13, 20, 1, 1.2f), C(0x2A1408), false);
		p.fill(E(19, 20, 1, 1.2f), C(0x2A1408), false);
		p.fill(E(11, 7, 1, 3), A(0xFFFFFF, 90), false);
	}

	static void basket(P p) {
		p.strokeFlat(new Arc2D.Float(6, 4, 20, 22, 0, 180, Arc2D.OPEN), 2, C(0xA8703A));
		p.oval(11, 14, 3, 3.8f, C(0xFF8AC0));
		p.oval(16, 13, 3, 3.8f, C(0x8AD8FF));
		p.oval(21, 14, 3, 3.8f, C(0xFFE04A));
		p.fill(R(5, 15, 22, 2), C(0x6AD04A), false);
		p.poly(checker(0xC8904A, 0xA06A30, 2), 4, 17, 28, 17, 25, 28, 7, 28);
		p.rrect(3, 16, 26, 3, 1.5f, C(0xB07A40));
	}

	static void tulip(P p) {
		p.line(16, 29, 16, 15, 1.6f, C(0x3A9A3A));
		p.poly(C(0x4AB04A), 16, 27, 9, 18, 10, 24);
		p.poly(C(0x4AB04A), 16, 25, 23, 17, 22, 23);
		p.fill(TULIP, gradD(0xE0204A, 0xFF8AB0));
	}

	static void lamb(P p) {
		p.rect(11, 25, 2, 4, C(0x3A3034));
		p.rect(19, 25, 2, 4, C(0x3A3034));
		p.fill(PLUS(E(12, 17, 6, 6), E(20, 17, 6, 6), E(16, 12, 6, 6), E(16, 22, 7, 6), E(9, 21, 4, 4), E(23, 21, 4, 4)), noise(0xF8F6F0, 0.06f));
		p.oval(10.5f, 15, 2.6f, 1.3f, C(0x3A3034));
		p.oval(21.5f, 15, 2.6f, 1.3f, C(0x3A3034));
		p.oval(16, 17, 4.5f, 5.5f, C(0x3A3034));
		p.fill(E(14.3f, 16, 0.9f, 0.9f), C(0xFFFFFF), false);
		p.fill(E(17.7f, 16, 0.9f, 0.9f), C(0xFFFFFF), false);
		p.oval(16, 11, 3, 2.2f, C(0xFFFFFF));
	}

	static void nest(P p) {
		p.oval(11, 15, 3.5f, 4.5f, C(0x8AD8FF));
		p.oval(16, 13, 3.5f, 4.5f, C(0xFFB8D8));
		p.oval(21, 15, 3.5f, 4.5f, C(0xFFF08A));
		p.fill(MINUS(E(16, 20, 13, 8), E(16, 14.5f, 10, 4)), stripes(0x8A5A2A, 0xB07A40, 1.5f));
		p.fill(stroked(CURVE(4, 20, 16, 25, 28, 19), 0.7f), C(0x6A4020), false);
	}

	// ================= Sonstiges =================

	static void crown(P p) {
		p.fill(CROWN, gradD(0xD8A01A, 0xFFF08A));
		p.fill(R(4, 21, 24, 4), C(0xE0B030), false);
		int[] g = {0xE0202E, 0x2A7AFF, 0x3AC85A};
		for (int i = 0; i < 3; i++) p.oval(10 + i * 6, 23, 1.6f, 1.6f, C(g[i]));
		for (float[] q : new float[][]{{4, 9}, {16, 5}, {28, 9}}) p.oval(q[0], q[1], 1.7f, 1.7f, C(0xFFF08A));
	}

	static void gem(P p) {
		p.fill(GEM, gradD(0x1A8AE0, 0xB8F4FF));
		for (float[] l : new float[][]{{4, 13, 28, 13}, {10, 6, 13, 13}, {13, 13, 16, 28}, {22, 6, 19, 13}, {19, 13, 16, 28}})
			p.fill(stroked(new Line2D.Float(l[0], l[1], l[2], l[3]), 0.7f), C(0xE8FCFF), false);
		p.fill(STAR(23, 5, 3, 1, 4, 0), C(0xFFFFFF), false);
	}

	static void rocket(P p) {
		p.poly(gradD(0xFF5A1A, 0xFFE04A), 12.5f, 22, 19.5f, 22, 16, 30);
		p.poly(C(0xE0202E), 11, 15, 5.5f, 24, 11, 23);
		p.poly(C(0xE0202E), 21, 15, 26.5f, 24, 21, 23);
		p.fill(PLUS(E(16, 12, 5, 9), R(11, 12, 10, 10)), C(0xF2F2F2));
		p.fill(AND(E(16, 12, 5, 9), R(0, 0, 32, 7)), C(0xE0202E), false);
		p.oval(16, 13, 2.6f, 2.6f, C(0x3AB0FF));
	}

	static void ufo(P p) {
		p.fill(POLY(12, 18, 20, 18, 26, 31, 6, 31), A(0xB8FF8A, 90), false);
		p.oval(16, 12, 6, 5.5f, A(0xA8E8FF, 230));
		p.oval(16, 12.5f, 2.4f, 2.6f, C(0x6AE04A));
		p.oval(16, 17, 13, 4, metal(0xB8BEC8));
		int[] cols = {0xFF3A4A, 0xFFE04A, 0x3AD0FF, 0xFFE04A, 0xFF3A4A};
		for (int i = 0; i < 5; i++) p.fill(E(7 + i * 4.5f, 17.5f, 1, 1), C(cols[i]), false);
	}

	static void controller(P p) {
		p.fill(PLUS(RR(5, 10, 22, 11, 5), E(9, 20, 4.5f, 5), E(23, 20, 4.5f, 5)), C(0x2A2A34));
		p.fill(R(7.5f, 14, 5, 1.6f), C(0xB8BEC8), false);
		p.fill(R(9.2f, 12.3f, 1.6f, 5), C(0xB8BEC8), false);
		p.oval(22, 13, 1.3f, 1.3f, C(0xE0202E));
		p.oval(24.5f, 15.5f, 1.3f, 1.3f, C(0x2A7AFF));
		p.oval(19.5f, 15.5f, 1.3f, 1.3f, C(0x3AC85A));
		p.oval(22, 18, 1.3f, 1.3f, C(0xFFD21A));
	}

	static void frog(P p) {
		p.oval(16, 20, 11, 8, C(0x5AC83A));
		p.oval(10, 11, 4, 4, C(0x5AC83A));
		p.oval(22, 11, 4, 4, C(0x5AC83A));
		p.fill(E(10, 11, 2.6f, 2.6f), C(0xFFFFFF), false);
		p.fill(E(22, 11, 2.6f, 2.6f), C(0xFFFFFF), false);
		p.fill(E(10, 11.5f, 1.3f, 1.3f), C(0x111111), false);
		p.fill(E(22, 11.5f, 1.3f, 1.3f), C(0x111111), false);
		p.strokeFlat(CURVE(10, 21, 16, 25, 22, 21), 1, C(0x2A6A1A));
		p.fill(E(8.5f, 22, 1.6f, 1), A(0xFF8AB0, 170), false);
		p.fill(E(23.5f, 22, 1.6f, 1), A(0xFF8AB0, 170), false);
	}

	static void mushroom(P p) {
		p.rrect(12, 15, 8, 13, 3, C(0xF2EAD8));
		p.fill(MINUS(E(16, 16, 13, 11), R(0, 16, 32, 20)), C(0xE0202E));
		for (float[] q : new float[][]{{10, 11, 2.2f}, {17, 8, 2.6f}, {23, 12, 1.8f}}) p.fill(E(q[0], q[1], q[2], q[2]), C(0xFFFFFF), false);
	}

	static void avocado(P p) {
		p.fill(PLUS(E(16, 20, 10, 9), E(16, 11, 7, 7)), C(0x2A5A1A));
		p.fill(PLUS(E(16, 20, 8.5f, 7.6f), E(16, 11.5f, 5.6f, 5.8f)), C(0xC8E07A), false);
		p.oval(16, 20, 4, 4, gradD(0x6A3A1A, 0xA8703A));
	}

	static void sun(P p) {
		p.fill(STAR(16, 16, 14, 9, 12, 0), C(0xFFB01A));
		p.oval(16, 16, 9, 9, gradD(0xFFC21A, 0xFFF08A));
		p.fill(E(13, 14.5f, 1, 1.3f), C(0x6A3A0A), false);
		p.fill(E(19, 14.5f, 1, 1.3f), C(0x6A3A0A), false);
		p.strokeFlat(CURVE(12.5f, 18.5f, 16, 21.5f, 19.5f, 18.5f), 1, C(0x6A3A0A));
	}

	static void paw(P p) {
		p.fill(PAW, gradD(0x8A5A3A, 0xC8946A));
		p.fill(E(16, 21.5f, 4.5f, 3.5f), C(0xFFB8C8), false);
	}

	// ================= Werkzeug-Motive (diagonal) =================

	static void scythe(P p) {
		p.seg(0f, 2.2f, 0.98f, 2.2f, wood(0x4A3020));
		p.poly(metal(0xC8CCD4), 26, 5, 12, 2.5f, 3, 8, 13, 5.5f, 24, 8.5f);
		p.strokeFlat(CURVE(4, 7.5f, 12, 4, 25, 6.5f), 0.7f, C(0xFFFFFF));
	}

	static void bone(P p) {
		p.seg(0.12f, 2.8f, 0.88f, 2.8f, C(0xF2EEE0));
		for (float t : new float[]{0.08f, 0.92f}) p.along(PLUS(E(0, -2.2f, 2.4f, 2.4f), E(0, 2.2f, 2.4f, 2.4f)), t, C(0xF2EEE0));
	}

	static void witchBroom(P p) {
		p.seg(0f, 2f, 0.7f, 2f, wood(0x4A2A1A));
		float[] a = p.pt(0.66f, -2.5f), b = p.pt(0.66f, 2.5f), c = p.pt(1.02f, 7f), e = p.pt(1.02f, -7f);
		p.poly(stripesB(0xD8A040, 0xB07A28, 1.2f), a[0], a[1], b[0], b[1], c[0], c[1], e[0], e[1]);
		p.seg(0.64f, 3.6f, 0.71f, 3.6f, C(0x9A4AFF));
	}

	static void pumpkinPop(P p) {
		p.segLine(0f, 0, 0.6f, 0, 1.6f, C(0xF4F0E8));
		float[] c = p.pt(0.76f, 0);
		pumpkin(p, c[0], c[1] + 1, 7.5f, 6.5f, true);
	}

	static void ghostStick(P p) {
		p.segLine(0f, 0, 0.6f, 0, 1.6f, C(0x6A4020));
		float[] c = p.pt(0.76f, 0);
		at(p, c[0] - 9, c[1] - 9, 18, ArtMore::ghost);
	}

	static void caramelApple(P p) {
		p.segLine(0f, 0, 0.55f, 0, 1.4f, wood(0xD8B27A));
		float[] c = p.pt(0.74f, 0);
		p.oval(c[0], c[1], 7.5f, 7, C(0xD0202E));
		p.fill(AND(E(c[0], c[1], 7.6f, 7.1f), R(c[0] - 8, c[1] - 1, 16, 9)), gradD(0xA0601A, 0xE0A040), false);
		p.fill(E(c[0] - 3, c[1] - 3, 1.4f, 2), A(0xFFFFFF, 160), false);
	}

	static void eggWand(P p) {
		p.segLine(0f, 0, 0.6f, 0, 1.6f, metal(0xE0B030));
		float[] c = p.pt(0.78f, 0);
		at(p, c[0] - 8, c[1] - 8, 16, ArtMore::eggZig);
		p.fill(STAR(c[0] + 7, c[1] + 4, 2, 0.8f, 4, 0), C(0xFFFFFF), false);
	}

	static void tulipStick(P p) {
		p.segLine(0f, 0, 0.72f, 0, 1.5f, C(0x3A9A3A));
		p.along(E(0, -3, 4, 1.6f), 0.4f, C(0x4AB04A));
		p.along(E(0, 3, 3.5f, 1.4f), 0.55f, C(0x4AB04A));
		float[] c = p.pt(0.8f, 0);
		p.place(c[0] - 9, c[1] - 9, 18, Math.PI / 4);
		p.fill(TULIP, gradD(0xE0204A, 0xFF8AB0));
		p.unplace();
	}

	static void chocoLolli(P p) {
		p.segLine(0f, 0, 0.58f, 0, 1.4f, C(0xF4F0E8));
		float[] c = p.pt(0.76f, 0);
		at(p, c[0] - 9, c[1] - 10, 18, ArtMore::chocoBunny);
	}

	/** Bratpfanne mit Inhalt (0 = Speck, 1 = Pfannkuchen, 2 = Spiegelei). */
	static void pan(P p, int food) {
		p.seg(0f, 2.8f, 0.45f, 2.6f, C(0x1A1A20));
		p.seg(0.42f, 2f, 0.52f, 2f, metal(0x8A909A));
		float[] c = p.pt(0.72f, 0);
		p.oval(c[0], c[1], 9, 9, C(0x2B2B30));
		p.fill(E(c[0], c[1], 7.3f, 7.3f), C(0x46464E), false);
		switch (food) {
			case 0 -> {
				p.stroke(CURVE(c[0] - 5, c[1] - 2, c[0], c[1] - 5, c[0] + 5, c[1] - 2), 2.2f, stripes(0xC8402A, 0xF0C8B0, 1.2f));
				p.stroke(CURVE(c[0] - 5, c[1] + 2.5f, c[0], c[1] - 0.5f, c[0] + 5, c[1] + 2.5f), 2.2f, stripes(0xC8402A, 0xF0C8B0, 1.2f));
			}
			case 1 -> {
				p.oval(c[0], c[1], 5.8f, 5.8f, C(0xE8B060));
				p.fill(R(c[0] - 1.6f, c[1] - 2.4f, 3.2f, 2.4f), C(0xFFF4C8), false);
				p.fill(stroked(CURVE(c[0] - 3, c[1] + 1, c[0], c[1] + 4, c[0] + 3, c[1] + 1), 0.9f), C(0x8A4A10), false);
			}
			default -> {
				p.fill(PLUS(E(c[0], c[1], 5, 4.4f), E(c[0] + 2, c[1] + 1.5f, 3.4f, 3)), C(0xFFFFFF));
				p.oval(c[0], c[1], 2, 2, C(0xFFC21A));
			}
		}
	}

	static void rollingPin(P p) {
		p.seg(0f, 1.8f, 0.2f, 1.8f, wood(0xA8703A));
		p.seg(0.2f, 6.5f, 0.8f, 6.5f, wood(0xE8B878));
		p.seg(0.8f, 1.8f, 1f, 1.8f, wood(0xA8703A));
	}

	static void tenderizer(P p) {
		p.seg(0f, 2.6f, 0.72f, 2.6f, wood(0x6A4020));
		p.along(RR(-3.5f, -6.5f, 7, 13, 1), 0.82f, checker(0xC8CCD4, 0x8A909A, 1.5f));
	}

	static void hammer(P p) {
		p.seg(0f, 2.6f, 0.8f, 2.6f, wood(0xC8904A));
		p.seg(0f, 3f, 0.2f, 3f, C(0x2A2A30));
		p.along(RR(-3, -7.5f, 6, 15, 1.2f), 0.84f, metal(0x6A707A));
	}

	static void whisk(P p) {
		p.seg(0f, 3f, 0.45f, 3f, C(0xE02A4A));
		for (float ry : new float[]{1.5f, 3.2f, 5f}) p.strokeFlat(p.onAxis(E(0, 0, 8, ry), 0.72f), 0.7f, metal(0xD0D4DC));
		p.seg(0.44f, 2f, 0.5f, 2f, metal(0xB8BEC8));
	}

	static void spatula(P p) {
		p.seg(0f, 2.6f, 0.55f, 2.6f, wood(0x6A4020));
		p.seg(0.53f, 1.6f, 0.6f, 1.6f, metal(0xB8BEC8));
		p.along(RR(-6, -5, 12, 10, 1.5f), 0.78f, C(0x2A2A30));
		for (float o : new float[]{-2.5f, 0, 2.5f}) p.fill(p.onAxis(R(-4, o - 0.5f, 8, 1), 0.78f), C(0x5A5A66), false);
	}

	static void spoon(P p) {
		p.seg(0f, 2.2f, 0.62f, 2.2f, wood(0xD8A060));
		p.along(E(0, 0, 6, 4.5f), 0.8f, wood(0xD8A060));
		p.fill(p.onAxis(E(0.5f, 0, 4.4f, 3.1f), 0.8f), C(0xB07A40), false);
	}

	static void paddle(P p) {
		p.seg(0f, 2.4f, 0.58f, 2.4f, wood(0xB07A44));
		p.seg(0f, 2.8f, 0.12f, 2.8f, C(0x2A2A30));
		p.along(E(0, 0, 8, 5), 0.76f, wood(0xC8904A));
	}

	static void swatter(P p) {
		p.seg(0f, 1.6f, 0.58f, 1.6f, C(0x2A8AE0));
		p.along(RR(-6, -6, 12, 12, 2), 0.78f, (x, y) -> op((((int) Math.floor(x)) % 2 == 0 || ((int) Math.floor(y)) % 2 == 0) ? 0x3AA8FF : 0x1E6AC0));
	}

	static void brush(P p) {
		p.seg(0f, 2.4f, 0.55f, 2.4f, C(0xE02A4A));
		p.seg(0.55f, 3f, 0.66f, 3f, metal(0xC0C4CC));
		p.seg(0.66f, 3.2f, 0.85f, 3f, C(0xE8D8B0));
		p.seg(0.85f, 3f, 0.99f, 0.8f, C(0x3A8AFF));
	}

	static void baguette(P p) {
		p.seg(0.04f, 4.5f, 0.96f, 4.5f, gradD(0xC8803A, 0xE8B060));
		p.along(E(0, 0, 2.2f, 2.25f), 0.04f, C(0xC8803A));
		p.along(E(0, 0, 2.2f, 2.25f), 0.96f, C(0xE8B060));
		for (float t = 0.2f; t < 0.85f; t += 0.15f) p.segLine(t, -1.6f, t + 0.06f, 1.6f, 0.9f, C(0xF4DCA0));
	}

	static void corn(P p) {
		p.seg(0.18f, 5.5f, 0.95f, 4, dots(0xF0B010, 0xFFE04A, 1.6f));
		p.along(E(0, 0, 1.5f, 2f), 0.95f, C(0xFFE04A));
		p.fill(POLY(p.pt(0.02f, 0)[0], p.pt(0.02f, 0)[1], p.pt(0.55f, -4.5f)[0], p.pt(0.55f, -4.5f)[1], p.pt(0.2f, -1)[0], p.pt(0.2f, -1)[1]), C(0x6AB04A));
		p.fill(POLY(p.pt(0.02f, 0)[0], p.pt(0.02f, 0)[1], p.pt(0.5f, 4.5f)[0], p.pt(0.5f, 4.5f)[1], p.pt(0.2f, 1)[0], p.pt(0.2f, 1)[1]), C(0x5AA03A));
	}

	static void popsicle(P p) {
		p.seg(0f, 2f, 0.42f, 2f, C(0xE8C890));
		p.along(RR(-9, -4.5f, 18, 9, 4), 0.7f, gradD(0xFF4A8A, 0xFFC85A));
		p.fill(p.onAxis(R(2, -4.6f, 2, 9.2f), 0.7f), C(0xFFF4E0), false);
	}

	static void feather(P p) {
		p.fill(p.onAxis(E(0, 0, 11, 3.8f), 0.58f), gradD(0x3AA8FF, 0xB04AFF));
		for (float t = 0.38f; t < 0.8f; t += 0.08f) p.segLine(t, -3.4f, t + 0.05f, 0, 0.5f, A(0xFFFFFF, 140));
		p.segLine(0f, 0, 0.94f, 0, 0.8f, C(0xF4F4F4));
	}

	// ================= Bausteine für Kategorien =================

	static Painter item(Mo m) {
		return (p, path) -> m.draw(p);
	}

	static Painter block(M bg, Mo m, float size) {
		return (p, path) -> {
			p.fill(R(0, 0, 32, 32), bg, false);
			if (m != null) at(p, (32 - size) / 2, (32 - size) / 2, size, m);
		};
	}

	static Painter crystal(M glass, M core, Mo m) {
		return (p, path) -> {
			if (path.startsWith("face:")) {
				if (path.contains("core")) {
					p.fill(R(0, 0, 16, 16), core, false);
					at(p, 1, 1, 14, m);
				} else {
					p.fill(R(0, 0, 16, 16), glass, false);
					p.strokeFlat(R(0.5f, 0.5f, 15, 15), 1, A(0xFFFFFF, 90));
				}
				return;
			}
			m.draw(p);
		};
	}

	static Painter shield(M bg, int border, Mo m) {
		return (p, path) -> {
			p.fill(R(0, 0, 48, 88), bg, false);
			p.strokeFlat(R(1, 1, 46, 86), 2, C(border));
			if (m != null) at(p, 4, 24, 40, m);
		};
	}

	static Painter shirtD(M m, Mo motif) {
		return (p, path) -> {
			shirt(p, m);
			if (motif != null) at(p, 10, 11, 12, motif);
		};
	}

	static Painter pantsD(M m, int belt) {
		return (p, path) -> {
			p.poly(m, PANTS);
			p.rect(8, 4, 16, 2.5f, C(belt));
		};
	}

	static Painter bootsD(M m, int cuff, int sole) {
		return (p, path) -> {
			for (float x : new float[]{4, 17}) {
				p.poly(m, x, 5, x + 7, 5, x + 7, 20, x + 11, 22, x + 11, 27, x, 27);
				p.rect(x - 0.5f, 4, 8, 3, C(cuff));
				p.rect(x, 26, 11, 2, C(sole));
			}
		};
	}

	static final float[] WING_BAT = {16, 10, 4, 5, 2, 10, 3, 18, 6, 15, 8, 19, 11, 16, 14, 20, 16, 16};
	static final float[] WING_SOFT = {16, 10, 7, 3, 2, 7, 2, 15, 5, 21, 10, 25, 16, 18};

	static Painter wingsD(M m, float[] shape, int line) {
		return (p, path) -> {
			wings(p, m, shape);
			if (line != 0) for (int s = -1; s <= 1; s += 2) {
				p.strokeFlat(new Line2D.Float(16, 11, 16 + s * 11, 5), 0.6f, C(line));
				p.strokeFlat(new Line2D.Float(16, 12, 16 + s * 13, 12), 0.6f, C(line));
				p.strokeFlat(new Line2D.Float(16, 13, 16 + s * 9, 21), 0.6f, C(line));
			}
			p.oval(16, 14, 1.6f, 4, C(dk(op(line == 0 ? 0x3A3A3A : line), 0.2f)));
		};
	}

	static Painter jar(Mo inside, int lid) {
		return (p, path) -> {
			p.fill(RR(7, 8, 18, 21, 4), A(0xD8F0FF, 110), false);
			at(p, 9, 12, 14, inside);
			p.strokeFlat(RR(7.5f, 8.5f, 17, 20, 4), 1, A(0xFFFFFF, 200));
			p.rrect(8, 4, 16, 5, 1.5f, metal(lid));
			p.fill(R(10, 12, 1.2f, 12), A(0xFFFFFF, 140), false);
		};
	}

	/** Trank-Behälter: der Inhalt (liquid) wird im Spiel in der Trankfarbe eingefärbt. */
	static Painter potion(Mo body, Shape liquid, Mo front) {
		return (p, path) -> {
			if (path.endsWith("overlay")) {
				p.fill(liquid, C(0xFFFFFF), false);
				return;
			}
			body.draw(p);
			p.fill(liquid, C(path.endsWith("glass_bottle") ? 0x8A8F99 : 0xF2F2F2), false);
			if (front != null) front.draw(p);
		};
	}

	static ArtDesigns.Icon icon(Shape s) {
		return (p, full) -> p.fill(S(s, 4.5f, 4.6f, 9.4f), full);
	}

	static Painter fireD(Shape s, int c1, int c2) {
		return (p, path) -> rising(p, path, (q, x, y, i) -> q.fill(S(s, x, y, 7.5f), C(i % 2 == 0 ? c1 : c2)));
	}

	static Painter particleD(Shape s) {
		return (p, path) -> p.fill(S(s, 8, 8, 15), C(particleColor(path)));
	}

	static Painter glintD(Shape s, int c1, int c2) {
		return (p, path) -> glint(p, (q, x, y, i) -> q.fill(S(s, x, y, 5), C(i % 2 == 0 ? c1 : c2), false));
	}

	static Painter invD(int light, M panel, int slot, int shadow, int border) {
		return (p, path) -> remap(p, light, panel, slot, shadow, border);
	}

	// ================= Registrieren =================

	static void add(Map<String, Design[]> m, String cat, Design... more) {
		Design[] old = m.getOrDefault(cat, new Design[0]);
		List<Design> all = new ArrayList<>(Arrays.asList(old));
		all.addAll(Arrays.asList(more));
		m.put(cat, all.toArray(new Design[0]));
	}

	static void extend(Map<String, Design[]> m) {
		// ---------- Werkzeug-Formen (für mehrere Kategorien) ----------
		Design sense = d("Sense", H, 0x4A3020, item(ArtMore::scythe));
		Design knochen = d("Knochen", H, 0xF2EEE0, item(ArtMore::bone));
		Design hexenbesen = d("Hexenbesen", H, 0x9A4AFF, item(ArtMore::witchBroom));
		Design kuerbisLolli = d("Kürbis-Lolli", H, 0xF08A1A, item(ArtMore::pumpkinPop));
		Design geistStab = d("Geister-Stab", H, 0xFFFFFF, item(ArtMore::ghostStick));
		Design karamell = d("Karamellapfel", H + " süß", 0xD0202E, item(ArtMore::caramelApple));
		Design eiStab = d("Osterei-Stab", O + " ei", 0x8AD8FF, item(ArtMore::eggWand));
		Design tulpe = d("Tulpe", O + " blume", 0xE0204A, item(ArtMore::tulipStick));
		Design schokoLolli = d("Schoko-Hase am Stiel", O + " schokolade süß", 0x8A5A2A, item(ArtMore::chocoLolli));
		Design karotte = d("Oster-Karotte", O + " gemüse", 0xF08A24, item((p) -> carrot(p)));
		Design pfanneSpeck = d("Bratpfanne", "küche essen kochen", 0x2B2B30, item(p -> pan(p, 0)));
		Design pfannkuchen = d("Pfannkuchen-Pfanne", "küche essen kochen süß", 0xE8B060, item(p -> pan(p, 1)));
		Design spiegelei = d("Spiegelei-Pfanne", "küche essen kochen", 0xFFC21A, item(p -> pan(p, 2)));
		Design nudelholz = d("Nudelholz", "küche backen", 0xE8B878, item(ArtMore::rollingPin));
		Design klopfer = d("Fleischklopfer", "küche", 0xC8CCD4, item(ArtMore::tenderizer));
		Design hammer = d("Hammer", "werkzeug", 0x6A707A, item(ArtMore::hammer));
		Design besen = d("Schneebesen", "küche backen", 0xD0D4DC, item(ArtMore::whisk));
		Design wender = d("Pfannenwender", "küche kochen", 0x2A2A30, item(ArtMore::spatula));
		Design loeffel = d("Kochlöffel", "küche kochen holz", 0xD8A060, item(ArtMore::spoon));
		Design paddel = d("Paddel", "wasser boot holz", 0xC8904A, item(ArtMore::paddle));
		Design klatsche = d("Fliegenklatsche", "lustig", 0x3AA8FF, item(ArtMore::swatter));
		Design pinsel = d("Pinsel", "malen kunst", 0x3A8AFF, item(ArtMore::brush));
		Design baguette = d("Baguette", "essen brot", 0xE8B060, item(ArtMore::baguette));
		Design mais = d("Maiskolben", "essen gemüse", 0xFFE04A, item(ArtMore::corn));
		Design eis = d("Eis am Stiel", "eis sommer süß", 0xFF4A8A, item(ArtMore::popsicle));
		Design feder = d("Feder", "vogel bunt", 0x3AA8FF, item(ArtMore::feather));

		add(m, "Mace", pfanneSpeck, pfannkuchen, spiegelei, nudelholz, klopfer, hammer, besen,
			knochen, kuerbisLolli, geistStab, eiStab, schokoLolli);
		add(m, "Sword", baguette, feder, pinsel, mais, eis, sense, knochen, geistStab, tulpe, eiStab);
		add(m, "Axe", wender, klatsche, paddel, hammer, d("Fleischklopfer", "küche", 0xC8CCD4, item(ArtMore::tenderizer)),
			sense, hexenbesen, kuerbisLolli, karotte, tulpe);
		add(m, "Spear", loeffel, pinsel, mais, feder, baguette, knochen, geistStab, hexenbesen, karotte, eiStab);
		add(m, "Pickaxe", hammer, klopfer, besen, klatsche, nudelholz, sense, knochen, karamell, tulpe, schokoLolli);
		add(m, "Shovel", loeffel, wender, paddel, eis, pinsel, kuerbisLolli, geistStab, hexenbesen, karotte, eiStab);
		add(m, "Breeze Rod", baguette, mais, nudelholz, feder, eis, knochen, hexenbesen, karamell, karotte, tulpe);
		add(m, "Trident", besen, pinsel, paddel, loeffel, klatsche, sense, knochen, kuerbisLolli, eiStab, schokoLolli);
		add(m, "Arrows", feder, baguette, mais, pinsel, eis, knochen, geistStab, hexenbesen, karotte, tulpe);

		// ---------- Motive ----------
		Design geist = d("Geist", H, 0xFFFFFF, item(ArtMore::ghost));
		Design fledermaus = d("Fledermaus", H, 0x3A2A4A, item(ArtMore::bat));
		Design totenkopf = d("Totenkopf", H, 0xF2EEE0, item(ArtMore::skull));
		Design hexenhut = d("Hexenhut", H, 0x5A3A7A, item(ArtMore::witchHat));
		Design bonbon = d("Halloween-Bonbon", H + " süß", 0xFF8A1A, item(ArtMore::candy));
		Design kessel = d("Hexenkessel", H, 0x5AE03A, item(ArtMore::cauldron));
		Design grabstein = d("Grabstein", H, 0x9AA0AA, item(ArtMore::tomb));
		Design spinne = d("Spinne", H, 0x22222C, item(ArtMore::spider));
		Design candyCorn = d("Candy Corn", H + " süß", 0xFF8A1A, item(ArtMore::candyCorn));
		Design gift = d("Giftflasche", H, 0x5AE03A, item(ArtMore::poison));
		Design laterne = d("Kürbis-Laterne", H, 0xF08A1A, item(ArtMore::jack));
		Design katze = d("Schwarze Katze", H + " tier", 0x1E1E28, item(ArtMore::blackCat));
		Design mumie = d("Mumie", H, 0xE8E0C8, item(ArtMore::mummy));
		Design monster = d("Frankenstein", H, 0x7AC85A, item(ArtMore::frank));

		Design eiZack = d("Osterei Zickzack", O + " ei bunt", 0x8AD8FF, item(ArtMore::eggZig));
		Design eiPunkte = d("Osterei Punkte", O + " ei", 0xFFB8D8, item(ArtMore::eggDots));
		Design eiStreifen = d("Osterei Streifen", O + " ei bunt", 0xFFE04A, item(ArtMore::eggStripes));
		Design eiGold = d("Goldenes Osterei", O + " ei gold", 0xFFD04A, item(ArtMore::eggGold));
		Design eiSchoko = d("Schoko-Ei", O + " ei schokolade süß", 0x7A4220, item(ArtMore::eggChoco));
		Design eiKueken = d("Küken im Ei", O + " ei küken", 0xFFE04A, item(ArtMore::eggChick));
		Design hase = d("Osterhase", O + " hase tier", 0xF8F6F8, item(ArtMore::bunny));
		Design kueken = d("Küken", O + " tier", 0xFFE04A, item(ArtMore::chick));
		Design schokoHase = d("Schoko-Hase", O + " hase schokolade süß", 0x8A5A2A, item(ArtMore::chocoBunny));
		Design korb = d("Osterkorb", O + " ei", 0xC8904A, item(ArtMore::basket));
		Design tulpeI = d("Tulpe", O + " blume", 0xE0204A, item(ArtMore::tulip));
		Design lamm = d("Lamm", O + " tier", 0xF8F6F0, item(ArtMore::lamb));
		Design nest = d("Osternest", O + " ei", 0x8A5A2A, item(ArtMore::nest));

		Design krone = d("Krone", "gold könig", 0xFFD04A, item(ArtMore::crown));
		Design diamant = d("Diamant", "edelstein glitzer", 0x3AC8FF, item(ArtMore::gem));
		Design rakete = d("Rakete", "weltraum", 0xF2F2F2, item(ArtMore::rocket));
		Design ufo = d("UFO", "weltraum alien", 0xB8BEC8, item(ArtMore::ufo));
		Design controller = d("Controller", "gaming spiel", 0x2A2A34, item(ArtMore::controller));
		Design frosch = d("Frosch", "tier süß", 0x5AC83A, item(ArtMore::frog));
		Design pilz = d("Fliegenpilz", "natur wald", 0xE0202E, item(ArtMore::mushroom));
		Design avocado = d("Avocado", "essen obst", 0x7AB04A, item(ArtMore::avocado));
		Design sonne = d("Sonne", "sommer wetter", 0xFFC21A, item(ArtMore::sun));
		Design pfote = d("Pfote", "tier hund katze", 0xA8704A, item(ArtMore::paw));

		add(m, "Wind Charge", geist, fledermaus, bonbon, eiPunkte, kueken, lamm, diamant, ufo, sonne, frosch);
		add(m, "Helmet", hexenhut, laterne, mumie, hase, kueken, eiKueken, krone, frosch, pilz, ufo);
		add(m, "Totem", mumie, monster, geist, hase, kueken, lamm, frosch, krone, pilz, sonne);
		String X = "weihnachten winter xmas mütze totem";
		add(m, "Totem",
			d("Weihnachts-Totem Rot", X, 0xE0202E, item(p -> santaTotem(p, 0xE0202E))),
			d("Weihnachts-Totem Grün", X, 0x2A9A4A, item(p -> santaTotem(p, 0x2A9A4A))),
			d("Weihnachts-Totem Blau", X, 0x2A6AE0, item(p -> santaTotem(p, 0x2A6AE0))),
			d("Weihnachts-Totem Rosa", X, 0xFF6AB8, item(p -> santaTotem(p, 0xFF6AB8))),
			d("Weihnachts-Totem Lila", X, 0x8A4AE0, item(p -> santaTotem(p, 0x8A4AE0))),
			d("Weihnachts-Totem Gold", X, 0xE8B020, item(p -> santaTotem(p, 0xE8B020))));
		add(m, "Golden Apple", bonbon, candyCorn, d("Karamellapfel", H + " süß", 0xD0202E, (p, path) -> {
			p.axis(9, 30, 16, 4);
			caramelApple(p);
		}), eiSchoko, schokoHase, eiGold, avocado, pilz, krone, diamant);
		add(m, "Ench. Golden Apple", laterne, kessel, totenkopf, eiZack, eiStreifen, nest, krone, diamant, sonne, ufo);
		add(m, "Ender Pearl", geist, totenkopf, d("Mondsichel", H + " nacht", 0xFFF2A8, item(p -> p.fill(MOON, gradD(0xE0C060, 0xFFF8C8)))),
			eiPunkte, eiZack, kueken, diamant, frosch, pfote, sonne);
		add(m, "Crossbow", katze, spinne, kessel, korb, kueken, lamm, controller, ufo, rakete, frosch);
		add(m, "Cobweb", spinne, fledermaus, geist, tulpeI, lamm, hase, pfote, sonne, pilz, diamant);

		// ---------- Kristall ----------
		M nightGlass = (x, y) -> op(hash((int) x, (int) y) % 23 == 0 ? 0xFFF2A8 : 0x24143A);
		M pastel = dots(0xC8F0FF, 0xFFB8D8, 3);
		add(m, "End Crystal",
			d("Geist", H, 0xFFFFFF, crystal(nightGlass, C(0x3A1A5A), ArtMore::ghost)),
			d("Totenkopf", H, 0xF2EEE0, crystal(C(0x1A1418), gradD(0xFF6A1A, 0xFFC03A), ArtMore::skull)),
			d("Fledermaus", H, 0x3A2A4A, crystal(vstr(0xF08A1A, 0xE07810, 2), C(0x1A1020), ArtMore::bat)),
			d("Osterei", O + " ei", 0x8AD8FF, crystal(pastel, C(0xFFF8E8), ArtMore::eggZig)),
			d("Küken", O + " tier", 0xFFE04A, crystal(C(0xB8F0A0), C(0x8AD8FF), ArtMore::chick)),
			d("Osterhase", O + " hase", 0xF8F6F8, crystal(hcols(0, 4, 0xFFE04A, 0xB8F0A0, 0x8AC8FF, 0xFFB8D8), C(0x8AE07A), ArtMore::bunny)),
			d("Krone", "gold könig", 0xFFD04A, crystal(C(0x8A1A2A), C(0x3A0A14), ArtMore::crown)),
			d("Diamant", "edelstein", 0x3AC8FF, crystal(gradD(0x1A4A8A, 0x3AA8E0), C(0x0A1A3A), ArtMore::gem)),
			d("UFO", "weltraum alien", 0xB8BEC8, crystal(nightGlass, C(0x0A1A10), ArtMore::ufo)),
			d("Fliegenpilz", "natur", 0xE0202E, crystal(dots(0xE0202E, 0xFFFFFF, 4), C(0x3A8A2A), ArtMore::mushroom)));

		// ---------- Blöcke ----------
		M purple = grad(0x1A0A2A, 0x3A1A5A, 0, 32);
		M orange = vstr(0xF08A1A, 0xE07810, 4);
		M easter = hcols(0, 4, 0xFFF0A8, 0xC8F0B8, 0xB8E0FF, 0xFFD0E8);
		M grass = noise(0x6AC84A, 0.15f);
		M web = (x, y) -> {
			double dx = x - 16, dy = y - 16, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
			boolean spoke = Math.abs(Math.sin(a * 4)) < 0.06 * 16 / Math.max(2, r);
			boolean ring = Math.abs((r % 5) - 2.5) < 0.45;
			return op(spoke || ring ? 0xE0E0E8 : 0x14141C);
		};
		add(m, "Obsidian",
			d("Geister-Block", H, 0x3A1A5A, block(purple, ArtMore::ghost, 24)),
			d("Fledermaus-Block", H, 0xF08A1A, block(orange, ArtMore::bat, 26)),
			d("Spinnennetz", H, 0x14141C, block(web, null, 0)),
			d("Osterei-Block", O, 0xFFF0A8, block(easter, ArtMore::eggDots, 24)),
			d("Hasen-Block", O, 0xC8F0B8, block(grass, ArtMore::bunny, 26)),
			d("Küken-Block", O, 0xB8E0FF, block(dots(0xB8E0FF, 0xFFFFFF, 6), ArtMore::chick, 24)),
			d("Diamant-Block", "edelstein", 0x3AC8FF, block(C(0x14182A), ArtMore::gem, 26)),
			d("Pilz-Block", "natur", 0xE0202E, block(grass, ArtMore::mushroom, 26)),
			d("Pfoten-Block", "tier", 0xA8704A, block(checker(0xF4E8D8, 0xE8D4C0, 8), ArtMore::paw, 24)),
			d("UFO-Block", "weltraum", 0x0A1030, block((x, y) -> op(hash((int) x, (int) y) % 17 == 0 ? 0xFFFFFF : 0x0A1030), ArtMore::ufo, 26)));
		add(m, "Glowstone",
			d("Kürbis-Laterne", H, 0xFF8A1A, block(gradD(0xFF8A1A, 0xFFE04A), ArtMore::jack, 26)),
			d("Hexenkessel", H, 0x5AE03A, block(purple, ArtMore::cauldron, 26)),
			d("Candy Corn", H + " süß", 0xFF8A1A, block(C(0x2A1A3A), ArtMore::candyCorn, 24)),
			d("Osterkorb", O, 0xC8904A, block(easter, ArtMore::basket, 26)),
			d("Tulpen", O + " blume", 0xE0204A, block(C(0xFFF4C8), ArtMore::tulip, 26)),
			d("Lamm", O + " tier", 0xF8F6F0, block(grass, ArtMore::lamb, 26)),
			d("Sonne", "sommer", 0xFFC21A, block(C(0x6AC8FF), ArtMore::sun, 28)),
			d("Krone", "gold", 0xFFD04A, block(C(0x8A1A2A), ArtMore::crown, 26)),
			d("Diamant", "edelstein", 0x3AC8FF, block(gradD(0xFFFFFF, 0xC8F0FF), ArtMore::gem, 26)),
			d("Frosch", "tier", 0x5AC83A, block(C(0x3A8ACA), ArtMore::frog, 26)));
		add(m, "Respawn Anchor",
			d("Grabstein", H, 0x9AA0AA, block(purple, ArtMore::tomb, 26)),
			d("Totenkopf", H, 0xF2EEE0, block(C(0x1A1418), ArtMore::skull, 24)),
			d("Spinne", H, 0x22222C, block(web, ArtMore::spider, 22)),
			d("Osternest", O, 0x8A5A2A, block(grass, ArtMore::nest, 26)),
			d("Schoko-Hase", O + " schokolade", 0x8A5A2A, block(easter, ArtMore::chocoBunny, 26)),
			d("Goldenes Osterei", O + " gold", 0xFFD04A, block(C(0x6A3AB0), ArtMore::eggGold, 24)),
			d("Controller", "gaming", 0x2A2A34, block(C(0x3AD0FF), ArtMore::controller, 26)),
			d("UFO", "weltraum", 0xB8BEC8, block(C(0x0A1030), ArtMore::ufo, 26)),
			d("Avocado", "essen", 0x7AB04A, block(C(0xFFF4C8), ArtMore::avocado, 26)),
			d("Fliegenpilz", "natur", 0xE0202E, block(grass, ArtMore::mushroom, 26)));
		add(m, "TNT",
			d("Mumie", H, 0xE8E0C8, block(C(0x3A2A1A), ArtMore::mummy, 26)),
			d("Frankenstein", H, 0x7AC85A, block(purple, ArtMore::frank, 26)),
			d("Schwarze Katze", H + " tier", 0x1E1E28, block(orange, ArtMore::blackCat, 26)),
			d("Osterhase", O + " hase", 0xF8F6F8, block(easter, ArtMore::bunny, 26)),
			d("Osterei Zickzack", O + " ei", 0x8AD8FF, block(C(0xFFF4C8), ArtMore::eggZig, 24)),
			d("Küken", O, 0xFFE04A, block(grass, ArtMore::chick, 26)),
			d("Rakete", "weltraum", 0xF2F2F2, block(C(0x0A1030), ArtMore::rocket, 26)),
			d("Krone", "gold", 0xFFD04A, block(C(0x2A1A6A), ArtMore::crown, 26)),
			d("Sonne", "sommer", 0xFFC21A, block(C(0x6AC8FF), ArtMore::sun, 28)),
			d("Frosch", "tier", 0x5AC83A, block(C(0x3A8ACA), ArtMore::frog, 26)));

		// ---------- Rüstung ----------
		add(m, "Chestplate",
			d("Kürbis-Shirt", H, 0xF08A1A, shirtD(hstr(0xF08A1A, 0x1A1A22, 3), ArtMore::jack)),
			d("Skelett-Pulli", H, 0x1A1A22, shirtD(C(0x1A1A22), ArtMore::skull)),
			d("Geister-Pulli", H, 0x5A3A7A, shirtD(C(0x5A3A7A), ArtMore::ghost)),
			d("Oster-Shirt", O, 0xFFF0A8, shirtD(C(0xFFF0A8), ArtMore::eggZig)),
			d("Hasen-Pulli", O + " hase", 0xFFB8D8, shirtD(C(0xFFB8D8), ArtMore::bunny)),
			d("Küken-Shirt", O, 0x8AD8FF, shirtD(C(0x8AD8FF), ArtMore::chick)),
			d("Hawaii-Hemd", "sommer bunt", 0x2AC8D0, shirtD(dots(0x2AC8D0, 0xFF6AA8, 5), null)),
			d("Trikot", "sport fußball", 0xE0202E, shirtD(vstr(0xE0202E, 0xFFFFFF, 3), null)),
			d("Regenbogen-Shirt", "bunt regenbogen", 0xFF8A1A, shirtD(hcols(4, 4, 0xE0303A, 0xFF8A1A, 0xFFE04A, 0x4AD06A, 0x3A8AFF, 0x9A4AFF), null)),
			d("Gaming-Shirt", "gaming", 0x2A2A34, shirtD(C(0x2A2A34), ArtMore::controller)));
		add(m, "Leggings",
			d("Kürbis-Hose", H, 0xF08A1A, pantsD(vstr(0xF08A1A, 0xE07810, 2.5f), 0x1A1A22)),
			d("Skelett-Hose", H, 0x1A1A22, pantsD((x, y) -> op(((int) y) % 5 == 0 && ((int) x) % 8 > 2 ? 0xF2EEE0 : 0x1A1A22), 0x3A3A44)),
			d("Hexen-Strumpfhose", H, 0x9A4AFF, pantsD(hstr(0x9A4AFF, 0x1A1A22, 2.5f), 0x3AC83A)),
			d("Pastell-Karo", O, 0xFFD0E8, pantsD(checker(0xFFD0E8, 0xB8E0FF, 4), 0xFFE04A)),
			d("Eier-Punkte", O, 0xC8F0B8, pantsD(dots(0xC8F0B8, 0xFFFFFF, 5), 0xFF8AB0)),
			d("Hasen-Hose", O + " hase", 0xFFB8D8, pantsD(C(0xFFB8D8), 0xFFFFFF)),
			d("Jeans", "kleidung", 0x3A5A9A, pantsD(noise(0x3A5A9A, 0.1f), 0x6A4020)),
			d("Regenbogen-Hose", "bunt", 0xFF8A1A, pantsD(hcols(4, 3.5f, 0xE0303A, 0xFF8A1A, 0xFFE04A, 0x4AD06A, 0x3A8AFF, 0x9A4AFF), 0xFFFFFF)),
			d("Tarnhose", "camo", 0x5A6A3A, pantsD(camo(0x5A6A3A, 0x3A4A2A, 0x8A7A4A), 0x2A2A20)),
			d("Pyjama", "schlafen nacht sterne", 0x2A3A7A, pantsD(dots(0x2A3A7A, 0xFFF2A8, 5), 0xFFFFFF)));
		add(m, "Boots",
			d("Hexenstiefel", H, 0x5A3A7A, bootsD(C(0x3A2A4A), 0x9A4AFF, 0x1A1020)),
			d("Kürbis-Stiefel", H, 0xF08A1A, bootsD(vstr(0xF08A1A, 0xE07810, 2), 0x3AA83A, 0x2A1A10)),
			d("Geister-Socken", H, 0xFFFFFF, bootsD(C(0xF4F4FA), 0x5A3A7A, 0x8A8AA0)),
			d("Pastell-Gummistiefel", O, 0xB8E0FF, bootsD(C(0xB8E0FF), 0xFFB8D8, 0x8A8AA0)),
			d("Eier-Socken", O, 0xFFF0A8, bootsD(dots(0xFFF0A8, 0xFF8AB0, 3), 0x6AD06A, 0x8A8AA0)),
			d("Küken-Schuhe", O, 0xFFE04A, bootsD(C(0xFFE04A), 0xFF8A1A, 0xFF8A1A)),
			d("Gummistiefel", "regen", 0xFFD21A, bootsD(C(0xFFD21A), 0xF0B010, 0x2A2A30)),
			d("Sneaker", "sport", 0xFFFFFF, bootsD(C(0xF4F4F8), 0xE0202E, 0x2A2A30)),
			d("Cowboystiefel", "western", 0x8A5A2A, bootsD(wood(0x8A5A2A), 0xC8904A, 0x3A2010)),
			d("Astronauten-Stiefel", "weltraum", 0xD0D4DC, bootsD(metal(0xD0D4DC), 0x3A8AFF, 0x5A5A66)));
		add(m, "Elytra",
			d("Hexenflügel", H, 0x9A4AFF, wingsD(gradD(0x3A1A5A, 0x9A4AFF), WING_BAT, 0x1A0A2A)),
			d("Spinnennetz-Flügel", H, 0x1A1A22, wingsD(C(0x1A1A22), WING_SOFT, 0xE0E0E8)),
			d("Kürbisflügel", H, 0xF08A1A, wingsD(gradD(0xC8500A, 0xFFB03A), WING_BAT, 0x3A1A06)),
			d("Pastellflügel", O, 0xFFB8D8, wingsD(gradD(0xFFB8D8, 0xB8E0FF), WING_SOFT, 0)),
			d("Kükenflügel", O, 0xFFE04A, wingsD(C(0xFFE04A), WING_SOFT, 0xF0C810)),
			d("Osterei-Flügel", O + " ei", 0xC8F0B8, wingsD(hcols(2, 3, 0xFFF0A8, 0xC8F0B8, 0xB8E0FF, 0xFFD0E8), WING_SOFT, 0)),
			d("Regenbogenflügel", "bunt", 0xFF8A1A, wingsD(rainbow(4), WING_SOFT, 0)),
			d("Eisflügel", "eis " + W, 0xA8E0FF, wingsD(gradD(0x8AC8FF, 0xFFFFFF), WING_SOFT, 0x5A9AE0)),
			d("Goldflügel", "gold", 0xFFD04A, wingsD(gradD(0xC8901A, 0xFFF08A), WING_SOFT, 0xA0701A)),
			d("Feenflügel", "magie", 0xB8F0FF, wingsD(A(0xB8F0FF, 170), WING_SOFT, 0xFF8AE0)));

		// ---------- Schild ----------
		add(m, "Shield",
			d("Geist", H, 0xFFFFFF, shield(purple, 0x1A0A2A, ArtMore::ghost)),
			d("Kürbis", H, 0xF08A1A, shield(C(0x1A1A22), 0xF08A1A, ArtMore::jack)),
			d("Spinnennetz", H, 0x14141C, shield(web, 0x5A5A66, ArtMore::spider)),
			d("Osterei", O, 0x8AD8FF, shield(easter, 0xFFFFFF, ArtMore::eggZig)),
			d("Osterhase", O + " hase", 0xF8F6F8, shield(grass, 0x3A8A2A, ArtMore::bunny)),
			d("Küken", O, 0xFFE04A, shield(C(0x8AD8FF), 0xFFFFFF, ArtMore::chick)),
			d("Krone", "gold", 0xFFD04A, shield(C(0x8A1A2A), 0xFFD04A, ArtMore::crown)),
			d("Diamant", "edelstein", 0x3AC8FF, shield(C(0x14182A), 0x3AC8FF, ArtMore::gem)),
			d("UFO", "weltraum", 0xB8BEC8, shield(C(0x0A1030), 0x6AE04A, ArtMore::ufo)),
			d("Controller", "gaming", 0x2A2A34, shield(C(0x3AD0FF), 0x2A2A34, ArtMore::controller)));

		// ---------- Bogen ----------
		add(m, "Bow",
			d("Mondsichel", H + " nacht", 0xFFF2A8, item(p -> {
				p.fill(MOON, gradD(0xE0C060, 0xFFF8C8));
				p.strokeFlat(new Line2D.Float(9, 6, 9, 26), 0.8f, C(0xF4F4F4));
			})),
			d("Knochenbogen", H, 0xF2EEE0, item(p -> {
				p.stroke(new Arc2D.Float(4, 4, 24, 24, 45, 180, Arc2D.OPEN), 2.6f, C(0xF2EEE0));
				p.oval(24.5f, 7.5f, 2.2f, 2.2f, C(0xF2EEE0));
				p.oval(7.5f, 24.5f, 2.2f, 2.2f, C(0xF2EEE0));
				p.strokeFlat(new Line2D.Float(24.5f, 7.5f, 7.5f, 24.5f), 0.6f, C(0xE0E0E8));
			})),
			fledermaus,
			d("Croissant", "essen frühstück", 0xE0A050, item(p -> {
				for (int i = 0; i < 5; i++) {
					double a = Math.PI * (0.9 + i * 0.3);
					p.oval(16 + (float) Math.cos(a) * 9, 18 + (float) Math.sin(a) * 9, 4.5f - Math.abs(i - 2) * 0.8f, 4 - Math.abs(i - 2) * 0.6f, gradD(0xC8803A, 0xF0C070));
				}
			})),
			d("Hufeisen", "glück", 0x8A909A, item(p -> {
				p.stroke(new Arc2D.Float(6, 6, 20, 20, 200, 320, Arc2D.OPEN), 4f, metal(0x8A909A));
				for (int i = 0; i < 6; i++) {
					double a = Math.toRadians(220 + i * 38);
					p.fill(E(16 + (float) Math.cos(a) * 10, 16 - (float) Math.sin(a) * 10, 0.7f, 0.7f), C(0x2A2A30), false);
				}
			})),
			d("Kopfhörer", "musik", 0x2A2A34, item(p -> {
				p.stroke(new Arc2D.Float(5, 4, 22, 24, 0, 180, Arc2D.OPEN), 2.4f, C(0x2A2A34));
				p.rrect(3, 15, 6, 10, 2.5f, C(0xE0202E));
				p.rrect(23, 15, 6, 10, 2.5f, C(0xE0202E));
			})),
			d("Karottenbogen", O, 0xF08A24, item(p -> {
				p.stroke(new Arc2D.Float(4, 4, 24, 24, 45, 180, Arc2D.OPEN), 3f, stripes(0xF08A24, 0xC86A14, 2));
				p.fill(PLUS(E(25, 5, 3, 1.5f), E(26, 8, 1.5f, 3)), C(0x3AA83A));
				p.strokeFlat(new Line2D.Float(24.5f, 7.5f, 7.5f, 24.5f), 0.6f, C(0xF4F4F4));
			})),
			d("Tulpenranke", O + " blume", 0xE0204A, item(p -> {
				p.stroke(new Arc2D.Float(4, 4, 24, 24, 45, 180, Arc2D.OPEN), 2f, C(0x3A9A3A));
				at(p, 18, 0, 12, ArtMore::tulip);
				at(p, 1, 19, 12, ArtMore::tulip);
			})),
			d("Eierkette", O + " ei", 0xFFB8D8, item(p -> {
				for (int i = 0; i < 5; i++) {
					double a = Math.toRadians(45 + i * 45);
					float x = 16 + (float) Math.cos(a) * 11, y = 16 - (float) Math.sin(a) * 11;
					Mo[] eggs = {ArtMore::eggZig, ArtMore::eggDots, ArtMore::eggStripes, ArtMore::eggGold, ArtMore::eggDots};
					at(p, x - 4, y - 4, 8, eggs[i]);
				}
			})),
			d("Regenbogen-Schlange", "tier bunt", 0x4AD06A, item(p -> {
				p.stroke(CURVE(6, 26, 4, 16, 12, 14, 20, 12, 16, 6, 14, 2, 22, 4), 3.4f, rainbow(3));
				p.oval(23, 4.5f, 2.5f, 2, C(0x4AD06A));
				p.fill(E(23.5f, 4, 0.6f, 0.6f), C(0x111111), false);
			})));

		// ---------- Tränke ----------
		Shape bottleLiquid = PLUS(E(16, 21, 7.5f, 6.5f));
		add(m, "Potions",
			d("Hexenkessel", H, 0x2A2A32, potion(p -> {
				p.rect(8, 25, 3, 4, C(0x1A1A22));
				p.rect(21, 25, 3, 4, C(0x1A1A22));
				p.oval(16, 19, 11.5f, 9, gradD(0x1A1A22, 0x4A4A58));
				p.rrect(3.5f, 9, 25, 4.5f, 2, C(0x3A3A46));
			}, E(16, 11, 10.5f, 2.3f), p -> {
				p.oval(11, 8, 1.8f, 1.8f, C(0xFFFFFF));
				p.oval(19, 6.5f, 2.2f, 2.2f, C(0xFFFFFF));
			})),
			d("Giftflasche", H, 0x3A3A44, potion(p -> {
				p.rect(13.5f, 2.5f, 5, 3, C(0x6A4020));
				p.rect(13, 5.5f, 6, 5, A(0xC8F0D8, 210));
				p.oval(16, 20, 10, 9.5f, A(0xD8F0FF, 160));
			}, E(16, 21, 8.5f, 7.5f), p -> at(p, 11, 15, 10, ArtMore::skull))),
			d("Kürbis-Eimer", H, 0xF08A1A, potion(p -> {
				p.strokeFlat(new Arc2D.Float(6, 2, 20, 18, 0, 180, Arc2D.OPEN), 1.2f, C(0x2A2A30));
				pumpkin(p, 16, 19, 11, 9.5f, false);
			}, E(16, 11.5f, 8, 2), p -> p.poly(C(0x2A1406), 11, 18, 14, 18, 12.5f, 15))),
			d("Ei-Flasche", O + " ei", 0xFFB8D8, potion(p -> {
				p.rect(14, 2, 4, 3, C(0xFF8AB0));
				p.fill(EGG, A(0xE8F8FF, 150));
			}, AND(EGG, R(0, 14, 32, 18)), p -> p.fill(E(11.5f, 10, 1.4f, 2.5f), C(0xFFFFFF), false))),
			d("Karottensaft", O + " trinken", 0xF08A24, potion(p -> {
				p.poly(A(0xE8F8FF, 160), 8, 6, 24, 6, 22, 29, 10, 29);
				p.line(20, 2, 18, 12, 1.2f, C(0xFF4A8A));
				at(p, 20, 1, 10, q -> {
					q.axis(5, 27, 27, 5);
					carrot(q);
				});
			}, POLY(8.6f, 12, 23.4f, 12, 21.8f, 28, 10.2f, 28), null)),
			d("Schoko-Milch", O + " trinken schokolade", 0x8A5A2A, potion(p -> {
				p.rrect(7, 8, 18, 20, 3, C(0xF4F4F8));
				p.stroke(new Arc2D.Float(21, 12, 8, 10, -90, 180, Arc2D.OPEN), 1.6f, C(0xF4F4F8));
			}, R(8, 9, 16, 5), p -> {
				p.fill(PLUS(E(12, 20, 2, 3), E(20, 20, 2, 3), E(16, 22, 3.5f, 3)), C(0x8A5A2A), false);
			})),
			d("Teetasse", "trinken", 0xF4F4F8, potion(p -> {
				p.oval(16, 27, 12, 2.6f, C(0xE8E8F0));
				p.fill(PLUS(MINUS(E(15, 15, 10, 11), R(0, 0, 32, 15))), dots(0xFFFFFF, 0x8AB8E8, 4));
				p.stroke(new Arc2D.Float(22, 15, 7, 7, -90, 180, Arc2D.OPEN), 1.4f, C(0xF4F4F8));
			}, E(15, 15.5f, 9.5f, 1.8f), null)),
			d("Bubble Tea", "trinken süß", 0xE8C8A0, potion(p -> {
				p.poly(A(0xE8F8FF, 150), 8, 8, 24, 8, 22, 29, 10, 29);
				p.rrect(7, 6, 18, 3, 1.5f, C(0xFF8AB0));
				p.line(18, 0, 16, 18, 1.6f, C(0x3AD0FF));
			}, POLY(8.5f, 11, 23.5f, 11, 21.9f, 28, 10.1f, 28), p -> {
				for (int i = 0; i < 6; i++) p.oval(11.5f + (i % 3) * 4.5f, 24 + (i / 3) * 2.5f, 1.4f, 1.4f, C(0x2A1A14));
			})),
			d("Reagenzglas", "labor wissenschaft", 0xB8F0FF, potion(p -> {
				p.fill(RR(12, 2, 8, 28, 4), A(0xE8F8FF, 150), false);
				p.rect(11, 2, 10, 2, C(0xB8BEC8));
			}, RR(12.8f, 12, 6.4f, 17.2f, 3.2f), p -> p.fill(R(13.5f, 5, 1, 20), A(0xFFFFFF, 160), false))),
			d("Cocktail", "trinken party sommer", 0xFF6AA8, potion(p -> {
				p.line(16, 16, 16, 27, 1.4f, A(0xE8F8FF, 200));
				p.oval(16, 28, 6, 1.6f, A(0xE8F8FF, 200));
				p.poly(A(0xE8F8FF, 150), 4, 5, 28, 5, 16, 17);
				p.oval(25, 6, 3, 3, C(0xFFE04A));
			}, POLY(6.5f, 7, 25.5f, 7, 16, 15.5f), p -> p.line(22, 1, 12, 12, 0.9f, C(0xE0202E)))));

		// ---------- Gläser (XP) ----------
		add(m, "XP Bottle",
			d("Augenglas", H, 0xF8F6F4, jar(p -> {
				for (float[] q : new float[][]{{10, 12}, {21, 11}, {15, 21}, {23, 23}, {8, 24}}) {
					p.oval(q[0], q[1], 4, 4, C(0xF8F6F4));
					p.fill(E(q[0] + 0.5f, q[1], 2, 2), C(0x2ABF5A), false);
					p.fill(E(q[0] + 0.5f, q[1], 1, 1), C(0x101010), false);
				}
			}, 0x6A707A)),
			d("Geist im Glas", H, 0xFFFFFF, jar(ArtMore::ghost, 0x5A3A7A)),
			d("Bonbonglas", H + " süß", 0xFF8A1A, jar(p -> {
				at(p, 0, 2, 18, ArtMore::candy);
				at(p, 12, 10, 18, ArtMore::candy);
				at(p, 4, 14, 16, ArtMore::candyCorn);
			}, 0xF08A1A)),
			d("Spinne im Glas", H, 0x22222C, jar(ArtMore::spider, 0x6A707A)),
			d("Ostereier-Glas", O + " ei", 0xFFB8D8, jar(p -> {
				at(p, 2, 14, 14, ArtMore::eggZig);
				at(p, 15, 14, 14, ArtMore::eggDots);
				at(p, 8, 2, 14, ArtMore::eggStripes);
			}, 0xFFB8D8)),
			d("Küken im Glas", O, 0xFFE04A, jar(ArtMore::chick, 0x8AD8FF)),
			d("Tulpe im Glas", O + " blume", 0xE0204A, jar(ArtMore::tulip, 0x6AD06A)),
			d("Frosch im Glas", "tier", 0x5AC83A, jar(ArtMore::frog, 0x6A707A)),
			d("Diamantenglas", "edelstein", 0x3AC8FF, jar(p -> {
				at(p, 2, 14, 14, ArtMore::gem);
				at(p, 15, 12, 14, ArtMore::gem);
				at(p, 8, 2, 13, ArtMore::gem);
			}, 0xE0B030)),
			d("Sternenglas", "sterne nacht", 0xFFF2A8, jar(p -> {
				p.fill(R(0, 0, 32, 32), C(0x1A2050), false);
				for (int i = 0; i < 7; i++) p.fill(STAR(5 + hash(i, 3) % 22, 5 + hash(i, 7) % 22, 3.5f, 1.4f, 5, 0), C(0xFFF2A8));
			}, 0xB8BEC8)));

		// ---------- Feuer ----------
		add(m, "Fire",
			d("Geister", H, 0xFFFFFF, fireD(GHOST, 0xFFFFFF, 0xC8D0E8)),
			d("Fledermäuse", H, 0x3A2A4A, fireD(BAT, 0x2A1A3A, 0x5A3A7A)),
			d("Candy Corn", H, 0xFF8A1A, fireD(CANDYCORN, 0xFF8A1A, 0xFFD21A)),
			d("Ostereier", O + " ei", 0xFFB8D8, fireD(EGG, 0xFFB8D8, 0x8AD8FF)),
			d("Hasen", O + " hase", 0xF8F6F8, fireD(BUNNY, 0xF8F6F8, 0xFFB8D8)),
			d("Blumen", O + " blume", 0xFF6AA8, fireD(FLOWER, 0xFF6AA8, 0xFFE04A)),
			d("Diamanten", "edelstein", 0x3AC8FF, fireD(GEM, 0x3AC8FF, 0xB8F4FF)),
			d("Blätter", "herbst natur", 0xE0702A, fireD(LEAF, 0xE0702A, 0xFFC83A)),
			d("Tropfen", "wasser", 0x3A8AFF, fireD(DROP, 0x3A8AFF, 0x8AD8FF)),
			d("Pfoten", "tier", 0xA8704A, fireD(PAW, 0xA8704A, 0xFFB8C8)));

		// ---------- Oberfläche ----------
		add(m, "Inventory",
			d("Halloween", H, 0x1A1A22, invD(0xFF8A1A, (x, y) -> op((((int) x) % 16 == 0 || ((int) y) % 16 == 0) ? 0x2A1A10 : 0x1A1A22), 0x2A1A3A, 0x0E0A14, 0xFF8A1A)),
			d("Spuk-Lila", H, 0x3A1A5A, invD(0xB88AFF, grad(0x3A1A5A, 0x1A0A2A, 0, 166), 0x1A0A2A, 0x0E0614, 0x5AE03A)),
			d("Kürbis", H, 0xF08A1A, invD(0xFFC86A, vstr(0xF08A1A, 0xE07810, 8), 0x8A4A0A, 0x5A2A06, 0x2A1406)),
			d("Ostern Pastell", O, 0xFFD0E8, invD(0xFFFFFF, hcols(0, 8, 0xFFF0A8, 0xC8F0B8, 0xB8E0FF, 0xFFD0E8), 0xE8D8F0, 0xB8A8C8, 0x8A7AA0)),
			d("Ostergras", O, 0x8AD06A, invD(0xD8FFC8, noise(0x8AD06A, 0.1f), 0x5AA04A, 0x3A7A2A, 0x1E4A14)),
			d("Schokolade-Ei", O + " schokolade", 0x7A4220, invD(0xE0202E, dots(0x7A4220, 0x8A5230, 8), 0x5A2E14, 0x3A1E0E, 0xE0202E)),
			d("Ozean", "meer wasser", 0x2A8AC8, invD(0xB8ECFF, grad(0x3AA8E0, 0x0A4A8A, 0, 166), 0x0A3A6A, 0x06223E, 0x02101E)),
			d("Kirschblüte", "rosa blume", 0xFFC8E0, invD(0xFFFFFF, dots(0xFFD8E8, 0xFFB8D0, 10), 0xE8A8C0, 0xC07898, 0x8A4A6A)),
			d("Gold", "gold könig", 0xE0B030, invD(0xFFF08A, metal(0xE0B030), 0xA8801A, 0x7A5A0E, 0x3A2A06)),
			d("Gaming", "gaming neon", 0x14141C, invD(0x3AF0FF, (x, y) -> op(((int) y) % 4 == 0 ? 0x1A1A26 : 0x14141C), 0x0A0A12, 0x3A2AFF, 0x3AF0FF)));
		add(m, "Hotbar",
			d("Geister", H, 0xFFFFFF, hud(0xFFFFFF, 0x2A1A3A, 0x0E0614, 0xF4F4FA, icon(GHOST), icon(CANDYCORN))),
			d("Fledermäuse", H, 0x5A3A7A, hud(0xB88AFF, 0x1A1A22, 0x0A0A0E, 0x9A4AFF, icon(BAT), icon(MOON))),
			d("Kürbisse", H, 0xF08A1A, hud(0xFFC86A, 0x2A1A10, 0x140A06, 0xF08A1A, icon(PUMPKIN), icon(CANDYCORN))),
			d("Ostereier", O + " ei", 0xFFB8D8, hud(0xFFFFFF, 0xB8E0FF, 0x6A8AB0, 0xFF8AB0, icon(EGG), icon(EGG))),
			d("Hasen", O + " hase", 0xF8F6F8, hud(0xFFFFFF, 0xC8F0B8, 0x5A9A4A, 0xFFB8D8, icon(BUNNY), icon(FLOWER))),
			d("Tulpen", O + " blume", 0xE0204A, hud(0xFFF4C8, 0x6AB04A, 0x2A5A1A, 0xE0204A, icon(TULIP), icon(LEAF))),
			d("Pfoten", "tier", 0xA8704A, hud(0xFFE8D8, 0x6A4A3A, 0x3A2A1E, 0xFF8AB0, icon(PAW), icon(PAW))),
			d("Diamanten", "edelstein", 0x3AC8FF, hud(0xB8F4FF, 0x14182A, 0x0A0C16, 0x3AC8FF, icon(GEM), icon(GEM))),
			d("Blätter", "herbst natur", 0xE0702A, hud(0xFFD8A0, 0x5A3A1E, 0x2A1A0E, 0xE0702A, icon(LEAF), icon(MUSH))),
			d("Kronen", "gold könig", 0xFFD04A, hud(0xFFF08A, 0x8A1A2A, 0x3A0A14, 0xFFD04A, icon(CROWN), icon(GEM))));
		add(m, "Particles",
			d("Geister", H, 0xFFFFFF, particleD(GHOST)),
			d("Fledermäuse", H, 0x3A2A4A, particleD(BAT)),
			d("Totenköpfe", H, 0xF2EEE0, particleD(SKULL)),
			d("Ostereier", O + " ei", 0xFFB8D8, particleD(EGG)),
			d("Hasen", O + " hase", 0xF8F6F8, particleD(BUNNY)),
			d("Blumen", O + " blume", 0xFF6AA8, particleD(FLOWER)),
			d("Diamanten", "edelstein", 0x3AC8FF, particleD(GEM)),
			d("Pfoten", "tier", 0xA8704A, particleD(PAW)),
			d("Tropfen", "wasser", 0x3A8AFF, particleD(DROP)),
			d("Monde", "nacht", 0xFFF2A8, particleD(MOON)));
		add(m, "Effects",
			d("Geister", H, 0x8A8AA8, glintD(GHOST, 0x8A8AA8, 0x5A5A7A)),
			d("Fledermäuse", H, 0x7A3AB0, glintD(BAT, 0x7A3AB0, 0x4A2A7A)),
			d("Kürbisse", H, 0xC86A1A, glintD(PUMPKIN, 0xC86A1A, 0x8A4A10)),
			d("Ostereier", O + " ei", 0xC87AA8, glintD(EGG, 0xC87AA8, 0x6A9AC8)),
			d("Hasen", O + " hase", 0xB0A8C8, glintD(BUNNY, 0xB0A8C8, 0xC87AA8)),
			d("Blumen", O + " blume", 0xC85A8A, glintD(FLOWER, 0xC85A8A, 0xB0A030)),
			d("Diamanten", "edelstein", 0x2A9AC8, glintD(GEM, 0x2A9AC8, 0x6AC8E0)),
			d("Blätter", "herbst", 0xB05A1A, glintD(LEAF, 0xB05A1A, 0x6A8A2A)),
			d("Pfoten", "tier", 0xA06A5A, glintD(PAW, 0xA06A5A, 0x6A4A3A)),
			d("Monde", "nacht", 0xA8A06A, glintD(MOON, 0xA8A06A, 0x5A6AA8)));
	}
}
