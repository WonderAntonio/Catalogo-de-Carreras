package com.uasd_Catalog;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/**
 * Punto de entrada de la aplicación "Catálogo Oficial de Carreras - UASD".
 *
 * <p>Configura el aspecto visual (Nimbus) y abre la ventana principal.</p>
 */
public class Main {

    /**
     * Inicia la aplicación.
     *
     * <p>Intenta usar el aspecto Nimbus; si no está disponible, se mantiene el
     * aspecto por defecto de Swing. La ventana se crea en el hilo de eventos de
     * Swing, como exige la biblioteca.</p>
     *
     * @param args argumentos de línea de comandos (no se usan)
     */
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (ClassNotFoundException | IllegalAccessException | InstantiationException | UnsupportedLookAndFeelException ignored) {
            // si Nimbus no está disponible se usa el aspecto por defecto
        }

        SwingUtilities.invokeLater(() -> new CatalogoCarrerasUASD().setVisible(true));
    }
}
