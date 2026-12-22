package net.henrysmod;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.block.MovingBlockRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.command.RenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Sprint-Nachbild: beim Rennen bleiben farbige Kopien der eigenen Figur zurück und verblassen. Nur Optik, nur für dich. */
public final class Afterimage {
	public static final String[] NAMES = {"Neon", "Feuer", "Eis", "Schatten", "Regenbogen", "Kirschblüte", "Smaragd", "Gold", "Glitch", "Original"};
	public static final int RAINBOW = 4, GLITCH = 8, REAL = 9;
	/** Farbverlauf von frisch nach alt. */
	private static final int[][] COLORS = {{0xFF4FC3, 0x9B5CFF, 0x35D6FF}, {0xFFF08A, 0xFF8A1A, 0xE0261A}, {0xFFFFFF, 0x9BE4FF, 0x3D9BFF}, {0x3A2466, 0x1C1234, 0x08060F},
		{0xFF5C5C, 0x5CFF8A, 0x5C8CFF}, {0xFFE3F0, 0xFF9CC6, 0xE8629C}, {0xD2FFE4, 0x2EE68A, 0x0A8A50}, {0xFFF6C4, 0xFFC83D, 0xC27A0C}, {0xFF2B4E, 0x20E6FF, 0xFF2B4E}, {0xFFFFFF, 0xFFFFFF, 0xFFFFFF}};
	private static final int MAX = 26;

	private record Shot(PlayerEntityRenderState st, double x, double y, double z, long time, int id) {}

	private static final class Track {
		final ArrayDeque<Shot> shots = new ArrayDeque<>();
		int n;
	}

	private static final Map<Integer, Track> TRACKS = new HashMap<>();
	private static final Map<Identifier, Identifier> GRAY = new HashMap<>();
	private static int counter;
	/** Gerade wird ein Nachbild gezeichnet: Leuchtende Rüstung und Co. halten sich dann raus. */
	public static boolean drawing;
	/** Figur im Menü, hinter der Nachbilder gezeichnet werden sollen. */
	public static EntityRenderState preview;

	private Afterimage() {
	}

	/** Farbe eines Nachbilds; age 0..1, id = laufende Nummer. */
	public static int color(int style, int own, float age, int id) {
		if (style == REAL) return 0xFFFFFF;
		if (own != 0) return HitFx.mix(HitFx.mix(own, 0xFFFFFF, 0.35f), HitFx.mix(own, 0x000000, 0.25f), age) & 0xFFFFFF;
		if (style == RAINBOW) return java.awt.Color.HSBtoRGB((id % 12) / 12f, 0.72f, 1f) & 0xFFFFFF;
		int[] c = COLORS[Math.max(0, Math.min(COLORS.length - 1, style))];
		if (style == GLITCH) return c[id & 1];
		return (age < 0.5f ? HitFx.mix(c[0], c[1], age * 2) : HitFx.mix(c[1], c[2], age * 2 - 1)) & 0xFFFFFF;
	}

	private static boolean moving(AbstractClientPlayerEntity p, Config c) {
		double dx = p.getX() - p.lastX, dz = p.getZ() - p.lastZ, dy = p.getY() - p.lastY;
		if (p.hasVehicle()) return false;
		if (c.aiAlways) return dx * dx + dz * dz + dy * dy > 0.006;
		return p.isSprinting() && dx * dx + dz * dz > 0.01;
	}

