package com.uasd_Catalog;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Prueba de rendimiento que compara el comportamiento ORIGINAL de la aplicación
 * con el OPTIMIZADO sobre una sesión típica de uso: cargar el catálogo, escribir
 * "ingenieria" letra por letra en el buscador y filtrar por una facultad.
 *
 * <p>Para cada versión se miden el número de consultas SQL, el número de
 * conexiones abiertas y el tiempo total (se reporta la mediana de varias
 * repeticiones).</p>
 *
 * <p>Se ejecuta con las mismas variables de entorno que la aplicación
 * ({@code UASD_DB_URL}, {@code UASD_DB_USER} y {@code UASD_DB_PASSWORD}):</p>
 * <pre>
 * mvn compile exec:java -Dexec.mainClass=com.uasd_Catalog.Benchmark
 * </pre>
 *
 * <p>Los tiempos dependen del equipo y de la versión de MySQL; el número de
 * consultas y de conexiones no.</p>
 */
public class Benchmark {

    /** Texto que se escribe, letra por letra, durante la sesión simulada. */
    private static final String TEXTO = "ingenieria";

    /** Veces que se repite la sesión simulada para calcular la mediana. */
    private static final int REPETICIONES = 30;

    // --- SQL del código original ---

    /** Consulta original que cargaba la lista de facultades para el combo. */
    private static final String SQL_FACULTADES = "SELECT DISTINCT nombre FROM facultades ORDER BY nombre";
    /** Consulta original que filtraba las carreras por facultad. */
    private static final String SQL_FILTRAR = """
            SELECT c.id, f.nombre AS facultad, e.nombre AS escuela, c.codigo_plan, c.nombre AS carrera
            FROM facultades f JOIN escuelas e ON e.facultad_id = f.id JOIN carreras c ON c.escuela_id = e.id
            WHERE f.nombre = ? ORDER BY e.nombre, c.nombre
            """;
    /** Consulta original que se ejecutaba con cada tecla pulsada en el buscador. */
    private static final String SQL_BUSCAR = """
            SELECT c.id, f.nombre AS facultad, e.nombre AS escuela, c.codigo_plan, c.nombre AS carrera
            FROM facultades f JOIN escuelas e ON e.facultad_id = f.id JOIN carreras c ON c.escuela_id = e.id
            WHERE f.nombre LIKE ? OR e.nombre LIKE ? OR c.nombre LIKE ? OR c.codigo_plan LIKE ?
            ORDER BY f.nombre, e.nombre, c.nombre
            """;

    /** URL JDBC de la base de datos, leída de {@code UASD_DB_URL} (o la de por defecto). */
    private static String url;

    /** Usuario de la base de datos, leído de {@code UASD_DB_USER}. */
    private static String usuario;

    /** Contraseña de la base de datos, leída de {@code UASD_DB_PASSWORD}. */
    private static String password;

    /**
     * Ejecuta la comparación y muestra los resultados por consola.
     *
     * @param args argumentos de línea de comandos (no se usan)
     * @throws Exception si falla la conexión o alguna consulta
     */
    public static void main(String[] args) throws Exception {
        url = env("UASD_DB_URL", CatalogoDB.URL_POR_DEFECTO);
        usuario = env("UASD_DB_USER", "root");
        password = env("UASD_DB_PASSWORD", "");

        int registros = contarRegistros();
        System.out.println("Registros en el catalogo (JOIN carreras-escuelas-facultades): " + registros);
        System.out.println("Sesion simulada: carga inicial + " + TEXTO.length() + " teclas de busqueda + 1 filtro por facultad");
        System.out.println("Repeticiones: " + REPETICIONES + " (se reporta la mediana)\n");

        // Calentamiento: las primeras ejecuciones se descartan para no medir la carga inicial de la JVM.
        for (int i = 0; i < 5; i++) { original(); optimizado(); }

        List<Long> tOrig = new ArrayList<>(), tOpt = new ArrayList<>();
        int[] cOrig = null, cOpt = null;
        for (int i = 0; i < REPETICIONES; i++) {
            long t0 = System.nanoTime(); cOrig = original(); tOrig.add(System.nanoTime() - t0);
            t0 = System.nanoTime();      cOpt = optimizado(); tOpt.add(System.nanoTime() - t0);
        }
        // mo = mediana del original; mp = mediana del optimizado (en milisegundos).
        double mo = mediana(tOrig), mp = mediana(tOpt);

        System.out.printf("%-12s consultas=%2d conexiones=%2d  tiempo=%8.2f ms%n", "ORIGINAL", cOrig[0], cOrig[1], mo);
        System.out.printf("%-12s consultas=%2d conexiones=%2d  tiempo=%8.2f ms%n", "OPTIMIZADO", cOpt[0], cOpt[1], mp);
        System.out.printf("%nReduccion de consultas: %.0f%%   Reduccion de tiempo: %.0f%% (%.1fx mas rapido)%n",
                100.0 * (cOrig[0] - cOpt[0]) / cOrig[0], 100.0 * (mo - mp) / mo, mo / mp);
    }

