package com.uasd_Catalog;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Capa de acceso a datos de la aplicación.
 *
 * <p>Reutiliza una sola conexión a MySQL y carga el catálogo completo con una
 * única consulta; el filtrado y la búsqueda se hacen después en memoria
 * (ver {@link Carrera#coincide(String)}).</p>
 *
 * <p>Las credenciales no están escritas en el código. Se leen de estas
 * variables de entorno:</p>
 * <ul>
 *   <li>{@code UASD_DB_URL}: URL JDBC (opcional, ver {@link #URL_POR_DEFECTO}).</li>
 *   <li>{@code UASD_DB_USER}: usuario (opcional, por defecto {@code root}).</li>
 *   <li>{@code UASD_DB_PASSWORD}: contraseña (por defecto vacía).</li>
 * </ul>
 *
 * <p>Los métodos públicos están sincronizados porque la carga se ejecuta en un
 * hilo distinto al de la interfaz gráfica. Para liberar la conexión, cierre la
 * instancia con {@link #close()} o úsela dentro de un bloque
 * {@code try-with-resources}.</p>
 */
public class CatalogoDB implements AutoCloseable {

    /** URL JDBC que se usa cuando no se define {@code UASD_DB_URL}. */
    static final String URL_POR_DEFECTO =
            "jdbc:mysql://localhost:3306/uasd_catalog?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";

    /**
     * Consulta que trae todo el catálogo ya ordenado, uniendo las tres tablas:
     * facultades, escuelas y carreras.
     */
    static final String SQL_TODAS_CARRERAS = """
            SELECT c.id, f.nombre AS facultad, e.nombre AS escuela,
                   c.codigo_plan, c.nombre AS carrera
            FROM facultades f
            JOIN escuelas e ON e.facultad_id = f.id
            JOIN carreras c ON c.escuela_id = e.id
            ORDER BY f.nombre, e.nombre, c.nombre
            """;

    /** URL JDBC efectiva de la conexión. */
    private final String url;

    /** Usuario de la base de datos. */
    private final String usuario;

    /** Contraseña de la base de datos. */
    private final String password;

    /** Conexión reutilizable; es {@code null} hasta que se necesita por primera vez. */
    private Connection conexion;

    /** Cantidad de consultas ejecutadas (usada por las pruebas de rendimiento). */
    private int consultasEjecutadas;

    /** Cantidad de conexiones abiertas (usada por las pruebas de rendimiento). */
    private int conexionesAbiertas;

    /**
     * Crea el acceso a datos leyendo la configuración de las variables de
     * entorno. No abre ninguna conexión todavía.
     */
    public CatalogoDB() {
        this.url = variable("UASD_DB_URL", URL_POR_DEFECTO);
        this.usuario = variable("UASD_DB_USER", "root");
        this.password = variable("UASD_DB_PASSWORD", "");
    }

    /**
     * Lee una variable de entorno.
     *
     * @param nombre    nombre de la variable
     * @param porDefecto valor a usar si la variable no existe o está vacía
     * @return el valor de la variable, o {@code porDefecto} si no está definida
     */
    private static String variable(String nombre, String porDefecto) {
        String valor = System.getenv(nombre);
        return (valor == null || valor.isEmpty()) ? porDefecto : valor;
    }

    /**
     * Devuelve la conexión abierta; solo crea una nueva si todavía no existe
     * o si dejó de ser válida.
     *
     * @return una conexión lista para usar
     * @throws SQLException si no se puede establecer la conexión
     */
    private Connection conexion() throws SQLException {
        if (conexion == null || conexion.isClosed() || !conexion.isValid(2)) {
            conexion = DriverManager.getConnection(url, usuario, password);
            conexionesAbiertas++;
        }
        return conexion;
    }

    /**
     * Carga todo el catálogo con una sola consulta (un {@code JOIN} de tres
     * tablas). Es la única consulta a la base de datos que necesita la
     * aplicación durante una sesión.
     *
     * @return la lista de carreras, ordenada por facultad, escuela y nombre
     * @throws SQLException si falla la conexión o la consulta
     */
    public synchronized List<Carrera> cargarCatalogo() throws SQLException {
        List<Carrera> resultado = new ArrayList<>();
        try (Statement stmt = conexion().createStatement();
             ResultSet rs = stmt.executeQuery(SQL_TODAS_CARRERAS)) {
            consultasEjecutadas++;
            while (rs.next()) {
                resultado.add(new Carrera(
                        rs.getInt("id"),
                        rs.getString("facultad"),
                        rs.getString("escuela"),
                        rs.getString("codigo_plan"),
                        rs.getString("carrera")));
            }
        }
        return resultado;
    }

    /**
     * Indica cuántas consultas se han ejecutado con esta instancia.
     *
     * @return el número de consultas ejecutadas
     */
    public synchronized int getConsultasEjecutadas() {
        return consultasEjecutadas;
    }

    /**
     * Indica cuántas conexiones se han abierto con esta instancia.
     *
     * @return el número de conexiones abiertas
     */
    public synchronized int getConexionesAbiertas() {
        return conexionesAbiertas;
    }

    /**
     * Cierra la conexión si está abierta. Es seguro llamarlo varias veces.
     */
    @Override
    public synchronized void close() {
        if (conexion != null) {
            try {
                conexion.close();
            } catch (SQLException ignored) {
                // se está cerrando la aplicación
            }
            conexion = null;
        }
    }
}
