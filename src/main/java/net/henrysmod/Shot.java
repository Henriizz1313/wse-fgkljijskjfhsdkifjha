package net.henrysmod;

import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.win32.StdCallLibrary;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

/** Aufnahme von einem Fenster oder einem Monitor (nur Windows). Nimmt nur auf, was ausgesucht wurde, und speichert nichts. */
public final class Shot {
	/** hwnd 0 = Monitor mit seiner Lage auf dem Desktop. */
	public record Source(boolean monitor, long hwnd, int pid, int x, int y, int w, int h, String title) {}

	public record Img(int w, int h, int[] rgb) {}

	/** Testläufe zeigen und nehmen nur ihr eigenes Fenster auf, nie den echten Bildschirm. */
	private static final boolean TEST = Boolean.getBoolean("henrysmod.stumm");

	private interface Enum extends StdCallLibrary.StdCallCallback {
		boolean callback(Pointer h, Pointer l);
	}

	private interface MonEnum extends StdCallLibrary.StdCallCallback {
		boolean callback(Pointer mon, Pointer dc, Pointer rect, Pointer l);
	}

	private interface User extends StdCallLibrary {
		boolean EnumWindows(Enum e, Pointer l);
		boolean EnumDisplayMonitors(Pointer dc, Pointer clip, MonEnum e, Pointer l);
		boolean GetMonitorInfoW(Pointer mon, Pointer info);
		boolean IsWindow(Pointer h);
		boolean IsWindowVisible(Pointer h);
		boolean IsIconic(Pointer h);
		boolean IsHungAppWindow(Pointer h);
		int GetWindowTextW(Pointer h, char[] t, int n);
		int GetWindowLongW(Pointer h, int i);
		int GetWindowThreadProcessId(Pointer h, int[] pid);
		boolean GetWindowRect(Pointer h, int[] r);
		boolean PrintWindow(Pointer h, Pointer dc, int flags);
		Pointer GetDC(Pointer h);
		int ReleaseDC(Pointer h, Pointer dc);
		boolean GetCursorInfo(Pointer i);
		boolean DrawIconEx(Pointer dc, int x, int y, Pointer icon, int w, int h, int step, Pointer brush, int flags);
	}

	private interface Gdi extends StdCallLibrary {
		Pointer CreateCompatibleDC(Pointer dc);
		Pointer CreateCompatibleBitmap(Pointer dc, int w, int h);
		Pointer SelectObject(Pointer dc, Pointer o);
		boolean DeleteObject(Pointer o);
		boolean DeleteDC(Pointer dc);
		boolean BitBlt(Pointer to, int x, int y, int w, int h, Pointer from, int sx, int sy, int op);
		boolean StretchBlt(Pointer to, int x, int y, int w, int h, Pointer from, int sx, int sy, int sw, int sh, int op);
		int SetStretchBltMode(Pointer dc, int m);
		int GetDIBits(Pointer dc, Pointer bmp, int start, int lines, Pointer bits, Pointer info, int usage);
	}

	private interface Dwm extends StdCallLibrary {
		int DwmGetWindowAttribute(Pointer h, int a, int[] v, int size);
	}

	private static User user;
	private static Gdi gdi;
	private static Dwm dwm;

	private Shot() {
	}

	private static synchronized boolean ready() {
		if (dwm != null) return true;
		if (!System.getProperty("os.name", "").startsWith("Windows")) return false;
		try {
			user = Native.load("user32", User.class);
			gdi = Native.load("gdi32", Gdi.class);
			dwm = Native.load("dwmapi", Dwm.class);
			return true;
		} catch (Throwable t) {
			return false;
		}
	}

	private static int pid(Pointer h) {
		int[] p = {0};
		user.GetWindowThreadProcessId(h, p);
		return p[0];
	}

	/** Sichtbarer Rahmen ohne den unsichtbaren Rand von Windows: {links, oben, rechts, unten}. */
	private static int[] frame(Pointer h) {
		int[] r = new int[4];
		if (dwm.DwmGetWindowAttribute(h, 9, r, 16) != 0 || r[2] <= r[0]) user.GetWindowRect(h, r);
		return r;
	}

	/** Alle offenen Fenster, das vorderste zuerst. Minimierte fehlen, von ihnen gibt es kein Bild. */
	public static List<Source> windows() {
		List<Source> l = new ArrayList<>();
		if (!ready()) return l;
		int own = (int) ProcessHandle.current().pid();
		user.EnumWindows((h, x) -> {
			char[] t = new char[256];
			int[] cloaked = {0};
			if (!user.IsWindowVisible(h) || user.IsIconic(h) || (user.GetWindowLongW(h, -20) & 0x80) != 0) return true;
			int n = user.GetWindowTextW(h, t, t.length), p = pid(h);
			dwm.DwmGetWindowAttribute(h, 14, cloaked, 4);
			if (n == 0 || cloaked[0] != 0 || TEST && p != own) return true;
			String title = new String(t, 0, n);
			int[] r = frame(h);
			if (r[2] - r[0] > 80 && r[3] - r[1] > 60 && !title.equals("Program Manager")) l.add(new Source(false, Pointer.nativeValue(h), p, r[0], r[1], r[2] - r[0], r[3] - r[1], title));
			return true;
		}, null);
		return l;
	}

