package fr.frostbreker.wildupdate.event;

import fr.frostbreker.wildupdate.entity.GoatHorns;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** The goats of Caves and Cliffs Backport have two horns, and lose one when they ram a hard block. */
public class WildGoatEvents {
    private static final String RAM_GOAL = "fr.frostbreker.cavesandcliffs.entity.ai.RamGoal";

    private static Field ramTarget;
    private static Method finishRam;
    private static boolean unknownGoal;

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && GoatHorns.isGoat(event.getEntity())) {
            GoatHorns.onJoin((EntityAgeable) event.getEntity(), event.getWorld().rand);
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (GoatHorns.isGoat(event.getTarget())) {
            GoatHorns.sendTo((EntityPlayerMP) event.getEntityPlayer(), (EntityAgeable) event.getTarget());
        }
    }

    /** Runs before the goals of the goat do. */
    @SubscribeEvent
    public void onUpdate(LivingUpdateEvent event) {
        World world = event.getEntityLiving().world;
        if (world.isRemote || unknownGoal || !GoatHorns.isGoat(event.getEntityLiving())) {
            return;
        }
        EntityAgeable goat = (EntityAgeable) event.getEntityLiving();
        try {
            EntityAIBase ram = getCharge(goat);
            if (ram != null && hitsHardBlock(goat)) {
                snapHorn(goat);
                finishRam.invoke(ram);
            }
        } catch (ReflectiveOperationException e) {
            unknownGoal = true;
        }
    }

    /** The goal of a goat that charges right now. */
    private static EntityAIBase getCharge(EntityAgeable goat) throws ReflectiveOperationException {
        for (EntityAITasks.EntityAITaskEntry entry : goat.tasks.taskEntries) {
            if (entry.using && RAM_GOAL.equals(entry.action.getClass().getName())) {
                if (ramTarget == null) {
                    ramTarget = entry.action.getClass().getDeclaredField("ramTarget");
                    ramTarget.setAccessible(true);
                    finishRam = entry.action.getClass().getDeclaredMethod("finishRam");
                    finishRam.setAccessible(true);
                }
                return ramTarget.get(entry.action) == null ? null : entry.action;
            }
        }
        return null;
    }

    private static boolean hitsHardBlock(EntityAgeable goat) {
        if (!goat.world.getEntitiesWithinAABB(EntityLivingBase.class, goat.getEntityBoundingBox(), e -> !GoatHorns.isGoat(e)).isEmpty()) {
            return false;
        }
        Vec3d heading = new Vec3d(goat.motionX, 0.0D, goat.motionZ).normalize();
        BlockPos front = new BlockPos(goat.getPositionVector().add(heading));
        return snapsHorns(goat.world.getBlockState(front)) || snapsHorns(goat.world.getBlockState(front.up()));
    }

    private static boolean snapsHorns(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.STONE) {
            return state.getValue(BlockStone.VARIANT) == BlockStone.EnumType.STONE;
        }
        return block instanceof BlockLog || block == ModBlocks.MANGROVE_LOG || block == Blocks.PACKED_ICE || block == Blocks.IRON_ORE
                || block == Blocks.COAL_ORE || block == Blocks.EMERALD_ORE
                || new ResourceLocation("cavesandcliffs", "copper_ore").equals(block.getRegistryName());
    }

    private static void snapHorn(EntityAgeable goat) {
        SoundEvent impact = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("cavesandcliffs",
                GoatHorns.isScreaming(goat) ? "entity.goat.screaming.ram_impact" : "entity.goat.ram_impact"));
        if (impact != null) {
            goat.world.playSound(null, goat.posX, goat.posY, goat.posZ, impact, SoundCategory.HOSTILE, 1.0F, 1.0F);
        }
        if (GoatHorns.drop(goat)) {
            goat.world.playSound(null, goat.posX, goat.posY, goat.posZ, ModSounds.GOAT_HORN_BREAK, SoundCategory.HOSTILE, 1.0F, 1.0F);
        }
    }
}
