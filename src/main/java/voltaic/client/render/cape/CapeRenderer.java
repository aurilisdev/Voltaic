package voltaic.client.render.cape;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.annotation.Nullable;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import voltaic.Voltaic;

/**
 * Draws the physical capes of supporters. Which players have one, and which
 * texture, comes from {@code capeplayers.txt} in the Voltaic repository:
 * entries of the form {@code name:cape}, separated by commas or new lines. The
 * list is fetched in the background and refreshed every couple of minutes. A
 * cape is a texture in {@code assets/voltaic/textures/cape}, and {@code dev}
 * capes also throw sparks.
 */
@EventBusSubscriber(modid = Voltaic.ID, value = Dist.CLIENT)
public final class CapeRenderer {

    private static final String PLAYERS_URL = "https://raw.githubusercontent.com/aurilisdev/Voltaic/master/capeplayers.txt";
    private static final int REFRESH_TICKS = 20 * 120;
    private static final int TIMEOUT_MILLIS = 5000;
    private static final String DEV_CAPE = "dev";

    /** The simulation runs at twice the size the cape is drawn. */
    private static final float DRAW_SCALE = 0.5F;
    /**
     * Height above the player's feet that the simulation's origin is drawn at,
     * standing and crouching.
     */
    private static final float STANDING_LIFT = 1.45F;
    private static final float CROUCHING_LIFT = 1.35F;

    private static final int MAX_SPARKS = 40;
    private static final float SPARK_SCALE = DRAW_SCALE * 0.05F;
    private static final float SPARK_HEIGHT = DRAW_SCALE * 0.05F * 40;

    private static final LoadingCache<Player, CapeSimulation> SIMULATIONS = CacheBuilder.newBuilder().weakKeys()
	    .expireAfterAccess(10, TimeUnit.SECONDS).build(CacheLoader.from(player -> CapeSimulation.create()));

    /**
     * Lower-case player name to cape name. Replaced as a whole whenever the list is
     * refreshed.
     */
    private static volatile Map<String, String> capePlayers = Map.of();
    private static final AtomicBoolean REFRESHING = new AtomicBoolean();
    private static int ticksUntilRefresh;

    private CapeRenderer() {
    }

