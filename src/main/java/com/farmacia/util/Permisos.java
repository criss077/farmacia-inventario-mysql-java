package com.farmacia.util;

import java.util.Map;
import java.util.Set;

public final class Permisos {

    public static final int ROL_ADMINISTRADOR = 1;
    public static final int ROL_FARMACEUTICO = 2;
    public static final int ROL_ALMACENERO = 3;
    public static final int ROL_AUDITOR = 4;
    public static final int ROL_CONTADOR = 5;
    public static final int ROL_AUXILIAR = 6;

    public static final String MEDICAMENTOS = "MEDICAMENTOS";
    public static final String LOTES = "LOTES";
    public static final String PROVEEDORES = "PROVEEDORES";
    public static final String COMPRAS = "COMPRAS";
    public static final String VENTAS = "VENTAS";
    public static final String CONSULTAS = "CONSULTAS";
    public static final String DASHBOARD = "DASHBOARD";
    public static final String USUARIOS = "USUARIOS";
    public static final String AUDITORIA = "AUDITORIA";
    public static final String CLIENTES = "CLIENTES";
    public static final String MONITOREO = "MONITOREO";
    public static final String RESPALDO = "RESPALDO";
    public static final String SUCURSALES = "SUCURSALES";
    public static final String GESTIONES = "GESTIONES";
    public static final String PLAN_CUENTAS = "PLAN_CUENTAS";
    public static final String ASIENTOS = "ASIENTOS";
    public static final String PRESUPUESTO = "PRESUPUESTO";
    public static final String INFORMES = "INFORMES";

    private static final Map<Integer, Set<String>> ACCESO = Map.of(
            ROL_ADMINISTRADOR, Set.of(MEDICAMENTOS, LOTES, PROVEEDORES, COMPRAS, VENTAS,
                    CONSULTAS, DASHBOARD, USUARIOS, AUDITORIA, CLIENTES, MONITOREO, RESPALDO,
                    SUCURSALES, GESTIONES, PLAN_CUENTAS, ASIENTOS, PRESUPUESTO, INFORMES),
            ROL_FARMACEUTICO, Set.of(MEDICAMENTOS, VENTAS, CLIENTES, CONSULTAS, DASHBOARD),
            ROL_ALMACENERO, Set.of(MEDICAMENTOS, LOTES, PROVEEDORES, COMPRAS, CONSULTAS, DASHBOARD),
            ROL_AUDITOR, Set.of(CONSULTAS, DASHBOARD, AUDITORIA, SUCURSALES, PLAN_CUENTAS, ASIENTOS, PRESUPUESTO, INFORMES),
            ROL_CONTADOR, Set.of(CONSULTAS, DASHBOARD, SUCURSALES, GESTIONES, PLAN_CUENTAS, ASIENTOS, PRESUPUESTO, INFORMES),
            ROL_AUXILIAR, Set.of(CONSULTAS, DASHBOARD, PLAN_CUENTAS, ASIENTOS, PRESUPUESTO, INFORMES)
    );

    private static final Map<Integer, Set<String>> ESCRITURA = Map.of(
            ROL_ADMINISTRADOR, Set.of(MEDICAMENTOS, LOTES, PROVEEDORES, COMPRAS, VENTAS, USUARIOS, CLIENTES,
                    SUCURSALES, GESTIONES, PLAN_CUENTAS, ASIENTOS, PRESUPUESTO),
            ROL_FARMACEUTICO, Set.of(VENTAS, CLIENTES),
            ROL_ALMACENERO, Set.of(MEDICAMENTOS, LOTES, PROVEEDORES, COMPRAS),
            ROL_AUDITOR, Set.of(),
            ROL_CONTADOR, Set.of(GESTIONES, PLAN_CUENTAS, ASIENTOS, PRESUPUESTO),
            ROL_AUXILIAR, Set.of(ASIENTOS)
    );

    private Permisos() {
    }

    public static boolean permitido(int idRol, String modulo) {
        return ACCESO.getOrDefault(idRol, Set.of()).contains(modulo);
    }

    public static boolean puedeModificar(int idRol, String modulo) {
        return ESCRITURA.getOrDefault(idRol, Set.of()).contains(modulo);
    }
}
