package com.farmacia.modelo;

import java.math.BigDecimal;

public record ItemVenta(int idMedicamento, String medicamento, int cantidad, BigDecimal precioUnitario) {

    public BigDecimal subtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
