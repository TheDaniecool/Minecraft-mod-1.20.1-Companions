package ru.antoxa;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class AntoxaMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, AntoxaMod.ID);

    public static final RegistryObject<MenuType<AntoxaCommandMenu>> COMMANDS =
        MENUS.register("commands", () -> IForgeMenuType.create(
            (id, inventory, data) -> new AntoxaCommandMenu(
                id, inventory, data.readVarInt()
            )
        ));

    public static final RegistryObject<MenuType<AntoxaPocketMenu>> POCKETS =
        MENUS.register("pockets", () -> IForgeMenuType.create(
            (id, inventory, data) -> new AntoxaPocketMenu(
                id, inventory, data.readVarInt()
            )
        ));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    private AntoxaMenus() {}
}
