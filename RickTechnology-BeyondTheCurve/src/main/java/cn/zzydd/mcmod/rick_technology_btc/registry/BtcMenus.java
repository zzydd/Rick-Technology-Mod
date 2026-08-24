package cn.zzydd.mcmod.rick_technology_btc.registry;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.menu.ExternalPlayerInventoryMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class BtcMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(
            Registries.MENU, RickTechnologyBeyondTheCurve.MOD_ID);
    public static final RegistryObject<MenuType<ExternalPlayerInventoryMenu>> EXTERNAL_PLAYER_INVENTORY =
            MENUS.register("external_player_inventory", () -> IForgeMenuType.create(
                    ExternalPlayerInventoryMenu::new));
    private BtcMenus() { }
}
