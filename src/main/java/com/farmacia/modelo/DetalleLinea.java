package com.farmacia.modelo;

import java.math.BigDecimal;

public record DetalleLinea(String medicamento, String lote, int cantidad, BigDecimal precio) {

    public BigDecimal subtotal() {
        return precio.multiply(BigDecimal.valueOf(cantidad));
    }
}
