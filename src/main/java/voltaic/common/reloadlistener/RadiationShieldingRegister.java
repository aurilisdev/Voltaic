package voltaic.common.reloadlistener;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import voltaic.Voltaic;
import voltaic.api.radiation.util.RadiationShielding;
import voltaic.common.packet.types.client.PacketSetClientRadiationShielding;

public class RadiationShieldingRegister extends SimplePreparableReloadListener<JsonObject> {

    @Nullable
    private static RadiationShieldingRegister instance;

    public static RadiationShieldingRegister initialize() {
	if (instance != null)
	    throw new IllegalStateException("RadiationShieldingRegister has already been initialized");
	return instance = new RadiationShieldingRegister();
    }

    public static RadiationShieldingRegister getInstance() {
	RadiationShieldingRegister current = instance;
	if (current == null)
	    throw new IllegalStateException("RadiationShieldingRegister has not been initialized");
	return current;
    }

    public static final String FOLDER = "radiation";
    public static final String FILE_NAME = "radiation_shielding";

    protected static final String JSON_EXTENSION = ".json";
    protected static final int JSON_EXTENSION_LENGTH = JSON_EXTENSION.length();

    private static final Gson GSON = new Gson();

    private final HashMap<TagKey<Block>, RadiationShielding> tags = new HashMap<>();

    private final HashMap<Block, RadiationShielding> radiationShieldingMap = new HashMap<>();

    private final Logger logger = Voltaic.LOGGER;

    @Override
    protected JsonObject prepare(ResourceManager manager, ProfilerFiller profiler) {
	JsonObject combined = new JsonObject();

	List<Map.Entry<ResourceLocation, Resource>> resources = new ArrayList<>(
		manager.listResources(FOLDER, RadiationShieldingRegister::isJson).entrySet());
	Collections.reverse(resources);

	for (Map.Entry<ResourceLocation, Resource> entry : resources) {
	    ResourceLocation loc = entry.getKey();
	    final String namespace = loc.getNamespace();
	    final String filePath = loc.getPath();
	    final String dataPath = filePath.substring(FOLDER.length() + 1, filePath.length() - JSON_EXTENSION_LENGTH);

	    final ResourceLocation jsonFile = ResourceLocation.fromNamespaceAndPath(namespace, dataPath);

	    Resource resource = entry.getValue();
	    try (final InputStream inputStream = resource.open();
		    final Reader reader = new BufferedReader(
			    new InputStreamReader(inputStream, StandardCharsets.UTF_8));) {
		final JsonObject json = (JsonObject) GsonHelper.fromJson(GSON, reader, JsonElement.class);

		json.entrySet().forEach(set -> {

		    if (combined.has(set.getKey())) {
			combined.remove(set.getKey());
		    }

		    combined.add(set.getKey(), set.getValue());
		});

	    } catch (RuntimeException | IOException exception) {
		logger.error("Data loader for {} could not read data {} from file {} in data pack {}", FOLDER, jsonFile,
			loc, resource.sourcePackId(), exception);
	    }

	}
	return combined;
    }

    @Override
    protected void apply(JsonObject json, ResourceManager manager, ProfilerFiller profiler) {
	tags.clear();

	json.entrySet().forEach(set -> {

	    String key = set.getKey();
	    RadiationShielding value = RadiationShielding.CODEC.decode(JsonOps.INSTANCE, set.getValue()).getOrThrow()
		    .getFirst();

	    if (key.contains("#")) {

		key = key.substring(1);

		tags.put(BlockTags.create(ResourceLocation.parse(key)), value);

	    } else {

		radiationShieldingMap.put(BuiltInRegistries.BLOCK.getValue(ResourceLocation.parse(key)), value);

	    }

	});

    }

    public void generateTagValues() {

	tags.forEach((tag, value) -> {
	    BuiltInRegistries.BLOCK.getOrThrow(tag).forEach(block -> {

		radiationShieldingMap.put(block.value(), value);

	    });
	});

	tags.clear();
    }

    public RadiationShieldingRegister subscribeAsSyncable() {
	NeoForge.EVENT_BUS.addListener(getDatapackSyncListener());
	return this;
    }

    private Consumer<OnDatapackSyncEvent> getDatapackSyncListener() {
	return event -> {
	    generateTagValues();
	    ServerPlayer player = event.getPlayer();
	    PacketSetClientRadiationShielding packet = new PacketSetClientRadiationShielding(radiationShieldingMap);
	    if (player == null) {
		PacketDistributor.sendToAllPlayers(packet);
	    } else {
		PacketDistributor.sendToPlayer(player, packet);
	    }
	};
    }

    public void setClientValues(HashMap<Block, RadiationShielding> mappedValues) {
	radiationShieldingMap.clear();
	radiationShieldingMap.putAll(mappedValues);
    }

    public static HashMap<Block, RadiationShielding> getValues() {
	return getInstance().radiationShieldingMap;
    }

    public static RadiationShielding getValue(Block block) {
	return getInstance().radiationShieldingMap.getOrDefault(block, RadiationShielding.NONE);
    }

    private static boolean isJson(final ResourceLocation filename) {
	return filename.getPath().contains(FILE_NAME + JSON_EXTENSION);
    }

}
