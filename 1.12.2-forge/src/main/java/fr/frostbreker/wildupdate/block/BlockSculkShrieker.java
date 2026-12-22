package fr.frostbreker.wildupdate.block;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.effect.PotionDarkness;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.OptionalInt;
import java.util.Random;
import java.util.function.BiFunction;

public class BlockSculkShrieker extends Block {
    public static final PropertyBool SHRIEKING = PropertyBool.create("shrieking");
    public static final PropertyBool CAN_SUMMON = PropertyBool.create("can_summon");
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D);

    public static BiFunction<WorldServer, BlockPos, Boolean> WARDEN_SUMMONER = (w, p) -> false;

    public BlockSculkShrieker() {
        super(Material.ROCK, MapColor.BLACK);
        this.setHardness(3.0F);
        this.setResistance(3.0F);
        this.setSoundType(ModSounds.SOUND_TYPE_SCULK_SHRIEKER);
        this.setDefaultState(this.blockState.getBaseState().withProperty(SHRIEKING, false).withProperty(CAN_SUMMON, false));
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHRIEKING, CAN_SUMMON);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
                .withProperty(SHRIEKING, (meta & 1) != 0)
                .withProperty(CAN_SUMMON, (meta & 2) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(SHRIEKING) ? 1 : 0) | (state.getValue(CAN_SUMMON) ? 2 : 0);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return 5;
    }

    @Override
    public void onEntityWalk(World worldIn, BlockPos pos, Entity entityIn) {
        if (worldIn instanceof WorldServer && entityIn instanceof EntityPlayerMP) {
            tryShriek((WorldServer) worldIn, pos, (EntityPlayerMP) entityIn);
        }
        super.onEntityWalk(worldIn, pos, entityIn);
    }

    public static void tryShriek(WorldServer world, BlockPos pos, @Nullable EntityPlayerMP player) {
        if (player == null) return;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockSculkShrieker) || state.getValue(SHRIEKING)) return;

        boolean canSummon = state.getValue(CAN_SUMMON)
                && world.getDifficulty() != EnumDifficulty.PEACEFUL
                && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_WARDEN);
        int warningLevel = 0;
        if (canSummon) {
            OptionalInt res = WardenSpawnTracker.tryWarn(world, pos, player);
            if (!res.isPresent()) return;
            warningLevel = res.getAsInt();
        }

        world.setBlockState(pos, state.withProperty(SHRIEKING, true), 3);
        world.scheduleUpdate(pos, state.getBlock(), 90);
        world.playSound(null, pos, ModSounds.SCULK_SHRIEKER_SHRIEK, SoundCategory.BLOCKS, 2.0F, 0.8F);
        WildNetwork.CHANNEL.sendToAllAround(
                new WildNetwork.PacketLevelEvent(WildNetwork.PacketLevelEvent.EVENT_SCULK_SHRIEK, pos),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ(), 64.0D)
        );

        if (canSummon && warningLevel > 0) {
            if (warningLevel >= WardenSpawnTracker.MAX_WARNING_LEVEL) {
                WARDEN_SUMMONER.apply(world, pos);
            } else {
                SoundEvent reply = warningLevel == 1 ? ModSounds.WARDEN_NEARBY_CLOSE
                        : warningLevel == 2 ? ModSounds.WARDEN_NEARBY_CLOSER
                        : ModSounds.WARDEN_NEARBY_CLOSEST;
                world.playSound(null, pos, reply, SoundCategory.HOSTILE, 5.0F, 1.0F);
            }
            applyDarknessAround(world, pos, 40);
        }
    }

    public static void applyDarknessAround(WorldServer world, BlockPos center, int radius) {
        double rSq = (double) radius * radius;
        for (EntityPlayer p : world.playerEntities) {
            if (!p.capabilities.isCreativeMode && !p.isSpectator() && p.getDistanceSq(center) <= rSq) {
                PotionEffect cur = p.getActivePotionEffect(PotionDarkness.DARKNESS);
                if (cur == null || cur.getDuration() < 200) {
                    p.addPotionEffect(new PotionEffect(PotionDarkness.DARKNESS, 260, 0, false, false));
                }
            }
        }
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (state.getValue(SHRIEKING)) {
            worldIn.setBlockState(pos, state.withProperty(SHRIEKING, false), 3);
        }
    }
}
