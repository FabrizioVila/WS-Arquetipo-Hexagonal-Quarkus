package com.empresa.mvcbase.adapter.out.mariadb.util;

public final class SqlUtil {

    private SqlUtil() {
    }

    /** Patrón "contiene" para {@code LIKE ... ESCAPE '!'}: los comodines del texto se buscan como texto. */
    public static String contiene(String texto) {
        if (texto == null) {
            return null;
        }
        return "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
