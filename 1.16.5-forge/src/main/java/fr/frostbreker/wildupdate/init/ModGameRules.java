package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.world.GameRules;

import java.lang.reflect.Method;

public final class ModGameRules {
    public static GameRules.RuleKey<GameRules.BooleanValue> RULE_DO_WARDEN_SPAWNING;

    @SuppressWarnings("unchecked")
    public static void register() {
        try {
            Method create = null;
            for (Method m : GameRules.BooleanValue.class.getDeclaredMethods()) {
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == boolean.class
                        && m.getReturnType() == GameRules.RuleType.class) {
                    create = m;
                    break;
                }
            }
            if (create != null) {
                create.setAccessible(true);
                GameRules.RuleType<GameRules.BooleanValue> type = (GameRules.RuleType<GameRules.BooleanValue>) create.invoke(null, true);
                RULE_DO_WARDEN_SPAWNING = GameRules.register("doWardenSpawning", GameRules.Category.SPAWNING, type);
            }
        } catch (Exception e) {
            WildUpdateMod.LOGGER.error("Failed to register doWardenSpawning gamerule", e);
        }
    }

    private ModGameRules() {
    }
}
