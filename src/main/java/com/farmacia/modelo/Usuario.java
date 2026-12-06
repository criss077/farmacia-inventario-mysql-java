package com.farmacia.modelo;

public class Usuario {

    private final int idPersona;
    private final String username;
    private final String nombreCompleto;
    private final int idRol;
    private final String rol;
    private final int idSucursal;
    private final String sucursal;
    private final boolean matriz;

    public Usuario(int idPersona, String username, String nombreCompleto, int idRol, String rol,
                   int idSucursal, String sucursal, boolean matriz) {
        this.idPersona = idPersona;
        this.username = username;
        this.nombreCompleto = nombreCompleto;
        this.idRol = idRol;
        this.rol = rol;
        this.idSucursal = idSucursal;
        this.sucursal = sucursal;
        this.matriz = matriz;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public String getUsername() {
        return username;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public int getIdRol() {
        return idRol;
    }

    public String getRol() {
        return rol;
    }

    public int getIdSucursal() {
        return idSucursal;
    }

    public String getSucursal() {
        return sucursal;
    }

    public boolean esMatriz() {
        return matriz;
    }

    public boolean esAdministradorMatriz() {
        return matriz && idRol == 1;
    }
}
