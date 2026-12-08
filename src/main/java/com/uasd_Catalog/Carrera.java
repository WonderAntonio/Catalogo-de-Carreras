package com.uasd_Catalog;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Representa una carrera del catálogo de la UASD junto con la facultad y la
 * escuela a la que pertenece.
 *
 * <p>Además de los datos originales, cada instancia guarda una copia
 * normalizada de sus textos (sin tildes y en minúsculas). Esto permite buscar
 * en memoria sin volver a consultar la base de datos, y que la búsqueda ignore
 * mayúsculas y acentos igual que lo hacía el {@code LIKE} de MySQL.</p>
 *
 * <p>La clase es inmutable: todos sus campos son {@code final}.</p>
 */
public final class Carrera {

    /** Identificador único de la carrera en la tabla {@code carreras}. */
    private final int id;

    /** Nombre de la facultad a la que pertenece la carrera. */
    private final String facultad;

    /** Nombre de la escuela a la que pertenece la carrera. */
    private final String escuela;

    /** Código del plan de estudios (columna {@code codigo_plan}). */
    private final String codigoPlan;

    /** Nombre de la carrera. */
    private final String nombre;

    /**
     * Campos de búsqueda ya normalizados, en este orden: facultad, escuela,
     * código de plan y nombre de la carrera.
     */
    private final String[] camposNormalizados;

    /**
     * Crea una carrera y precalcula los textos normalizados usados en la búsqueda.
     *
     * @param id         identificador de la carrera
     * @param facultad   nombre de la facultad
     * @param escuela    nombre de la escuela
     * @param codigoPlan código del plan de estudios
     * @param nombre     nombre de la carrera
     */
    public Carrera(int id, String facultad, String escuela, String codigoPlan, String nombre) {
        this.id = id;
        this.facultad = facultad;
        this.escuela = escuela;
        this.codigoPlan = codigoPlan;
        this.nombre = nombre;
        this.camposNormalizados = new String[] {
            normalizar(facultad), normalizar(escuela), normalizar(codigoPlan), normalizar(nombre)
        };
    }

    /**
     * Devuelve el identificador de la carrera.
     *
     * @return el identificador único de la carrera
     */
    public int getId() { return id; }

    /**
     * Devuelve el nombre de la facultad.
     *
     * @return el nombre de la facultad de la carrera
     */
    public String getFacultad() { return facultad; }

    /**
     * Devuelve el nombre de la escuela.
     *
     * @return el nombre de la escuela de la carrera
     */
    public String getEscuela() { return escuela; }

    /**
     * Devuelve el código del plan de estudios.
     *
     * @return el código del plan de la carrera
     */
    public String getCodigoPlan() { return codigoPlan; }

    /**
     * Devuelve el nombre de la carrera.
     *
     * @return el nombre de la carrera
     */
    public String getNombre() { return nombre; }

    /**
     * Indica si la carrera coincide con el texto buscado.
     *
     * <p>Equivale a la condición SQL original
     * {@code f.nombre LIKE ? OR e.nombre LIKE ? OR c.nombre LIKE ? OR c.codigo_plan LIKE ?}:
     * basta con que el texto aparezca en cualquiera de los cuatro campos
     * (facultad, escuela, código de plan o nombre).</p>
     *
     * @param consultaNormalizada texto a buscar, ya procesado con {@link #normalizar(String)}
     * @return {@code true} si la consulta está vacía o aparece en alguno de los campos;
     *         {@code false} en caso contrario
     */
    public boolean coincide(String consultaNormalizada) {
        if (consultaNormalizada.isEmpty()) {
            return true;
        }
        for (String campo : camposNormalizados) {
            if (campo.contains(consultaNormalizada)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Convierte un texto a minúsculas y le quita los acentos y demás marcas
     * diacríticas, de modo que, por ejemplo, {@code "Ingeniería"} y
     * {@code "ingenieria"} den el mismo resultado.
     *
     * @param texto texto a normalizar; puede ser {@code null}
     * @return el texto normalizado, o una cadena vacía si {@code texto} es {@code null}
     */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }
}
