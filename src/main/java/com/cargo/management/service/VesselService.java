package com.cargo.management.service;

import com.cargo.management.dao.VesselDao;
import com.cargo.management.model.Vessel;
import com.cargo.management.model.VesselStatus;
import com.cargo.management.model.VesselType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class VesselService {
    private final VesselDao vesselDao;

    public VesselService() {
        this(new VesselDao());
    }

    public VesselService(VesselDao vesselDao) {
        this.vesselDao = vesselDao;
    }

    public List<Vessel> listVessels() {
        return vesselDao.findAll();
    }

    public Vessel findVesselById(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Vessel id must be positive");
        }
        return vesselDao.findById(id)
                .orElseThrow(() -> new ValidationException("Vessel not found with id: " + id));
    }

    public Vessel createVessel(Vessel vessel) {
        validateVessel(vessel);
        if (vessel.getStatus() == null) {
            vessel.setStatus(VesselStatus.AVAILABLE);
        }
        return vesselDao.create(vessel);
    }

    public boolean updateVessel(Vessel vessel) {
        if (vessel.getId() == null || vessel.getId() <= 0) {
            throw new ValidationException("Vessel id is required");
        }
        validateVessel(vessel);
        return vesselDao.update(vessel);
    }

    public boolean deleteVessel(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Vessel id must be positive");
        }
        return vesselDao.delete(id);
    }

    public List<Vessel> searchVessels(String name, String imo, VesselType type, VesselStatus status) {
        return vesselDao.search(name, imo, type, status);
    }

    public List<Vessel> findAvailableVessels() {
        return vesselDao.findByStatus(VesselStatus.AVAILABLE);
    }

    public boolean updateStatus(long vesselId, VesselStatus status) {
        if (vesselId <= 0) {
            throw new ValidationException("Vessel id must be positive");
        }
        if (status == null) {
            throw new ValidationException("Vessel status is required");
        }
        return vesselDao.updateStatus(vesselId, status);
    }

    private void validateVessel(Vessel vessel) {
        if (vessel == null) {
            throw new ValidationException("Vessel is required");
        }
        if (vessel.getVesselName() == null || vessel.getVesselName().isBlank()) {
            throw new ValidationException("Vessel name is required");
        }
        if (vessel.getImoNumber() == null || vessel.getImoNumber().isBlank()) {
            throw new ValidationException("IMO number is required");
        }
        if (vessel.getVesselType() == null) {
            throw new ValidationException("Vessel type is required");
        }
        if (vessel.getCapacity() == null || vessel.getCapacity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Vessel capacity must be greater than zero");
        }
        if (vessel.getOwnerCompany() == null || vessel.getOwnerCompany().isBlank()) {
            throw new ValidationException("Owner/Company is required");
        }
    }
}