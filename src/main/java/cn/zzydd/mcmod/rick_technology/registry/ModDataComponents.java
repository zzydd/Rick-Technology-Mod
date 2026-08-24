package cn.zzydd.mcmod.rick_technology.registry;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RickPortalTechnology.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY = integer("energy");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PORTAL_FLUID = integer("portal_fluid");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TARGET_X = integer("target_x");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TARGET_Y = integer("target_y");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TARGET_Z = integer("target_z");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TERMINAL_HORIZONTAL =
            integer("terminal_horizontal");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SOURCE_PORTAL_DISTANCE =
            integer("source_portal_distance");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GENERATOR_FUEL_ENERGY =
            integer("generator_fuel_energy");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GENERATOR_ENERGY =
            integer("generator_energy");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TARGET_DIMENSION =
            COMPONENTS.registerComponentType("target_dimension", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    private static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> integer(String name) {
        return COMPONENTS.registerComponentType(name, builder -> builder
                .persistent(Codec.INT)
                .networkSynchronized(ByteBufCodecs.VAR_INT));
    }

    private ModDataComponents() {
    }
}
