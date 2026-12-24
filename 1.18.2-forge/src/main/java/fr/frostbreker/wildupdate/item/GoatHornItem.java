package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import fr.frostbreker.wildupdate.init.ModGameEvents;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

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
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_INSTRUMENT, instrument.getId().toString());
    }

    public static GoatHornInstrument getInstrument(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_INSTRUMENT, 8)) {
            return GoatHornInstrument.byId(tag.getString(TAG_INSTRUMENT));
        }
        return GoatHornInstrument.PONDER;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        GoatHornInstrument instrument = getInstrument(stack);
        tooltip.add(new TranslatableComponent(instrument.getTranslationKey()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab) && CreativeVisibilityHelper.isAvailable(featureId, null)) {
            for (GoatHornInstrument instrument : GoatHornInstrument.values()) {
                items.add(create(instrument));
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        GoatHornInstrument instrument = getInstrument(stack);
        player.startUsingItem(hand);
        float volume = GoatHornInstrument.RANGE / 16.0F;
        level.playSound(player, player, instrument.getSound(), SoundSource.RECORDS, volume, 1.0F);
        level.gameEvent(player, ModGameEvents.INSTRUMENT_PLAY, player.blockPosition());
        player.getCooldowns().addCooldown(this, GoatHornInstrument.USE_DURATION);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return GoatHornInstrument.USE_DURATION;
    }

    /** The tooting model places the horn by itself in first person, like the spyglass; a mixin raises the arm. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPYGLASS;
    }
}
