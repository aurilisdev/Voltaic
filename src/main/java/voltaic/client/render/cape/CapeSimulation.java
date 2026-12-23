package voltaic.client.render.cape;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The physics of one cape: a grid of points joined by springs, pinned to the
 * player's shoulders, pushed by gravity, held away from the player's body, and
 * floating in fluids. It runs once per client tick in world space at twice the
 * size the cape is drawn, which is what its constants are tuned for.
 */
final class CapeSimulation {

    static final int WIDTH = 10;
    static final int HEIGHT = 20;

    private static final int PLAYER_SKIP_RANGE = 4 * 4;
    private static final int FLUID_CACHE_CLEAR_RATE = 4;
    private static final int FLUID_CACHE_CLEAR_SIZE = 6;
    private static final int ITERATIONS = 150;
    private static final float DELTA_TIME = 0.0092F;
    private static final float GRAVITY = -3333;
    private static final float FLUID_FORCE = -100;

    /**
     * Whether the block at a position is a fluid, cached for a few ticks. Client
     * thread only.
     */
    private static final Long2BooleanMap FLUID_CACHE = new Long2BooleanOpenHashMap(10);

    /** The points in the order their constraints are solved. */
    private final List<Point> points;
    private final List<Quad> quads;
    private double posX, posY, posZ;

    private CapeSimulation(List<Point> points, List<Quad> quads) {
	this.points = points;
	this.quads = quads;
    }

    List<Quad> quads() {
	return quads;
    }

    static CapeSimulation create() {
	List<Point> points = new ArrayList<>();
	List<Quad> quads = new ArrayList<>();
	float scale = 2 / 16F;
	int columns = WIDTH + 1;
	PlayerCollisionResolver collision = new PlayerCollisionResolver();
	for (int y = 0; y <= HEIGHT; y++) {
	    for (int x = 0; x <= WIDTH; x++) {
		List<ConstraintResolver> resolvers = new ArrayList<>();
		float mass = 1;
		if (y == 0 || y == 1 && (x == 0 || x == WIDTH)) {
		    mass = 0;
		    resolvers.add(new PlayerPinResolver(-(x - WIDTH * 0.5F) * scale, -y * scale));
		}
		if (y > 0 || x > 0) {
		    float t = (float) y / HEIGHT;
		    mass = 1 - t * 0.1F;
		    LinkResolver link = new LinkResolver();
		    if (y > 0) {
			link.attach(points.get(x + (y - 1) * columns), scale, 2.0F + (1.95F - 2.0F) * t);
		    }
		    if (x > 0) {
			link.attach(points.get(points.size() - 1), scale * (1 + y / (float) HEIGHT * 0.1F), 1);
		    }
		    resolvers.add(link);
		}
		resolvers.add(collision);
		points.add(new Point(-(x - WIDTH * 0.5F) * scale, -y * scale, 0, mass, List.copyOf(resolvers)));
		if (x > 0 && y > 0) {
		    quads.add(new Quad(vertex(points, columns, x - 1, y - 1), vertex(points, columns, x - 1, y),
			    vertex(points, columns, x, y), vertex(points, columns, x, y - 1)));
		}
	    }
	}
	List<Point> solveOrder = new ArrayList<>(points);
	solveOrder.sort((a, b) -> Double.compare(Mth.sqrt(b.posX * b.posX + b.posY + b.posY),
		Mth.sqrt(a.posX * a.posX + a.posY + a.posY)));
	return new CapeSimulation(List.copyOf(solveOrder), List.copyOf(quads));
    }

    private static Vertex vertex(List<Point> points, int columns, int x, int y) {
	return new Vertex(points.get(x + y * columns), x / (float) WIDTH, y / (float) HEIGHT);
    }

    void update(Player player) {
	updatePlayerPosition(player);
	updatePoints(player);
	if (player.tickCount % FLUID_CACHE_CLEAR_RATE == 0 && FLUID_CACHE.size() > FLUID_CACHE_CLEAR_SIZE) {
	    FLUID_CACHE.clear();
	}
    }

