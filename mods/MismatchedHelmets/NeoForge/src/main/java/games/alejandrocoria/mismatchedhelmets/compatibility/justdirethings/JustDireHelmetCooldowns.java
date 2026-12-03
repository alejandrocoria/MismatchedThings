package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

record JustDireHelmetCooldowns(DataComponentType<List<Object>> type, MethodHandle name, MethodHandle ticks,
                               MethodHandle active, MethodHandle create) {
    @SuppressWarnings("unchecked")
    static JustDireHelmetCooldowns bind() throws ReflectiveOperationException {
        var record = Class.forName("com.direwolf20.justdirethings.common.items.interfaces.ToolRecords$AbilityCooldown");
        var type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(Identifier.fromNamespaceAndPath("justdirethings", "ability_cooldowns"))
                .orElseThrow().value();
        var sample = JsonParser.parseString("[{\"ability_name\":\"stupefy\",\"cooldown_ticks\":100,\"is_active\":true}]");
        if (type.codec() == null || !(type.codec().parse(JsonOps.INSTANCE, sample).getOrThrow() instanceof List<?> list)
                || list.size() != 1 || !record.isInstance(list.getFirst())) {
            throw new IllegalStateException("Unsupported native Just Dire Things cooldown component");
        }
        var lookup = MethodHandles.publicLookup();
        return new JustDireHelmetCooldowns((DataComponentType<List<Object>>) type,
                lookup.findVirtual(record, "abilityName", MethodType.methodType(String.class))
                        .asType(MethodType.methodType(String.class, Object.class)),
                lookup.findVirtual(record, "cooldownTicks", MethodType.methodType(int.class))
                        .asType(MethodType.methodType(int.class, Object.class)),
                lookup.findVirtual(record, "isactive", MethodType.methodType(boolean.class))
                        .asType(MethodType.methodType(boolean.class, Object.class)),
                lookup.findConstructor(record, MethodType.methodType(void.class, String.class, int.class, boolean.class))
                        .asType(MethodType.methodType(Object.class, String.class, int.class, boolean.class)));
    }

    @Nullable Clock read(List<Object> records, String ability) {
        Clock result = null;
        try {
            for (int i = 0; i < records.size(); i++) {
                var entry = records.get(i);
                if (!ability.equals((String) name.invokeExact(entry))) {
                    continue;
                }
                int remaining = (int) ticks.invokeExact(entry);
                if (result != null || remaining <= 0) {
                    throw new IllegalArgumentException("Invalid or duplicate " + ability + " cooldown");
                }
                result = new Clock(i, remaining, (boolean) active.invokeExact(entry));
            }
            return result;
        } catch (IllegalArgumentException invalid) {
            throw invalid;
        } catch (Throwable failure) {
            throw invalidClock("read", failure);
        }
    }

    Object entry(String ability, int remaining, boolean running) {
        try {
            return create.invokeExact(ability, remaining, running);
        } catch (Throwable failure) {
            throw invalidClock("create", failure);
        }
    }

    JustDireHelmetCooldownHud.Entry display(Clock clock, String ability, int duration) {
        return new JustDireHelmetCooldownHud.Entry(type, clock.index, entry(ability, Math.min(clock.ticks, duration), clock.active));
    }

    private static IllegalArgumentException invalidClock(String action, Throwable failure) {
        if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
            throw fatal;
        }
        return new IllegalArgumentException("Could not " + action + " native Just Dire Things cooldown", failure);
    }

    record Clock(int index, int ticks, boolean active) {
    }
}
