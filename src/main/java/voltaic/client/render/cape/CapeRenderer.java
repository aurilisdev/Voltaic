package voltaic.client.render.cape;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.jspecify.annotations.Nullable;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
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
    /**
     * Since 1.21.9 the lines render pipeline vertex format carries a LineWidth
     * element that every vertex must fill, or BufferBuilder throws on submit.
     * 1.0 keeps the previous single-pixel appearance.
     */
    private static final float SPARK_LINE_WIDTH = 1.0F;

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
    public static void onClientTick(ClientTickEvent.Post event) {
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
    public static void onPlayerRender(RenderPlayerEvent.Pre<?> event) {
	ClientLevel level = Minecraft.getInstance().level;
	// Since 1.21.9 the render events only carry the extracted render state, and
	// AvatarRenderState keeps the entity id of the avatar it was built from.
	if (level == null || !(level.getEntity(event.getRenderState().id) instanceof Player player))
	    return;
	if (player.isInvisible() || player.isFallFlying() || player.isSleeping())
	    return;
	String cape = capeOf(player);
	if (cape == null)
	    return;

	Identifier texture = Voltaic.rl("textures/cape/" + cape + ".png");
	int light = event.getRenderState().lightCoords;
	renderCape(SIMULATIONS.getUnchecked(player), player, event.getPartialTick(), event.getPoseStack(),
	    event.getSubmitNodeCollector(), light, texture);
	if (DEV_CAPE.equals(cape)) {
	    renderSparks(player, event.getPoseStack(), event.getSubmitNodeCollector());
	}
    }

    // ------------------------------------------------------------------ drawing

    /**
     * Draws the cape relative to the player: the pose of this event is at the
     * player's feet, and the simulation is in world space at twice the scale, so
     * each point is taken relative to the player and halved.
     */
    private static void renderCape(CapeSimulation simulation, Player player, float partialTick, PoseStack pose,
	    SubmitNodeCollector collector, int light, Identifier texture) {
	Vec3 feet = player.getPosition(partialTick);
	float lift = player.isCrouching() ? CROUCHING_LIFT : STANDING_LIFT;

	// Every vertex is computed here: since 1.21.9 the geometry is submitted as a
	// deferred node that may only read these captured values, not the simulation
	// or player again.
	List<CapeSimulation.Quad> quads = simulation.quads();
	float[] p = new float[quads.size() * 12];
	float[] uvs = new float[quads.size() * 8];
	float[] normals = new float[quads.size() * 3];
	CapeSimulation.Vertex[] corners = new CapeSimulation.Vertex[4];
	for (int q = 0; q < quads.size(); q++) {
	    CapeSimulation.Quad quad = quads.get(q);
	    corners[0] = quad.v00();
	    corners[1] = quad.v01();
	    corners[2] = quad.v11();
	    corners[3] = quad.v10();
	    for (int i = 0; i < 4; i++) {
		p[12 * q + 3 * i] = DRAW_SCALE * (corners[i].x(partialTick) - (float) feet.x);
		p[12 * q + 3 * i + 1] = DRAW_SCALE * (corners[i].y(partialTick) - (float) feet.y + lift);
		p[12 * q + 3 * i + 2] = DRAW_SCALE * (corners[i].z(partialTick) - (float) feet.z);
		uvs[8 * q + 2 * i] = corners[i].u();
		uvs[8 * q + 2 * i + 1] = corners[i].v();
	    }

	    // Normal of the cell, from the two diagonals.
	    int base = 12 * q;
	    float nx = (p[base + 7] - p[base + 1]) * (p[base + 11] - p[base + 5])
		    - (p[base + 8] - p[base + 2]) * (p[base + 10] - p[base + 4]);
	    float ny = (p[base + 9] - p[base + 3]) * (p[base + 8] - p[base + 2])
		    - (p[base + 11] - p[base + 5]) * (p[base + 6] - p[base + 0]);
	    float nz = (p[base + 6] - p[base + 0]) * (p[base + 10] - p[base + 4])
		    - (p[base + 7] - p[base + 1]) * (p[base + 9] - p[base + 3]);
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
	    normals[3 * q] = nx;
	    normals[3 * q + 1] = ny;
	    normals[3 * q + 2] = nz;
	}

	collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (last, out) -> {
	    for (int q = 0; q < quads.size(); q++) {
		for (int i = 0; i < 4; i++) {
		    out.addVertex(last, p[12 * q + 3 * i], p[12 * q + 3 * i + 1], p[12 * q + 3 * i + 2]).setColor(-1)
			    .setUv(uvs[8 * q + 2 * i], uvs[8 * q + 2 * i + 1])
			    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
			    .setNormal(last, normals[3 * q], normals[3 * q + 1], normals[3 * q + 2]);
		}
	    }
	});
    }

    /**
     * Random outlined triangles around a moving dev player. Their number and spread
     * grow with the player's speed, and they are drawn again every frame, so they
     * flicker.
     */
    private static void renderSparks(Player player, PoseStack pose, SubmitNodeCollector collector) {
	RandomSource random = player.level().getRandom();
	Vec3 motion = player.getDeltaMovement();
	float spread = (float) Math.floor(motion.length() * 20 + 1);
	int count = Math.min(MAX_SPARKS, (int) spread);

	float originX = DRAW_SCALE * (float) (motion.x * -random.nextFloat());
	float originY = DRAW_SCALE * (float) (motion.y * -random.nextFloat()) + SPARK_HEIGHT;
	float originZ = DRAW_SCALE * (float) (motion.z * -random.nextFloat());
	int colour = ARGB.color(255, (int) (random.nextFloat() * 255), 255, 255);

	// The randomness is captured up front so the deferred submit does not depend
	// on the player or its motion any more.
	float[] triangle = new float[9 * count];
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
		triangle[9 * i + 3 * corner] = originX + x * SPARK_SCALE;
		triangle[9 * i + 3 * corner + 1] = originY + y * SPARK_SCALE;
		triangle[9 * i + 3 * corner + 2] = originZ + z * SPARK_SCALE;
	    }
	}

	collector.submitCustomGeometry(pose, RenderTypes.lines(), (last, out) -> {
	    for (int i = 0; i < count; i++) {
		for (int edge = 0; edge < 3; edge++) {
		    int from = 9 * i + 3 * edge, to = 9 * i + 3 * ((edge + 1) % 3);
		    line(out, last, triangle[from], triangle[from + 1], triangle[from + 2], triangle[to],
			    triangle[to + 1], triangle[to + 2], colour);
		}
	    }
	});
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
	out.addVertex(pose, x0, y0, z0).setColor(colour).setNormal(pose, dx, dy, dz).setLineWidth(SPARK_LINE_WIDTH);
	out.addVertex(pose, x1, y1, z1).setColor(colour).setNormal(pose, dx, dy, dz).setLineWidth(SPARK_LINE_WIDTH);
    }
}
