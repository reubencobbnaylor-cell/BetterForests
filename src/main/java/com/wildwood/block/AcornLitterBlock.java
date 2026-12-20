package com.wildwood.block;

import com.wildwood.ModBlocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.Collections;
import java.util.List;

/** Acorns lying on the forest floor. Squirrels collect them; players get acorn items. */
public class AcornLitterBlock extends LeafLitterBlock {
    public AcornLitterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return Collections.singletonList(new ItemStack(ModBlocks.ACORN.get(), 2));
    }
}
