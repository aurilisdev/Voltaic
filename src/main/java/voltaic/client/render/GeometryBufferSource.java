package voltaic.client.render;

import org.jspecify.annotations.NonNull;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Replaces the removed {@code MultiBufferSource}: a source of {@link VertexConsumer}s
 * that records vertices per {@link RenderType} instead of drawing them right away.
 * <p>
 * MC 26.2 deleted vanilla's {@code MultiBufferSource}, {@code BufferSource} and the
 * {@code Minecraft#renderBuffers} access: rendering is staged through submit nodes
 * now, so no consumer for an arbitrary render type can be requested on demand any
 * more. Voltaic therefore owns this minimal contract instead - {@link
 * AbstractTileRenderer} hands a recording implementation to its extract-time render
 * hook and replays everything emitted through it from the render state's submit
 * nodes, exactly like the old per-frame buffers did but without the global batch
 * state.
 * <p>
 * Implementations must not be retained beyond the frame that produced them. Code
 * drawing outside the tile pipeline (level stage handlers, entity renderers) should
 * adapt a recorder of its own or submit through {@code
 * SubmitNodeCollector#submitCustomGeometry} directly.
 */
public interface GeometryBufferSource {

	@NonNull
	VertexConsumer getBuffer(RenderType type);
}