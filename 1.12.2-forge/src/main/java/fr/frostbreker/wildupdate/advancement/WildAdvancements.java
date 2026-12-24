package fr.frostbreker.wildupdate.advancement;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;

/** The advancements that no trigger of 1.12 can give: the code gives them itself. */
public enum WildAdvancements {
    AVOID_VIBRATION("adventure/avoid_vibration", "avoid_vibration"),
    KILL_MOB_NEAR_SCULK_CATALYST("adventure/kill_mob_near_sculk_catalyst", "kill_mob_near_sculk_catalyst"),
    ALLAY_DELIVER_ITEM("husbandry/allay_deliver_item_to_player", "allay_deliver_item_to_player"),
    ALLAY_DELIVER_CAKE("husbandry/allay_deliver_cake_to_note_block", "allay_deliver_cake_to_note_block"),
    LEASH_FROG_TEMPERATE("husbandry/leash_all_frog_variants", "temperate"),
    LEASH_FROG_WARM("husbandry/leash_all_frog_variants", "warm"),
    LEASH_FROG_COLD("husbandry/leash_all_frog_variants", "cold");

    private final String advancement;
    private final String criterion;

    WildAdvancements(String advancement, String criterion) {
        this.advancement = advancement;
        this.criterion = criterion;
    }

    public void trigger(EntityPlayerMP player) {
        Advancement found = player.getServerWorld().getAdvancementManager().getAdvancement(WildUpdateMod.id(this.advancement));
        if (found != null) {
            player.getAdvancements().grantCriterion(found, this.criterion);
        }
    }
}
