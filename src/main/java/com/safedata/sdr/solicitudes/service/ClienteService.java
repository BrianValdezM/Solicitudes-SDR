package com.safedata.sdr.solicitudes.service;

import com.safedata.sdr.solicitudes.model.Cliente;
import com.safedata.sdr.solicitudes.repository.ClienteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    public List<Cliente> listarTodos() {
        return clienteRepository.findAllByOrderByNombreAsc();
    }
}