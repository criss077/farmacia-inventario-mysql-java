package com.farmacia.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class Contable {

    private Contable() {
    }

    public record Sucursal(int id, String nombre, String ciudad, String direccion, Integer idGerente,
                           String gerente, boolean matriz, String estado) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public record Moneda(int id, String codigo, String nombre, String simbolo, BigDecimal tipoCambio,
                         boolean base, String estado) {
        @Override
        public String toString() {
            return codigo + " - " + nombre;
        }
    }

    public record Gestion(int id, int idSucursal, String sucursal, int anio, LocalDate inicio, LocalDate fin,
                          String estado) {
        @Override
        public String toString() {
            return anio + " (" + sucursal + ", " + estado.toLowerCase() + ")";
        }
    }

    public record Cuenta(int id, String codigo, String nombre, String tipo, int idNivel, String nivel,
                         Integer idPadre, String padre, Integer idSucursal, String sucursal, String estado,
                         boolean aceptaMovimiento) {
        @Override
        public String toString() {
            return codigo + "  " + nombre;
        }
    }

    public record Centro(int id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public record Objeto(int id, String codigo, String nombre, int idCuenta) {
        @Override
        public String toString() {
            return codigo + " " + nombre;
        }
    }

    public record AsientoFila(int id, LocalDate fecha, String tipo, String glosa, BigDecimal total,
                              String moneda, String usuario, String origen, String estado) {
    }

    public record Linea(int idCuenta, String codigo, String cuenta, BigDecimal debe, BigDecimal haber) {
    }

    public record NuevoAsiento(int idGestion, LocalDate fecha, String tipo, String glosa, int idMoneda,
                               Integer idCentro, Integer idObjeto, List<Linea> lineas) {
    }

    public record PresupuestoFila(int id, int idGestion, int idCentro, String centro, int idObjeto, String objeto,
                                  BigDecimal asignado, BigDecimal modificaciones, BigDecimal ejecutado) {
        public BigDecimal vigente() {
            return asignado.add(modificaciones);
        }

        public BigDecimal saldo() {
            return vigente().subtract(ejecutado);
        }

        public BigDecimal porcentaje() {
            return vigente().signum() == 0 ? BigDecimal.ZERO
                    : ejecutado.multiply(BigDecimal.valueOf(100)).divide(vigente(), 1, java.math.RoundingMode.HALF_UP);
        }
    }
}
