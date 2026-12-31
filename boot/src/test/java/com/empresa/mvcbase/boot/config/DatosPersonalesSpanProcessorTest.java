package com.empresa.mvcbase.boot.config;

import static com.empresa.mvcbase.boot.config.DatosPersonalesSpanProcessor.CLIENT_ADDRESS;
import static com.empresa.mvcbase.boot.config.DatosPersonalesSpanProcessor.URL_QUERY;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SdkTracerProvider;

class DatosPersonalesSpanProcessorTest {

    private final SdkTracerProvider trazas = SdkTracerProvider.builder()
            .addSpanProcessor(new DatosPersonalesSpanProcessor())
            .build();

    @Test
    void onStart_ocultaLaQueryYLaIpDelCliente() {
        ReadableSpan span = (ReadableSpan) trazas.get("test").spanBuilder("GET /persona")
                .setAttribute(URL_QUERY, "texto=quispe")
                .setAttribute(CLIENT_ADDRESS, "192.0.2.10")
                .startSpan();

        assertThat(span.getAttribute(URL_QUERY)).isEqualTo("[oculto]");
        assertThat(span.getAttribute(CLIENT_ADDRESS)).isEqualTo("[oculto]");
    }

    @Test
    void onStart_sinQuery_noAnadeElAtributo() {
        ReadableSpan span = (ReadableSpan) trazas.get("test").spanBuilder("GET /persona").startSpan();

        assertThat(span.getAttribute(URL_QUERY)).isNull();
    }
}
