package voltaic.client.model.armor;

import java.util.function.Function;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public abstract class GenericArmorModel<T extends HumanoidRenderState> extends HumanoidModel<T> {

    protected final ModelPart parentHat;
    protected final ModelPart parentHead;
    protected final ModelPart parentChest;
    protected final ModelPart parentRightArm;
    protected final ModelPart parentLeftArm;
    protected final ModelPart parentRightLeg;
    protected final ModelPart parentLeftLeg;

    protected static final String HAT = "hat";
    protected static final String HEAD = "head";
    protected static final String CHEST = "body";
    protected static final String RIGHT_ARM = "right_arm";
    protected static final String LEFT_ARM = "left_arm";
    protected static final String RIGHT_LEG = "right_leg";
    protected static final String LEFT_LEG = "left_leg";

    public GenericArmorModel(ModelPart root, Function<Identifier, RenderType> function) {
	super(root, function);
	parentHat = root.getChild(HAT);
	parentHead = root.getChild(HEAD);
	parentChest = root.getChild(CHEST);
	parentRightArm = root.getChild(RIGHT_ARM);
	parentLeftArm = root.getChild(LEFT_ARM);
	parentRightLeg = root.getChild(RIGHT_LEG);
	parentLeftLeg = root.getChild(LEFT_LEG);
    }

    public GenericArmorModel(ModelPart root) {
	// MC 26.1: the entityCutoutNoCull field became the entityCutout methods; the
	// single-argument overload uses the no-cull ENTITY_CUTOUT pipeline.
	this(root, RenderTypes::entityCutout);
    }

    // MC 26.2: getCustomConsumer is removed - MultiBufferSource and the render
    // buffer
    // access are gone, so a consumer for an extra render type can no longer be
    // requested on demand. Draw additional layers through the submit nodes instead
    // (OrderedSubmitNodeCollector#submitModelPart / #submitCustomGeometry).

}
