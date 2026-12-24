package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.Temporal;
import java.util.Iterator;
import java.util.List;

public final class TemporalIntrospectedTransform extends IntrospectedTransform<Temporal> {

    private static final class TemporalEntityTransformHolder {
        private static final TemporalIntrospectedTransform INSTANCE = new TemporalIntrospectedTransform();
    }
    // global access point
    public static TemporalIntrospectedTransform getInstance() {
        return TemporalIntrospectedTransform.TemporalEntityTransformHolder.INSTANCE;
    }
    private TemporalIntrospectedTransform() {
        super(IntrospectedType.DATETIME, Temporal.class);
    }


    @Override
    public void serializeEntity(Temporal entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.DATETIME.getCode());
        ZonedDateTime dt;
            // A ZonedDateTime carries a real offset, so it must be *converted* to UTC
            // (withZoneSameInstant), not relabelled (withZoneSameLocal) - the latter keeps the
            // wall-clock reading and silently moves the instant by that offset.
            // A LocalDateTime carries no offset and is already a UTC instant by contract (see
            // TimeProvider), so stamping the zone on is correct there.
            if (entity instanceof ZonedDateTime zdt) {
                dt = zdt.withZoneSameInstant(ZoneOffset.UTC);
            } else if (entity instanceof LocalDateTime ldt) {
                dt = ldt.atZone(ZoneOffset.UTC);
            } else {
                throw new IllegalArgumentException(
                        "Unsupported Temporal type for DATETIME serialization: "
                                + (entity == null ? "null" : entity.getClass().getName()));
            }
        var millis = dt.toInstant().toEpochMilli();
        var nanos = dt.getNano();
        writeLong(millis, bytes);
        writeInt(nanos, bytes);
    }

    @Override public Temporal  deserializeEntity(Iterator<Byte> bytes) {
        var millis = readLong(bytes);
        var nanos = readInt(bytes);

        return LocalDateTime.ofEpochSecond(Double.valueOf(millis / 1000.).longValue(), nanos, ZoneOffset.UTC);
    }
}
