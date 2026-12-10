package voltaic.datagen.utils.client;

import javax.annotation.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import voltaic.Voltaic;
import voltaic.common.block.states.VoltaicBlockStates;
import voltaic.datagen.utils.client.model.CableBlockStateModel;
import voltaic.datagen.utils.client.model.ModelFile;
import voltaic.datagen.utils.client.model.ModelWriter;
import voltaic.datagen.utils.client.model.SlaveNodeBlockStateModel;

/**
 * Block-state and block-model generation for a Voltaic-family mod.
 *
 * <p>
 * MC 1.21.4 deleted NeoForge's {@code BlockStateProvider} and its builder DSL,
 * so this now derives from {@link BaseModelProvider} and writes JSON through
 * {@link voltaic.datagen.utils.client.model.ModelWriter}. The helper surface is
 * unchanged, so call sites keep working apart from the renamed return type
 * ({@code ItemModelBuilder} -> {@link ModelFile}) and the dropped
 * {@code ExistingFileHelper} parameter.
 *
 * <p>
 * Known deviations from 1.21.1, all deliberate:
 * <ul>
 * <li>Texture existence is no longer asserted - {@code ExistingFileHelper} is
 * gone. A missing texture now surfaces in game rather than as a datagen
 * failure.</li>
 * <li>1.21.1 asserted that a blockstate covers every possible block state. That
 * check is not reproduced; see
 * {@link voltaic.datagen.utils.client.model.BlockstateBuilder}.</li>
 * </ul>
 */
public abstract class BaseBlockstateProvider extends BaseModelProvider {

    public BaseBlockstateProvider(PackOutput output, String modID) {
	super(output, modID);
    }

    // ---------------------------------------------------------------- primitives

    /**
     * Point a block's property-less blockstate at a model.
     */
    public void simpleBlock(Block block, ModelFile file) {
	models.blockstate(block).variant().model(file).end();
    }

    public @Nullable ModelFile simpleBlock(DeferredHolder<Block, ? extends Block> block, ModelFile file,
	    boolean registerItem) {
	return simpleBlock(block.get(), file, registerItem);
    }

    public @Nullable ModelFile simpleBlock(Block block, ModelFile file, boolean registerItem) {
	simpleBlock(block, file);
	if (registerItem)
	    return blockItem(block, file);
	return null;
    }

    public @Nullable ModelFile simpleBlock(DeferredHolder<Block, ? extends Block> block, ResourceLocation texture,
	    boolean registerItem) {
	return simpleBlock(block.get(), texture, registerItem);
    }

    public @Nullable ModelFile simpleBlock(Block block, ResourceLocation texture, boolean registerItem) {
	return simpleBlock(block, models.cubeAll(name(block), texture), registerItem);
    }

    public @Nullable ModelFile glassBlock(DeferredHolder<Block, ? extends Block> block, ResourceLocation texture,
	    boolean registerItem) {
	return glassBlock(block.get(), texture, registerItem);
    }

    public @Nullable ModelFile glassBlock(Block block, ResourceLocation texture, boolean registerItem) {
	return simpleBlockCustomRenderType(block, texture, Voltaic.vanillarl("cutout"), registerItem);
    }

    public @Nullable ModelFile simpleBlockCustomRenderType(Block block, ResourceLocation texture,
	    ResourceLocation renderType, boolean registerItem) {
	ModelFile builder = models.cubeAll(name(block), texture).renderType(renderType);
	simpleBlock(block, builder);
	if (registerItem)
	    return blockItem(block, builder);
	return null;
    }

    public @Nullable ModelFile simpleBlockCustomRenderType(DeferredHolder<Block, ? extends Block> block,
	    ResourceLocation texture, ResourceLocation renderType, boolean registerItem) {
	return simpleBlockCustomRenderType(block.get(), texture, renderType, registerItem);
    }

    public @Nullable ModelFile airBlock(DeferredHolder<Block, ? extends Block> block, String particleTexture,
	    boolean registerItem) {
	return airBlock(block.get(), particleTexture, registerItem);
    }

    public @Nullable ModelFile airBlock(Block block, String particleTexture, boolean registerItem) {
	ModelFile builder = models.getBuilder(name(block)).texture("particle", modLoc(particleTexture))
		.renderType("cutout");
	simpleBlock(block, builder);
	if (registerItem)
	    return blockItem(block, builder);
	return null;
    }

    public @Nullable ModelFile bottomSlabBlock(DeferredHolder<Block, ? extends Block> block, ResourceLocation side,
	    ResourceLocation bottom, ResourceLocation top, boolean registerItem) {
	return bottomSlabBlock(block.get(), side, bottom, top, registerItem);
    }

    public @Nullable ModelFile bottomSlabBlock(Block block, ResourceLocation side, ResourceLocation bottom,
	    ResourceLocation top, boolean registerItem) {
	ModelFile builder = models.slab(name(block), side, bottom, top);
	simpleBlock(block, builder);
	if (registerItem)
	    return blockItem(block, builder);
	return null;
    }

