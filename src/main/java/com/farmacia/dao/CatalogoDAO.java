package com.farmacia.dao;

import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.util.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CatalogoDAO {

    public List<ItemCatalogo> categorias() throws SQLException {
        return listar("SELECT id_categoria, nombre FROM categoria ORDER BY nombre");
    }

    public List<ItemCatalogo> laboratorios() throws SQLException {
        return listar("SELECT id_laboratorio, nombre FROM laboratorio ORDER BY nombre");
    }

    public List<ItemCatalogo> proveedoresActivos() throws SQLException {
        return listar("SELECT id_proveedor, razon_social FROM proveedor WHERE estado = 'ACTIVO' ORDER BY razon_social");
    }

    public List<ItemCatalogo> proveedores() throws SQLException {
        return listar("SELECT id_proveedor, razon_social FROM proveedor ORDER BY razon_social");
    }

    private List<ItemCatalogo> listar(String sql) throws SQLException {
        List<ItemCatalogo> items = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new ItemCatalogo(rs.getInt(1), rs.getString(2)));
            }
        }
        return items;
    }
}
