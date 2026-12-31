package net.henrysmod;

import net.minecraft.client.MinecraftClient;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Bilder aus dem Internet lesbar machen: WEBP, AVIF, JFIF und Ähnliches werden mit Windows in PNG umgewandelt. */
public final class ImgConvert {
	private ImgConvert() {
	}

	private static boolean picture(Path f) {
		return f.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|jfif|webp|avif|heic|bmp|tiff?|img)");
	}

	/** Passt der Inhalt zu einem Format, das die Mod selbst lesen kann? */
	private static boolean readable(Path f) {
		if (!f.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|bmp)")) return false;
		try {
			return ImageIO.read(f.toFile()) != null;
		} catch (Exception e) {
			return false;
		}
	}

	/** Dateien vorbereiten (im Hintergrund, falls nötig) und dann auf dem Haupt-Thread weitergeben. */
	public static void prepare(List<Path> in, Consumer<List<Path>> then) {
		if (in.stream().noneMatch(f -> Files.isRegularFile(f) && picture(f))) {
			then.accept(in);
			return;
		}
		Thread t = new Thread(() -> {
			List<Path> out = new ArrayList<>();
			for (Path f : in) {
				Path p = null;
				if (Files.isRegularFile(f) && picture(f) && !readable(f)) p = png(f);
				out.add(p == null ? f : p);
			}
			MinecraftClient.getInstance().execute(() -> then.accept(out));
		}, "HenriizzMod-Bild");
		t.setDaemon(true);
		t.start();
	}

	/** Bild als PNG oder null, wenn Windows es auch nicht lesen kann. */
	public static Path png(Path f) {
		String n = f.getFileName().toString().replaceAll("\\.[^.]*$", "");
		return run("Add-Type -AssemblyName PresentationCore;$s=[IO.File]::OpenRead($env:HZ_IN);$d=[Windows.Media.Imaging.BitmapDecoder]::Create($s,'PreservePixelFormat','OnLoad');"
			+ "$e=New-Object Windows.Media.Imaging.PngBitmapEncoder;$e.Frames.Add([Windows.Media.Imaging.BitmapFrame]::Create($d.Frames[0]));"
			+ "$o=[IO.File]::Create($env:HZ_OUT);$e.Save($o);$o.Close()", f, n);
	}

	/** Kopiertes Bild aus der Zwischenablage („Bild kopieren“ im Browser) oder null. */
	public static Path clipboard() {
		return run("Add-Type -AssemblyName System.Windows.Forms,System.Drawing;$i=[Windows.Forms.Clipboard]::GetImage();if($i){$i.Save($env:HZ_OUT,[Drawing.Imaging.ImageFormat]::Png)}",
			null, "kopiert_" + System.currentTimeMillis() / 1000);
	}

	private static Path run(String script, Path in, String name) {
		if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) return null;
		try {
			Path out = Files.createTempDirectory("henriizz-bild").resolve(name + ".png");
			ProcessBuilder b = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-STA", "-WindowStyle", "Hidden", "-Command", script)
				.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD);
			if (in != null) b.environment().put("HZ_IN", in.toAbsolutePath().toString());
			b.environment().put("HZ_OUT", out.toString());
			Process p = b.start();
			if (!p.waitFor(20, TimeUnit.SECONDS)) {
				p.destroyForcibly();
				return null;
			}
			return Files.exists(out) && Files.size(out) > 0 && ImageIO.read(out.toFile()) != null ? out : null;
		} catch (Exception e) {
			return null;
		}
	}
}