    public @Nullable ModelFile horrRotatedBlock(DeferredHolder<Block, ? extends Block> block, ModelFile modelFile,
	    boolean registerItem) {
	return horrRotatedBlock(block, modelFile, 0, 0, registerItem);
    }

    public @Nullable ModelFile horrRotatedBlock(DeferredHolder<Block, ? extends Block> block, ModelFile modelFile,
	    int yRotationOffset, int xRotation, boolean registerItem) {
	return horrRotatedBlock(block.get(), modelFile, yRotationOffset, xRotation, registerItem);
    }

    public @Nullable ModelFile horrRotatedBlock(Block block, ModelFile file, boolean registerItem) {
	return horrRotatedBlock(block, file, 0, 0, registerItem);
    }

    public @Nullable ModelFile horrRotatedBlock(Block block, ModelFile file, int yRotationOffset, int xRotation,
	    boolean registerItem) {
	models.blockstate(block).variant().with(VoltaicBlockStates.FACING, Direction.NORTH).model(file)
		.rotationY((270 + yRotationOffset) % 360).rotationX(xRotation).end().variant()
		.with(VoltaicBlockStates.FACING, Direction.EAST).model(file).rotationY((0 + yRotationOffset) % 360)
		.rotationX(xRotation).end().variant().with(VoltaicBlockStates.FACING, Direction.SOUTH).model(file)
		.rotationY((90 + yRotationOffset) % 360).rotationX(xRotation).end().variant()
		.with(VoltaicBlockStates.FACING, Direction.WEST).model(file).rotationY((180 + yRotationOffset) % 360)
		.rotationX(xRotation).end();

	if (registerItem)
	    return blockItem(block, file);
	return null;
    }

    public @Nullable ModelFile horrRotatedLitBlock(DeferredHolder<Block, ? extends Block> block, ModelFile off,
	    ModelFile on, boolean registerItem) {
	return horrRotatedLitBlock(block, off, on, 0, 0, registerItem);
    }

    public @Nullable ModelFile horrRotatedLitBlock(DeferredHolder<Block, ? extends Block> block, ModelFile off,
	    ModelFile on, int yRotationOffset, int xRotation, boolean registerItem) {
	return horrRotatedLitBlock(block.get(), off, on, yRotationOffset, xRotation, registerItem);
    }

    public @Nullable ModelFile horrRotatedLitBlock(Block block, ModelFile off, ModelFile on, boolean registerItem) {
	return horrRotatedLitBlock(block, off, on, 0, 0, registerItem);
    }

    public @Nullable ModelFile horrRotatedLitBlock(Block block, ModelFile off, ModelFile on, int yRotationOffset,
	    int xRotation, boolean registerItem) {
	for (Direction facing : new Direction[] { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST }) {
	    int base = switch (facing) {
	    case NORTH -> 270;
	    case EAST -> 0;
	    case SOUTH -> 90;
	    case WEST -> 180;
	    default -> throw new IllegalArgumentException(facing.toString());
	    };

	    models.blockstate(block).variant().with(VoltaicBlockStates.FACING, facing)
		    .with(VoltaicBlockStates.LIT, false).model(off).rotationY((base + yRotationOffset) % 360)
		    .rotationX(xRotation).end();

	    models.blockstate(block).variant().with(VoltaicBlockStates.FACING, facing)
		    .with(VoltaicBlockStates.LIT, true).model(on).rotationY((base + yRotationOffset) % 360)
		    .rotationX(xRotation).end();
	}

	if (registerItem)
	    return blockItem(block, off);
	return null;
    }

    public @Nullable ModelFile redstoneToggleBlock(DeferredHolder<Block, ? extends Block> block, ModelFile off,
	    ModelFile on, boolean registerItem) {
	return redstoneToggleBlock(block.get(), off, on, registerItem);
    }

    public @Nullable ModelFile redstoneToggleBlock(Block block, ModelFile off, ModelFile on, boolean registerItem) {
	models.blockstate(block).variant().with(VoltaicBlockStates.LIT, false).model(off).end().variant()
		.with(VoltaicBlockStates.LIT, true).model(on).end();

	if (registerItem)
	    return blockItem(block, off);
	return null;
    }

    /**
     * A cable/wire block, rendered through {@link CableBlockStateModel}.
     *
     * <p>
     * MC 1.21.5 needs no model file for the block itself: the three sub-models are
     * referenced by id from the blockstate variant, so the only outputs are that
     * variant and - when asked for - the item model. The 1.21.4 {@code render_type}
     * is gone with the model file; transparency now comes from the sub-models' own
     * {@code render_type}, which {@code CableModelLoader.CableModel} forwards to
     * its parts.
     */
    public void wire(Block block, ModelFile none, ModelFile side, boolean registerItem) {
	models.blockstate(block).variant().custom(CableBlockStateModel.apply(none, side, side)).end();

	if (registerItem) {
	    simpleBlockItem(block, none);
	}
    }

