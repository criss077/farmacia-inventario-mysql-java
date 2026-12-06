package com.farmacia.modelo;

public record UsuarioFila(int idPersona, String username, String ci, String nombres, String apellidos,
                          String telefono, String correo, int idRol, String rol, String estado, int idSucursal) {

    public UsuarioFila(int idPersona, String username, String ci, String nombres, String apellidos,
                       String telefono, String correo, int idRol, String rol, String estado) {
        this(idPersona, username, ci, nombres, apellidos, telefono, correo, idRol, rol, estado, 1);
    }

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }
}
