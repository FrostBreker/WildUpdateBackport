package fr.frostbreker.wildupdate.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

import java.util.Random;

public class BlockReinforcedDeepslate extends Block {
    public BlockReinforcedDeepslate() {
        super(Material.ROCK, MapColor.STONE);
        this.setHardness(55.0F);
        this.setResistance(1200.0F);
        this.setSoundType(SoundType.STONE);
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }
}
