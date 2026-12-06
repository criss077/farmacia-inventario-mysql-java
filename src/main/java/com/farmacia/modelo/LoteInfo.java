package com.farmacia.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoteInfo(int id, int idMedicamento, String codigo, String medicamento, String nroLote,
                       LocalDate vencimiento, int stock, String estado, int dias, BigDecimal precio) {
}
