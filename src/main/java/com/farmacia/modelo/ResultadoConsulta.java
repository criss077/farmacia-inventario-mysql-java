package com.farmacia.modelo;

import java.util.List;

public record ResultadoConsulta(List<String> columnas, List<Object[]> filas, long milisegundos) {
}