	public static void render(WorldRenderContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Config.on("afterimage") || mc.world == null || mc.player == null) {
			TRACKS.clear();
			return;
		}
		Config cfg = Config.get();
		EntityRenderManager man = mc.getEntityRenderDispatcher();
		long now = Util.getMeasuringTimeMs(), life = (long) (Math.max(0.15f, cfg.aiLen) * 1000);
		float td = mc.getRenderTickCounter().getTickProgress(false);
		double gap = Math.max(0.15, cfg.aiGap);
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			if (p != mc.player && (!cfg.aiOthers || p.squaredDistanceTo(mc.player) > 48 * 48) || p.isInvisible() || p.isSpectator() || !moving(p, cfg)) continue;
			Track t = TRACKS.computeIfAbsent(p.getId(), k -> new Track());
			Vec3d pos = p.getLerpedPos(td);
			Shot last = t.shots.peekLast();
			if (last != null) {
				double d = pos.squaredDistanceTo(last.x, last.y, last.z);
				if (d < gap * gap) continue;
				if (d > 64) t.shots.clear();
			}
			if (man.getAndUpdateRenderState(p, td) instanceof PlayerEntityRenderState st) t.shots.add(new Shot(clean(st), pos.x, pos.y, pos.z, now, t.n++));
			if (t.shots.size() > MAX) t.shots.poll();
		}
		if (TRACKS.isEmpty()) return;
		Vec3d cp = mc.gameRenderer.getCamera().getCameraPos();
		CameraRenderState cam = ctx.worldState().cameraRenderState;
		TRACKS.values().removeIf(t -> {
			t.shots.removeIf(s -> now - s.time > life);
			return t.shots.isEmpty();
		});
		for (Track t : TRACKS.values()) {
			HitFx.Draw d = cfg.aiSparks ? new HitFx.Draw(HitFx.camAxes(), 1.8f, 0xFFFFFFFF, 0xFFFFFFFF, 1, 1, 91) : null;
			for (Shot s : t.shots) {
				float age = (now - s.time) / (float) life;
				double x = s.x - cp.x, y = s.y - cp.y, z = s.z - cp.z;
				// direkt vor der Kamera ausblenden, damit nie etwas die Sicht verdeckt
				float near = (float) Math.max(0, Math.min(1, (Math.sqrt(x * x + (y + 1) * (y + 1) + z * z) - 1.3) / 1.6));
				float a = cfg.aiAlpha * (float) Math.pow(1 - age, 1.15) * near;
				if (a < 0.015f) continue;
				int col = color(cfg.aiStyle, cfg.aiColor, age, s.id);
				float jit = cfg.aiStyle == GLITCH ? 0.10f * (float) Math.sin(s.id * 12.9 + now / 45) : 0;
				ghost(man, s.st, cam, x + jit, y, z - jit, ctx.matrices(), ctx.commandQueue(), Math.round(255 * Math.min(1, a)) << 24 | col, cfg.aiStyle == REAL);
				if (d != null) for (int i = 0; i < 3; i++) {
					int k = s.id * 3 + i;
					d.light((float) x + (d.r(k, 1) - 0.5f) * (0.7f + age), (float) y + 0.15f + 1.7f * d.r(k, 2) + age * 0.25f, (float) z + (d.r(k, 3) - 0.5f) * (0.7f + age),
						0.018f + 0.02f * d.r(k, 4), 0xFF000000 | HitFx.mix(col, 0xFFFFFF, 0.35f), Math.min(1, a * 1.6f));
				}
			}
			if (d != null) d.world(ctx, ctx.matrices(), 0, 0, 0, 1, 0, 1);
		}
	}

	private static PlayerEntityRenderState clean(PlayerEntityRenderState st) {
		st.shadowPieces.clear();
		st.displayName = null;
		st.playerName = null;
		st.leashDatas = null;
		st.onFire = false;
		st.hurt = false;
		st.outlineColor = 0;
		return st;
	}

	private static void ghost(EntityRenderManager man, EntityRenderState st, CameraRenderState cam, double x, double y, double z, MatrixStack m, OrderedRenderCommandQueue q, int argb, boolean real) {
		drawing = true;
		try {
			man.render(st, cam, x, y, z, m, new Ghost(q.getBatchingQueue(0), argb, real));
		} finally {
			drawing = false;
		}
	}

	/** Nachbilder der Figur im Menü; aufgerufen, kurz bevor die Figur selbst gezeichnet wird. */
	public static void menu(EntityRenderManager man, EntityRenderState main, CameraRenderState cam, double x, double y, double z, MatrixStack m, OrderedRenderCommandQueue q) {
		var pl = MinecraftClient.getInstance().player;
		preview = null;
		if (pl == null || !(main instanceof PlayerEntityRenderState a)) return;
		Config cfg = Config.get();
		double run = Util.getMeasuringTimeMs() % 3_600_000L / 1000.0 * 5.6, gap = Math.max(0.15, cfg.aiGap), life = Math.max(0.15, cfg.aiLen) * 5.6;
		int id = (int) Math.floor(run / gap);
		for (int i = Math.min(MAX, (int) (life / gap) + 1); i >= 0; i--) {
			double back = run - (id - i) * gap;
			float age = (float) (back / life);
			if (age >= 1 || back > 6 || !(man.getAndUpdateRenderState(pl, 1f) instanceof PlayerEntityRenderState st)) continue;
			clean(st);
			st.bodyYaw = a.bodyYaw;
			st.relativeHeadYaw = 0;
			st.pitch = 0;
			st.light = 0xF000F0;
			st.limbSwingAnimationProgress = (float) ((id - i) * gap * 2.4 % 1000);
			st.limbSwingAmplitude = 1;
			double yaw = Math.toRadians(a.bodyYaw);
			ghost(man, st, cam, x + Math.sin(yaw) * back, y, z - Math.cos(yaw) * back, m, q,
				Math.round(255 * Math.min(1, cfg.aiAlpha * (float) Math.pow(1 - age, 1.15))) << 24 | color(cfg.aiStyle, cfg.aiColor, age, id - i), cfg.aiStyle == REAL);
		}
	}

	/** Graues Abbild einer Textur, damit die Farbe kräftig wirkt und Gesicht und Rüstung trotzdem erkennbar bleiben. */
	private static Identifier gray(Identifier tex) {
		if (GRAY.containsKey(tex)) return GRAY.get(tex);
		if (GRAY.size() > 200) clear();
		Identifier id = null;
		var tm = MinecraftClient.getInstance().getTextureManager();
		try {
			NativeImage src = tm.getTexture(tex) instanceof NativeImageBackedTexture nt ? nt.getImage() : null;
			NativeImage own = null;
			if (src == null) try (var in = MinecraftClient.getInstance().getResourceManager().getResourceOrThrow(tex).getInputStream()) {
				src = own = NativeImage.read(in);
			}
			NativeImage out = new NativeImage(src.getWidth(), src.getHeight(), false);
			for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) {
				int c = src.getColorArgb(x, y), l = Math.round(150 + 105 * Math.min(1, ((c >> 16 & 255) * 0.30f + (c >> 8 & 255) * 0.59f + (c & 255) * 0.11f) / 190f));
				out.setColorArgb(x, y, c >>> 24 < 26 ? 0 : 0xFF000000 | l << 16 | l << 8 | l);
			}
			if (own != null) own.close();
			id = Identifier.of("henrysmod", "afterimage/" + counter++);
			tm.registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod afterimage", out));
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Kein Nachbild für {}", tex);
		}
		GRAY.put(tex, id);
		return id;
	}

	/** Nach dem Wechsel von Texturen neu anfangen. */
	public static void clear() {
		var tm = MinecraftClient.getInstance().getTextureManager();
		for (Identifier id : GRAY.values()) if (id != null && tm != null) tm.destroyTexture(id);
		GRAY.clear();
	}

	/** Nimmt die Zeichenbefehle der Figur an und gibt nur die Modelle weiter: einfarbig und durchsichtig. */
	private record Ghost(RenderCommandQueue to, int argb, boolean real) implements OrderedRenderCommandQueue {
		@Override
		public RenderCommandQueue getBatchingQueue(int order) {
			return this;
		}

		@Override
		public <S> void submitModel(Model<? super S> model, S state, MatrixStack m, RenderLayer layer, int light, int overlay, int tint, Sprite sprite, int outline, ModelCommandRenderer.CrumblingOverlayCommand crumbling) {
			if (sprite != null || layer.toString().contains("glint")) return;
			var spec = layer.renderSetup.textures.get("Sampler0");
			if (spec == null) return;
			if (real) {
				to.submitModel(model, state, m, RenderLayers.entityTranslucent(spec.location()), light, OverlayTexture.DEFAULT_UV, argb & 0xFF000000 | tint & 0xFFFFFF, null, 0, null);
				return;
			}
			Identifier g = gray(spec.location());
			if (g != null) to.submitModel(model, state, m, RenderLayers.entityTranslucentEmissive(g), 0xF000F0, OverlayTexture.DEFAULT_UV, argb, null, 0, null);
		}

		@Override
		public void submitShadowPieces(MatrixStack m, float r, List<EntityRenderState.ShadowPiece> p) {
		}

		@Override
		public void submitLabel(MatrixStack m, Vec3d v, int y, Text t, boolean b, int l, double d, CameraRenderState c) {
		}

		@Override
		public void submitText(MatrixStack m, float x, float y, OrderedText t, boolean s, TextRenderer.TextLayerType l, int a, int b, int c, int d) {
		}

		@Override
		public void submitFire(MatrixStack m, EntityRenderState s, Quaternionf q) {
		}

		@Override
		public void submitLeash(MatrixStack m, EntityRenderState.LeashData l) {
		}

		@Override
		public void submitModelPart(ModelPart p, MatrixStack m, RenderLayer r, int l, int o, Sprite s, boolean a, boolean b, int c, ModelCommandRenderer.CrumblingOverlayCommand x, int y) {
		}

		@Override
		public void submitBlock(MatrixStack m, BlockState s, int a, int b, int c) {
		}

		@Override
		public void submitMovingBlock(MatrixStack m, MovingBlockRenderState s) {
		}

		@Override
		public void submitBlockStateModel(MatrixStack m, RenderLayer l, BlockStateModel s, float r, float g, float b, int x, int y, int z) {
		}

		@Override
		public void submitItem(MatrixStack m, ItemDisplayContext d, int a, int b, int c, int[] t, List<BakedQuad> q, RenderLayer l, ItemRenderState.Glint g) {
		}

		@Override
		public void submitCustom(MatrixStack m, RenderLayer l, OrderedRenderCommandQueue.Custom c) {
		}

		@Override
		public void submitCustom(OrderedRenderCommandQueue.LayeredCustom c) {
		}
	}
}