    @Nullable
    private static String capeOf(Player player) {
	return capePlayers.get(player.getName().getString().toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------ players
    // list

    private static void refreshInBackground() {
	if (!REFRESHING.compareAndSet(false, true))
	    return;
	Thread thread = new Thread(() -> {
	    try {
		capePlayers = fetchPlayers();
	    } catch (IOException e) {
		Voltaic.LOGGER.warn("Could not update the cape list: {}", e.toString());
	    } finally {
		REFRESHING.set(false);
	    }
	}, "Voltaic cape list");
	thread.setDaemon(true);
	thread.start();
    }

    private static Map<String, String> fetchPlayers() throws IOException {
	HttpURLConnection connection = (HttpURLConnection) URI.create(PLAYERS_URL).toURL().openConnection();
	connection.setConnectTimeout(TIMEOUT_MILLIS);
	connection.setReadTimeout(TIMEOUT_MILLIS);
	try (InputStream in = connection.getInputStream()) {
	    return parsePlayers(new String(in.readAllBytes(), StandardCharsets.UTF_8));
	} finally {
	    connection.disconnect();
	}
    }

    /**
     * Reads {@code name:cape} entries separated by commas or whitespace, ignoring
     * anything else.
     */
    static Map<String, String> parsePlayers(String text) {
	Map<String, String> players = new HashMap<>();
	for (String entry : text.replaceAll("<[^>]*>", "").split("[,\\s]+")) {
	    String[] parts = entry.split(":");
	    if (parts.length == 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
		players.put(parts[0].toLowerCase(Locale.ROOT), parts[1].toLowerCase(Locale.ROOT));
	    }
	}
	return Map.copyOf(players);
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
	if (event.phase != TickEvent.Phase.END)
	    return;
	if (ticksUntilRefresh-- <= 0) {
	    ticksUntilRefresh = REFRESH_TICKS;
	    refreshInBackground();
	}
	Minecraft minecraft = Minecraft.getInstance();
	ClientLevel level = minecraft.level;
	if (level == null || minecraft.isPaused() || capePlayers.isEmpty())
	    return;
	for (Player player : level.players()) {
	    if (capeOf(player) != null) {
		SIMULATIONS.getUnchecked(player).update(player);
	    }
	}
    }

    @SubscribeEvent
    public static void onPlayerRender(RenderPlayerEvent.Pre event) {
	Player player = event.getEntity();
	if (player.isInvisible() || player.isFallFlying() || player.isSleeping())
	    return;
	String cape = capeOf(player);
	if (cape == null)
	    return;

	ResourceLocation texture = Voltaic.rl("textures/cape/" + cape + ".png");
	renderCape(SIMULATIONS.getUnchecked(player), player, event.getPartialTick(), event.getPoseStack(),
		event.getMultiBufferSource(), event.getPackedLight(), texture);
	if (DEV_CAPE.equals(cape)) {
	    renderSparks(player, event.getPoseStack(), event.getMultiBufferSource());
	}
    }

    // ------------------------------------------------------------------ drawing

    /**
     * Draws the cape relative to the player: the pose of this event is at the
     * player's feet, and the simulation is in world space at twice the scale, so
     * each point is taken relative to the player and halved.
     */
    private static void renderCape(CapeSimulation simulation, Player player, float partialTick, PoseStack pose,
	    MultiBufferSource buffers, int light, ResourceLocation texture) {
	Vec3 feet = player.getPosition(partialTick);
	float lift = player.isCrouching() ? CROUCHING_LIFT : STANDING_LIFT;
	VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
	PoseStack.Pose last = pose.last();

	CapeSimulation.Vertex[] corners = new CapeSimulation.Vertex[4];
	float[] p = new float[12];
	for (CapeSimulation.Quad quad : simulation.quads()) {
	    corners[0] = quad.v00();
	    corners[1] = quad.v01();
	    corners[2] = quad.v11();
	    corners[3] = quad.v10();
	    for (int i = 0; i < 4; i++) {
		p[3 * i] = DRAW_SCALE * (corners[i].x(partialTick) - (float) feet.x);
		p[3 * i + 1] = DRAW_SCALE * (corners[i].y(partialTick) - (float) feet.y + lift);
		p[3 * i + 2] = DRAW_SCALE * (corners[i].z(partialTick) - (float) feet.z);
	    }

	    // Normal of the cell, from the two diagonals.
	    float nx = (p[7] - p[1]) * (p[11] - p[5]) - (p[8] - p[2]) * (p[10] - p[4]);
	    float ny = (p[9] - p[3]) * (p[8] - p[2]) - (p[11] - p[5]) * (p[6] - p[0]);
	    float nz = (p[6] - p[0]) * (p[10] - p[4]) - (p[7] - p[1]) * (p[9] - p[3]);
	    float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
	    if (length < 1e-9F) {
		nx = 0;
		ny = 1;
		nz = 0;
	    } else {
		nx /= length;
		ny /= length;
		nz /= length;
	    }

	    for (int i = 0; i < 4; i++) {
		out.vertex(last.pose(), p[3 * i], p[3 * i + 1], p[3 * i + 2]).color(-1)
			.uv(corners[i].u(), corners[i].v()).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
			.normal(last.normal(), nx, ny, nz).endVertex();
	    }
	}
    }

    /**
     * Random outlined triangles around a moving dev player. Their number and spread
     * grow with the player's speed, and they are drawn again every frame, so they
     * flicker.
     */
    private static void renderSparks(Player player, PoseStack pose, MultiBufferSource buffers) {
	RandomSource random = player.level().random;
	Vec3 motion = player.getDeltaMovement();
	float spread = (float) Math.floor(motion.length() * 20 + 1);
	int count = Math.min(MAX_SPARKS, (int) spread);
	VertexConsumer out = buffers.getBuffer(RenderType.lines());
	PoseStack.Pose last = pose.last();

	float originX = DRAW_SCALE * (float) (motion.x * -random.nextFloat());
	float originY = DRAW_SCALE * (float) (motion.y * -random.nextFloat()) + SPARK_HEIGHT;
	float originZ = DRAW_SCALE * (float) (motion.z * -random.nextFloat());
	int colour = FastColor.ARGB32.color(255, (int) (random.nextFloat() * 255), 255, 255);

	float[] triangle = new float[9];
	for (int i = 0; i < count; i++) {
	    for (int corner = 0; corner < 3; corner++) {
		float x = random.nextFloat() * 30 - 15 + random.nextFloat() * spread - spread * 0.5F;
		float y = random.nextFloat() * 30 - 15 + random.nextFloat() * 20 * 2 - 20;
		float z = random.nextFloat() * 30 - 15 + random.nextFloat() * spread - spread * 0.5F;
		if (corner == 0) {
		    // The first corner trails behind the player's movement.
		    x += (float) (motion.x * -spread * 2);
		    z += (float) (motion.z * -spread * 2);
		}
		triangle[3 * corner] = originX + x * SPARK_SCALE;
		triangle[3 * corner + 1] = originY + y * SPARK_SCALE;
		triangle[3 * corner + 2] = originZ + z * SPARK_SCALE;
	    }
	    for (int edge = 0; edge < 3; edge++) {
		int from = 3 * edge, to = 3 * ((edge + 1) % 3);
		line(out, last, triangle[from], triangle[from + 1], triangle[from + 2], triangle[to], triangle[to + 1],
			triangle[to + 2], colour);
	    }
	}
    }

    private static void line(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1,
	    float z1, int colour) {
	float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
	float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
	if (length < 1e-9F)
	    return;
	dx /= length;
	dy /= length;
	dz /= length;
	out.vertex(pose.pose(), x0, y0, z0).color(colour).normal(pose.normal(), dx, dy, dz).endVertex();
	out.vertex(pose.pose(), x1, y1, z1).color(colour).normal(pose.normal(), dx, dy, dz).endVertex();
    }
}
