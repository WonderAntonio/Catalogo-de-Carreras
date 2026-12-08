package com.uasd_Catalog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Ventana principal del catálogo de carreras de la UASD.
 *
 * <p>Muestra todas las carreras en una tabla y permite filtrarlas por facultad
 * y por texto. Para ser rápida, la ventana consulta la base de datos una sola
 * vez al abrirse y después filtra en memoria:</p>
 * <ol>
 *   <li>El catálogo se carga en segundo plano con un {@link SwingWorker}, para
 *       no congelar la interfaz.</li>
 *   <li>El filtrado por facultad y por texto lo hace un {@link RowFilter}
 *       sobre la tabla, sin nuevas consultas SQL.</li>
 *   <li>La búsqueda por texto espera {@value #RETARDO_BUSQUEDA_MS} ms desde la
 *       última tecla pulsada antes de filtrar.</li>
 * </ol>
 */
public class CatalogoCarrerasUASD extends JFrame {

    /** Texto de la opción del combo que equivale a "sin filtro por facultad". */
    private static final String TODAS = "Todas las Facultades";

    /** Milisegundos que se espera tras la última tecla antes de aplicar la búsqueda. */
    private static final int RETARDO_BUSQUEDA_MS = 200;

    /** Acceso a la base de datos; se cierra al cerrar la ventana. */
    private final CatalogoDB db = new CatalogoDB();

    /** Lista desplegable para filtrar por facultad. */
    private final JComboBox<String> comboFacultad = new JComboBox<>();

    /** Campo de texto donde el usuario escribe lo que quiere buscar. */
    private final JTextField txtBuscar = new JTextField(12);

    /** Botón que aplica la búsqueda de inmediato, sin esperar el retardo. */
    private final JButton btnBuscar = new JButton("Buscar");

    /** Botón que quita todos los filtros y muestra el catálogo completo. */
    private final JButton btnTodas = new JButton("Todas las Carreras");

    /** Barra de estado inferior: indica cuántas carreras se muestran. */
    private final JLabel lblEstado = new JLabel("Cargando catálogo...");

    /** Tabla que muestra las carreras. */
    private final JTable tablaCarreras;

    /** Modelo de datos de la tabla (solo lectura). */
    private final DefaultTableModel modeloTabla;

    /** Ordena la tabla y aplica el filtro de facultad y texto. */
    private final TableRowSorter<DefaultTableModel> sorter;

    /** Temporizador de un solo disparo que implementa el retardo de la búsqueda. */
    private final Timer temporizadorBusqueda;

    /** Carreras cargadas, indexadas por id, para consultarlas desde el filtro. */
    private final Map<Integer, Carrera> carrerasPorId = new HashMap<>();

    /**
     * Es {@code true} mientras se rellena el combo de facultades, para que esa
     * carga no dispare el filtrado.
     */
    private boolean actualizandoCombo;

    /**
     * Construye la ventana, registra los eventos y lanza la carga del catálogo
     * en segundo plano.
     */
    public CatalogoCarrerasUASD() {
        setTitle("Catálogo Oficial de Carreras - UASD");
        setSize(1300, 780);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Libera la conexión a la base de datos al cerrar la ventana.
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                db.close();
            }
        });

        // ==================== PANEL SUPERIOR ====================
        JPanel panelSuperior = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 15));
        panelSuperior.setBackground(new Color(0, 51, 102));

        JLabel titulo = new JLabel("Catálogo de Carreras UASD");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titulo.setForeground(Color.WHITE);

        comboFacultad.setPreferredSize(new Dimension(280, 30));
        comboFacultad.addItem(TODAS);
        txtBuscar.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        styleButton(btnBuscar, new Color(0, 153, 76));
        styleButton(btnTodas, new Color(0, 102, 204));

        panelSuperior.add(titulo);
        panelSuperior.add(comboFacultad);
        panelSuperior.add(txtBuscar);
        panelSuperior.add(btnBuscar);
        panelSuperior.add(btnTodas);

        // ==================== TABLA ====================
        // Las celdas no son editables: la tabla es solo de consulta.
        String[] columnas = {"ID", "Facultad", "Escuela", "Código", "Nombre de la Carrera"};

        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaCarreras = new JTable(modeloTabla);
        sorter = new TableRowSorter<>(modeloTabla);
        tablaCarreras.setRowSorter(sorter);
        tablaCarreras.setRowHeight(34);
        tablaCarreras.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tablaCarreras.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        tablaCarreras.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaCarreras.getTableHeader().setReorderingAllowed(false);
        tablaCarreras.setGridColor(new Color(230, 230, 230));
        tablaCarreras.setShowGrid(true);
        tablaCarreras.setSelectionBackground(new Color(0, 102, 204));
        tablaCarreras.setSelectionForeground(Color.WHITE);
        tablaCarreras.getColumnModel().getColumn(0).setMaxWidth(80);
        tablaCarreras.getColumnModel().getColumn(1).setMaxWidth(400);
        tablaCarreras.getColumnModel().getColumn(2).setMaxWidth(400);
        tablaCarreras.getColumnModel().getColumn(3).setMaxWidth(130);
        tablaCarreras.getColumnModel().getColumn(4).setMaxWidth(600);

        lblEstado.setBorder(new EmptyBorder(0, 12, 8, 12));
        lblEstado.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        add(panelSuperior, BorderLayout.NORTH);
        add(new JScrollPane(tablaCarreras), BorderLayout.CENTER);
        add(lblEstado, BorderLayout.SOUTH);

        // ==================== EVENTOS ====================
        // La búsqueda espera a que el usuario deje de teclear y filtra en memoria.
        temporizadorBusqueda = new Timer(RETARDO_BUSQUEDA_MS, e -> aplicarFiltro());
        temporizadorBusqueda.setRepeats(false);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void changedUpdate(DocumentEvent e) { temporizadorBusqueda.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { temporizadorBusqueda.restart(); }
            @Override public void insertUpdate(DocumentEvent e) { temporizadorBusqueda.restart(); }
        });

        // Buscar o pulsar Enter filtran de inmediato, sin esperar el retardo.
        btnBuscar.addActionListener(e -> filtrarAhora());
        txtBuscar.addActionListener(e -> filtrarAhora());

        // "Todas las Carreras" limpia el texto y la facultad seleccionada.
        btnTodas.addActionListener(e -> {
            temporizadorBusqueda.stop();
            txtBuscar.setText("");
            comboFacultad.setSelectedItem(TODAS);
            aplicarFiltro();
        });

        // Cambiar de facultad filtra al instante, salvo mientras se llena el combo.
        comboFacultad.addActionListener(e -> {
            if (!actualizandoCombo) {
                filtrarAhora();
            }
        });

        cargarCatalogo();
    }

    /**
     * Aplica el estilo visual común a los botones de la barra superior.
     *
     * @param btn   botón a estilizar
     * @param color color de fondo del botón
     */
    private void styleButton(JButton btn, Color color) {
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setFocusPainted(false);
    }

    // ==================== MÉTODOS ====================

    /**
     * Carga el catálogo desde la base de datos. Es la única consulta de toda la
     * sesión y se ejecuta en un hilo aparte para no bloquear la interfaz. Si
     * falla, muestra un mensaje con la causa y recuerda revisar las variables
     * de entorno de conexión.
     */
    private void cargarCatalogo() {
        new SwingWorker<List<Carrera>, Void>() {
            /** Se ejecuta en un hilo aparte: consulta la base de datos. */
            @Override
            protected List<Carrera> doInBackground() throws Exception {
                return db.cargarCatalogo();
            }

            /** Se ejecuta en el hilo de la interfaz al terminar la carga. */
            @Override
            protected void done() {
                try {
                    mostrarCatalogo(get());
                } catch (ExecutionException ex) {
                    lblEstado.setText("No se pudo cargar el catálogo.");
                    JOptionPane.showMessageDialog(CatalogoCarrerasUASD.this,
                            "Error al cargar el catálogo: " + ex.getCause().getMessage()
                            + "\n\nRevisa las variables de entorno UASD_DB_URL, UASD_DB_USER y UASD_DB_PASSWORD.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Llena la tabla y el combo de facultades con el catálogo recibido y aplica
     * el filtro inicial. Debe ejecutarse en el hilo de la interfaz gráfica.
     *
     * @param catalogo carreras cargadas desde la base de datos, ya ordenadas
     */
    private void mostrarCatalogo(List<Carrera> catalogo) {
        Set<String> facultades = new LinkedHashSet<>(); // conserva el orden de la consulta
        modeloTabla.setRowCount(0);
        carrerasPorId.clear();

        for (Carrera c : catalogo) {
            carrerasPorId.put(c.getId(), c);
            facultades.add(c.getFacultad());
            modeloTabla.addRow(new Object[] {
                c.getId(), c.getFacultad(), c.getEscuela(), c.getCodigoPlan(), c.getNombre()
            });
        }

        actualizandoCombo = true;
        for (String f : facultades) {
            comboFacultad.addItem(f);
        }
        actualizandoCombo = false;

        aplicarFiltro();
    }

    /**
     * Cancela cualquier búsqueda pendiente y aplica el filtro de inmediato.
     */
    private void filtrarAhora() {
        temporizadorBusqueda.stop();
        aplicarFiltro();
    }

    /**
     * Combina la facultad seleccionada y el texto buscado, y actualiza la
     * tabla y la barra de estado. Todo el trabajo se hace en memoria: no se
     * consulta la base de datos.
     */
    private void aplicarFiltro() {
        String facultad = (String) comboFacultad.getSelectedItem();
        boolean porFacultad = facultad != null && !TODAS.equals(facultad);
        String consulta = Carrera.normalizar(txtBuscar.getText().trim());

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            /** Decide si una fila de la tabla se muestra con el filtro actual. */
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                Carrera c = carrerasPorId.get((Integer) entry.getValue(0));
                if (c == null) {
                    return false;
                }
                if (porFacultad && !c.getFacultad().equals(facultad)) {
                    return false;
                }
                return c.coincide(consulta);
            }
        });

        lblEstado.setText("Mostrando " + sorter.getViewRowCount() + " de " + modeloTabla.getRowCount() + " carreras");
    }

    // ==================== ACCESO PARA PRUEBAS ====================

    /**
     * Devuelve cuántas filas se ven en la tabla después de aplicar los filtros.
     *
     * @return el número de filas visibles
     */
    int filasVisibles() { return sorter.getViewRowCount(); }

    /**
     * Devuelve cuántas filas tiene la tabla sin filtrar.
     *
     * @return el número total de filas cargadas
     */
    int filasTotales() { return modeloTabla.getRowCount(); }

    /**
     * Devuelve cuántas consultas SQL ha ejecutado la ventana desde que se abrió.
     *
     * @return el número de consultas ejecutadas
     */
    int consultasEjecutadas() { return db.getConsultasEjecutadas(); }
}
