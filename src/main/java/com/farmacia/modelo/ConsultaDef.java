package com.farmacia.modelo;

import java.util.List;

public record ConsultaDef(String codigo, String titulo, String descripcion, String sql, List<Param> params) {

    public enum Tipo { TEXTO, ENTERO, DECIMAL, FECHA }

    public record Param(String etiqueta, Tipo tipo, String defecto) {
    }

    @Override
    public String toString() {
        return codigo + " - " + titulo;
    }
}
