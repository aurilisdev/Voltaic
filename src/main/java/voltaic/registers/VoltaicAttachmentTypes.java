package voltaic.registers;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import voltaic.Voltaic;
import voltaic.api.radiation.RadiationManager;
import voltaic.api.radiation.SimpleRadiationSource;
import voltaic.api.radiation.util.IRadiationManager;
import voltaic.common.settings.VoltaicConfig;
import voltaic.prefab.utilities.CodecUtils;

public class VoltaicAttachmentTypes {
    private static final String POSITION = "pos";
    private static final String RADIATION = "radiation";
    private static final String AMOUNT = "amount";
    private static final String ENTRIES = "entries";

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister
	    .create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Voltaic.ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HashMap<BlockPos, SimpleRadiationSource>>> PERMANENT_RADIATION_SOURCES = ATTACHMENT_TYPES
	    .register("permanentradiationsources",
		    () -> mapAttachment(BlockPos.CODEC, SimpleRadiationSource.CODEC, RADIATION));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HashMap<BlockPos, IRadiationManager.TemporaryRadiationSource>>> TEMPORARY_RADIATION_SOURCES = ATTACHMENT_TYPES
	    .register("temporaryradiationsources",
		    () -> mapAttachment(BlockPos.CODEC, IRadiationManager.TemporaryRadiationSource.CODEC, RADIATION));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HashMap<BlockPos, IRadiationManager.FadingRadiationSource>>> FADING_RADIATION_SOURCES = ATTACHMENT_TYPES
	    .register("fadingradiationsources",
		    () -> mapAttachment(BlockPos.CODEC, IRadiationManager.FadingRadiationSource.CODEC, RADIATION));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HashMap<AABB, Double>>> LOCALIZED_DISSIPATIONS = ATTACHMENT_TYPES
	    .register("localizeddissipations", () -> mapAttachment(CodecUtils.AABB_CODEC, Codec.DOUBLE, AMOUNT));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Double>> DEFAULT_DISSIPATION = ATTACHMENT_TYPES
	    .register("defaultdissipation",
		    () -> AttachmentType.builder(() -> VoltaicConfig.INSTANCE.BACKGROUND_RADIATION_DISSIPATION.get())
			    .serialize(codecSerializer(Codec.DOUBLE)).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<RadiationManager>> RADIATION_MANAGER = ATTACHMENT_TYPES
	    .register("radiationmanager", () -> AttachmentType.builder(RadiationManager::new).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Double>> RECIEVED_RADIATIONAMOUNT = ATTACHMENT_TYPES
	    .register("recievedradiationamount", () -> AttachmentType.builder(() -> Double.valueOf(0.0))
		    .serialize(codecSerializer(Codec.DOUBLE)).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Double>> RECIEVED_RADIATIONSTRENGTH = ATTACHMENT_TYPES
	    .register("recievedradiationstrength", () -> AttachmentType.builder(() -> Double.valueOf(0.0))
		    .serialize(codecSerializer(Codec.DOUBLE)).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Double>> OLD_RECIEVED_RADIATIONAMOUNT = ATTACHMENT_TYPES
	    .register("oldrecievedradiationamount", () -> AttachmentType.builder(() -> Double.valueOf(0.0))
		    .serialize(codecSerializer(Codec.DOUBLE)).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Double>> OLD_RECIEVED_RADIATIONSTRENGTH = ATTACHMENT_TYPES
	    .register("oldrecievedradiationstrength", () -> AttachmentType.builder(() -> Double.valueOf(0.0))
		    .serialize(codecSerializer(Codec.DOUBLE)).build());

    private static <K, V> HashMap<K, V> newHashMap() {
	return new HashMap<>();
    }

    private static <K, V> AttachmentType<HashMap<K, V>> mapAttachment(Codec<K> keyCodec, Codec<V> valueCodec,
	    String valueName) {
	return AttachmentType.<HashMap<K, V>>builder(VoltaicAttachmentTypes::newHashMap)
		.serialize(new MapAttachmentSerializer<>(keyCodec, valueCodec, valueName)).build();
    }

    // 1.21.8: AttachmentType.serialize(Codec) is gone; serialize now takes an
    // IAttachmentSerializer or a
    // MapCodec. This adapter stores a single codeced value under a fixed key
    // through the ValueIO API.
    private static <T> IAttachmentSerializer<T> codecSerializer(Codec<T> codec) {
	return new IAttachmentSerializer<>() {
	    @Override
	    public T read(IAttachmentHolder holder, ValueInput input) {
		return input.read("value", codec)
			.orElseThrow(() -> new IllegalStateException("Missing attachment value"));
	    }

	    @Override
	    public boolean write(T attachment, ValueOutput output) {
		output.store("value", codec, attachment);
		return true;
	    }
	};
    }

    private static final class MapAttachmentSerializer<K, V> implements IAttachmentSerializer<HashMap<K, V>> {
	private final Codec<K> keyCodec;
	private final Codec<V> valueCodec;
	private final String valueName;

	private MapAttachmentSerializer(Codec<K> keyCodec, Codec<V> valueCodec, String valueName) {
	    this.keyCodec = keyCodec;
	    this.valueCodec = valueCodec;
	    this.valueName = valueName;
	}

	@Override
	public HashMap<K, V> read(IAttachmentHolder holder, ValueInput input) {
	    HashMap<K, V> data = newHashMap();
	    for (ValueInput entry : input.childrenListOrEmpty(ENTRIES)) {
		K key = entry.read(POSITION, keyCodec)
			.orElseThrow(() -> new IllegalStateException("Missing attachment field: " + POSITION));
		V value = entry.read(valueName, valueCodec)
			.orElseThrow(() -> new IllegalStateException("Missing attachment field: " + valueName));
		data.put(key, value);
	    }
	    return data;
	}

	@Override
	public boolean write(@SuppressWarnings("null") HashMap<K, V> attachment, ValueOutput output) {
	    ValueOutput.ValueOutputList list = output.childrenList(ENTRIES);
	    for (Map.Entry<K, V> entry : attachment.entrySet()) {
		ValueOutput child = list.addChild();
		child.store(POSITION, keyCodec, entry.getKey());
		child.store(valueName, valueCodec, entry.getValue());
	    }
	    return true;
	}
    }
}
