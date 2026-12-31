package com.empresa.mvcbase.boot.config;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SpanProcessor;
import jakarta.inject.Singleton;

/** Oculta en las trazas la query de la URL, que puede llevar nombres de personas, y la IP del cliente. */
@Singleton
public class DatosPersonalesSpanProcessor implements SpanProcessor {

    static final AttributeKey<String> URL_QUERY = AttributeKey.stringKey("url.query");
    static final AttributeKey<String> CLIENT_ADDRESS = AttributeKey.stringKey("client.address");

    @Override
    public void onStart(Context parentContext, ReadWriteSpan span) {
        ocultar(span, URL_QUERY);
        ocultar(span, CLIENT_ADDRESS);
    }

    @Override
    public boolean isStartRequired() {
        return true;
    }

    @Override
    public void onEnd(ReadableSpan span) {
        // Nada que hacer al terminar
    }

    @Override
    public boolean isEndRequired() {
        return false;
    }

    private static void ocultar(ReadWriteSpan span, AttributeKey<String> atributo) {
        if (span.getAttribute(atributo) != null) {
            span.setAttribute(atributo, "[oculto]");
        }
    }
}
