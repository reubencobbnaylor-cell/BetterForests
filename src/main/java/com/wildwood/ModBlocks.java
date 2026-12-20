package com.wildwood;

import com.wildwood.bird.NestBlock;
import com.wildwood.block.AcornLitterBlock;
import com.wildwood.critter.MoleHillBlock;
import com.wildwood.critter.TreeHollowBlock;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.block.Blocks;
import com.wildwood.block.BranchBlock;
import com.wildwood.block.LeafLitterBlock;
import com.wildwood.block.WildPlantBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Every block the mod adds. The names here MUST match the lists in tools/gen_assets.py,
 * which generates the textures, models, blockstates and language file at build time.
 */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Wildwood.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Wildwood.MODID);
    public static final Map<String, RegistryObject<Block>> ALL = new LinkedHashMap<>();

    /** One thin branch block per wood type (names must match tools/gen_assets.py WOODS). */
    public static final Map<String, RegistryObject<Block>> BRANCHES = new LinkedHashMap<>();

    static {
        for (String wood : new String[]{"oak", "birch", "spruce", "jungle", "acacia", "dark_oak", "cherry"}) {
            String name = "branch_" + wood;
            RegistryObject<Block> b = BLOCKS.register(name, () -> new BranchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(0.6F).sound(SoundType.WOOD).noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
            ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
            BRANCHES.put(wood, b);
        }
    }

    /** One squirrel tree hollow per wood type (names must match tools/gen_assets.py HOLLOW_WOODS). */
    public static final Map<String, RegistryObject<Block>> HOLLOWS = new LinkedHashMap<>();

    static {
        String[] woods = {"oak", "birch", "spruce", "dark_oak", "jungle"};
        java.util.List<Supplier<Block>> logs = java.util.List.of(() -> Blocks.OAK_LOG, () -> Blocks.BIRCH_LOG,
                () -> Blocks.SPRUCE_LOG, () -> Blocks.DARK_OAK_LOG, () -> Blocks.JUNGLE_LOG);
        for (int i = 0; i < woods.length; i++) {
            String name = "tree_hollow_" + woods[i];
            Supplier<Block> log = logs.get(i);
            RegistryObject<Block> b = BLOCKS.register(name, () -> new TreeHollowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD), log));
            ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
            HOLLOWS.put(woods[i], b);
        }
    }

    public static final RegistryObject<Block> MOLE_HILL = BLOCKS.register("mole_hill", () -> new MoleHillBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.5F).sound(SoundType.GRAVEL).noOcclusion()));
    public static final RegistryObject<Item> MOLE_HILL_ITEM = ITEMS.register("mole_hill",
            () -> new BlockItem(MOLE_HILL.get(), new Item.Properties()));

    public static final RegistryObject<Item> ACORN = ITEMS.register("acorn", () -> new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(2).saturationMod(0.2F).fast().build())));
    public static final RegistryObject<Block> ACORNS = reg("acorns", () -> new AcornLitterBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BROWN).noCollission().noOcclusion().instabreak()
            .sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

    public static final RegistryObject<Block> NEST = BLOCKS.register("twig_nest", () -> new NestBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.4F).sound(SoundType.GRASS).noOcclusion()));
    public static final RegistryObject<Item> NEST_ITEM = ITEMS.register("twig_nest",
            () -> new BlockItem(NEST.get(), new Item.Properties()));

    private static RegistryObject<Block> reg(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        ALL.put(name, block);
        return block;
    }

    private static RegistryObject<Block> litter(String name) {
        return reg(name, () -> new LeafLitterBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BROWN).noCollission().noOcclusion().instabreak()
                .sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));
    }

    private static RegistryObject<Block> plant(String name, double height, double halfWidth, boolean dry) {
        return reg(name, () -> new WildPlantBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY),
                height, halfWidth, dry));
    }

    // ---- ground litter
    public static final RegistryObject<Block> LITTER_OAK = litter("litter_oak");
    public static final RegistryObject<Block> LITTER_BIRCH = litter("litter_birch");
    public static final RegistryObject<Block> LITTER_SPRUCE = litter("litter_spruce");
    public static final RegistryObject<Block> LITTER_DARK_OAK = litter("litter_dark_oak");
    public static final RegistryObject<Block> LITTER_JUNGLE = litter("litter_jungle");
    public static final RegistryObject<Block> LITTER_ACACIA = litter("litter_acacia");
    public static final RegistryObject<Block> LITTER_CHERRY = litter("litter_cherry");
    public static final RegistryObject<Block> LITTER_AUTUMN = litter("litter_autumn");
    public static final RegistryObject<Block> TWIGS = litter("twigs");
    public static final RegistryObject<Block> PINECONES = litter("pinecones");

    // ---- plants (name, height in 1/16 blocks, half width, grows on sand too)
    public static final RegistryObject<Block> CLOVER = plant("clover", 5, 6, false);
    public static final RegistryObject<Block> BLUEBELL = plant("bluebell", 12, 5, false);
    public static final RegistryObject<Block> FOXGLOVE = plant("foxglove", 15, 4, false);
    public static final RegistryObject<Block> BUTTERCUP = plant("buttercup", 10, 5, false);
    public static final RegistryObject<Block> HEATHER = plant("heather", 8, 6, false);
    public static final RegistryObject<Block> WILD_GARLIC = plant("wild_garlic", 10, 6, false);
    public static final RegistryObject<Block> BRACKEN = plant("bracken", 14, 6, false);
    public static final RegistryObject<Block> FOREST_FERN = plant("forest_fern", 11, 6, false);
    public static final RegistryObject<Block> MEADOW_TUFT = plant("meadow_tuft", 13, 6, false);
    public static final RegistryObject<Block> DRY_TUFT = plant("dry_tuft", 11, 6, true);
    public static final RegistryObject<Block> TOADSTOOL = plant("toadstool", 7, 4, false);
    public static final RegistryObject<Block> VIOLET = plant("violet", 7, 5, false);
    public static final RegistryObject<Block> LAVENDER = plant("lavender", 14, 4, false);
    public static final RegistryObject<Block> MARSH_MARIGOLD = plant("marsh_marigold", 8, 5, false);
    public static final RegistryObject<Block> REED_GRASS = plant("reed_grass", 15, 5, false);
    public static final RegistryObject<Block> MOSS_SPROUT = plant("moss_sprout", 5, 6, false);

    private ModBlocks() {}
}
