package cn.zzydd.mcmod.rick_technology.registry;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.menu.PortalGunMenu;
import cn.zzydd.mcmod.rick_technology.menu.SubAetherEmitterMenu;
import cn.zzydd.mcmod.rick_technology.menu.AetherCrystalGeneratorMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, RickPortalTechnology.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<PortalGunMenu>> PORTAL_GUN =
            MENUS.register("portal_gun", () -> IMenuTypeExtension.create(PortalGunMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<SubAetherEmitterMenu>> SUB_AETHER_EMITTER =
            MENUS.register("sub_aether_emitter", () -> IMenuTypeExtension.create(SubAetherEmitterMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<AetherCrystalGeneratorMenu>> AETHER_CRYSTAL_GENERATOR =
            MENUS.register("aether_crystal_generator", () -> IMenuTypeExtension.create(AetherCrystalGeneratorMenu::new));

    private ModMenus() {
    }
}
