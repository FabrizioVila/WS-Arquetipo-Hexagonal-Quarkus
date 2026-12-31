package com.empresa.mvcbase.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TipoDocumentoTest {

    @ParameterizedTest
    @CsvSource({
            "DNI, 45678912, true",
            "DNI, 4567891, false",
            "DNI, 456789123, false",
            "DNI, 4567891A, false",
            "CE, AB1234, true",
            "CE, AB123, false",
            "PASAPORTE, XK2048170001, true",
            "PASAPORTE, XK20481700012, false",
            "PASAPORTE, XK-204817, false"
    })
    void admite_soloNumerosConElFormatoDelTipo(TipoDocumento tipo, String numero, boolean esperado) {
        assertThat(tipo.admite(numero)).isEqualTo(esperado);
    }
}