    /**
     * Simula la sesión con el comportamiento original: una conexión nueva por
     * cada operación y una consulta SQL por cada tecla pulsada.
     *
     * @return un arreglo con dos valores: {@code [consultas, conexiones]}
     * @throws Exception si falla la conexión o alguna consulta
     */
    private static int[] original() throws Exception {
        int consultas = 0, conexiones = 0;
        String primeraFacultad;

        try (Connection c = DriverManager.getConnection(url, usuario, password);
             Statement s = c.createStatement(); ResultSet rs = s.executeQuery(SQL_FACULTADES)) {
            conexiones++; consultas++;
            rs.next(); primeraFacultad = rs.getString(1);
            while (rs.next()) { rs.getString(1); }
        }
        try (Connection c = DriverManager.getConnection(url, usuario, password);
             Statement s = c.createStatement(); ResultSet rs = s.executeQuery(CatalogoDB.SQL_TODAS_CARRERAS)) {
            conexiones++; consultas++;
            leer(rs);
        }
        for (int i = 1; i <= TEXTO.length(); i++) {
            String like = "%" + TEXTO.substring(0, i) + "%";
            try (Connection c = DriverManager.getConnection(url, usuario, password);
                 PreparedStatement p = c.prepareStatement(SQL_BUSCAR)) {
                conexiones++; consultas++;
                for (int k = 1; k <= 4; k++) p.setString(k, like);
                try (ResultSet rs = p.executeQuery()) { leer(rs); }
            }
        }
        try (Connection c = DriverManager.getConnection(url, usuario, password);
             PreparedStatement p = c.prepareStatement(SQL_FILTRAR)) {
            conexiones++; consultas++;
            p.setString(1, primeraFacultad);
            try (ResultSet rs = p.executeQuery()) { leer(rs); }
        }
        return new int[] {consultas, conexiones};
    }

    /**
     * Simula la sesión con el comportamiento optimizado: una sola conexión, una
     * sola consulta y todo el filtrado en memoria.
     *
     * @return un arreglo con dos valores: {@code [consultas, conexiones]}
     * @throws Exception si falla la conexión o la consulta
     */
    private static int[] optimizado() throws Exception {
        List<Carrera> catalogo;
        try (CatalogoDB db = new CatalogoDB()) {
            catalogo = db.cargarCatalogo();
            for (int i = 1; i <= TEXTO.length(); i++) {
                String q = Carrera.normalizar(TEXTO.substring(0, i));
                int n = 0;
                for (Carrera c : catalogo) if (c.coincide(q)) n++;
            }
            String fac = catalogo.get(0).getFacultad();
            int n = 0;
            for (Carrera c : catalogo) if (c.getFacultad().equals(fac)) n++;
            return new int[] {db.getConsultasEjecutadas(), db.getConexionesAbiertas()};
        }
    }

    /**
     * Recorre un resultado leyendo las cinco columnas de cada fila, igual que lo
     * hacía la aplicación al llenar la tabla.
     *
     * @param rs resultado de una consulta del catálogo
     * @return el número de filas leídas
     * @throws Exception si falla la lectura
     */
    private static int leer(ResultSet rs) throws Exception {
        int n = 0;
        while (rs.next()) { rs.getInt(1); rs.getString(2); rs.getString(3); rs.getString(4); rs.getString(5); n++; }
        return n;
    }

    /**
     * Cuenta los registros que devuelve el catálogo (el {@code JOIN} de las tres tablas).
     *
     * @return el número de carreras del catálogo
     * @throws Exception si falla la conexión o la consulta
     */
    private static int contarRegistros() throws Exception {
        try (Connection c = DriverManager.getConnection(url, usuario, password);
             Statement s = c.createStatement(); ResultSet rs = s.executeQuery(CatalogoDB.SQL_TODAS_CARRERAS)) {
            return leer(rs);
        }
    }

    /**
     * Calcula la mediana de una lista de tiempos.
     *
     * @param nanos tiempos medidos, en nanosegundos
     * @return la mediana, en milisegundos
     */
    private static double mediana(List<Long> nanos) {
        List<Long> o = new ArrayList<>(nanos);
        Collections.sort(o);
        return o.get(o.size() / 2) / 1_000_000.0;
    }

    /**
     * Lee una variable de entorno.
     *
     * @param k nombre de la variable
     * @param d valor por defecto si la variable no existe o está vacía
     * @return el valor de la variable, o {@code d} si no está definida
     */
    private static String env(String k, String d) {
        String v = System.getenv(k);
        return (v == null || v.isEmpty()) ? d : v;
    }
}
