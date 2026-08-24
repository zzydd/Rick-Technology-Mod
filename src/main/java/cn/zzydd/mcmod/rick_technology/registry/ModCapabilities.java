package cn.zzydd.mcmod.rick_technology.registry;

import cn.zzydd.mcmod.rick_technology.energy.PortalGunEnergyStorage;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ModCapabilities {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new PortalGunEnergyStorage(stack, (PortalGunItem) stack.getItem()),
                ModItems.PROTOTYPE_PORTAL_GUN, ModItems.RICK_PORTAL_GUN, ModItems.EVIL_MORTY_PORTAL_GUN);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.SUB_AETHER_EMITTER.get(),
                (emitter, side) -> emitter);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.AETHER_CRYSTAL_GENERATOR.get(),
                (generator, side) -> generator);
    }

    private ModCapabilities() {
    }
}
