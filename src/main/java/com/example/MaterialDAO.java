package com.example;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import java.util.function.Function;

public class MaterialDAO {

    private final EntityManagerFactory fabrica;

    public MaterialDAO(EntityManagerFactory fabrica) {
        this.fabrica = fabrica;
    }

    // Bloque común: abre gestor, begin, commit y rollback si hay error.
    private <T> T enTransaccion(Function<EntityManager, T> tarea) {
        try (EntityManager em = fabrica.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                T resultado = tarea.apply(em);
                tx.commit();
                return resultado;
            } catch (RuntimeException error) {
                if (tx.isActive()) tx.rollback();
                throw error;
            }
        }
    }

    // ---------------- CRUD de materiales ----------------

    public Integer insertar(String nombre, int stock) {
        Material m = new Material(nombre, stock);
        enTransaccion(em -> {
            em.persist(m);
            return null;
        });
        return m.getId();
    }

    public Material buscarPorId(int id) {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.find(Material.class, id);
        }
    }

    public List<Material> listarTodos() {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.createQuery(
                    "SELECT m FROM Material m ORDER BY m.id", Material.class).getResultList();
        }
    }

    public boolean cambiarStock(int id, int nuevoStock) {
        return enTransaccion(em -> {
            Material m = em.find(Material.class, id);
            if (m == null) return false;
            // La entidad está gestionada: Hibernate sincroniza el cambio al hacer commit.
            m.setStock(nuevoStock);
            return true;
        });
    }

    public boolean eliminar(int id) {
        return enTransaccion(em -> {
            Material m = em.find(Material.class, id);
            if (m == null) return false;
            em.remove(m);
            return true;
        });
    }

    // ---------------- Categorías ----------------

    public List<Categoria> listarCategorias() {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.createQuery(
                    "SELECT c FROM Categoria c ORDER BY c.nombre", Categoria.class).getResultList();
        }
    }

    public boolean asignarCategoria(int idMaterial, int idCategoria) {
        return enTransaccion(em -> {
            Material m = em.find(Material.class, idMaterial);
            Categoria c = em.find(Categoria.class, idCategoria);
            if (m == null || c == null) return false;
            m.setCategoria(c);
            return true;
        });
    }

    // ---------------- Ampliación: filtro JPQL por categoría ----------------

    /**
     * Ampliación: filtro JPQL por categoría con un parámetro.
     * JPQL consulta la ENTIDAD Material y su atributo categoria,
     * no la tabla materiales ni la columna categoria_id.
     */
    public List<Material> listarPorCategoria(int idCategoria) {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.createQuery(
                            "SELECT m FROM Material m "
                                    + "WHERE m.categoria.id = :idCategoria "
                                    + "ORDER BY m.id", Material.class)
                    .setParameter("idCategoria", idCategoria)
                    .getResultList();
        }
    }

    // ---------------- SQL nativo ----------------

    public List<?> listarStockBajo(int maximo) {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.createNativeQuery(
                            "SELECT id, nombre, stock FROM materiales "
                                    + "WHERE stock <= ? ORDER BY stock, id")
                    .setParameter(1, maximo)
                    .getResultList();
        }
    }

    // ---------------- Rollback ----------------

    public boolean simularCambioConRollback(int id, int temporal) {
        try (EntityManager em = fabrica.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                Material m = em.find(Material.class, id);
                if (m == null) return false;
                m.setStock(temporal);
                em.flush();                 // envía el UPDATE, sin confirmar
                return true;
            } finally {
                if (tx.isActive()) tx.rollback();   // deshace el cambio
            }
        }
    }
}
