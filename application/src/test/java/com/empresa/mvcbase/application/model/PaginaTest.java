package com.empresa.mvcbase.application.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class PaginaTest {

    @Test
    void de_redondeaHaciaArribaElTotalDePaginas() {
        Pagina<String> pagina = Pagina.de(List.of("a"), 2, 2, 5);

        assertThat(pagina.totalPages()).isEqualTo(3);
        assertThat(pagina.numberOfElements()).isEqualTo(1);
    }

    @Test
    void de_sinElementos_tieneCeroPaginas() {
        assertThat(Pagina.de(List.of(), 0, 20, 0).totalPages()).isZero();
    }
}
