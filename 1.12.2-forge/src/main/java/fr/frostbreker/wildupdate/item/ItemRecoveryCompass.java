package fr.frostbreker.wildupdate.item;

import fr.frostbreker.wildupdate.client.ClientLastDeathData;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

public class ItemRecoveryCompass extends Item {
    public ItemRecoveryCompass() {
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
        this.addPropertyOverride(new ResourceLocation("angle"), new IItemPropertyGetter() {
            @SideOnly(Side.CLIENT)
            private double rotation;
            @SideOnly(Side.CLIENT)
            private double rota;
            @SideOnly(Side.CLIENT)
            private long lastUpdateTick;

            @SideOnly(Side.CLIENT)
            @Override
            public float apply(ItemStack stack, @Nullable World worldIn, @Nullable EntityLivingBase entityIn) {
                Entity entity = entityIn != null ? entityIn : stack.getItemFrame();
                if (entity == null) return 0.0F;
                if (worldIn == null) worldIn = entity.world;
                double d0;
                if (ClientLastDeathData.hasDeath() && worldIn.provider.getDimension() == ClientLastDeathData.getDimension()) {
                    BlockPos target = ClientLastDeathData.getPos();
                    double yaw = MathHelper.positiveModulo(entity.rotationYaw / 360.0D, 1.0D);
                    double angle = Math.atan2((double) target.getZ() + 0.5D - entity.posZ, (double) target.getX() + 0.5D - entity.posX) / (Math.PI * 2.0D);
                    d0 = 0.5D - (yaw - 0.25D - angle);
                } else {
                    d0 = Math.random();
                }
                if (entityIn != null) {
                    long tick = worldIn.getTotalWorldTime();
                    if (tick != this.lastUpdateTick) {
                        this.lastUpdateTick = tick;
                        double diff = MathHelper.positiveModulo(d0 - this.rotation + 0.5D, 1.0D) - 0.5D;
                        this.rota = (this.rota + diff * 0.1D) * 0.8D;
                        this.rotation = MathHelper.positiveModulo(this.rotation + this.rota, 1.0D);
                    }
                    d0 = this.rotation;
                }
                return MathHelper.positiveModulo((float) d0, 1.0F);
            }
        });
    }
}
