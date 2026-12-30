package com.safedata.sdr.solicitudes.repository;

import com.safedata.sdr.solicitudes.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClienteRepository extends JpaRepository<Cliente, String> {

    List<Cliente> findAllByOrderByNombreAsc();
}