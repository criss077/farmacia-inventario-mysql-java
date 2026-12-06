package com.farmacia.vista;

import com.farmacia.dao.LogDAO;
import com.farmacia.modelo.Usuario;
import com.farmacia.util.ConexionBD;
import com.farmacia.util.Respaldo;
import com.farmacia.util.Ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;

public class RespaldoPanel extends JPanel {

    private final Usuario usuario;
    private final LogDAO logDAO = new LogDAO();
    private final JTextField txtCarpeta = new JTextField(System.getProperty("user.home") + File.separator + "respaldos_farmacia", 34);
    private final JTextField txtDump = new JTextField("mysqldump", 34);
    private final JTextField txtUsuario = new JTextField(ConexionBD.propiedad("user"), 14);
    private final JPasswordField txtClave = new JPasswordField(ConexionBD.propiedad("password"), 14);
    private final DefaultTableModel historial = new DefaultTableModel(new String[]{"Archivo", "Fecha", "Tamaño (KB)"}, 0);
    private final JLabel lblEstado = new JLabel(" ");

    public RespaldoPanel(Usuario usuario) {
        this.usuario = usuario;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JButton btnCarpeta = new JButton("Examinar...");
        btnCarpeta.addActionListener(e -> elegirCarpeta());
        JButton btnGenerar = new JButton("Generar respaldo ahora");
        btnGenerar.addActionListener(e -> generar());
        JButton btnScript = new JButton("Generar script programable (.bat)");
        btnScript.addActionListener(e -> generarScript());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;
        fila(form, gc, 0, "Base de datos:", new JLabel(Respaldo.baseDatos() + " @ " + Respaldo.host() + ":" + Respaldo.puerto()), null);
        fila(form, gc, 1, "Carpeta de destino:", txtCarpeta, btnCarpeta);
        fila(form, gc, 2, "Ejecutable mysqldump:", txtDump, null);
        fila(form, gc, 3, "Usuario de respaldo:", txtUsuario, null);
        fila(form, gc, 4, "Contraseña:", txtClave, null);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        botones.add(btnGenerar);
        botones.add(btnScript);
        gc.gridx = 1;
        gc.gridy = 5;
        form.add(botones, gc);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ui.titulo("Respaldo de la base de datos"), BorderLayout.NORTH);
        norte.add(form, BorderLayout.CENTER);

        JTable tabla = new JTable(historial);
        tabla.setRowHeight(22);
        JPanel centro = new JPanel(new BorderLayout());
        centro.setBorder(BorderFactory.createTitledBorder("Respaldos existentes en la carpeta"));
        centro.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JLabel nota = new JLabel("<html>Restauración: <code>mysql -u usuario -p farmacia_db &lt; archivo.sql</code>. "
                + "El usuario de respaldo requiere SELECT, SHOW VIEW y LOCK TABLES sobre la base.</html>");
        nota.setForeground(Color.DARK_GRAY);
        JPanel sur = new JPanel(new GridLayout(2, 1));
        sur.add(lblEstado);
        sur.add(nota);

        add(norte, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        add(sur, BorderLayout.SOUTH);
        listar();
    }

    private void fila(JPanel p, GridBagConstraints gc, int fila, String etiqueta, Component campo, Component extra) {
        gc.gridx = 0;
        gc.gridy = fila;
        p.add(new JLabel(etiqueta), gc);
        gc.gridx = 1;
        p.add(campo, gc);
        if (extra != null) {
            gc.gridx = 2;
            p.add(extra, gc);
        }
    }

    private void elegirCarpeta() {
        JFileChooser fc = new JFileChooser(txtCarpeta.getText());
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            txtCarpeta.setText(fc.getSelectedFile().getAbsolutePath());
            listar();
        }
    }

    private void generar() {
        try {
            lblEstado.setText("Generando respaldo...");
            paintImmediately(getBounds());
            File f = Respaldo.generar(new File(txtCarpeta.getText().trim()), txtDump.getText().trim(),
                    txtUsuario.getText().trim(), new String(txtClave.getPassword()));
            logDAO.registrar(usuario.getIdPersona(), "RESPALDO", "farmacia_db",
                    "Respaldo generado: " + f.getName() + " (" + f.length() / 1024 + " KB)");
            lblEstado.setText("Respaldo generado: " + f.getAbsolutePath());
            listar();
        } catch (Exception e) {
            lblEstado.setText(" ");
            Ui.error(this, "No se pudo generar el respaldo", e);
        }
    }

    private void generarScript() {
        try {
            File bat = Respaldo.generarScript(new File(txtCarpeta.getText().trim()), txtDump.getText().trim(),
                    txtUsuario.getText().trim(), new String(txtClave.getPassword()));
            logDAO.registrar(usuario.getIdPersona(), "RESPALDO", "farmacia_db", "Script de respaldo generado: " + bat.getName());
            Ui.aviso(this, "Script generado:\n" + bat.getAbsolutePath()
                    + "\n\nPara programarlo a diario (2:00 a. m.) ejecute en una consola de administrador:\n"
                    + "schtasks /create /tn RespaldoFarmacia /tr \"" + bat.getAbsolutePath() + "\" /sc daily /st 02:00\n\n"
                    + "El archivo respaldo_farmacia.cnf contiene la contraseña: restrinja su acceso.");
        } catch (Exception e) {
            Ui.error(this, "No se pudo generar el script", e);
        }
    }

    private void listar() {
        historial.setRowCount(0);
        File[] archivos = new File(txtCarpeta.getText().trim()).listFiles((d, n) -> n.endsWith(".sql"));
        if (archivos == null) {
            return;
        }
        Arrays.sort(archivos, Comparator.comparingLong(File::lastModified).reversed());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
        for (File f : archivos) {
            historial.addRow(new Object[]{f.getName(), fmt.format(Instant.ofEpochMilli(f.lastModified())), f.length() / 1024});
        }
    }
}
