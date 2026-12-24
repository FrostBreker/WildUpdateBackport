package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.world.WorldServer;
import fr.frostbreker.wildupdate.init.ModCreativeTabs;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.item.EnumAction;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.List;
import javax.annotation.Nullable;

public class ItemGoatHorn extends Item {
    public static final String TAG_INSTRUMENT = "instrument";

    public ItemGoatHorn() {
        this.setMaxStackSize(1);
        this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
        this.addPropertyOverride(new ResourceLocation("tooting"), (stack, world, entity) ->
                entity != null && entity.isHandActive() && entity.getActiveItemStack() == stack ? 1.0F : 0.0F);
    }

    public static ItemStack create(GoatHornInstrument instrument) {
        ItemStack stack = new ItemStack(ModItems.GOAT_HORN);
        setInstrument(stack, instrument);
        return stack;
    }

    public static void setInstrument(ItemStack stack, GoatHornInstrument instrument) {
        stack.setTagInfo(TAG_INSTRUMENT, new NBTTagString(instrument.getId().toString()));
    }

    public static GoatHornInstrument getInstrument(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey(TAG_INSTRUMENT, 8)) {
            return GoatHornInstrument.byId(tag.getString(TAG_INSTRUMENT));
        }
        return GoatHornInstrument.PONDER;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World level, List<String> tooltip, ITooltipFlag flag) {
        GoatHornInstrument instrument = getInstrument(stack);
        tooltip.add(TextFormatting.GRAY + I18n.format(instrument.getTranslationKey()));
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (this.isInCreativeTab(tab)) {
            for (GoatHornInstrument instrument : GoatHornInstrument.values()) {
                items.add(create(instrument));
            }
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World level, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        GoatHornInstrument instrument = getInstrument(stack);
        player.setActiveHand(hand);
        float volume = GoatHornInstrument.RANGE / 16.0F;
        level.playSound(player, player.posX, player.posY, player.posZ, instrument.getSound(), SoundCategory.RECORDS, volume, 1.0F);
        if (level instanceof WorldServer) {
            Vibrations.post((WorldServer) level, WildGameEvents.INSTRUMENT_PLAY, new BlockPos(player), player, null);
        }
        player.getCooldownTracker().setCooldown(this, GoatHornInstrument.USE_DURATION);
        player.addStat(StatList.getObjectUseStats(this));
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return GoatHornInstrument.USE_DURATION;
    }

    /** The tooting model places the horn by itself in first person. */
    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.NONE;
    }
}
