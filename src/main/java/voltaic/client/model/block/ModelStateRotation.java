package voltaic.client.model.block;

import java.util.HashMap;

import org.joml.Quaternionf;

import com.mojang.math.Transformation;

import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.util.Util;

public class ModelStateRotation implements ModelState {

    public static final ModelStateRotation UP = new ModelStateRotation(270, 0, 0);
    public static final ModelStateRotation DOWN = new ModelStateRotation(90, 0, 0);
    public static final ModelStateRotation NORTH = new ModelStateRotation(0, 0, 0);
    public static final ModelStateRotation SOUTH = new ModelStateRotation(0, 180, 0);
    public static final ModelStateRotation WEST = new ModelStateRotation(0, 270, 0);
    public static final ModelStateRotation EAST = new ModelStateRotation(0, 90, 0);

    // DUNSWE
    public static final HashMap<Direction, ModelStateRotation> ROTATIONS = Util.make(() -> {

	HashMap<Direction, ModelStateRotation> rotations = new HashMap<>();
	rotations.put(Direction.UP, UP);
	rotations.put(Direction.DOWN, DOWN);
	rotations.put(Direction.NORTH, NORTH);
	rotations.put(Direction.SOUTH, SOUTH);
	rotations.put(Direction.WEST, WEST);
	rotations.put(Direction.EAST, EAST);

	return rotations;

    });

    private final Transformation transformation;

    private ModelStateRotation(int x, int y, int z) {
	float d2r = (float) (Math.PI / 180F);
	Quaternionf q = new Quaternionf();
	q.setAngleAxis(-z * d2r, 0F, 0F, 1F);
	q.mul(new Quaternionf().setAngleAxis(-y * d2r, 0F, 1F, 0F));
	q.mul(new Quaternionf().setAngleAxis(-x * d2r, 1F, 0F, 0F));
	transformation = new Transformation(null, q, null, null);
    }

    // 1.21.5 renamed ModelState#getRotation() to #transformation()
    @Override
    public Transformation transformation() {
	return transformation;
    }

}
