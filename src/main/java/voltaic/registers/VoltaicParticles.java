package voltaic.registers;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import voltaic.Voltaic;
import voltaic.client.particle.fluiddrop.ParticleOptionFluidDrop;
import voltaic.client.particle.lavawithphysics.ParticleOptionLavaWithPhysics;
import voltaic.client.particle.plasmaball.ParticleOptionPlasmaBall;

public class VoltaicParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE,
	    Voltaic.ID);

    // MC 1.21.11 split ParticleType from the options payload: the registered object is a
    // ParticleType<T> carrying the codecs, while T (the options) is a plain ParticleOptions.
    // Registry IDs, codec field names and wire format are unchanged from 1.21.8.
    public static final DeferredHolder<ParticleType<?>, ParticleType<ParticleOptionPlasmaBall>> PARTICLE_PLASMA_BALL = PARTICLES
	    .register("plasmaball", () -> new ParticleType<ParticleOptionPlasmaBall>(false) {

		    @Override
		    public MapCodec<ParticleOptionPlasmaBall> codec() {
			    return ParticleOptionPlasmaBall.CODEC;
		    }

		    @Override
		    public StreamCodec<? super RegistryFriendlyByteBuf, ParticleOptionPlasmaBall> streamCodec() {
			    return ParticleOptionPlasmaBall.STREAM_CODEC;
		    }
	    });
    public static final DeferredHolder<ParticleType<?>, ParticleType<ParticleOptionLavaWithPhysics>> PARTICLE_LAVAWITHPHYSICS = PARTICLES
	    .register("lavawithphysics", () -> new ParticleType<ParticleOptionLavaWithPhysics>(false) {

		    @Override
		    public MapCodec<ParticleOptionLavaWithPhysics> codec() {
			    return ParticleOptionLavaWithPhysics.CODEC;
		    }

		    @Override
		    public StreamCodec<? super RegistryFriendlyByteBuf, ParticleOptionLavaWithPhysics> streamCodec() {
			    return ParticleOptionLavaWithPhysics.STREAM_CODEC;
		    }
	    });
    public static final DeferredHolder<ParticleType<?>, ParticleType<ParticleOptionFluidDrop>> PARTICLE_FLUIDDROP = PARTICLES
	    .register("fluiddrop", () -> new ParticleType<ParticleOptionFluidDrop>(false) {

		    @Override
		    public MapCodec<ParticleOptionFluidDrop> codec() {
			    return ParticleOptionFluidDrop.CODEC;
		    }

		    @Override
		    public StreamCodec<? super RegistryFriendlyByteBuf, ParticleOptionFluidDrop> streamCodec() {
			    return ParticleOptionFluidDrop.STREAM_CODEC;
		    }
	    });

}
