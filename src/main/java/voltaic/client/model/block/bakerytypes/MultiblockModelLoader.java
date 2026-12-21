package voltaic.client.model.block.bakerytypes;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import voltaic.Voltaic;
import voltaic.client.model.block.ModelStateRotation;

/**
 * The multiblock slave model files, e.g. Electrodynamics'
 * {@code assets/electrodynamics/models/multiblockmodels/*.json}.
 *
 * <p>
 * MC 1.21.5 kept {@link UnbakedModelLoader} but it can now only produce a plain
 * {@link UnbakedModel}: there is no baked-model type left to hand back, and a
 * loader has no level to query. Volt therefore splits the old single class in
 * two, along the seam 1.21.5 itself drew:
 * <ul>
 * <li>this class stays an {@code UnbakedModelLoader} purely so the shipped JSON
 * keeps parsing - those files are ordinary vanilla block models whose only
 * non-vanilla key is the {@code "loader"} marker, so {@link #read} drops the
 * marker and defers to the vanilla deserializer;</li>
 * <li>{@link Unbaked} is an {@link UnbakedStandaloneModel} that bakes the six
 * rotated variants of that model into a {@link MultiblockGeometry}, which is
 * what the slave node blockstate model selects from at render time.</li>
 * </ul>
 *
 * <p>
 * The files are discovered by folder scan in {@code VoltaicClientRegister}
 * exactly as the 1.21.4 {@code ModelEvent.RegisterAdditional} handler did, and
 * the ids it derives are the same ones the multiblock definition JSONs name, so
 * no asset had to move.
 */
public class MultiblockModelLoader {

    public static final Identifier ID = Voltaic.rl("voltaicmultiblockmodelloader");

    private MultiblockModelLoader() {
    }

    /**
     * Parses one of the model files. Kept as an {@link UnbakedModelLoader}
     * implementation so the registration in {@code VoltaicClientRegister} stays a
     * one-liner.
     */
    public static final class Loader implements UnbakedModelLoader<UnbakedModel> {

	@Override
	public UnbakedModel read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {

	    json.remove("loader");
	    // "modelloader" was the pre-1.21.4 spelling of the same key; keep accepting it
	    // so an old file
	    // still resolves rather than silently falling back to the vanilla block model.
	    if (json.has("modelloader")) {
		json.addProperty("loader", json.get("modelloader").getAsString());
		json.remove("modelloader");
	    }

	    // Without a "loader" key this dispatches to the vanilla block-model
	    // deserializer, which is what
	    // every multiblock model file is: either a parented texture model or an inline
	    // element list.
	    return context.deserialize(json, UnbakedModel.class);
	}
    }

    /**
     * One multiblock model, baked once per {@link Direction} so the slave node can
     * pick the variant matching its facing without doing any geometry work at
     * render time.
     */
    public record MultiblockGeometry(BlockStateModelPart[] byFacing, Material.Baked particle) {

	public BlockStateModelPart get(Direction facing) {
	    return byFacing[facing.ordinal()];
	}
    }

    /**
     * Bakes a discovered multiblock model file. The dependency on the file itself
     * is what makes {@link ModelBaker#getModel} able to resolve it: standalone
     * models are added to model discovery as roots, and their
     * {@code resolveDependencies} is what pulls the referenced files in.
     */
    public record Unbaked(Identifier modelId) implements UnbakedStandaloneModel<MultiblockGeometry> {

	/**
	 * The key for {@code modelId}. Keys are compared by identity, so registration
	 * and lookup must go through the same instance - see
	 * {@code VoltaicClientRegister#multiblockGeometry}.
	 */
	public static StandaloneModelKey<MultiblockGeometry> key(Identifier modelId) {
	    return new StandaloneModelKey<>(() -> modelId.toString());
	}

	@Override
	public MultiblockGeometry bake(ModelBaker baker, ModelDebugName name) {
	    ResolvedModel base = baker.getModel(modelId);

	    BlockStateModelPart[] byFacing = new BlockStateModelPart[6];
	    for (Direction dir : Direction.values()) {
		byFacing[dir.ordinal()] = SimpleModelWrapper.bake(baker, base, ModelStateRotation.ROTATIONS.get(dir));
	    }

	    return new MultiblockGeometry(byFacing, byFacing[0].particleMaterial());
	}

	@Override
	public void resolveDependencies(Resolver resolver) {
	    resolver.markDependency(modelId);
	}
    }

}