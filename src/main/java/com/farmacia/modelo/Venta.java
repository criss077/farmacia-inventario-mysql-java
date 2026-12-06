package com.farmacia.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Venta(int id, LocalDateTime fechaHora, String vendedor, String cliente, String metodo,
                    BigDecimal total, String estado) {
}
