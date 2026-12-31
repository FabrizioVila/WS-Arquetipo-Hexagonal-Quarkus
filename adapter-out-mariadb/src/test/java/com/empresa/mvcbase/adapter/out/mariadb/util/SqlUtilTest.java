package com.empresa.mvcbase.adapter.out.mariadb.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SqlUtilTest {

    @Test
    void contiene_escapaLosComodinesDelTexto() {
        assertThat(SqlUtil.contiene("50%_a!b")).isEqualTo("%50!%!_a!!b%");
    }

    @Test
    void contiene_sinTexto_devuelveNulo() {
        assertThat(SqlUtil.contiene(null)).isNull();
    }
}
