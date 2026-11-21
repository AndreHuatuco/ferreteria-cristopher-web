package com.christopher.ferreteria.service;

import com.christopher.ferreteria.model.Proveedor;
import com.christopher.ferreteria.repository.ProveedorRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class ProveedorService {

    private final ProveedorRepository repo;

    public ProveedorService(ProveedorRepository repo) {
        this.repo = repo;
    }

    public List<Proveedor> listar() { return repo.findByActivoTrueOrderByRazonSocial(); }

    public List<Proveedor> buscar(String texto) { return repo.buscar(texto); }

    public Proveedor obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado: " + id));
    }

    public boolean rucDuplicado(Proveedor p) {
        Optional<Proveedor> existente = repo.findByRuc(p.getRuc());
        return existente.isPresent() && !existente.get().getId().equals(p.getId());
    }

    public void guardar(Proveedor p) { repo.save(p); }

    public void eliminar(Long id) {
        Proveedor p = obtener(id);
        p.setActivo(false);
        repo.save(p);
    }

    public long contar() { return listar().size(); }
}
