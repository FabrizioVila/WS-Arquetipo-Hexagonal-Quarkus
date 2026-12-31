package com.empresa.mvcbase.domain.model;

import java.util.regex.Pattern;

public enum TipoDocumento {

    DNI("\\d{8}"),
    CE("[A-Za-z0-9]{6,12}"),
    PASAPORTE("[A-Za-z0-9]{6,12}");

    private final Pattern formato;

    TipoDocumento(String formato) {
        this.formato = Pattern.compile(formato);
    }

    public boolean admite(String numeroDocumento) {
        return formato.matcher(numeroDocumento).matches();
    }
}
