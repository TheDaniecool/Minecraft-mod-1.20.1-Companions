package ru.antoxa;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(AntoxaMod.ID)
public class AntoxaMod {

    public static final String ID = "antoxa";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(
            ForgeRegistries.ENTITY_TYPES, ID
        );

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(
            ForgeRegistries.ITEMS, ID
        );

    public static final RegistryObject<EntityType<AntoxaEntity>>
        ANTOXA = ENTITIES.register("antoxa", () ->
            EntityType.Builder.<AntoxaEntity>of(
                AntoxaEntity::new,
                MobCategory.CREATURE
            )
            .sized(0.72F, 2.5F)
            .clientTrackingRange(10)
            .build("antoxa:antoxa")
        );

    public static final RegistryObject<Item> EGG =
        ITEMS.register("antoxa_spawn_egg", () ->
            new ForgeSpawnEggItem(
                ANTOXA,
                0x771D36,
                0xE4BD78,
                new Item.Properties()
            )
        );

    public AntoxaMod() {
        IEventBus bus =
            FMLJavaModLoadingContext.get().getModEventBus();

        ENTITIES.register(bus);
        ITEMS.register(bus);
        AntoxaMenus.register(bus);

        bus.addListener(this::attributes);
        bus.addListener(this::creativeTab);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(
            ANTOXA.get(),
            AntoxaEntity.attributes().build()
        );
    }

    private void creativeTab(
        BuildCreativeModeTabContentsEvent event
    ) {
        if (event.getTabKey().equals(
            CreativeModeTabs.SPAWN_EGGS
        )) {
            event.accept(EGG.get());
        }
    }
}
