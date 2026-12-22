package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.enchantment.SwiftSneakEnchantment;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModEnchantments {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, WildUpdateMod.MOD_ID);

    public static final RegistryObject<Enchantment> SWIFT_SNEAK =
            ENCHANTMENTS.register("swift_sneak", () ->
                    new SwiftSneakEnchantment(Enchantment.Rarity.VERY_RARE, EquipmentSlotType.LEGS));

    private ModEnchantments() {
    }
}
