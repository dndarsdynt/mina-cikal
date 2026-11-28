/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package mina.cikal;

import mina.cikal.view.LoginForm;

/**
 * Main Entry Point - Sistem Informasi Pencatatan Pembenihan Ikan Lele
 * UMKM Mina Cikal (Prototipe Antarmuka / UI Prototype)
 * 
 * @author azlir
 */
public class MinaCikal {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        // Terapkan Look and Feel Nimbus atau System agar tampilan modern
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(MinaCikal.class.getName())
                .log(java.util.logging.Level.SEVERE, null, ex);
        }

        // Buka Form Login di Event Dispatch Thread
        java.awt.EventQueue.invokeLater(() -> {
            new LoginForm().setVisible(true);
        });
    }
}