    /**
     * If the player has moved a long way at once (a teleport), the cape goes with
     * them instead of stretching.
     */
    private void updatePlayerPosition(Player player) {
	double dx = player.getX() - posX;
	double dy = player.getY() - posY;
	double dz = player.getZ() - posZ;
	if (dx * dx + dy * dy + dz * dz > PLAYER_SKIP_RANGE) {
	    for (Point point : points) {
		point.posX += dx;
		point.posY += dy;
		point.posZ += dz;
		point.prevPosX += dx;
		point.prevPosY += dy;
		point.prevPosZ += dz;
	    }
	}
	posX = player.getX();
	posY = player.getY();
	posZ = player.getZ();
    }

    private void updatePoints(Player player) {
	for (Point point : points) {
	    point.update(player.level(), DELTA_TIME);
	}
	for (int i = 0; i < ITERATIONS; i++) {
	    for (int j = points.size(); j-- > 0;) {
		points.get(j).resolveConstraints(player);
	    }
	}
    }

    // ------------------------------------------------------------------ geometry

    /**
     * One cell of the cape, with its corners in this order: (0,0), (0,1), (1,1),
     * (1,0).
     */
    record Quad(Vertex v00, Vertex v01, Vertex v11, Vertex v10) {
    }

    /**
     * A corner of a cell: a point of the simulation and where it sits in the
     * texture.
     */
    record Vertex(Point point, float u, float v) {

	float x(float delta) {
	    return point.prevPosX + (point.posX - point.prevPosX) * delta;
	}

	float y(float delta) {
	    return point.prevPosY + (point.posY - point.prevPosY) * delta;
	}

	float z(float delta) {
	    return point.prevPosZ + (point.posZ - point.prevPosZ) * delta;
	}
    }

    // ------------------------------------------------------------------ points

    static final class Point {
	private final List<ConstraintResolver> constraintResolvers;
	float prevPosX, prevPosY, prevPosZ;
	float posX, posY, posZ;
	private float motionX, motionY, motionZ;
	/** Zero for a point that cannot be moved. */
	private final float invMass;

	private Point(float posX, float posY, float posZ, float invMass, List<ConstraintResolver> constraintResolvers) {
	    this.posX = posX;
	    this.posY = posY;
	    this.posZ = posZ;
	    this.invMass = invMass;
	    this.constraintResolvers = constraintResolvers;
	}

	private void update(Level level, float delta) {
	    motionY += isFluid(level, posX, posY, posZ) ? FLUID_FORCE : GRAVITY;
	    float x = posX + (posX - prevPosX) * delta + motionX * 0.5F * (delta * delta);
	    float y = posY + (posY - prevPosY) * delta + motionY * 0.5F * (delta * delta);
	    float z = posZ + (posZ - prevPosZ) * delta + motionZ * 0.5F * (delta * delta);
	    prevPosX = posX;
	    prevPosY = posY;
	    prevPosZ = posZ;
	    posX = x;
	    posY = y;
	    posZ = z;
	    motionX = motionY = motionZ = 0;
	}

	private static boolean isFluid(Level level, float x, float y, float z) {
	    BlockPos pos = BlockPos.containing(x, y, z);
	    long key = pos.asLong();
	    if (FLUID_CACHE.containsKey(key)) {
		return FLUID_CACHE.get(key);
	    }
	    BlockState state = level.getBlockState(pos);
	    boolean fluid = !state.getFluidState().isEmpty();
	    FLUID_CACHE.put(key, fluid);
	    return fluid;
	}

	private void resolveConstraints(Player player) {
	    for (ConstraintResolver resolver : constraintResolvers) {
		resolver.resolve(player, this);
	    }
	}
    }

    // ------------------------------------------------------------------
    // constraints

    private interface ConstraintResolver {
	void resolve(Player player, Point point);
    }

    /** The cape sits a little further back when the player wears a chestplate. */
    private static float back(Player player, float offset) {
	return player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? offset : offset + 0.075F;
    }

    /** Holds the top of the cape to the player's shoulders. */
    private static final class PlayerPinResolver implements ConstraintResolver {
	private final float x, y;

	private PlayerPinResolver(float x, float y) {
	    this.x = x;
	    this.y = y;
	}

