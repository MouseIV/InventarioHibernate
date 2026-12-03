package com.example;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import java.util.List;

public class CategoriaDAO {

    private final EntityManagerFactory fabrica;

    public CategoriaDAO(EntityManagerFactory fabrica) {
        this.fabrica = fabrica;
    }

    public Integer insertar(String nombre) {
        Categoria c = new Categoria(nombre);
        try (EntityManager em = fabrica.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                em.persist(c);
                tx.commit();
                return c.getId();
            } catch (RuntimeException e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }
        }
    }

    public List<Categoria> listarTodas() {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.createQuery(
                    "SELECT c FROM Categoria c ORDER BY c.nombre", Categoria.class)
                    .getResultList();
        }
    }

    public Categoria buscarPorId(int id) {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.find(Categoria.class, id);
        }
    }

    public boolean borrar(int id) {
        try (EntityManager em = fabrica.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                Categoria c = em.find(Categoria.class, id);
                if (c == null) return false;
                em.remove(c);
                tx.commit();
                return true;
            } catch (RuntimeException e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }
        }
    }

    /**
     * Prueba: si intentas insertar una categoría con nombre repetido,
     * lanzará PersistenceException porque hay UNIQUE en la columna.
     */
    public static void probarNombreDuplicado(EntityManagerFactory fabrica) {
        CategoriaDAO dao = new CategoriaDAO(fabrica);
        try {
            System.out.println("Intentando insertar 'Periféricos' otra vez...");
            dao.insertar("Periféricos");
            System.out.println("ERROR: No debería haber insertado");
        } catch (PersistenceException e) {
            System.out.println("Correcto: PersistenceException por duplicado UNIQUE");
            System.out.println("  Mensaje: " + e.getMessage());
        }
    }
}