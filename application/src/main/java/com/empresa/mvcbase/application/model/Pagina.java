package com.empresa.mvcbase.application.model;

import java.util.List;

public record Pagina<T>(List<T> data, int page, int size, int numberOfElements, int totalPages, long totalElements) {

    public Pagina {
        data = List.copyOf(data);
    }

    public static <T> Pagina<T> de(List<T> data, int page, int size, long totalElements) {
        int totalPages = Math.toIntExact(Math.ceilDiv(totalElements, size));
        return new Pagina<>(data, page, size, data.size(), totalPages, totalElements);
    }
}
