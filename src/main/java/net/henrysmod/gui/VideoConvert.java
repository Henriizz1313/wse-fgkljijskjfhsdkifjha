package net.henrysmod.gui;

import org.jcodec.api.FrameGrab;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.io.SeekableByteChannel;
import org.jcodec.common.model.ColorSpace;
import org.jcodec.common.model.Picture;
import org.jcodec.scale.ColorUtil;
import org.jcodec.scale.Transform;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Wandelt ein MP4-Video in ein Hintergrund-Video (.hvid) um: eine ZIP-Datei mit JPG-Bildern und der Bildrate.
 * Läuft ohne Minecraft (reines Java + JCodec), damit es auch beim Import im Hintergrund laufen kann.
 */
public final class VideoConvert {
	private VideoConvert() {
	}

	public static final int MAX_W = 1280, FPS = 20;
	public static final double MAX_SECONDS = 24;

	public interface Progress {
		void at(double part);
	}

	/** mp4 → hvid. Gibt die Anzahl der Bilder zurück. */
	public static int convert(Path mp4, Path out, Progress prog) throws Exception {
		Path tmp = out.resolveSibling(out.getFileName() + ".part");
		int frames = 0;
		try (SeekableByteChannel ch = NIOUtils.readableChannel(mp4.toFile());
		     OutputStream os = Files.newOutputStream(tmp); ZipOutputStream zip = new ZipOutputStream(os)) {
			FrameGrab grab = FrameGrab.createFrameGrab(ch);
			double srcFps = 30;
			try {
				var meta = grab.getVideoTrack().getMeta();
				if (meta != null && meta.getTotalFrames() > 0 && meta.getTotalDuration() > 0) srcFps = meta.getTotalFrames() / meta.getTotalDuration();
			} catch (Throwable ignored) {
			}
			double step = srcFps / FPS, next = 0;
			int src = 0;
			int total = (int) Math.min(MAX_SECONDS * srcFps, Integer.MAX_VALUE);
			Picture rgb = null;
			Transform tr = null;
			ImageWriter jpg = ImageIO.getImageWritersByFormatName("jpg").next();
			ImageWriteParam param = jpg.getDefaultWriteParam();
			param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			param.setCompressionQuality(0.88f);
			Picture pic;
			while (src < total && (pic = grab.getNativeFrame()) != null) {
				if (src++ < next) continue;
				next += step;
				if (rgb == null) {
					rgb = Picture.create(pic.getWidth(), pic.getHeight(), ColorSpace.RGB);
					tr = ColorUtil.getTransform(pic.getColor(), ColorSpace.RGB);
				}
				tr.transform(pic, rgb);
				BufferedImage img = toImage(rgb, pic.getCroppedWidth(), pic.getCroppedHeight());
				if (img.getWidth() > MAX_W) img = scale(img, MAX_W, Math.round(img.getHeight() * MAX_W / (float) img.getWidth()));
				ByteArrayOutputStream bo = new ByteArrayOutputStream();
				try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(bo)) {
					jpg.setOutput(ios);
					jpg.write(null, new IIOImage(img, null, null), param);
				}
				zip.putNextEntry(new ZipEntry(String.format("f%05d.jpg", frames++)));
				zip.write(bo.toByteArray());
				zip.closeEntry();
				if (prog != null) prog.at(Math.min(1, src / (double) Math.max(1, Math.min(total, srcFps * 60))));
			}
			jpg.dispose();
			zip.putNextEntry(new ZipEntry("meta.txt"));
			zip.write(("fps=" + FPS + "\nframes=" + frames + "\n").getBytes());
			zip.closeEntry();
		}
		if (frames == 0) {
			Files.deleteIfExists(tmp);
			throw new Exception("Keine Bilder im Video gefunden");
		}
		Files.move(tmp, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		return frames;
	}

	private static BufferedImage toImage(Picture p, int cw, int ch) {
		byte[] d = p.getPlaneData(0);
		int w = p.getWidth();
		BufferedImage img = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
		int[] px = new int[cw * ch];
		for (int y = 0; y < ch; y++)
			for (int x = 0; x < cw; x++) {
				int i = (y * w + x) * 3;
				int r = d[i] + 128, g = d[i + 1] + 128, b = d[i + 2] + 128;
				px[y * cw + x] = r << 16 | g << 8 | b;
			}
		img.setRGB(0, 0, cw, ch, px, 0, cw);
		return img;
	}

	private static BufferedImage scale(BufferedImage src, int w, int h) {
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(src, 0, 0, w, h, null);
		g.dispose();
		return out;
	}

	public static void main(String[] a) throws Exception {
		long t = System.currentTimeMillis();
		int n = convert(Path.of(a[0]), Path.of(a[1]), null);
		System.out.println(n + " frames in " + (System.currentTimeMillis() - t) + " ms");
	}
}
