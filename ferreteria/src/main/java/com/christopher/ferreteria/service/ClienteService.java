package com.christopher.ferreteria.service;

import com.christopher.ferreteria.model.Cliente;
import com.christopher.ferreteria.repository.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.validation.BindingResult;
import java.util.List;
import java.util.Optional;

@Service
public class ClienteService {

    private final ClienteRepository repo;

    public ClienteService(ClienteRepository repo) {
        this.repo = repo;
    }

    public List<Cliente> listar() { return repo.findByActivoTrueOrderByNombre(); }

    public List<Cliente> buscar(String texto) { return repo.buscar(texto); }

    public Cliente obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado: " + id));
    }

    /** Reglas extra del documento: DNI = 8 dígitos, RUC = 11 dígitos, y que no se repita. */
    public void validarDocumento(Cliente c, BindingResult result) {
        if (c.getNumeroDocumento() == null || result.hasFieldErrors("numeroDocumento")
                || result.hasFieldErrors("tipoDocumento")) {
            return;
        }
        if (Cliente.DNI.equals(c.getTipoDocumento()) && c.getNumeroDocumento().length() != 8) {
            result.rejectValue("numeroDocumento", "longitud", "El DNI debe tener 8 dígitos");
        } else if (Cliente.RUC.equals(c.getTipoDocumento()) && c.getNumeroDocumento().length() != 11) {
            result.rejectValue("numeroDocumento", "longitud", "El RUC debe tener 11 dígitos");
        } else if (documentoDuplicado(c)) {
            result.rejectValue("numeroDocumento", "duplicado", "Ya existe un cliente con ese documento");
        }
    }

    private boolean documentoDuplicado(Cliente c) {
        Optional<Cliente> existente = repo.findByNumeroDocumento(c.getNumeroDocumento());
        return existente.isPresent() && !existente.get().getId().equals(c.getId());
    }

    public Cliente guardar(Cliente c) { return repo.save(c); }

    /** Baja lógica: se conserva el registro para no romper ventas y proformas anteriores. */
    public void eliminar(Long id) {
        Cliente c = obtener(id);
        c.setActivo(false);
        repo.save(c);
    }
}
