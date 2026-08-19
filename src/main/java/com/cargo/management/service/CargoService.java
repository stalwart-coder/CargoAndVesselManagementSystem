package com.cargo.management.service;

import com.cargo.management.dao.CargoDao;
import com.cargo.management.model.Cargo;
import com.cargo.management.model.CargoStatus;
import com.cargo.management.model.CargoType;

import java.math.BigDecimal;
import java.util.List;

public class CargoService {
    private final CargoDao cargoDao;

    public CargoService() {
        this(new CargoDao());
    }

    public CargoService(CargoDao cargoDao) {
        this.cargoDao = cargoDao;
    }

    public List<Cargo> listCargo() {
        return cargoDao.findAll();
    }

    public Cargo findCargoById(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Cargo id must be positive");
        }
        return cargoDao.findById(id)
                .orElseThrow(() -> new ValidationException("Cargo not found with id: " + id));
    }

    public Cargo createCargo(Cargo cargo) {
        validateCargo(cargo);
        if (cargo.getCargoStatus() == null) {
            cargo.setCargoStatus(CargoStatus.REGISTERED);
        }
        return cargoDao.create(cargo);
    }

    public boolean updateCargo(Cargo cargo) {
        if (cargo.getId() == null || cargo.getId() <= 0) {
            throw new ValidationException("Cargo id is required");
        }
        validateCargo(cargo);
        return cargoDao.update(cargo);
    }

    public boolean deleteCargo(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Cargo id must be positive");
        }
        return cargoDao.delete(id);
    }

    public List<Cargo> searchCargo(String name, CargoType type, CargoStatus status) {
        return cargoDao.search(name, type, status);
    }

    public List<Cargo> findUnassignedCargoByCustomer(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new ValidationException("Customer id must be positive");
        }
        return cargoDao.findAll().stream()
                .filter(c -> c.getCustomerId().equals(customerId))
                .filter(c -> c.getShipmentId() == null)
                .toList();
    }

    public boolean updateStatus(long cargoId, CargoStatus status) {
        if (cargoId <= 0) {
            throw new ValidationException("Cargo id must be positive");
        }
        if (status == null) {
            throw new ValidationException("Cargo status is required");
        }
        return cargoDao.updateStatus(cargoId, status);
    }

    private void validateCargo(Cargo cargo) {
        if (cargo == null) {
            throw new ValidationException("Cargo is required");
        }
        if (cargo.getCargoName() == null || cargo.getCargoName().isBlank()) {
            throw new ValidationException("Cargo name is required");
        }
        if (cargo.getCargoType() == null) {
            throw new ValidationException("Cargo type is required");
        }
        if (cargo.getWeight() == null || cargo.getWeight().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Cargo weight must be greater than zero");
        }
        if (cargo.getQuantity() <= 0) {
            throw new ValidationException("Cargo quantity must be greater than zero");
        }
        requirePositive(cargo.getSourcePortId(), "Source port is required");
        requirePositive(cargo.getDestinationPortId(), "Destination port is required");
        requirePositive(cargo.getCustomerId(), "Customer is required");
        if (cargo.getSourcePortId().equals(cargo.getDestinationPortId())) {
            throw new ValidationException("Source and destination ports must be different");
        }
    }

    private void requirePositive(Long value, String message) {
        if (value == null || value <= 0) {
            throw new ValidationException(message);
        }
    }
}