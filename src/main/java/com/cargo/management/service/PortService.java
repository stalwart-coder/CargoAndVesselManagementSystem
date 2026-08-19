package com.cargo.management.service;

import com.cargo.management.dao.PortDao;
import com.cargo.management.model.Port;

import java.util.List;
import java.util.Optional;

public class PortService {
    private final PortDao portDao;

    public PortService() {
        this(new PortDao());
    }

    public PortService(PortDao portDao) {
        this.portDao = portDao;
    }

    public List<Port> listPorts() {
        return portDao.findAll();
    }

    public Port findPortById(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Port id must be positive");
        }
        return portDao.findById(id)
                .orElseThrow(() -> new ValidationException("Port not found with id: " + id));
    }

    public Optional<Port> findPort(long id) {
        return portDao.findById(id);
    }

    public Port createPort(Port port) {
        validatePort(port);
        return portDao.create(port);
    }

    public boolean updatePort(Port port) {
        if (port.getId() == null || port.getId() <= 0) {
            throw new ValidationException("Port id is required");
        }
        validatePort(port);
        return portDao.update(port);
    }

    public boolean deletePort(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Port id must be positive");
        }
        return portDao.delete(id);
    }

    public List<Port> searchPorts(String name, String country, String unLocode) {
        return portDao.search(name, country, unLocode);
    }

    private void validatePort(Port port) {
        if (port == null) {
            throw new ValidationException("Port is required");
        }
        if (port.getPortName() == null || port.getPortName().isBlank()) {
            throw new ValidationException("Port name is required");
        }
        if (port.getCountry() == null || port.getCountry().isBlank()) {
            throw new ValidationException("Country is required");
        }
        if (port.getCity() == null || port.getCity().isBlank()) {
            throw new ValidationException("City is required");
        }
        if (port.getUnLocode() == null || port.getUnLocode().isBlank()) {
            throw new ValidationException("UN/LOCODE is required");
        }
        if (port.getStatus() == null) {
            throw new ValidationException("Port status is required");
        }
    }
}