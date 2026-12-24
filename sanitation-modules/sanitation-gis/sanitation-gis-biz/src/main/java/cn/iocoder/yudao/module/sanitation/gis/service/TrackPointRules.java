package cn.iocoder.yudao.module.sanitation.gis.service;

import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackPointDO;
import java.math.BigDecimal;
import java.time.*;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class TrackPointRules {
    public static final int FRESH_SECONDS=180;
    public static final int PREFERENCE_SECONDS=30;
    public static final int WEIGHING_SECONDS=60;

    private TrackPointRules() {}

    public static Instant parseUtc(String text) {
        if (text==null || !text.matches("[1-9][0-9]{3}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(?:[.][0-9]{1,3})?Z"))
            throw new IllegalArgumentException("Expected UTC timestamp at millisecond precision");
        return LocalDateTime.parse(text.substring(0,text.length()-1)).toInstant(ZoneOffset.UTC);
    }

    public static BigDecimal decimal(String text, int scale, int min, int max, boolean inclusiveMax) {
        if (text==null || text.length()>24 || !text.matches("-?(?:0|[1-9][0-9]*)(?:[.][0-9]{1,"+scale+"})?")) {
            throw new IllegalArgumentException("Invalid decimal format");
        }
        var value=new BigDecimal(text);
        int bound=value.compareTo(BigDecimal.valueOf(max));
        if (value.compareTo(BigDecimal.valueOf(min))<0 || bound>0 || (!inclusiveMax && bound==0))
            throw new IllegalArgumentException("Decimal outside permitted range");
        return value;
    }

    public static boolean coordinates(BigDecimal lon,BigDecimal lat) {
        return lon!=null && lat!=null && (lon.signum()!=0 || lat.signum()!=0)
                && lon.scale()<=7 && lat.scale()<=7 && lon.abs().compareTo(BigDecimal.valueOf(180))<=0
                && lat.abs().compareTo(BigDecimal.valueOf(90))<=0;
    }

    public static final Comparator<TrackPointDO> POSITION_ORDER=Comparator.comparing(TrackPointDO::getCapturedAt)
            .thenComparing(TrackPointDO::getSourceEventId);

    public enum State { FRESH, STALE, NO_VALID_POSITION }

    public record Choice(State state,TrackPointDO point) {}

    public static Choice latest(List<TrackPointDO> candidates,LocalDateTime now) {
        var valid=candidates.stream().filter(p -> !p.getCapturedAt().isAfter(now)).toList();
        Optional<TrackPointDO> latest=valid.stream().max(POSITION_ORDER);
        if (latest.isEmpty()) return new Choice(State.NO_VALID_POSITION,null);
        var best=latest.get();
        var freshness=now.minusSeconds(FRESH_SECONDS);
        if (best.getCapturedAt().isBefore(freshness)) return new Choice(State.STALE,best);
        var priorityWindow=best.getCapturedAt().minusSeconds(PREFERENCE_SECONDS);
        var selected=valid.stream().filter(p -> !p.getCapturedAt().isBefore(freshness)
                        && !p.getCapturedAt().isBefore(priorityWindow))
                .min(Comparator.comparing(TrackPointDO::getSourceKind).thenComparing(POSITION_ORDER.reversed()))
                .orElseThrow();
        return new Choice(State.FRESH,selected);
    }
}
