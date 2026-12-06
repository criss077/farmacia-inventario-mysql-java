package com.farmacia.modelo;

import java.util.List;

public record Proveedor(int id, String razonSocial, String correo, String direccion, String estado,
                        List<String> telefonos) {
}