    /**
     * A multiblock slave node. The particle texture argument is unused since
     * 1.21.5: a blockstate model has no texture slots, so the icon comes from
     * Volt's custom atlas instead. It is kept so existing call sites keep
     * compiling.
     */
    public void slaveNode(Block block, @Nullable String particleTexture) {
	models.blockstate(block).variant().custom(SlaveNodeBlockStateModel.apply()).end();
    }

    public @Nullable ModelFile snowyBlock(Block block, ModelFile noSnow, ModelFile withSnow, boolean registerItem) {
	models.blockstate(block).variant().with(SnowyDirtBlock.SNOWY, false).model(noSnow).end().variant()
		.with(SnowyDirtBlock.SNOWY, true).model(withSnow).rotationY(0).end();

	if (registerItem)
	    return blockItem(block, noSnow);
	return null;
    }

    // gotta love dealing with mojank
    public @Nullable ModelFile pressurePlateBlock(PressurePlateBlock block, ResourceLocation texture,
	    @Nullable ResourceLocation renderType, boolean registerItem) {
	ModelFile pressurePlate = models.pressurePlate(name(block), texture);
	ModelFile pressurePlateDown = models.pressurePlateDown(name(block) + "_down", texture);
	if (renderType != null) {
	    pressurePlate = models.pressurePlate(name(block), texture).renderType(renderType);
	    pressurePlateDown = models.pressurePlateDown(name(block) + "_down", texture).renderType(renderType);
	}
	return pressurePlateBlock(block, pressurePlate, pressurePlateDown, renderType, registerItem);
    }

    public @Nullable ModelFile pressurePlateBlock(PressurePlateBlock block, ModelFile pressurePlate,
	    ModelFile pressurePlateDown, @Nullable ResourceLocation renderType, boolean registerItem) {
	models.blockstate(block).variant().with(PressurePlateBlock.POWERED, true).model(pressurePlateDown).end()
		.variant().with(PressurePlateBlock.POWERED, false).model(pressurePlate).end();

	if (registerItem)
	    return blockItem(block, pressurePlate);
	return null;
    }

    public @Nullable ModelFile simpleColumnBlock(Block block, ResourceLocation side, ResourceLocation top,
	    boolean registerItem) {
	ModelFile builder = models.cubeColumn(name(block), side, top);
	simpleBlock(block, builder);
	if (registerItem)
	    return blockItem(block, builder);
	return null;
    }

    public @Nullable ModelFile crossBlock(DeferredHolder<Block, ? extends Block> block, ResourceLocation texture,
	    @Nullable ResourceLocation renderType, boolean registerItem) {
	return crossBlock(block.get(), texture, renderType, registerItem);
    }

    public @Nullable ModelFile crossBlock(Block block, ResourceLocation texture, @Nullable ResourceLocation renderType,
	    boolean registerItem) {
	ModelFile cross;
	if (renderType == null) {
	    cross = models.cross(name(block), texture);
	} else {
	    cross = models.cross(name(block), texture).renderType(renderType);
	}
	simpleBlock(block, cross);
	if (registerItem)
	    return blockItem(block, cross);
	return null;
    }

    /**
     * An OBJ model, rendered through NeoForge's {@code neoforge:obj} loader.
     *
     * <p>
     * As with {@link #wire}, the bare {@code cube} parent resolves to
     * {@code minecraft:block/cube} through {@code getExistingFile}.
     */
    public ModelFile getObjModel(String name, String modelLoc) {
	return models.withExistingParent("block/" + name, "cube").loader(Voltaic.forgerl("obj"), false)
		.property("model", modLoc("models/" + modelLoc + ".obj").toString()).property("flip_v", true);
    }

    public ModelFile blockTopBottom(DeferredHolder<Block, ? extends Block> block, String top, String bottom,
	    String side) {
	return models.cubeBottomTop(BuiltInRegistries.BLOCK.getKey(block.get()).getPath(),
		ResourceLocation.fromNamespaceAndPath(modID, side),
		ResourceLocation.fromNamespaceAndPath(modID, bottom),
		ResourceLocation.fromNamespaceAndPath(modID, top));
    }

    public ModelFile blockItem(Block block, ModelFile model) {
	return itemForBlock(block, model);
    }

    public ModelFile simpleBlockItem(Block block, ModelFile model) {
	return itemForBlock(block, model);
    }

    public ModelFile existingBlock(DeferredHolder<Block, ? extends Block> block) {
	return existingBlock(block.get());
    }

    public ModelFile existingBlock(Block block) {
	return existingBlock(BuiltInRegistries.BLOCK.getKey(block));
    }

    public ModelFile existingBlock(ResourceLocation loc) {
	return models.getExistingFile(ModelWriter.BLOCK_FOLDER, loc);
    }

    public ResourceLocation modelLoc(String texture) {
	return modLoc("model/" + texture);
    }
}