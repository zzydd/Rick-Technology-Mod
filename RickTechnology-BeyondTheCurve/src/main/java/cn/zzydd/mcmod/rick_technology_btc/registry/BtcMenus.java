package cn.zzydd.mcmod.rick_technology_btc.registry;

import cn.zzydd.mcmod.rick_technology_btc.RickTechnologyBeyondTheCurve;
import cn.zzydd.mcmod.rick_technology_btc.menu.ExternalPlayerInventoryMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BtcMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(
            Registries.MENU, RickTechnologyBeyondTheCurve.MOD_ID);
    public static final DeferredHolder<MenuType<?>, MenuType<ExternalPlayerInventoryMenu>> EXTERNAL_PLAYER_INVENTORY =
            MENUS.register("external_player_inventory", () -> IMenuTypeExtension.create(
                    ExternalPlayerInventoryMenu::new));
    private BtcMenus() { }
}
