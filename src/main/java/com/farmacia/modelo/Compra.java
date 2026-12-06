package com.farmacia.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Compra(int id, LocalDate fecha, String proveedor, String usuario, BigDecimal total, String estado) {
}
