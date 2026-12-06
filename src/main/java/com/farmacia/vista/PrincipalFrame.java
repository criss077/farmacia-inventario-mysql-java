package com.farmacia.vista;

import com.farmacia.dao.LogDAO;
import com.farmacia.dao.UsuarioDAO;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Permisos;
import com.farmacia.util.Tema;
import com.farmacia.util.Ui;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class PrincipalFrame extends JFrame {

    private final Usuario usuario;
    private final LogDAO logDAO = new LogDAO();
    private final JPanel contenedor = new JPanel(new BorderLayout());

    private final List<JButton> botones = new ArrayList<>();

    public PrincipalFrame(Usuario usuario) {
        super("Sistema Control de Inventario y Contable");
        this.usuario = usuario;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1360, 800);
        setMinimumSize(new Dimension(1100, 650));
        setLocationRelativeTo(null);
        setIconImage(LoginFrame.iconoVentana());
        contenedor.setBackground(Tema.FONDO);
        add(construirMenuLateral(), BorderLayout.WEST);
        add(contenedor, BorderLayout.CENTER);
        mostrarInicio();
    }

    private JPanel construirMenuLateral() {
        JPanel lateral = new JPanel(new BorderLayout());
        lateral.setBackground(Tema.MARINO);
        lateral.setPreferredSize(new Dimension(236, 100));

        JPanel marca = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 14));
        marca.setOpaque(false);
        ImageIcon logo = Tema.logo(40);
        JPanel caja = new JPanel(new GridBagLayout());
        caja.setBackground(Color.WHITE);
        caja.setPreferredSize(new Dimension(46, 46));
        if (logo != null) {
            caja.add(new JLabel(logo));
        }
        JLabel nombre = new JLabel("<html><b>Farmacia</b><br><span style='font-size:9px'>Inventario y contabilidad</span></html>");
        nombre.setForeground(Color.WHITE);
        marca.add(caja);
        marca.add(nombre);
        lateral.add(marca, BorderLayout.NORTH);

        JPanel lista = new JPanel();
        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        agregar(lista, "Panel principal", Permisos.DASHBOARD, () -> new DashboardPanel());
        grupo(lista, "Operación");
        agregar(lista, "Ventas", Permisos.VENTAS, () -> new VentasPanel(usuario));
        agregar(lista, "Compras", Permisos.COMPRAS, () -> new ComprasPanel(usuario));
        agregar(lista, "Medicamentos", Permisos.MEDICAMENTOS, () -> new MedicamentosPanel(usuario));
        agregar(lista, "Lotes", Permisos.LOTES, () -> new LotesPanel(usuario));
        agregar(lista, "Proveedores", Permisos.PROVEEDORES, () -> new ProveedoresPanel(usuario));
        agregar(lista, "Clientes", Permisos.CLIENTES, () -> new ClientesPanel(usuario));
        agregar(lista, "Consultas y reportes", Permisos.CONSULTAS, () -> new ConsultasPanel(usuario));
        grupo(lista, "Contabilidad");
        agregar(lista, "Plan de cuentas", Permisos.PLAN_CUENTAS, () -> new PlanCuentasPanel(usuario));
        agregar(lista, "Asientos", Permisos.ASIENTOS, () -> new AsientosPanel(usuario));
        agregar(lista, "Presupuesto", Permisos.PRESUPUESTO, () -> new PresupuestoPanel(usuario));
        agregar(lista, "Informes contables", Permisos.INFORMES, () -> new InformesContablesPanel(usuario));
        agregar(lista, "Gestiones y monedas", Permisos.GESTIONES, () -> new GestionesPanel(usuario));
        agregar(lista, "Sucursales", Permisos.SUCURSALES, () -> new SucursalesPanel(usuario));
        grupo(lista, "Administración");
        agregar(lista, "Usuarios", Permisos.USUARIOS, () -> new UsuariosPanel(usuario));
        agregar(lista, "Auditoría", Permisos.AUDITORIA, () -> new AuditoriaPanel(usuario));
        agregar(lista, "Monitoreo", Permisos.MONITOREO, MonitoreoPanel::new);
        agregar(lista, "Respaldo de datos", Permisos.RESPALDO, () -> new RespaldoPanel(usuario));
        JScrollPane scroll = new JScrollPane(lista);
        scroll.setBorder(null);
        scroll.setViewportBorder(null);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        lateral.add(scroll, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setBackground(Tema.MARINO);
        pie.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.MARINO_CLARO),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        String[] palabras = usuario.getNombreCompleto().trim().split("\\s+");
        String iniciales = palabras[0].substring(0, 1) + (palabras.length > 1 ? palabras[palabras.length - 1].substring(0, 1) : "");
        JLabel avatar = new JLabel(iniciales.toUpperCase(), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.ACTIVO);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setForeground(Color.WHITE);
        avatar.setFont(avatar.getFont().deriveFont(Font.BOLD, 13f));
        avatar.setPreferredSize(new Dimension(36, 36));
        JLabel quien = new JLabel("<html><b>" + usuario.getNombreCompleto() + "</b><br><span style='font-size:9px;color:#8FA6BD'>"
                + usuario.getRol() + " · " + usuario.getSucursal() + "</span></html>");
        quien.setForeground(Color.WHITE);
        JPanel datos = new JPanel(new BorderLayout(10, 0));
        datos.setOpaque(false);
        datos.add(avatar, BorderLayout.WEST);
        datos.add(quien, BorderLayout.CENTER);
        JButton clave = enlace("Contraseña");
        clave.addActionListener(e -> cambiarClave());
        JButton salir = enlace("Cerrar sesión");
        salir.addActionListener(e -> cerrarSesion());
        JPanel acciones = new JPanel(new GridLayout(1, 2, 8, 0));
        acciones.setOpaque(false);
        acciones.add(clave);
        acciones.add(salir);
        pie.add(datos, BorderLayout.NORTH);
        pie.add(acciones, BorderLayout.CENTER);
        lateral.add(pie, BorderLayout.SOUTH);
        return lateral;
    }

    private JLabel grupoPendiente;

    private void grupo(JPanel lista, String texto) {
        JLabel l = new JLabel(texto.toUpperCase());
        l.setForeground(new Color(0x6E869D));
        l.setFont(l.getFont().deriveFont(Font.BOLD, 10f));
        l.setBorder(BorderFactory.createEmptyBorder(10, 8, 3, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        grupoPendiente = l;
    }

    private JButton enlace(String texto) {
        JButton b = new JButton(texto);
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setForeground(new Color(0xCBD8E6));
        b.setBackground(Tema.MARINO_CLARO);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(7, 6, 7, 6));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                b.setBackground(Tema.ACTIVO);
                b.setForeground(Color.WHITE);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                b.setBackground(Tema.MARINO_CLARO);
                b.setForeground(new Color(0xCBD8E6));
            }
        });
        return b;
    }

    private void agregar(JPanel lista, String texto, String modulo, Supplier<JPanel> fabrica) {
        if (!Permisos.permitido(usuario.getIdRol(), modulo)) {
            return;
        }
        if (grupoPendiente != null) {
            lista.add(grupoPendiente);
            grupoPendiente = null;
        }
        JButton b = new JButton(texto);
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        b.setForeground(new Color(0xCBD8E6));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 8));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!b.isOpaque()) {
                    b.setOpaque(true);
                    b.setContentAreaFilled(true);
                    b.setBackground(Tema.MARINO_CLARO);
                    b.setForeground(Color.WHITE);
                    b.repaint();
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (b.getBackground() == Tema.MARINO_CLARO) {
                    b.setOpaque(false);
                    b.setContentAreaFilled(false);
                    b.setForeground(new Color(0xCBD8E6));
                    b.repaint();
                }
            }
        });
        b.addActionListener(e -> {
            marcar(b);
            mostrarPanel(fabrica.get());
        });
        botones.add(b);
        lista.add(b);
        if (botones.size() == 1) {
            marcar(b);
        }
    }

    private void marcar(JButton activo) {
        for (JButton b : botones) {
            boolean on = b == activo;
            b.setContentAreaFilled(on);
            b.setOpaque(on);
            b.setBackground(Tema.ACTIVO);
            b.setForeground(on ? Color.WHITE : new Color(0xCBD8E6));
            b.setFont(b.getFont().deriveFont(on ? Font.BOLD : Font.PLAIN));
        }
    }

    private void mostrarInicio() {
        mostrarPanel(new DashboardPanel());
    }

    private void mostrarPanel(JPanel panel) {
        contenedor.removeAll();
        contenedor.add(panel, BorderLayout.CENTER);
        contenedor.revalidate();
        contenedor.repaint();
    }

    private void cambiarClave() {
        JPasswordField actual = new JPasswordField(16);
        JPasswordField nueva = new JPasswordField(16);
        JPasswordField confirmar = new JPasswordField(16);
        JPanel p = new JPanel(new GridLayout(6, 1, 4, 4));
        p.add(new JLabel("Contraseña actual:"));
        p.add(actual);
        p.add(new JLabel("Nueva contraseña (mín. 8, mayúscula, minúscula y número):"));
        p.add(nueva);
        p.add(new JLabel("Confirmar nueva contraseña:"));
        p.add(confirmar);
        if (JOptionPane.showConfirmDialog(this, p, "Cambiar contraseña",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String n = new String(nueva.getPassword());
        if (!n.equals(new String(confirmar.getPassword()))) {
            Ui.aviso(this, "Las contraseñas no coinciden.");
            return;
        }
        try {
            new UsuarioDAO().cambiarPropiaPassword(usuario.getIdPersona(), new String(actual.getPassword()), n);
            Ui.aviso(this, "Contraseña actualizada.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo cambiar la contraseña", e);
        }
    }

    private void cerrarSesion() {
        logDAO.registrar(usuario.getIdPersona(), "CIERRE_SESION", "usuario",
                "Cierre de sesión de " + usuario.getUsername());
        new LoginFrame().setVisible(true);
        dispose();
    }
}
