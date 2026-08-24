package cn.zzydd.mcmod.rick_technology.registry;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunItem;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.item.PortalFluidItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(RickPortalTechnology.MOD_ID);

    public static final DeferredItem<Item> AETHER = ITEMS.registerItem(
            "aether", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<Item> SUB_AETHER = ITEMS.registerItem(
            "sub_aether", Item::new, new Item.Properties().rarity(Rarity.RARE)
    );

    public static final DeferredItem<Item> SUPER_AETHER = ITEMS.registerItem(
            "super_aether", Item::new, new Item.Properties().rarity(Rarity.EPIC)
    );
    public static final DeferredItem<Item> RAW_AETHER = ITEMS.registerSimpleItem(
            "raw_aether", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RAW_SUB_AETHER = ITEMS.registerSimpleItem(
            "raw_sub_aether", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> RAW_SUPER_AETHER = ITEMS.registerSimpleItem(
            "raw_super_aether", new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<Item> AETHER_CRYSTAL = ITEMS.registerSimpleItem(
            "aether_crystal", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SUB_AETHER_CRYSTAL = ITEMS.registerSimpleItem(
            "sub_aether_crystal", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> SUPER_AETHER_CRYSTAL = ITEMS.registerSimpleItem(
            "super_aether_crystal", new Item.Properties().rarity(Rarity.EPIC));

    public static final DeferredItem<BlockItem> AETHER_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.AETHER_ORE);
    public static final DeferredItem<BlockItem> SUB_AETHER_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.SUB_AETHER_ORE);
    public static final DeferredItem<BlockItem> SUPER_AETHER_ORE = ITEMS.registerSimpleBlockItem(
            ModBlocks.SUPER_AETHER_ORE, new Item.Properties().rarity(Rarity.EPIC));

    public static final DeferredItem<Item> ENERGY_CONVERTER = ITEMS.registerItem(
            "energy_converter", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<Item> QUANTUM_LOCATOR_CHIP = ITEMS.registerItem(
            "quantum_locator_chip", Item::new, new Item.Properties().rarity(Rarity.RARE)
    );

    public static final DeferredItem<Item> SPACE_STABILIZER = ITEMS.registerItem(
            "space_stabilizer", Item::new, new Item.Properties().rarity(Rarity.RARE)
    );

    public static final DeferredItem<Item> PORTAL_CORE = ITEMS.registerItem(
            "portal_core", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)
    );

    //【内部进度图标】仅供进度界面显示，不加入创造页签且不提供获取配方。
    public static final DeferredItem<Item> BLUE_PORTAL_ICON = ITEMS.registerSimpleItem(
            "blue_portal_icon", new Item.Properties());
    public static final DeferredItem<Item> GREEN_PORTAL_ICON = ITEMS.registerSimpleItem(
            "green_portal_icon", new Item.Properties());
    public static final DeferredItem<Item> YELLOW_PORTAL_ICON = ITEMS.registerSimpleItem(
            "yellow_portal_icon", new Item.Properties());

    public static final DeferredItem<PortalFluidItem> BLUE_PORTAL_REAGENT = ITEMS.registerItem(
            "blue_portal_reagent", properties -> new PortalFluidItem(PortalGunTier.PROTOTYPE, properties),
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<PortalFluidItem> GREEN_PORTAL_REAGENT = ITEMS.registerItem(
            "green_portal_reagent", properties -> new PortalFluidItem(PortalGunTier.RICK, properties),
            new Item.Properties().stacksTo(16).rarity(Rarity.RARE)
    );

    public static final DeferredItem<PortalFluidItem> YELLOW_PORTAL_REAGENT = ITEMS.registerItem(
            "yellow_portal_reagent", properties -> new PortalFluidItem(PortalGunTier.EVIL_MORTY, properties),
            new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)
    );

    public static final DeferredItem<BlockItem> SUB_AETHER_EMITTER = ITEMS.registerSimpleBlockItem(
            ModBlocks.SUB_AETHER_EMITTER,
            new Item.Properties().rarity(Rarity.EPIC)
    );

    public static final DeferredItem<BlockItem> SUPER_AETHER_EMITTER = ITEMS.registerSimpleBlockItem(
            ModBlocks.SUPER_AETHER_EMITTER,
            new Item.Properties().rarity(Rarity.EPIC)
    );

    public static final DeferredItem<BlockItem> AETHER_CRYSTAL_GENERATOR = ITEMS.registerSimpleBlockItem(
            ModBlocks.AETHER_CRYSTAL_GENERATOR,
            new Item.Properties().rarity(Rarity.RARE)
    );

    public static final DeferredItem<PortalGunItem> PROTOTYPE_PORTAL_GUN = ITEMS.registerItem(
            "prototype_portal_gun",
            properties -> new PortalGunItem(PortalGunTier.PROTOTYPE, properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<PortalGunItem> RICK_PORTAL_GUN = ITEMS.registerItem(
            "rick_portal_gun",
            properties -> new PortalGunItem(PortalGunTier.RICK, properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<PortalGunItem> EVIL_MORTY_PORTAL_GUN = ITEMS.registerItem(
            "evil_morty_portal_gun",
            properties -> new PortalGunItem(PortalGunTier.EVIL_MORTY, properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)
    );

    private ModItems() {
    }
}
