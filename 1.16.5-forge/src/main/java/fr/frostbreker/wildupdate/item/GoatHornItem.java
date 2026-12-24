package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.world.server.ServerWorld;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.UseAction;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.stats.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import java.util.List;
import javax.annotation.Nullable;

public class GoatHornItem extends Item {
    public static final String TAG_INSTRUMENT = "instrument";
    private final String featureId;

    public GoatHornItem(Properties properties, String featureId) {
        super(properties);
        this.featureId = featureId;
    }

    public static ItemStack create(GoatHornInstrument instrument) {
        ItemStack stack = new ItemStack(ModItems.GOAT_HORN.get());
        setInstrument(stack, instrument);
        return stack;
    }

    public static void setInstrument(ItemStack stack, GoatHornInstrument instrument) {
        CompoundNBT tag = stack.getOrCreateTag();
        tag.putString(TAG_INSTRUMENT, instrument.getId().toString());
    }

    public static GoatHornInstrument getInstrument(ItemStack stack) {
        CompoundNBT tag = stack.getTag();
        if (tag != null && tag.contains(TAG_INSTRUMENT, 8)) {
            return GoatHornInstrument.byId(tag.getString(TAG_INSTRUMENT));
        }
        return GoatHornInstrument.PONDER;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        GoatHornInstrument instrument = getInstrument(stack);
        tooltip.add(new TranslationTextComponent(instrument.getTranslationKey()).withStyle(TextFormatting.GRAY));
    }

    @Override
    public void fillItemCategory(ItemGroup tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab) && CreativeVisibilityHelper.isAvailable(featureId, null)) {
            for (GoatHornInstrument instrument : GoatHornInstrument.values()) {
                items.add(create(instrument));
            }
        }
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        GoatHornInstrument instrument = getInstrument(stack);
        player.startUsingItem(hand);
        float volume = GoatHornInstrument.RANGE / 16.0F;
        level.playSound(player, player, instrument.getSound(), SoundCategory.RECORDS, volume, 1.0F);
        if (level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) level, WildGameEvents.INSTRUMENT_PLAY, player.blockPosition(), player, null);
        }
        player.getCooldowns().addCooldown(this, GoatHornInstrument.USE_DURATION);
        player.awardStat(Stats.ITEM_USED.get(this));
        return ActionResult.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return GoatHornInstrument.USE_DURATION;
    }

    /** The tooting model places the horn by itself in first person; a mixin raises the arm. */
    @Override
    public UseAction getUseAnimation(ItemStack stack) {
        return UseAction.NONE;
    }
}
