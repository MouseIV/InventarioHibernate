package com.example;

import java.util.Scanner;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

public class Main {

    public static void main(String[] args) {
        try (EntityManagerFactory fabrica =
                     Persistence.createEntityManagerFactory("inventarioPU");
             Scanner sc = new Scanner(System.in)) {

            MaterialDAO dao = new MaterialDAO(fabrica);
            CategoriaDAO daoCategorias = new CategoriaDAO(fabrica);

            while (true) {
                System.out.println("""
                                   \n1 Alta
                                   \n2 Buscar 
                                   \n3 Listar 
                                   \n4 Cambiar stock
                                   \n5 Borrar 
                                   \n6 Categorías 
                                   \n7 Asignar categorías
                                   \n8 Stock bajo 
                                   \n9 Prueba rollback 
                                   \n10 Alta de categorías (ampliación)
                                   \n11 Filtrar por categorías (ampliación, JPQL)
                                   \n
                                   \n0 Salir""");

                int opcion = leerNumero(sc, "Opción", 0);
                if (opcion == 0) break;

                try {
                    switch (opcion) {
                        case 1 -> {
                            System.out.print("Nombre: ");
                            String nombre = sc.nextLine().trim();
                            if (nombre.isEmpty())
                                throw new IllegalArgumentException("El nombre no puede estar vacío.");
                            int stock = leerNumero(sc, "Stock", 0);
                            System.out.println("ID: " + dao.insertar(nombre, stock));
                        }
                        case 2 -> mostrar(dao.buscarPorId(id(sc)));
                        case 3 -> dao.listarTodos().forEach(Main::mostrar);
                        case 4 ->
                                mensaje(dao.cambiarStock(id(sc), leerNumero(sc, "Nuevo stock", 0)));
                        case 5 -> mensaje(dao.eliminar(id(sc)));
                        case 6 -> dao.listarCategorias().forEach(
                                c -> System.out.println(c.getId() + " " + c.getNombre()));
                        case 7 ->
                                mensaje(dao.asignarCategoria(id(sc), leerNumero(sc, "ID de categoría", 1)));
                        case 8 -> stockBajo(sc, dao);
                        case 9 -> probarRollback(sc, dao);
                        case 10 -> altaCategoria(sc, daoCategorias);
                        case 11 -> filtrarPorCategoria(sc, dao);
                        default -> System.out.println("Opción desconocida.");
                    }
                } catch (IllegalArgumentException | PersistenceException e) {
                    System.out.println("No se pudo completar: " + e.getMessage());
                }
            }
        }
    }

    // ---------------- Métodos auxiliares ----------------

    private static int leerNumero(Scanner sc, String texto, int minimo) {
        while (true) {
            System.out.print(texto + ": ");
            try {
                int n = Integer.parseInt(sc.nextLine().trim());
                if (n >= minimo) return n;
            } catch (NumberFormatException ignored) {
            }
            System.out.println("Introduce un entero >= " + minimo);
        }
    }

    private static int id(Scanner sc) {
        return leerNumero(sc, "ID", 1);
    }

    private static void mostrar(Material m) {
        if (m == null) System.out.println("No encontrado.");
        else System.out.printf("%d %s (stock %d)%n", m.getId(), m.getNombre(), m.getStock());
    }

    private static void mensaje(boolean ok) {
        System.out.println(ok ? "Operación realizada." : "ID no encontrado.");
    }

    private static void stockBajo(Scanner sc, MaterialDAO dao) {
        int maximo = leerNumero(sc, "Stock máximo incluido", 0);
        for (Object fila : dao.listarStockBajo(maximo)) {
            Object[] datos = (Object[]) fila;
            // SELECT devuelve [id, nombre, stock]
            System.out.printf("%s %s (stock %s)%n", datos[0], datos[1], datos[2]);
        }
    }

    private static void probarRollback(Scanner sc, MaterialDAO dao) {
        int id = id(sc);
        Material antes = dao.buscarPorId(id);
        if (antes == null) {
            mostrar(null);
            return;
        }
        int temporal = leerNumero(sc, "Stock temporal distinto", 0);
        if (temporal == antes.getStock())
            throw new IllegalArgumentException("Usa un stock distinto.");

        dao.simularCambioConRollback(id, temporal);
        // Después del rollback, el stock sigue igual.
        mostrar(dao.buscarPorId(id));
    }

    // ---------------- Ampliaciones ----------------

    /**
     * Ampliación 1: alta de categorías con persist().
     * Al repetir un nombre, la restricción UNIQUE de la tabla categorías
     * provoca una PersistenceException que se muestra por consola.
     */
    private static void altaCategoria(Scanner sc, CategoriaDAO daoCategorias) {
        System.out.print("Nombre de la categoría: ");
        String nombre = sc.nextLine().trim();
        if (nombre.isEmpty())
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        try {
            System.out.println("ID: " + daoCategorias.insertar(nombre));
        } catch (PersistenceException e) {
            System.out.println("No se pudo crear la categoría (¿nombre repetido?): " + e.getMessage());
        }
    }

    /**
     * Ampliación 2: filtro JPQL por categoría con un parámetro.
     * JPQL consulta la entidad Material (m.categoria.id);
     * el SQL nativo obligatorio consulta la tabla materiales (stock <= ?).
     */
    private static void filtrarPorCategoria(Scanner sc, MaterialDAO dao) {
        int idCategoria = leerNumero(sc, "ID de categoría", 1);
        // Comprobamos que la categoría exista antes de filtrar:
        boolean existe = dao.listarCategorias().stream()
                .anyMatch(cat -> cat.getId() == idCategoria);
        if (!existe) {
            System.out.println("ID de categoría no encontrado.");
            return;
        }
        System.out.println("Materiales de la categoría " + idCategoria + ":");
        java.util.List<Material> lista = dao.listarPorCategoria(idCategoria);
        if (lista.isEmpty()) System.out.println("(ninguno)");
        lista.forEach(Main::mostrar);
    }
}