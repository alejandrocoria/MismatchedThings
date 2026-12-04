package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.List;

/** Whole purchased upgrades owned by this mixed result. */
public record JustDireRefundCredits(List<String> names) {
    private static final List<String> UPGRADES = JustDireHelmetState.SUPPORTED_UPGRADES;
    public static final Codec<JustDireRefundCredits> CODEC = Codec.STRING.listOf(0, UPGRADES.size())
            .comapFlatMap(JustDireRefundCredits::decode, JustDireRefundCredits::names);

    public JustDireRefundCredits {
        if (names.size() > UPGRADES.size() || !UPGRADES.containsAll(names) || names.stream().distinct().count() != names.size()) {
            throw new IllegalArgumentException("Unknown, duplicate or oversized JDT helmet refund credits");
        }
        names = UPGRADES.stream().filter(names::contains).toList();
    }

    private static DataResult<JustDireRefundCredits> decode(List<String> names) {
        try {
            return DataResult.success(new JustDireRefundCredits(names));
        } catch (IllegalArgumentException invalid) {
            return DataResult.error(invalid::getMessage);
        }
    }
}
