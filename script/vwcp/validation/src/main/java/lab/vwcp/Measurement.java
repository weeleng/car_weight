package lab.vwcp;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;

final class Measurement {
    enum Mode { SINGLE_120, SINGLE_240, DUAL_240, ARM_600, ARM_660 }
    enum Quality { VALID, NEGATIVE, MISSING, INVALID, RANGE, OVERFLOW }
    record Net(Long grams, Quality quality) {
        BigDecimal kilograms() { return grams == null ? null : BigDecimal.valueOf(grams, 3); }
    }
    record Reading(Integer grams, Quality quality, String adcReference) {}

    enum Channel { CH1_TOOTH_LEFT, CH2_TOOTH_RIGHT, CH3_ARM_LEFT, CH4_ARM_RIGHT }

    record Item(int slot, Channel channel, Reading risingGross, Reading fallingTare) {
        Net net() { return Measurement.net(risingGross, fallingTare); }
    }

    record Work(Ledger.Identity parent, Mode mode, long utcMillis, int timeQuality, int calibration,
                List<Item> items, List<Observation> rfid) {
        Work {
            items = List.copyOf(items);
            rfid = List.copyOf(rfid);
            Wire.require(utcMillis >= -1 && timeQuality >= 0 && timeQuality <= 255 && calibration > 0
                    && items.size() == (mode == Mode.DUAL_240 ? 2 : 1), "WORK");
            var slots = new HashSet<Integer>();
            for (var item : items) {
                boolean arm = mode == Mode.ARM_600 || mode == Mode.ARM_660;
                Wire.require(arm == (item.channel == Channel.CH3_ARM_LEFT || item.channel == Channel.CH4_ARM_RIGHT)
                        && slots.add(item.slot), "WORK_CHANNEL");
                Measurement.item(parent, mode, item.slot);
            }
        }
    }

    static Net net(Reading gross, Reading tare) {
        if (gross.grams == null || tare.grams == null) return new Net(null, Quality.MISSING);
        if (gross.quality != Quality.VALID) return new Net(null, gross.quality);
        if (tare.quality != Quality.VALID) return new Net(null, tare.quality);
        long difference = (long) gross.grams - tare.grams;
        if (difference > Integer.MAX_VALUE || difference < Integer.MIN_VALUE) return new Net(difference, Quality.OVERFLOW);
        return new Net(difference, difference < 0 ? Quality.NEGATIVE : Quality.VALID);
    }

    static String item(Ledger.Identity parent, Mode mode, int slot) {
        Wire.require(slot == 1 || (mode == Mode.DUAL_240 && slot == 2), "SLOT");
        return parent.key() + "/" + slot;
    }

    record Observation(int reader, long window, boolean cleared, boolean timedOut, List<String> rawUids) {
        Observation {
            rawUids = List.copyOf(rawUids);
            for (String uid : rawUids) Wire.require(uid.matches("[0-9a-fA-F]{16}"), "UID_WIDTH");
        }
    }
    record Review(List<Observation> evidence, boolean reviewRequired) {}

    static Review review(long window, List<Observation> observations) {
        HashSet<String> seen = new HashSet<>();
        boolean review = observations.isEmpty();
        for (Observation observation : observations) {
            var unique = new HashSet<String>();
            observation.rawUids.forEach(uid -> unique.add(uid.toLowerCase(java.util.Locale.ROOT)));
            review |= observation.window != window || !observation.cleared || observation.timedOut
                    || unique.size() != 1 || !java.util.Collections.disjoint(seen, unique);
            seen.addAll(unique);
        }
        return new Review(List.copyOf(observations), review);
    }
}
