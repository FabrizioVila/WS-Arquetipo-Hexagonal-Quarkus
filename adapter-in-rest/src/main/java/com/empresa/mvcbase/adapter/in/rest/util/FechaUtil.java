package com.empresa.mvcbase.adapter.in.rest.util;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public final class FechaUtil {

    private FechaUtil() {
    }

    public static OffsetDateTime aUtc(Instant instante) {
        return instante == null ? null : instante.atOffset(ZoneOffset.UTC);
    }
}
