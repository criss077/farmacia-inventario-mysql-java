package com.farmacia.dao;

import com.farmacia.modelo.Contable.*;
import com.farmacia.modelo.ItemCatalogo;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.NegocioException;
import com.farmacia.util.Sql;
import com.farmacia.util.Tx;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ContabilidadDAO {

    public static final String CAJA = "1.1.1.01.001";
    public static final String BANCO = "1.1.1.02.001";
    public static final String VENTAS = "4.1.1.01.001";
    public static final String COMPRAS = "5.1.1.01.001";
    public static final String RESULTADO = "3.1.2.01.002";
    public static final String ACUMULADOS = "3.1.2.01.001";
    public static final int CENTRO_ALMACEN = 2;
    public static final int OBJETO_COMPRAS = 1;

    private static boolean ve(Usuario u, int idSucursal) {
        return u.esMatriz() || u.getIdSucursal() == idSucursal;
    }

    private static void exigirAcceso(Usuario u, int idSucursal) throws NegocioException {
        if (!ve(u, idSucursal)) {
            throw new NegocioException("No tiene acceso a la información de esa sucursal.");
        }
    }

    public List<Sucursal> sucursales(boolean soloActivas) throws SQLException {
        String sql = "SELECT s.id_sucursal, s.nombre, s.ciudad, s.direccion, s.id_gerente, "
                + "CONCAT(p.nombres, ' ', p.apellidos), s.es_matriz, s.estado "
                + "FROM sucursal s LEFT JOIN persona p ON p.id_persona = s.id_gerente "
                + (soloActivas ? "WHERE s.estado = 'ACTIVO' " : "") + "ORDER BY s.es_matriz DESC, s.nombre";
        List<Sucursal> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener(); PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int g = rs.getInt(5);
                lista.add(new Sucursal(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.wasNull() ? null : g, rs.getString(6), rs.getBoolean(7), rs.getString(8)));
            }
        }
        return lista;
    }

    public List<Sucursal> sucursalesVisibles(Usuario u) throws SQLException {
        List<Sucursal> lista = new ArrayList<>();
        for (Sucursal s : sucursales(true)) {
            if (ve(u, s.id())) {
                lista.add(s);
            }
        }
        return lista;
    }

    public List<ItemCatalogo> usuariosActivos() throws SQLException {
        List<ItemCatalogo> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT u.id_persona, CONCAT(p.nombres, ' ', p.apellidos) "
                     + "FROM usuario u INNER JOIN persona p ON p.id_persona = u.id_persona "
                     + "WHERE u.estado = 'ACTIVO' ORDER BY p.apellidos, p.nombres");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ItemCatalogo(rs.getInt(1), rs.getString(2)));
            }
        }
        return lista;
    }

    public void guardarSucursal(Sucursal s, int idActor) throws SQLException, NegocioException {
        if (s.nombre().isBlank() || s.ciudad().isBlank()) {
            throw new NegocioException("El nombre y la ciudad son obligatorios.");
        }
        Tx.ejecutar(cn -> {
            if (Sql.entero(cn, "SELECT COUNT(*) FROM sucursal WHERE nombre = ? AND id_sucursal <> ?",
                    s.nombre().trim(), s.id()) > 0) {
                throw new NegocioException("Ya existe una sucursal con ese nombre.");
            }
            if (s.id() == 0) {
                int id = Sql.insertar(cn, "INSERT INTO sucursal (nombre, ciudad, direccion, id_gerente) VALUES (?,?,?,?)",
                        s.nombre().trim(), s.ciudad().trim(), vacio(s.direccion()), s.idGerente());
                LogDAO.registrar(cn, idActor, "CREAR_SUCURSAL", "sucursal", "Sucursal creada: " + s.nombre() + " (#" + id + ")");
            } else {
                Sql.actualizar(cn, "UPDATE sucursal SET nombre = ?, ciudad = ?, direccion = ?, id_gerente = ? WHERE id_sucursal = ?",
                        s.nombre().trim(), s.ciudad().trim(), vacio(s.direccion()), s.idGerente(), s.id());
                LogDAO.registrar(cn, idActor, "EDITAR_SUCURSAL", "sucursal", "Sucursal editada: " + s.nombre());
            }
            return null;
        });
    }

    public void cambiarEstadoSucursal(Sucursal s, int idActor) throws SQLException, NegocioException {
        if (s.matriz()) {
            throw new NegocioException("La Casa Matriz no se puede desactivar.");
        }
        String nuevo = "ACTIVO".equals(s.estado()) ? "INACTIVO" : "ACTIVO";
        Tx.ejecutar(cn -> {
            Sql.actualizar(cn, "UPDATE sucursal SET estado = ? WHERE id_sucursal = ?", nuevo, s.id());
            LogDAO.registrar(cn, idActor, "ACTIVO".equals(nuevo) ? "REACTIVAR_SUCURSAL" : "DESACTIVAR_SUCURSAL",
                    "sucursal", "Sucursal " + s.nombre() + " -> " + nuevo);
            return null;
        });
    }

    public List<Moneda> monedas(boolean soloActivas) throws SQLException {
        List<Moneda> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT id_moneda, codigo, nombre, simbolo, tipo_cambio, es_base, estado "
                     + "FROM moneda " + (soloActivas ? "WHERE estado = 'ACTIVO' " : "") + "ORDER BY es_base DESC, codigo");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Moneda(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getBigDecimal(5), rs.getBoolean(6), rs.getString(7)));
            }
        }
        return lista;
    }

    public void guardarMoneda(Moneda m, int idActor) throws SQLException, NegocioException {
        if (!m.codigo().matches("[A-Z]{3}")) {
            throw new NegocioException("El código de la moneda debe tener 3 letras mayúsculas.");
        }
        if (m.nombre().isBlank() || m.simbolo().isBlank()) {
            throw new NegocioException("El nombre y el símbolo son obligatorios.");
        }
        if (m.tipoCambio() == null || m.tipoCambio().signum() <= 0) {
            throw new NegocioException("El tipo de cambio debe ser mayor a cero.");
        }
        Tx.ejecutar(cn -> {
            if (Sql.entero(cn, "SELECT COUNT(*) FROM moneda WHERE codigo = ? AND id_moneda <> ?", m.codigo(), m.id()) > 0) {
                throw new NegocioException("Ya existe una moneda con ese código.");
            }
            if (m.id() == 0) {
                Sql.actualizar(cn, "INSERT INTO moneda (codigo, nombre, simbolo, tipo_cambio) VALUES (?,?,?,?)",
                        m.codigo(), m.nombre().trim(), m.simbolo().trim(), m.tipoCambio());
            } else {
                if (m.base() && m.tipoCambio().compareTo(BigDecimal.ONE) != 0) {
                    throw new NegocioException("La moneda base debe tener tipo de cambio 1.");
                }
                Sql.actualizar(cn, "UPDATE moneda SET codigo = ?, nombre = ?, simbolo = ?, tipo_cambio = ? WHERE id_moneda = ?",
                        m.codigo(), m.nombre().trim(), m.simbolo().trim(), m.tipoCambio(), m.id());
            }
            LogDAO.registrar(cn, idActor, m.id() == 0 ? "CREAR_MONEDA" : "EDITAR_MONEDA", "moneda",
                    m.codigo() + " tipo de cambio " + m.tipoCambio().toPlainString());
            return null;
        });
    }

    public void cambiarEstadoMoneda(Moneda m, int idActor) throws SQLException, NegocioException {
        if (m.base()) {
            throw new NegocioException("La moneda base no se puede desactivar.");
        }
        String nuevo = "ACTIVO".equals(m.estado()) ? "INACTIVO" : "ACTIVO";
        Tx.ejecutar(cn -> {
            Sql.actualizar(cn, "UPDATE moneda SET estado = ? WHERE id_moneda = ?", nuevo, m.id());
            LogDAO.registrar(cn, idActor, "CAMBIAR_ESTADO_MONEDA", "moneda", m.codigo() + " -> " + nuevo);
            return null;
        });
    }

    public List<Gestion> gestiones(Usuario actor) throws SQLException {
        int filtro = actor.esMatriz() ? 0 : actor.getIdSucursal();
        String sql = "SELECT g.id_gestion, g.id_sucursal, s.nombre, g.anio, g.fecha_inicio, g.fecha_fin, g.estado "
                + "FROM gestion_contable g INNER JOIN sucursal s ON s.id_sucursal = g.id_sucursal "
                + "WHERE (? = 0 OR g.id_sucursal = ?) ORDER BY g.anio DESC, s.nombre";
        List<Gestion> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener(); PreparedStatement ps = cn.prepareStatement(sql)) {
            Sql.asignar(ps, filtro, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Gestion(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4),
                            rs.getDate(5).toLocalDate(), rs.getDate(6).toLocalDate(), rs.getString(7)));
                }
            }
        }
        return lista;
    }

    public int abrirGestion(Usuario actor, int idSucursal, int anio) throws SQLException, NegocioException {
        exigirAcceso(actor, idSucursal);
        if (anio < 2000 || anio > 2100) {
            throw new NegocioException("El año de la gestión no es válido.");
        }
        return Tx.ejecutar(cn -> crearGestion(cn, idSucursal, anio, actor.getIdPersona()));
    }

    private int crearGestion(Connection cn, int idSucursal, int anio, int idActor) throws SQLException, NegocioException {
        if (Sql.entero(cn, "SELECT COUNT(*) FROM gestion_contable WHERE id_sucursal = ? AND anio = ?", idSucursal, anio) > 0) {
            throw new NegocioException("Ya existe la gestión " + anio + " para esa sucursal.");
        }
        if (Sql.entero(cn, "SELECT COUNT(*) FROM gestion_contable WHERE id_sucursal = ? AND estado = 'ABIERTA'", idSucursal) > 0) {
            throw new NegocioException("La sucursal ya tiene una gestión abierta. No se admiten gestiones en paralelo.");
        }
        int id = Sql.insertar(cn, "INSERT INTO gestion_contable (id_sucursal, anio, fecha_inicio, fecha_fin) VALUES (?,?,?,?)",
                idSucursal, anio, LocalDate.of(anio, 1, 1), LocalDate.of(anio, 12, 31));
        Integer previa = entero(cn, "SELECT id_gestion FROM gestion_contable WHERE id_sucursal = ? AND anio = ? AND estado = 'CERRADA'",
                idSucursal, anio - 1);
        if (previa != null) {
            generarApertura(cn, previa, id, idActor);
        }
        LogDAO.registrar(cn, idActor, "ABRIR_GESTION", "gestion_contable", "Gestión " + anio + " abierta (sucursal #" + idSucursal + ")");
        return id;
    }

    public void generarApertura(Usuario actor, int idGestion) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> {
            int suc = Sql.entero(cn, "SELECT id_sucursal FROM gestion_contable WHERE id_gestion = ?", idGestion);
            exigirAcceso(actor, suc);
            Integer origen = entero(cn, "SELECT p.id_gestion FROM gestion_contable g INNER JOIN gestion_contable p "
                    + "ON p.id_sucursal = g.id_sucursal AND p.anio = g.anio - 1 AND p.estado = 'CERRADA' WHERE g.id_gestion = ?", idGestion);
            if (origen == null) {
                throw new NegocioException("No existe una gestión anterior cerrada de la cual traspasar saldos.");
            }
            generarApertura(cn, origen, idGestion, actor.getIdPersona());
            return null;
        });
    }

    private void generarApertura(Connection cn, int origen, int destino, int idUsuario) throws SQLException, NegocioException {
        if (!"ABIERTA".equals(Sql.texto(cn, "SELECT estado FROM gestion_contable WHERE id_gestion = ?", destino))) {
            throw new NegocioException("La gestión de destino no está abierta.");
        }
        if (Sql.entero(cn, "SELECT COUNT(*) FROM asiento WHERE id_gestion = ? AND tipo = 'APERTURA' AND estado = 'REGISTRADO'", destino) > 0) {
            throw new NegocioException("La gestión de destino ya tiene un asiento de apertura.");
        }
        Map<Integer, BigDecimal> saldos = new LinkedHashMap<>();
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT d.id_cuenta, SUM(d.debe) - SUM(d.haber) FROM asiento_detalle d "
                + "INNER JOIN asiento a ON a.id_asiento = d.id_asiento INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                + "WHERE a.id_gestion = ? AND a.estado = 'REGISTRADO' AND c.tipo IN ('ACTIVO','PASIVO','CAPITAL','ORDEN') "
                + "GROUP BY d.id_cuenta ORDER BY d.id_cuenta")) {
            ps.setInt(1, origen);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    saldos.put(rs.getInt(1), rs.getBigDecimal(2));
                }
            }
        }
        int resultado = idCuenta(cn, RESULTADO);
        int acumulados = idCuenta(cn, ACUMULADOS);
        BigDecimal r = saldos.remove(resultado);
        if (r != null) {
            saldos.merge(acumulados, r, BigDecimal::add);
        }
        List<Linea> lineas = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> e : saldos.entrySet()) {
            BigDecimal s = e.getValue();
            if (s.signum() > 0) {
                lineas.add(new Linea(e.getKey(), null, null, s, BigDecimal.ZERO));
            } else if (s.signum() < 0) {
                lineas.add(new Linea(e.getKey(), null, null, BigDecimal.ZERO, s.negate()));
            }
        }
        if (lineas.isEmpty()) {
            return;
        }
        int anio = Sql.entero(cn, "SELECT anio FROM gestion_contable WHERE id_gestion = ?", destino);
        int anioOrigen = Sql.entero(cn, "SELECT anio FROM gestion_contable WHERE id_gestion = ?", origen);
        insertarAsiento(cn, destino, LocalDate.of(anio, 1, 1), "APERTURA",
                "Apertura " + anio + " con traspaso de saldos de la gestión " + anioOrigen, 1, BigDecimal.ONE,
                null, null, idUsuario, null, null, lineas);
        LogDAO.registrar(cn, idUsuario, "TRASPASO_SALDOS", "asiento", "Apertura de la gestión " + anio + " desde " + anioOrigen);
    }

    public void cerrarGestion(Usuario actor, int idGestion) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> {
            int suc = Sql.entero(cn, "SELECT id_sucursal FROM gestion_contable WHERE id_gestion = ?", idGestion);
            exigirAcceso(actor, suc);
            String estado = Sql.texto(cn, "SELECT estado FROM gestion_contable WHERE id_gestion = ? FOR UPDATE", idGestion);
            if (!"ABIERTA".equals(estado)) {
                throw new NegocioException("La gestión no está abierta.");
            }
            int anio = Sql.entero(cn, "SELECT anio FROM gestion_contable WHERE id_gestion = ?", idGestion);
            List<Linea> lineas = new ArrayList<>();
            BigDecimal neto = BigDecimal.ZERO;
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT d.id_cuenta, SUM(d.debe) - SUM(d.haber) FROM asiento_detalle d "
                    + "INNER JOIN asiento a ON a.id_asiento = d.id_asiento INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                    + "WHERE a.id_gestion = ? AND a.estado = 'REGISTRADO' AND c.tipo IN ('INGRESOS','EGRESOS') "
                    + "GROUP BY d.id_cuenta ORDER BY d.id_cuenta")) {
                ps.setInt(1, idGestion);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        BigDecimal s = rs.getBigDecimal(2);
                        if (s.signum() > 0) {
                            lineas.add(new Linea(rs.getInt(1), null, null, BigDecimal.ZERO, s));
                        } else if (s.signum() < 0) {
                            lineas.add(new Linea(rs.getInt(1), null, null, s.negate(), BigDecimal.ZERO));
                        }
                        neto = neto.add(s);
                    }
                }
            }
            if (!lineas.isEmpty()) {
                int res = idCuenta(cn, RESULTADO);
                if (neto.signum() < 0) {
                    lineas.add(new Linea(res, null, null, BigDecimal.ZERO, neto.negate()));
                } else if (neto.signum() > 0) {
                    lineas.add(new Linea(res, null, null, neto, BigDecimal.ZERO));
                }
                insertarAsiento(cn, idGestion, LocalDate.of(anio, 12, 31), "CIERRE", "Cierre de la gestión " + anio, 1,
                        BigDecimal.ONE, null, null, actor.getIdPersona(), null, null, lineas);
            }
            Sql.actualizar(cn, "UPDATE gestion_contable SET estado = 'CERRADA' WHERE id_gestion = ?", idGestion);
            LogDAO.registrar(cn, actor.getIdPersona(), "CERRAR_GESTION", "gestion_contable",
                    "Gestión " + anio + " cerrada. Resultado: Bs " + neto.negate().toPlainString());
            if (Sql.entero(cn, "SELECT COUNT(*) FROM gestion_contable WHERE id_sucursal = ? AND anio = ?", suc, anio + 1) == 0) {
                crearGestion(cn, suc, anio + 1, actor.getIdPersona());
            }
            return null;
        });
    }

    public List<Cuenta> cuentas(String texto, String tipo, String estado, Usuario actor) throws SQLException {
        String like = "%" + texto.trim() + "%";
        int filtro = actor.esMatriz() ? 0 : actor.getIdSucursal();
        String sql = "SELECT c.id_cuenta, c.codigo, c.nombre, c.tipo, c.id_nivel, n.nombre, c.id_padre, p.codigo, "
                + "c.id_sucursal, s.nombre, c.estado, n.acepta_movimiento FROM cuenta c "
                + "INNER JOIN nivel_cuenta n ON n.id_nivel = c.id_nivel "
                + "LEFT JOIN cuenta p ON p.id_cuenta = c.id_padre LEFT JOIN sucursal s ON s.id_sucursal = c.id_sucursal "
                + "WHERE (c.codigo LIKE ? OR c.nombre LIKE ?) AND (? = 'TODOS' OR c.tipo = ?) "
                + "AND (? = 'TODOS' OR c.estado = ?) AND (c.id_sucursal IS NULL OR ? = 0 OR c.id_sucursal = ?) ORDER BY c.codigo";
        List<Cuenta> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener(); PreparedStatement ps = cn.prepareStatement(sql)) {
            Sql.asignar(ps, like, like, tipo, tipo, estado, estado, filtro, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int padre = rs.getInt(7);
                    boolean sinPadre = rs.wasNull();
                    int suc = rs.getInt(9);
                    boolean sinSuc = rs.wasNull();
                    lista.add(new Cuenta(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5),
                            rs.getString(6), sinPadre ? null : padre, rs.getString(8), sinSuc ? null : suc,
                            rs.getString(10), rs.getString(11), rs.getBoolean(12)));
                }
            }
        }
        return lista;
    }

    public List<Cuenta> cuentasMovimiento(Integer idSucursal) throws SQLException {
        List<Cuenta> lista = new ArrayList<>();
        String sql = "SELECT c.id_cuenta, c.codigo, c.nombre, c.tipo, c.id_nivel, n.nombre, c.id_padre, NULL, "
                + "c.id_sucursal, NULL, c.estado, n.acepta_movimiento FROM cuenta c "
                + "INNER JOIN nivel_cuenta n ON n.id_nivel = c.id_nivel "
                + "WHERE n.acepta_movimiento = TRUE AND c.estado = 'ACTIVO' "
                + "AND (c.id_sucursal IS NULL OR ? IS NULL OR c.id_sucursal = ?) ORDER BY c.codigo";
        try (Connection cn = ConexionBD.obtener(); PreparedStatement ps = cn.prepareStatement(sql)) {
            Sql.asignar(ps, idSucursal, idSucursal);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Cuenta(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5),
                            rs.getString(6), null, null, null, null, rs.getString(11), true));
                }
            }
        }
        return lista;
    }

    public List<Cuenta> cuentasPadre(int nivelHijo) throws SQLException {
        List<Cuenta> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT c.id_cuenta, c.codigo, c.nombre, c.tipo, c.id_nivel, c.id_sucursal "
                     + "FROM cuenta c WHERE c.id_nivel = ? AND c.estado = 'ACTIVO' ORDER BY c.codigo")) {
            ps.setInt(1, nivelHijo - 1);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int suc = rs.getInt(6);
                    lista.add(new Cuenta(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5),
                            "", null, null, rs.wasNull() ? null : suc, null, "ACTIVO", false));
                }
            }
        }
        return lista;
    }

    public List<ItemCatalogo> niveles() throws SQLException {
        List<ItemCatalogo> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT id_nivel, nombre FROM nivel_cuenta ORDER BY id_nivel");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ItemCatalogo(rs.getInt(1), rs.getString(2)));
            }
        }
        return lista;
    }

    public void guardarCuenta(Cuenta c, Usuario actor) throws SQLException, NegocioException {
        if (c.codigo().isBlank() || c.nombre().isBlank()) {
            throw new NegocioException("El código y el nombre son obligatorios.");
        }
        if (!c.codigo().matches("[0-9]+(\\.[0-9]+)*")) {
            throw new NegocioException("El código solo admite números separados por puntos (ejemplo: 1.1.1.01.003).");
        }
        if (c.idSucursal() == null && !actor.esAdministradorMatriz()) {
            throw new NegocioException("El plan de cuentas corporativo solo lo modifica la Casa Matriz.");
        }
        if (c.idSucursal() != null) {
            exigirAcceso(actor, c.idSucursal());
        }
        Tx.ejecutar(cn -> {
            if (Sql.entero(cn, "SELECT COUNT(*) FROM cuenta WHERE codigo = ? AND id_cuenta <> ?", c.codigo(), c.id()) > 0) {
                throw new NegocioException("Ya existe una cuenta con ese código.");
            }
            if (c.idNivel() == 1) {
                if (c.idPadre() != null) {
                    throw new NegocioException("Una cuenta de primer nivel no tiene cuenta padre.");
                }
            } else {
                if (c.idPadre() == null) {
                    throw new NegocioException("Seleccione la cuenta padre.");
                }
                String padre = Sql.texto(cn, "SELECT CONCAT(codigo, '|', tipo, '|', id_nivel, '|', COALESCE(id_sucursal, 0)) "
                        + "FROM cuenta WHERE id_cuenta = ?", c.idPadre());
                String[] p = padre.split("\\|");
                if (Integer.parseInt(p[2]) != c.idNivel() - 1) {
                    throw new NegocioException("La cuenta padre debe ser del nivel inmediato superior.");
                }
                if (!p[1].equals(c.tipo())) {
                    throw new NegocioException("La cuenta debe tener el mismo tipo que su cuenta padre.");
                }
                if (!c.codigo().startsWith(p[0] + ".")) {
                    throw new NegocioException("El código debe comenzar con el de la cuenta padre (" + p[0] + ".).");
                }
                int sp = Integer.parseInt(p[3]);
                if (sp != 0 && (c.idSucursal() == null || c.idSucursal() != sp)) {
                    throw new NegocioException("Una cuenta local solo puede depender de una cuenta corporativa o de su misma sucursal.");
                }
            }
            if (c.id() == 0) {
                int id = Sql.insertar(cn, "INSERT INTO cuenta (codigo, nombre, tipo, id_nivel, id_padre, id_sucursal) VALUES (?,?,?,?,?,?)",
                        c.codigo(), c.nombre().trim(), c.tipo(), c.idNivel(), c.idPadre(), c.idSucursal());
                LogDAO.registrar(cn, actor.getIdPersona(), "CREAR_CUENTA", "cuenta", "Cuenta " + c.codigo() + " creada (#" + id + ")");
            } else {
                Cuenta antes = buscar(cn, c.id());
                if (antes.idSucursal() == null && !actor.esAdministradorMatriz()) {
                    throw new NegocioException("El plan de cuentas corporativo solo lo modifica la Casa Matriz.");
                }
                if (antes.idSucursal() != null) {
                    exigirAcceso(actor, antes.idSucursal());
                }
                boolean movs = Sql.entero(cn, "SELECT COUNT(*) FROM asiento_detalle WHERE id_cuenta = ?", c.id()) > 0;
                if (movs && (!antes.codigo().equals(c.codigo()) || !antes.tipo().equals(c.tipo()) || antes.idNivel() != c.idNivel())) {
                    throw new NegocioException("La cuenta tiene movimientos: solo se puede cambiar su nombre.");
                }
                Sql.actualizar(cn, "UPDATE cuenta SET codigo = ?, nombre = ?, tipo = ?, id_nivel = ?, id_padre = ? WHERE id_cuenta = ?",
                        c.codigo(), c.nombre().trim(), c.tipo(), c.idNivel(), c.idPadre(), c.id());
                LogDAO.registrar(cn, actor.getIdPersona(), "EDITAR_CUENTA", "cuenta", "Cuenta " + c.codigo() + " editada");
            }
            return null;
        });
    }

    public void cambiarEstadoCuenta(Cuenta c, Usuario actor) throws SQLException, NegocioException {
        if (c.idSucursal() == null && !actor.esAdministradorMatriz()) {
            throw new NegocioException("El plan de cuentas corporativo solo lo modifica la Casa Matriz.");
        }
        if (c.idSucursal() != null) {
            exigirAcceso(actor, c.idSucursal());
        }
        String nuevo = "ACTIVO".equals(c.estado()) ? "INACTIVO" : "ACTIVO";
        Tx.ejecutar(cn -> {
            if ("INACTIVO".equals(nuevo) && Sql.entero(cn,
                    "SELECT COUNT(*) FROM cuenta WHERE id_padre = ? AND estado = 'ACTIVO'", c.id()) > 0) {
                throw new NegocioException("La cuenta tiene cuentas hijas activas.");
            }
            Sql.actualizar(cn, "UPDATE cuenta SET estado = ? WHERE id_cuenta = ?", nuevo, c.id());
            LogDAO.registrar(cn, actor.getIdPersona(), "CAMBIAR_ESTADO_CUENTA", "cuenta", c.codigo() + " -> " + nuevo);
            return null;
        });
    }

    private Cuenta buscar(Connection cn, int id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT codigo, tipo, id_nivel, id_sucursal FROM cuenta WHERE id_cuenta = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                int suc = rs.getInt(4);
                return new Cuenta(id, rs.getString(1), "", rs.getString(2), rs.getInt(3), "", null, null,
                        rs.wasNull() ? null : suc, null, "ACTIVO", false);
            }
        }
    }

    public List<Centro> centros() throws SQLException {
        List<Centro> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT id_centro, nombre FROM centro_costo ORDER BY nombre");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Centro(rs.getInt(1), rs.getString(2)));
            }
        }
        return lista;
    }

    public List<Objeto> objetos() throws SQLException {
        List<Objeto> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT id_objeto, codigo, nombre, id_cuenta FROM objeto_gasto ORDER BY codigo");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Objeto(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4)));
            }
        }
        return lista;
    }

    public List<AsientoFila> asientos(int idGestion, String tipo, String texto) throws SQLException {
        String sql = "SELECT a.id_asiento, a.fecha, a.tipo, a.glosa, SUM(d.debe), m.codigo, "
                + "CONCAT(p.nombres, ' ', p.apellidos), "
                + "CASE WHEN a.id_venta IS NOT NULL THEN CONCAT('Venta #', a.id_venta) "
                + "WHEN a.id_compra IS NOT NULL THEN CONCAT('Compra #', a.id_compra) ELSE 'Manual' END, a.estado "
                + "FROM asiento a INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento "
                + "INNER JOIN moneda m ON m.id_moneda = a.id_moneda INNER JOIN persona p ON p.id_persona = a.id_usuario "
                + "WHERE a.id_gestion = ? AND (? = 'TODOS' OR a.tipo = ?) AND a.glosa LIKE ? "
                + "GROUP BY a.id_asiento, a.fecha, a.tipo, a.glosa, m.codigo, p.nombres, p.apellidos, a.id_venta, a.id_compra, a.estado "
                + "ORDER BY a.fecha DESC, a.id_asiento DESC";
        List<AsientoFila> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener(); PreparedStatement ps = cn.prepareStatement(sql)) {
            Sql.asignar(ps, idGestion, tipo, tipo, "%" + texto.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new AsientoFila(rs.getInt(1), rs.getDate(2).toLocalDate(), rs.getString(3), rs.getString(4),
                            rs.getBigDecimal(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)));
                }
            }
        }
        return lista;
    }

    public List<Linea> lineas(int idAsiento) throws SQLException {
        List<Linea> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT d.id_cuenta, c.codigo, c.nombre, d.debe, d.haber "
                     + "FROM asiento_detalle d INNER JOIN cuenta c ON c.id_cuenta = d.id_cuenta "
                     + "WHERE d.id_asiento = ? ORDER BY d.id_detalle")) {
            ps.setInt(1, idAsiento);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Linea(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4), rs.getBigDecimal(5)));
                }
            }
        }
        return lista;
    }

    public int registrarAsiento(NuevoAsiento a, Usuario actor) throws SQLException, NegocioException {
        if (a.glosa() == null || a.glosa().isBlank()) {
            throw new NegocioException("La glosa es obligatoria.");
        }
        if ("CIERRE".equals(a.tipo())) {
            throw new NegocioException("El asiento de cierre se genera automáticamente al cerrar la gestión.");
        }
        if (a.lineas() == null || a.lineas().size() < 2) {
            throw new NegocioException("El asiento necesita al menos dos líneas.");
        }
        return Tx.ejecutar(cn -> {
            int suc = Sql.entero(cn, "SELECT id_sucursal FROM gestion_contable WHERE id_gestion = ?", a.idGestion());
            exigirAcceso(actor, suc);
            if (!actor.esMatriz() && actor.getIdSucursal() != suc) {
                throw new NegocioException("Solo puede registrar asientos de su sucursal.");
            }
            String estado = Sql.texto(cn, "SELECT estado FROM gestion_contable WHERE id_gestion = ?", a.idGestion());
            if (!"ABIERTA".equals(estado)) {
                throw new NegocioException("La gestión está cerrada.");
            }
            LocalDate ini = LocalDate.parse(Sql.texto(cn, "SELECT fecha_inicio FROM gestion_contable WHERE id_gestion = ?", a.idGestion()));
            LocalDate fin = LocalDate.parse(Sql.texto(cn, "SELECT fecha_fin FROM gestion_contable WHERE id_gestion = ?", a.idGestion()));
            if (a.fecha().isBefore(ini) || a.fecha().isAfter(fin)) {
                throw new NegocioException("La fecha está fuera de la gestión (" + ini + " a " + fin + ").");
            }
            String tc = Sql.texto(cn, "SELECT tipo_cambio FROM moneda WHERE id_moneda = ? AND estado = 'ACTIVO'", a.idMoneda());
            if (tc == null) {
                throw new NegocioException("La moneda no existe o está inactiva.");
            }
            BigDecimal cambio = new BigDecimal(tc);
            BigDecimal totD = BigDecimal.ZERO;
            BigDecimal totH = BigDecimal.ZERO;
            List<Linea> convertidas = new ArrayList<>();
            for (Linea l : a.lineas()) {
                boolean d = l.debe() != null && l.debe().signum() > 0;
                boolean h = l.haber() != null && l.haber().signum() > 0;
                if (d == h) {
                    throw new NegocioException("Cada línea debe tener importe en el Debe o en el Haber, no en ambos.");
                }
                String info = Sql.texto(cn, "SELECT CONCAT(c.estado, '|', n.acepta_movimiento, '|', COALESCE(c.id_sucursal, 0)) "
                        + "FROM cuenta c INNER JOIN nivel_cuenta n ON n.id_nivel = c.id_nivel WHERE c.id_cuenta = ?", l.idCuenta());
                if (info == null) {
                    throw new NegocioException("Una de las cuentas no existe.");
                }
                String[] p = info.split("\\|");
                if (!"ACTIVO".equals(p[0])) {
                    throw new NegocioException("Una de las cuentas está inactiva.");
                }
                if (!"1".equals(p[1])) {
                    throw new NegocioException("Solo las cuentas analíticas admiten movimientos.");
                }
                int sc = Integer.parseInt(p[2]);
                if (sc != 0 && sc != suc) {
                    throw new NegocioException("Una cuenta local pertenece a otra sucursal.");
                }
                BigDecimal debe = d ? l.debe().multiply(cambio).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                BigDecimal haber = h ? l.haber().multiply(cambio).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                totD = totD.add(d ? l.debe() : BigDecimal.ZERO);
                totH = totH.add(h ? l.haber() : BigDecimal.ZERO);
                convertidas.add(new Linea(l.idCuenta(), null, null, debe, haber));
            }
            if (totD.compareTo(totH) != 0) {
                throw new NegocioException("El asiento no está cuadrado: Debe " + totD.toPlainString()
                        + " y Haber " + totH.toPlainString() + ".");
            }
            BigDecimal cd = convertidas.stream().map(Linea::debe).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal ch = convertidas.stream().map(Linea::haber).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal dif = cd.subtract(ch);
            if (dif.signum() != 0) {
                if (dif.abs().compareTo(new BigDecimal("0.05")) > 0) {
                    throw new NegocioException("El redondeo de la conversión de moneda descuadra el asiento.");
                }
                for (int i = convertidas.size() - 1; i >= 0; i--) {
                    Linea l = convertidas.get(i);
                    if (dif.signum() > 0 && l.haber().signum() > 0) {
                        convertidas.set(i, new Linea(l.idCuenta(), null, null, BigDecimal.ZERO, l.haber().add(dif)));
                        break;
                    }
                    if (dif.signum() < 0 && l.debe().signum() > 0) {
                        convertidas.set(i, new Linea(l.idCuenta(), null, null, l.debe().add(dif.negate()), BigDecimal.ZERO));
                        break;
                    }
                }
            }
            if ("EGRESO".equals(a.tipo())) {
                if (a.idCentro() == null || a.idObjeto() == null) {
                    throw new NegocioException("Un egreso requiere centro de costo y objeto del gasto.");
                }
                BigDecimal monto = convertidas.stream().map(Linea::debe).reduce(BigDecimal.ZERO, BigDecimal::add);
                validarPresupuesto(cn, a.idGestion(), a.idCentro(), a.idObjeto(), monto, true);
            }
            int id = insertarAsiento(cn, a.idGestion(), a.fecha(), a.tipo(), a.glosa().trim(), a.idMoneda(), cambio,
                    a.idCentro(), a.idObjeto(), actor.getIdPersona(), null, null, convertidas);
            LogDAO.registrar(cn, actor.getIdPersona(), "REGISTRAR_ASIENTO", "asiento",
                    "Asiento #" + id + " (" + a.tipo() + ") por Bs " + cd.toPlainString());
            return id;
        });
    }

    public void anularAsiento(int idAsiento, Usuario actor) throws SQLException, NegocioException {
        Tx.ejecutar(cn -> {
            String info = Sql.texto(cn, "SELECT CONCAT(a.estado, '|', a.tipo, '|', g.estado, '|', g.id_sucursal, '|', "
                    + "(a.id_venta IS NOT NULL OR a.id_compra IS NOT NULL)) FROM asiento a "
                    + "INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion WHERE a.id_asiento = ? FOR UPDATE", idAsiento);
            if (info == null) {
                throw new NegocioException("El asiento no existe.");
            }
            String[] p = info.split("\\|");
            exigirAcceso(actor, Integer.parseInt(p[3]));
            if (!"REGISTRADO".equals(p[0])) {
                throw new NegocioException("El asiento ya está anulado.");
            }
            if (!"ABIERTA".equals(p[2])) {
                throw new NegocioException("La gestión está cerrada.");
            }
            if ("APERTURA".equals(p[1]) || "CIERRE".equals(p[1])) {
                throw new NegocioException("Los asientos de apertura y cierre no se pueden anular.");
            }
            if (!"0".equals(p[4])) {
                throw new NegocioException("Este asiento proviene de una venta o compra: anule la operación original.");
            }
            Sql.actualizar(cn, "UPDATE asiento SET estado = 'ANULADO' WHERE id_asiento = ?", idAsiento);
            LogDAO.registrar(cn, actor.getIdPersona(), "ANULAR_ASIENTO", "asiento", "Asiento #" + idAsiento + " anulado");
            return null;
        });
    }

    public List<PresupuestoFila> presupuestos(int idGestion) throws SQLException {
        String sql = "SELECT p.id_presupuesto, p.id_gestion, p.id_centro, cc.nombre, p.id_objeto, og.nombre, p.monto_asignado, "
                + "COALESCE((SELECT SUM(m.monto) FROM presupuesto_modificacion m WHERE m.id_presupuesto = p.id_presupuesto), 0), "
                + "COALESCE((SELECT SUM(d.debe) FROM asiento a INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento "
                + "WHERE a.id_gestion = p.id_gestion AND a.id_centro = p.id_centro AND a.id_objeto = p.id_objeto "
                + "AND a.tipo = 'EGRESO' AND a.estado = 'REGISTRADO'), 0) "
                + "FROM presupuesto p INNER JOIN centro_costo cc ON cc.id_centro = p.id_centro "
                + "INNER JOIN objeto_gasto og ON og.id_objeto = p.id_objeto WHERE p.id_gestion = ? ORDER BY cc.nombre, og.nombre";
        List<PresupuestoFila> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtener(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idGestion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new PresupuestoFila(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getString(4), rs.getInt(5),
                            rs.getString(6), rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBigDecimal(9)));
                }
            }
        }
        return lista;
    }

    public void asignarPresupuesto(int idGestion, int idCentro, int idObjeto, BigDecimal monto, Usuario actor)
            throws SQLException, NegocioException {
        if (monto == null || monto.signum() <= 0) {
            throw new NegocioException("El monto debe ser mayor a cero.");
        }
        Tx.ejecutar(cn -> {
            int suc = Sql.entero(cn, "SELECT id_sucursal FROM gestion_contable WHERE id_gestion = ?", idGestion);
            exigirAcceso(actor, suc);
            if (!"ABIERTA".equals(Sql.texto(cn, "SELECT estado FROM gestion_contable WHERE id_gestion = ?", idGestion))) {
                throw new NegocioException("La gestión está cerrada.");
            }
            if (Sql.entero(cn, "SELECT COUNT(*) FROM presupuesto WHERE id_gestion = ? AND id_centro = ? AND id_objeto = ?",
                    idGestion, idCentro, idObjeto) > 0) {
                throw new NegocioException("Ya existe un presupuesto para ese centro de costo y objeto del gasto. Use Modificar.");
            }
            int id = Sql.insertar(cn, "INSERT INTO presupuesto (id_gestion, id_centro, id_objeto, monto_asignado) VALUES (?,?,?,?)",
                    idGestion, idCentro, idObjeto, monto);
            LogDAO.registrar(cn, actor.getIdPersona(), "ASIGNAR_PRESUPUESTO", "presupuesto",
                    "Presupuesto #" + id + " por Bs " + monto.toPlainString());
            return null;
        });
    }

    public void modificarPresupuesto(int idPresupuesto, BigDecimal monto, String motivo, Usuario actor)
            throws SQLException, NegocioException {
        if (!actor.esAdministradorMatriz()) {
            throw new NegocioException("Solo la Casa Matriz puede autorizar modificaciones del presupuesto.");
        }
        if (monto == null || monto.signum() == 0) {
            throw new NegocioException("El monto de la modificación no puede ser cero.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new NegocioException("Indique el motivo de la modificación.");
        }
        Tx.ejecutar(cn -> {
            String estado = Sql.texto(cn, "SELECT g.estado FROM presupuesto p INNER JOIN gestion_contable g "
                    + "ON g.id_gestion = p.id_gestion WHERE p.id_presupuesto = ? FOR UPDATE", idPresupuesto);
            if (!"ABIERTA".equals(estado)) {
                throw new NegocioException("La gestión está cerrada o el presupuesto no existe.");
            }
            BigDecimal vigente = new BigDecimal(Sql.texto(cn, "SELECT p.monto_asignado + COALESCE((SELECT SUM(m.monto) "
                    + "FROM presupuesto_modificacion m WHERE m.id_presupuesto = p.id_presupuesto), 0) "
                    + "FROM presupuesto p WHERE p.id_presupuesto = ?", idPresupuesto));
            BigDecimal ejecutado = ejecutado(cn, idPresupuesto);
            if (vigente.add(monto).compareTo(ejecutado) < 0) {
                throw new NegocioException("El presupuesto no puede quedar por debajo de lo ya ejecutado (Bs "
                        + ejecutado.toPlainString() + ").");
            }
            Sql.actualizar(cn, "INSERT INTO presupuesto_modificacion (id_presupuesto, monto, motivo, id_usuario_autoriza) VALUES (?,?,?,?)",
                    idPresupuesto, monto, motivo.trim(), actor.getIdPersona());
            LogDAO.registrar(cn, actor.getIdPersona(), "MODIFICAR_PRESUPUESTO", "presupuesto",
                    "Presupuesto #" + idPresupuesto + " modificado en Bs " + monto.toPlainString() + ": " + motivo.trim());
            return null;
        });
    }

    private BigDecimal ejecutado(Connection cn, int idPresupuesto) throws SQLException {
        return new BigDecimal(Sql.texto(cn, "SELECT COALESCE(SUM(d.debe), 0) FROM presupuesto p "
                + "INNER JOIN asiento a ON a.id_gestion = p.id_gestion AND a.id_centro = p.id_centro AND a.id_objeto = p.id_objeto "
                + "AND a.tipo = 'EGRESO' AND a.estado = 'REGISTRADO' "
                + "INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento WHERE p.id_presupuesto = ?", idPresupuesto));
    }

    static void validarPresupuesto(Connection cn, int idGestion, int idCentro, int idObjeto, BigDecimal monto, boolean exigir)
            throws SQLException, NegocioException {
        Integer idPres = entero(cn, "SELECT id_presupuesto FROM presupuesto WHERE id_gestion = ? AND id_centro = ? AND id_objeto = ?",
                idGestion, idCentro, idObjeto);
        if (idPres == null) {
            if (exigir) {
                throw new NegocioException("No hay presupuesto asignado para ese centro de costo y objeto del gasto.");
            }
            return;
        }
        BigDecimal vigente = new BigDecimal(Sql.texto(cn, "SELECT p.monto_asignado + COALESCE((SELECT SUM(m.monto) "
                + "FROM presupuesto_modificacion m WHERE m.id_presupuesto = p.id_presupuesto), 0) "
                + "FROM presupuesto p WHERE p.id_presupuesto = ?", idPres));
        BigDecimal ejecutado = new BigDecimal(Sql.texto(cn, "SELECT COALESCE(SUM(d.debe), 0) FROM asiento a "
                + "INNER JOIN asiento_detalle d ON d.id_asiento = a.id_asiento WHERE a.id_gestion = ? AND a.id_centro = ? "
                + "AND a.id_objeto = ? AND a.tipo = 'EGRESO' AND a.estado = 'REGISTRADO'", idGestion, idCentro, idObjeto));
        if (ejecutado.add(monto).compareTo(vigente) > 0) {
            throw new NegocioException("Presupuesto excedido. Vigente Bs " + vigente.toPlainString() + ", ejecutado Bs "
                    + ejecutado.toPlainString() + ", solicitado Bs " + monto.toPlainString()
                    + ". Se requiere la autorización de la Casa Matriz.");
        }
    }

    private static Integer gestionAbierta(Connection cn, int idUsuario) throws SQLException {
        return entero(cn, "SELECT g.id_gestion FROM gestion_contable g INNER JOIN usuario u ON u.id_sucursal = g.id_sucursal "
                + "WHERE u.id_persona = ? AND g.estado = 'ABIERTA' AND CURDATE() BETWEEN g.fecha_inicio AND g.fecha_fin", idUsuario);
    }

    public static void asientoVenta(Connection cn, int idVenta, int idUsuario, String metodo, BigDecimal total) throws SQLException {
        Integer g = gestionAbierta(cn, idUsuario);
        if (g == null) {
            return;
        }
        int debe = idCuenta(cn, "EFECTIVO".equals(metodo) ? CAJA : BANCO);
        insertarAsiento(cn, g, LocalDate.now(), "INGRESO", "Venta #" + idVenta, 1, BigDecimal.ONE, null, null, idUsuario,
                idVenta, null, List.of(new Linea(debe, null, null, total, BigDecimal.ZERO),
                        new Linea(idCuenta(cn, VENTAS), null, null, BigDecimal.ZERO, total)));
    }

    public static void asientoCompra(Connection cn, int idCompra, int idUsuario, BigDecimal total)
            throws SQLException, NegocioException {
        Integer g = gestionAbierta(cn, idUsuario);
        if (g == null || total.signum() <= 0) {
            return;
        }
        validarPresupuesto(cn, g, CENTRO_ALMACEN, OBJETO_COMPRAS, total, false);
        insertarAsiento(cn, g, LocalDate.now(), "EGRESO", "Compra #" + idCompra, 1, BigDecimal.ONE, CENTRO_ALMACEN,
                OBJETO_COMPRAS, idUsuario, null, idCompra, List.of(new Linea(idCuenta(cn, COMPRAS), null, null, total, BigDecimal.ZERO),
                        new Linea(idCuenta(cn, CAJA), null, null, BigDecimal.ZERO, total)));
    }

    public static void anularAsientoDeVenta(Connection cn, int idVenta) throws SQLException, NegocioException {
        anularOrigen(cn, "id_venta", idVenta);
    }

    public static void anularAsientoDeCompra(Connection cn, int idCompra) throws SQLException, NegocioException {
        anularOrigen(cn, "id_compra", idCompra);
    }

    private static void anularOrigen(Connection cn, String columna, int id) throws SQLException, NegocioException {
        String estado = Sql.texto(cn, "SELECT g.estado FROM asiento a INNER JOIN gestion_contable g ON g.id_gestion = a.id_gestion "
                + "WHERE a." + columna + " = ?", id);
        if (estado == null) {
            return;
        }
        if (!"ABIERTA".equals(estado)) {
            throw new NegocioException("La operación pertenece a una gestión contable cerrada y no se puede anular.");
        }
        Sql.actualizar(cn, "UPDATE asiento SET estado = 'ANULADO' WHERE " + columna + " = ?", id);
    }

    private static int insertarAsiento(Connection cn, int idGestion, LocalDate fecha, String tipo, String glosa, int idMoneda,
                                       BigDecimal cambio, Integer idCentro, Integer idObjeto, int idUsuario, Integer idVenta,
                                       Integer idCompra, List<Linea> lineas) throws SQLException {
        int id = Sql.insertar(cn, "INSERT INTO asiento (id_gestion, fecha, tipo, glosa, id_moneda, tipo_cambio, id_centro, "
                + "id_objeto, id_usuario, id_venta, id_compra) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                idGestion, fecha, tipo, glosa, idMoneda, cambio, idCentro, idObjeto, idUsuario, idVenta, idCompra);
        for (Linea l : lineas) {
            Sql.actualizar(cn, "INSERT INTO asiento_detalle (id_asiento, id_cuenta, debe, haber) VALUES (?,?,?,?)",
                    id, l.idCuenta(), l.debe(), l.haber());
        }
        return id;
    }

    private static int idCuenta(Connection cn, String codigo) throws SQLException {
        return Sql.entero(cn, "SELECT id_cuenta FROM cuenta WHERE codigo = ?", codigo);
    }

    private static Integer entero(Connection cn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            Sql.asignar(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static String vacio(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