	@Override
	public void resolve(Player player, Point point) {
	    float yaw = (float) Math.toRadians(player.yBodyRot);
	    float height, back;
	    if (player.isCrouching()) {
		height = 1.15F;
		back = back(player, 0.135F);
	    } else {
		height = 1.38F;
		back = back(player, 0.14F);
	    }
	    float vx = Mth.cos(yaw) * x + Mth.cos(yaw - (float) Math.PI / 2) * back * 2;
	    float vz = Mth.sin(yaw) * x + Mth.sin(yaw - (float) Math.PI / 2) * back * 2;
	    point.posX = (float) player.getX() + vx;
	    point.posY = (float) player.getY() + height + y;
	    point.posZ = (float) player.getZ() + vz;
	}
    }

    /**
     * Springs that keep a point at a set distance from the points it is attached
     * to.
     */
    private static final class LinkResolver implements ConstraintResolver {
	private static final float EPSILON = 1e-6F;

	private record Link(Point dest, float length, float strength) {

	    void resolve(Point point) {
		float dx = point.posX - dest.posX;
		float dy = point.posY - dest.posY;
		float dz = point.posZ - dest.posZ;
		float dist = Mth.sqrt(dx * dx + dy * dy + dz * dz);
		float d = dist * (point.invMass + dest.invMass);
		float diff = d < EPSILON ? length / 2 : (dist - length) / d;
		float px = dx * diff * strength;
		float py = dy * diff * strength;
		float pz = dz * diff * strength;
		point.posX -= px * point.invMass;
		point.posY -= py * point.invMass;
		point.posZ -= pz * point.invMass;
		dest.posX += px * dest.invMass;
		dest.posY += py * dest.invMass;
		dest.posZ += pz * dest.invMass;
	    }
	}

	private final List<Link> links = new ArrayList<>();

	private void attach(Point point, float length, float strength) {
	    links.add(new Link(point, length, strength));
	}

	@Override
	public void resolve(Player player, Point point) {
	    for (int i = links.size(); i-- > 0;) {
		links.get(i).resolve(point);
	    }
	}
    }

    /**
     * Keeps the cape out of the player's back, leaning away from it when crouching.
     */
    private static final class PlayerCollisionResolver implements ConstraintResolver {

	@Override
	public void resolve(Player player, Point point) {
	    float yaw = (float) (Math.toRadians(player.yBodyRot) - Math.PI / 2);
	    float dx = Mth.cos(yaw);
	    float dz = Mth.sin(yaw);
	    float px = (float) player.getX();
	    float py = (float) player.getY() + 0.56F;
	    float pz = (float) player.getZ();
	    if (player.isCrouching()) {
		float dist = back(player, 0.55F);
		float backX = px + dx * dist;
		float backZ = pz + dz * dist;
		float dy = 1.4F;
		float len = Mth.sqrt(1 + dy * dy);
		dx /= len;
		dy /= len;
		dz /= len;
		float rz = (point.posX - (float) player.getX()) * dx + (point.posZ - (float) player.getZ()) * dz;
		float a = (Math.clamp(-rz, -0.5F, -0.4F) + 0.5F) / 0.1F;
		collideWithPlane(point, backX, py, backZ, dx, dy, dz, a);
	    } else {
		float rx = (point.posX - (float) player.getX()) * Mth.cos(yaw + (float) Math.PI / 2)
			+ (point.posZ - (float) player.getZ()) * Mth.sin(yaw + (float) Math.PI / 2);
		float a = 1 - (Math.clamp(Math.abs(rx), 0.24F, 0.36F) - 0.24F) / (0.36F - 0.24F);
		float dist = back(player, 0.14F);
		collideWithPlane(point, px + dx * dist, py, pz + dz * dist, dx, 0, dz, a);
	    }
	}

	private static void collideWithPlane(Point point, float px, float py, float pz, float nx, float ny, float nz,
		float amount) {
	    float d = nx * (point.posX - px) + ny * (point.posY - py) + nz * (point.posZ - pz);
	    if (d < 0) {
		point.posX -= nx * d * amount;
		point.posY -= ny * d * amount;
		point.posZ -= nz * d * amount;
	    }
	}
    }
}
