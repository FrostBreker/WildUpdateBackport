package fr.frostbreker.wildupdate.advancement;

import com.google.gson.JsonObject;
import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class ModCriteriaTriggers {
    public static WildSimpleTrigger AVOID_VIBRATION;
    public static WildSimpleTrigger KILL_MOB_NEAR_SCULK_CATALYST;
    public static WildSimpleTrigger ALLAY_DELIVER_ITEM;
    public static WildSimpleTrigger ALLAY_DELIVER_CAKE;
    public static WildSimpleTrigger LEASH_FROG_TEMPERATE;
    public static WildSimpleTrigger LEASH_FROG_WARM;
    public static WildSimpleTrigger LEASH_FROG_COLD;

    public static void register() {
        AVOID_VIBRATION = CriteriaTriggers.register(new WildSimpleTrigger(WildUpdateMod.id("avoid_vibration")));
        KILL_MOB_NEAR_SCULK_CATALYST = CriteriaTriggers.register(new WildSimpleTrigger(WildUpdateMod.id("kill_mob_near_sculk_catalyst")));
        ALLAY_DELIVER_ITEM = CriteriaTriggers.register(new WildSimpleTrigger(WildUpdateMod.id("allay_deliver_item_to_player")));
        ALLAY_DELIVER_CAKE = CriteriaTriggers.register(new WildSimpleTrigger(WildUpdateMod.id("allay_deliver_cake_to_note_block")));
        LEASH_FROG_TEMPERATE = CriteriaTriggers.register(new WildSimpleTrigger(WildUpdateMod.id("leash_frog_temperate")));
        LEASH_FROG_WARM = CriteriaTriggers.register(new WildSimpleTrigger(WildUpdateMod.id("leash_frog_warm")));
        LEASH_FROG_COLD = CriteriaTriggers.register(new WildSimpleTrigger(WildUpdateMod.id("leash_frog_cold")));
    }

    public static class WildSimpleTrigger extends SimpleCriterionTrigger<WildSimpleTrigger.Instance> {
        private final ResourceLocation id;

        public WildSimpleTrigger(ResourceLocation id) {
            this.id = id;
        }

        @Override
        public ResourceLocation getId() {
            return this.id;
        }

        @Override
        protected Instance createInstance(JsonObject json, EntityPredicate.Composite player, DeserializationContext context) {
            return new Instance(this.id, player);
        }

        public void trigger(ServerPlayer player) {
            this.trigger(player, inst -> true);
        }

        public static class Instance extends AbstractCriterionTriggerInstance {
            public Instance(ResourceLocation id, EntityPredicate.Composite player) {
                super(id, player);
            }
        }
    }

    private ModCriteriaTriggers() {
    }
}
