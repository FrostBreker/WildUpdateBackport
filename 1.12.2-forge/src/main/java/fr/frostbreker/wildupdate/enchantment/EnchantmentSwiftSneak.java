package fr.frostbreker.wildupdate.enchantment;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID)
public class EnchantmentSwiftSneak extends Enchantment {
    public static final EnchantmentSwiftSneak SWIFT_SNEAK = new EnchantmentSwiftSneak();

    public EnchantmentSwiftSneak() {
        super(Rarity.VERY_RARE, EnumEnchantmentType.ARMOR_LEGS, new EntityEquipmentSlot[]{EntityEquipmentSlot.LEGS});
        this.setRegistryName(WildUpdateMod.id("swift_sneak"));
        this.setName("wildupdate.swift_sneak");
    }

    @Override
    public int getMinEnchantability(int level) {
        return level * 25;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return this.getMinEnchantability(level) + 50;
    }

    @Override
    public boolean isTreasureEnchantment() {
        return true;
    }

    @Override
    public boolean isAllowedOnBooks() {
        return true;
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }

    @SubscribeEvent
    public static void onRegisterEnchantments(RegistryEvent.Register<Enchantment> event) {
        event.getRegistry().register(SWIFT_SNEAK);
    }
}
