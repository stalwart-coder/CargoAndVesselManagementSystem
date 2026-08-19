package com.cargo.management.service;

import com.cargo.management.dao.DashboardDao;

public class DashboardService {
    private final DashboardDao dashboardDao;

    public DashboardService() {
        this(new DashboardDao());
    }

    public DashboardService(DashboardDao dashboardDao) {
        this.dashboardDao = dashboardDao;
    }

    public DashboardSummary getSummary() {
        return new DashboardSummary(
                dashboardDao.countRows("users"),
                dashboardDao.countRows("customers"),
                dashboardDao.countRows("ports"),
                dashboardDao.countRows("vessels"),
                dashboardDao.countRows("cargo"),
                dashboardDao.countRows("shipments"),
                dashboardDao.countShipmentsByStatus()
        );
    }
}
