package com.wildwood.bird;

import com.wildwood.ModBlocks;
import com.wildwood.Wildwood;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModBirds {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Wildwood.MODID);
    public static final DeferredRegister<Item> EGGS = DeferredRegister.create(ForgeRegistries.ITEMS, Wildwood.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Wildwood.MODID);

    public static final Map<BirdSpecies, RegistryObject<EntityType<WildBirdEntity>>> TYPES = new EnumMap<>(BirdSpecies.class);

    static {
        for (BirdSpecies s : BirdSpecies.values()) {
            EntityType.EntityFactory<WildBirdEntity> factory = (type, level) -> new WildBirdEntity(type, level, s);
            RegistryObject<EntityType<WildBirdEntity>> type = ENTITY_TYPES.register(s.id,
                    () -> EntityType.Builder.of(factory, s.hunter ? MobCategory.CREATURE : MobCategory.AMBIENT)
                            .sized(s.hitW, s.hitH).clientTrackingRange(8).build(s.id));
            TYPES.put(s, type);
            EGGS.register(s.id + "_spawn_egg",
                    () -> new ForgeSpawnEggItem(type, s.eggBg, s.eggFg, new Item.Properties()));
        }
    }

    public static final RegistryObject<BlockEntityType<NestBlockEntity>> NEST_BE = BLOCK_ENTITIES.register("twig_nest",
            () -> BlockEntityType.Builder.of(NestBlockEntity::new, ModBlocks.NEST.get()).build(null));

    private ModBirds() {}
}
