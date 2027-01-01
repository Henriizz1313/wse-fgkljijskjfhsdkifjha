import net.henrysmod.FigMesh;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** java … Main <Ordner für .fig> <Bild> [Figur …]: baut die Figuren und zeichnet eine Übersicht. */
public class Main {
	public static void main(String[] a) throws Exception {
		List<String> ids = a.length > 2 ? List.of(a).subList(2, a.length) : new ArrayList<>(Figs.ALL.keySet());
		boolean face = Boolean.getBoolean("kopf");
		int w = 300, h = 500, cols = face ? 3 : 4;
		BufferedImage o = new BufferedImage(w * cols, h * ids.size(), 1);
		Graphics2D g = o.createGraphics();
		for (int i = 0; i < ids.size(); i++) {
			long t = System.currentTimeMillis();
			FigMesh m = Figs.ALL.get(ids.get(i)).get().build();
			ByteArrayOutputStream b = new ByteArrayOutputStream();
			m.write(b);
			Files.createDirectories(Path.of(a[0]));
			Files.write(Path.of(a[0], ids.get(i) + ".fig"), b.toByteArray());
			m = FigMesh.read(new ByteArrayInputStream(b.toByteArray()));
			ImageIO.write(Preview.draw(m, 0, 192, 240, -28, 5, 0, m.top > 33.5 || ids.get(i).matches("ritter|samurai|daemon|drache|pharao|eis") ? .88 : .98, 17.2, true), "png", new File(a[0], ids.get(i) + ".png"));
			int q = m.lod[0].stream().mapToInt(p -> p.quad.length / 4).sum(), q2 = m.lod[2].stream().mapToInt(p -> p.quad.length / 4).sum(), q1 = m.lod[1].stream().mapToInt(p -> p.quad.length / 4).sum();
			System.out.println(ids.get(i) + " " + q + " / " + q1 + " / " + q2 + " Vierecke, " + b.size() / 1024 + " KB, " + (System.currentTimeMillis() - t) + " ms");
			if (face) {
				g.drawImage(Preview.draw(m, 0, w, h, -28, 4, 0, 3.0, 28.6), 0, i * h, null);
				g.drawImage(Preview.draw(m, 0, w, h, 0, 0, 0, 3.0, 28.6), w, i * h, null);
				g.drawImage(Preview.draw(m, 0, w, h, 90, 0, 0, 3.0, 28.6), 2 * w, i * h, null);
			} else {
				g.drawImage(Preview.draw(m, 0, w, h, -28, 6, 0, 1, 16.4), 0, i * h, null);
				g.drawImage(Preview.draw(m, 0, w, h, 150, 6, 0, 1, 16.4), w, i * h, null);
				g.drawImage(Preview.draw(m, 0, w, h, -62, 4, 1, 1, 16.4), 2 * w, i * h, null);
				g.drawImage(Preview.draw(m, 1, w, h, -28, 6, 0, 1, 16.4), 3 * w, i * h, null);
			}
			g.setColor(Color.WHITE);
			g.drawString(ids.get(i), 6, i * h + 16);
		}
		ImageIO.write(o, "png", new File(a[1]));
	}
}
