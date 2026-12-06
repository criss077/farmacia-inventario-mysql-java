package com.farmacia.vista;

import com.farmacia.dao.LogDAO;
import com.farmacia.dao.UsuarioDAO;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.Tema;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    private static final int MAX_INTENTOS = 3;

    private final JTextField txtUsuario = new JTextField(18);
    private final JPasswordField txtClave = new JPasswordField(18);
    private final JLabel lblMensaje = new JLabel(" ");
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final LogDAO logDAO = new LogDAO();
    private int intentos = 0;

    public LoginFrame() {
        super("Farmacia - Inicio de sesión");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        construir();
        pack();
        setResizable(false);
        setIconImage(iconoVentana());
        setLocationRelativeTo(null);
    }

    private void construir() {
        JPanel izquierda = new JPanel(new GridBagLayout());
        izquierda.setBackground(Tema.MARINO);
        izquierda.setPreferredSize(new Dimension(460, 520));
        JPanel tarjeta = new JPanel(new GridBagLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setPreferredSize(new Dimension(230, 230));
        ImageIcon logo = Tema.logo(200);
        if (logo != null) {
            tarjeta.add(new JLabel(logo));
        }
        JLabel titulo = new JLabel("<html><div style='text-align:center'>SISTEMA CONTROL DE<br>INVENTARIO Y CONTABLE</div></html>",
                SwingConstants.CENTER);
        titulo.setForeground(Color.WHITE);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 26f));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 0;
        g.insets = new Insets(0, 0, 30, 0);
        izquierda.add(tarjeta, g);
        g.gridy = 1;
        g.insets = new Insets(0, 20, 0, 20);
        izquierda.add(titulo, g);

        JPanel derecha = new JPanel(new GridBagLayout());
        derecha.setBackground(Tema.FONDO);
        derecha.setPreferredSize(new Dimension(440, 520));
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(320, 300));
        JLabel h = new JLabel("Iniciar sesión");
        h.setFont(h.getFont().deriveFont(Font.BOLD, 24f));
        JLabel sub = new JLabel("Ingrese con su usuario del sistema");
        sub.setForeground(Tema.TEXTO_SUAVE);
        txtUsuario.setPreferredSize(new Dimension(300, 36));
        txtClave.setPreferredSize(new Dimension(300, 36));
        JButton btnIngresar = Tema.primario("Ingresar");
        btnIngresar.setPreferredSize(new Dimension(300, 42));
        btnIngresar.addActionListener(e -> iniciarSesion());
        lblMensaje.setForeground(Tema.PELIGRO);
        form.add(h);
        form.add(sub);
        form.add(new JLabel("Usuario"));
        form.add(txtUsuario);
        form.add(new JLabel("Contraseña"));
        form.add(txtClave);
        form.add(btnIngresar);
        form.add(lblMensaje);
        derecha.add(form);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(izquierda, BorderLayout.WEST);
        raiz.add(derecha, BorderLayout.CENTER);
        setContentPane(raiz);
        getRootPane().setDefaultButton(btnIngresar);
    }

    private void iniciarSesion() {
        String username = txtUsuario.getText().trim();
        String clave = new String(txtClave.getPassword());

        if (username.isEmpty() || clave.isEmpty()) {
            lblMensaje.setText("Ingrese usuario y contraseña");
            return;
        }

        try {
            Usuario usuario = usuarioDAO.autenticar(username, clave);
            if (usuario != null) {
                logDAO.registrar(usuario.getIdPersona(), "INICIO_SESION", "usuario",
                        "Inicio de sesión de " + usuario.getUsername());
                new PrincipalFrame(usuario).setVisible(true);
                dispose();
                return;
            }
            intentos++;
            logDAO.registrar(null, "LOGIN_FALLIDO", "usuario",
                    "Intento fallido para el usuario " + username);
            if (intentos >= MAX_INTENTOS) {
                JOptionPane.showMessageDialog(this,
                        "Superó el máximo de intentos. La aplicación se cerrará.",
                        "Acceso bloqueado", JOptionPane.ERROR_MESSAGE);
                System.exit(0);
            }
            lblMensaje.setText("Credenciales inválidas. Intento " + intentos + " de " + MAX_INTENTOS);
            txtClave.setText("");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo conectar a la base de datos:\n" + ex.getMessage(),
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
        }
    }

    static Image iconoVentana() {
        ImageIcon i = Tema.logo(64);
        return i == null ? null : i.getImage();
    }
}
