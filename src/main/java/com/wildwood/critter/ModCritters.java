package com.wildwood.critter;

import com.wildwood.ModBlocks;
import com.wildwood.Wildwood;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModCritters {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Wildwood.MODID);
    public static final DeferredRegister<Item> EGGS = DeferredRegister.create(ForgeRegistries.ITEMS, Wildwood.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Wildwood.MODID);

    public static final RegistryObject<EntityType<SquirrelEntity>> SQUIRREL = ENTITY_TYPES.register("squirrel",
            () -> EntityType.Builder.<SquirrelEntity>of(SquirrelEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.5F).clientTrackingRange(8).build("squirrel"));
    public static final RegistryObject<EntityType<MoleEntity>> MOLE = ENTITY_TYPES.register("mole",
            () -> EntityType.Builder.<MoleEntity>of(MoleEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.4F).clientTrackingRange(8).build("mole"));

    public static final RegistryObject<Item> SQUIRREL_EGG = EGGS.register("squirrel_spawn_egg",
            () -> new ForgeSpawnEggItem(SQUIRREL, 0x96603A, 0xE8D8C0, new Item.Properties()));
    public static final RegistryObject<Item> MOLE_EGG = EGGS.register("mole_spawn_egg",
            () -> new ForgeSpawnEggItem(MOLE, 0x3E3E48, 0xE2989E, new Item.Properties()));

    public static final RegistryObject<BlockEntityType<TreeHollowBlockEntity>> HOLLOW_BE = BLOCK_ENTITIES.register("tree_hollow",
            () -> BlockEntityType.Builder.of(TreeHollowBlockEntity::new,
                    ModBlocks.HOLLOWS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    private ModCritters() {}
}
