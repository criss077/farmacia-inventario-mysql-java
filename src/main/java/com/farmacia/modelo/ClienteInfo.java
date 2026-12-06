package com.farmacia.modelo;

public record ClienteInfo(int id, String ci, String nombres, String apellidos, String telefono,
                          String correo, String direccion, String tipo, String estado) {

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }
}