	public static List<Source> monitors() {
		List<Source> l = new ArrayList<>();
		if (!ready()) return l;
		if (TEST) {
			for (Source s : windows()) if (l.isEmpty()) l.add(new Source(true, s.hwnd, s.pid, s.x, s.y, s.w, s.h, "Monitor 1"));
			return l;
		}
		user.EnumDisplayMonitors(null, null, (m, dc, rect, x) -> {
			Memory i = new Memory(40);
			i.clear();
			i.setInt(0, 40);
			if (user.GetMonitorInfoW(m, i)) l.add(new Source(true, 0, 0, i.getInt(4), i.getInt(8), i.getInt(12) - i.getInt(4), i.getInt(16) - i.getInt(8), "Monitor " + (l.size() + 1)));
			return true;
		}, null);
		return l;
	}

	/** Gibt es das Fenster noch? Windows vergibt Nummern neu, darum muss auch das Programm stimmen. */
	public static boolean alive(Source s) {
		if (s.hwnd == 0) return true;
		Pointer h = new Pointer(s.hwnd);
		return ready() && user.IsWindow(h) && pid(h) == s.pid;
	}

	/** Bild, höchstens so groß wie angegeben; null, wenn es gerade keins gibt (minimiert, hängt). */
	public static Img take(Source s, int maxW, int maxH) {
		if (!alive(s) || !ready()) return null;
		Pointer h = s.hwnd == 0 ? null : new Pointer(s.hwnd);
		int x = s.x, y = s.y, w = s.w, hh = s.h, fw = w, fh = hh, ox = 0, oy = 0;
		if (h != null) {
			if (user.IsIconic(h) || user.IsHungAppWindow(h)) return null;
			int[] all = new int[4], r = frame(h);
			user.GetWindowRect(h, all);
			fw = all[2] - all[0];
			fh = all[3] - all[1];
			x = r[0];
			y = r[1];
			w = Math.min(fw, r[2] - r[0]);
			hh = Math.min(fh, r[3] - r[1]);
			ox = Math.max(0, r[0] - all[0]);
			oy = Math.max(0, r[1] - all[1]);
		}
		if (w < 2 || hh < 2) return null;
		float k = Math.min(1, Math.min(maxW / (float) w, maxH / (float) hh));
		int tw = Math.max(2, Math.round(w * k) / 2 * 2), th = Math.max(2, Math.round(hh * k) / 2 * 2);
		Pointer screen = user.GetDC(null), a = gdi.CreateCompatibleDC(screen), b = gdi.CreateCompatibleDC(screen);
		Pointer big = gdi.CreateCompatibleBitmap(screen, fw, fh), small = gdi.CreateCompatibleBitmap(screen, tw, th);
		try {
			if (screen == null || a == null || b == null || big == null || small == null) return null;
			Pointer oa = gdi.SelectObject(a, big), ob = gdi.SelectObject(b, small);
			// 2 = auch Programme, die über die Grafikkarte zeichnen
			boolean ok = h != null ? user.PrintWindow(h, a, 2) : gdi.BitBlt(a, 0, 0, w, hh, screen, x, y, 0x00CC0020);
			if (ok) {
				cursor(a, x - ox, y - oy);
				gdi.SetStretchBltMode(b, 4);
				gdi.StretchBlt(b, 0, 0, tw, th, a, ox, oy, w, hh, 0x00CC0020);
			}
			gdi.SelectObject(a, oa);
			gdi.SelectObject(b, ob);
			if (!ok) return null;
			try (Memory info = new Memory(64); Memory bits = new Memory((long) tw * th * 4)) {
				info.clear();
				info.setInt(0, 40);
				info.setInt(4, tw);
				info.setInt(8, -th);
				info.setShort(12, (short) 1);
				info.setShort(14, (short) 32);
				if (gdi.GetDIBits(b, small, 0, th, bits, info, 0) == 0) return null;
				int[] px = new int[tw * th];
				bits.read(0, px, 0, px.length);
				return new Img(tw, th, px);
			}
		} finally {
			if (big != null) gdi.DeleteObject(big);
			if (small != null) gdi.DeleteObject(small);
			if (a != null) gdi.DeleteDC(a);
			if (b != null) gdi.DeleteDC(b);
			if (screen != null) user.ReleaseDC(null, screen);
		}
	}

	/** Mauszeiger dazumalen. */
	private static void cursor(Pointer dc, int x, int y) {
		try (Memory i = new Memory(24)) {
			i.clear();
			i.setInt(0, 24);
			if (user.GetCursorInfo(i) && i.getInt(4) == 1) user.DrawIconEx(dc, i.getInt(16) - x, i.getInt(20) - y, i.getPointer(8), 0, 0, 0, null, 3);
		}
	}

	public static byte[] jpeg(Img i, float quality) throws java.io.IOException {
		BufferedImage b = new BufferedImage(i.w, i.h, BufferedImage.TYPE_INT_RGB);
		System.arraycopy(i.rgb, 0, ((DataBufferInt) b.getRaster().getDataBuffer()).getData(), 0, i.rgb.length);
		var w = ImageIO.getImageWritersByFormatName("jpeg").next();
		ByteArrayOutputStream o = new ByteArrayOutputStream(120_000);
		try (var s = new javax.imageio.stream.MemoryCacheImageOutputStream(o)) {
			var p = w.getDefaultWriteParam();
			p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			p.setCompressionQuality(quality);
			w.setOutput(s);
			w.write(null, new IIOImage(b, null, null), p);
		} finally {
			w.dispose();
		}
		return o.toByteArray();
	}
}
