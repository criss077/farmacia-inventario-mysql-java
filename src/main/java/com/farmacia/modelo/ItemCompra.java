package com.farmacia.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ItemCompra(int idMedicamento, String medicamento, String nroLote, LocalDate vencimiento,
                         int cantidad, BigDecimal precioUnitario) {

    public BigDecimal subtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
