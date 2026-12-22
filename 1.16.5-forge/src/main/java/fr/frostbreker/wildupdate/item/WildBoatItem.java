package fr.frostbreker.wildupdate.item;

import fr.frostbreker.wildupdate.entity.WildBoatEntity;
import fr.frostbreker.wildupdate.entity.WildChestBoatEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EntityPredicates;
import net.minecraft.util.Hand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Predicate;

public class WildBoatItem extends WildSimpleItem {
    private static final Predicate<Entity> ENTITY_PREDICATE = EntityPredicates.NO_SPECTATORS.and(Entity::isPickable);
    private final String woodType;
    private final boolean hasChest;

    public WildBoatItem(boolean hasChest, String woodType, Properties properties, String featureId) {
        super(properties, featureId);
        this.hasChest = hasChest;
        this.woodType = woodType;
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        RayTraceResult hitResult = getPlayerPOVHitResult(level, player, RayTraceContext.FluidMode.ANY);
        if (hitResult.getType() == RayTraceResult.Type.MISS) {
            return ActionResult.pass(stack);
        }
        Vector3d viewVec = player.getViewVector(1.0F);
        List<Entity> entities = level.getEntities(player, player.getBoundingBox().expandTowards(viewVec.scale(5.0D)).inflate(1.0D), ENTITY_PREDICATE);
        if (!entities.isEmpty()) {
            Vector3d eyePos = player.getEyePosition(1.0F);
            for (Entity entity : entities) {
                AxisAlignedBB aabb = entity.getBoundingBox().inflate(entity.getPickRadius());
                if (aabb.contains(eyePos)) {
                    return ActionResult.pass(stack);
                }
            }
        }
        if (hitResult.getType() == RayTraceResult.Type.BLOCK) {
            Vector3d loc = hitResult.getLocation();
            WildBoatEntity boat = this.hasChest
                    ? new WildChestBoatEntity(level, loc.x, loc.y, loc.z)
                    : new WildBoatEntity(level, loc.x, loc.y, loc.z);
            boat.setWildWoodType(this.woodType);
            boat.yRot = player.yRot;
            if (!level.noCollision(boat, boat.getBoundingBox().inflate(-0.1D))) {
                return ActionResult.fail(stack);
            }
            if (!level.isClientSide) {
                level.addFreshEntity(boat);
                if (!player.abilities.instabuild) {
                    stack.shrink(1);
                }
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            return ActionResult.sidedSuccess(stack, level.isClientSide());
        }
        return ActionResult.pass(stack);
    }
}
