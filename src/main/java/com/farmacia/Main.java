package com.farmacia;

import com.farmacia.util.Tema;
import com.farmacia.vista.LoginFrame;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        Tema.aplicar();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
