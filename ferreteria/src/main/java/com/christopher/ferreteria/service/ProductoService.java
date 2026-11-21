package com.christopher.ferreteria.service;

import com.christopher.ferreteria.model.Producto;
import com.christopher.ferreteria.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class ProductoService {

    private final ProductoRepository repo;

    public ProductoService(ProductoRepository repo) {
        this.repo = repo;
    }

    public List<Producto> listar() { return repo.findByActivoTrueOrderByNombre(); }

    public List<Producto> buscar(String texto) { return repo.buscar(texto); }

    public List<Producto> porCategoria(Long categoriaId) {
        return repo.findByActivoTrueAndCategoriaIdOrderByNombre(categoriaId);
    }

    public List<Producto> stockBajo() { return repo.buscarStockBajo(); }

    public Producto obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + id));
    }

    /** true si otro producto ya usa ese código. */
    public boolean codigoDuplicado(Producto p) {
        Optional<Producto> existente = repo.findByCodigo(p.getCodigo());
        return existente.isPresent() && !existente.get().getId().equals(p.getId());
    }

    public void guardar(Producto p) { repo.save(p); }

    public void actualizarStock(Long id, int stock) {
        Producto p = obtener(id);
        p.setStock(stock);
        repo.save(p);
    }

    /** Baja lógica: se conserva el registro para no romper ventas y compras futuras. */
    public void eliminar(Long id) {
        Producto p = obtener(id);
        p.setActivo(false);
        repo.save(p);
    }

    public long contar() { return listar().size(); }

    public int stockTotal() { return listar().stream().mapToInt(Producto::getStock).sum(); }
}
