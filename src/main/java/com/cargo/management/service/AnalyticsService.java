package com.cargo.management.service;

import com.cargo.management.dao.AnalyticsDao;

import java.util.List;
import java.util.Map;

public class AnalyticsService {
    private final AnalyticsDao analyticsDao;

    public AnalyticsService() {
        this(new AnalyticsDao());
    }

    public AnalyticsService(AnalyticsDao analyticsDao) {
        this.analyticsDao = analyticsDao;
    }

    public Map<String, Long> shipmentsPerStatus() {
        return analyticsDao.shipmentsPerStatus();
    }

    public Map<String, Long> shipmentsPerMonth() {
        return analyticsDao.shipmentsPerMonth();
    }

    public Map<String, Long> cargoPerType() {
        return analyticsDao.cargoPerType();
    }

    public Map<String, Long> vesselsPerStatus() {
        return analyticsDao.vesselsPerStatus();
    }

    public Map<String, Long> shipmentsPerCustomer() {
        return analyticsDao.shipmentsPerCustomer();
    }

    public Map<String, Long> shipmentsPerPort() {
        return analyticsDao.shipmentsPerPort();
    }

    public Map<String, Double> revenueByMonth() {
        return analyticsDao.revenueByMonth();
    }

    public List<Object[]> shipmentsTimeline() {
        return analyticsDao.shipmentsTimeline();
    }

    public List<Object[]> cargoVolumeSummary() {
        return analyticsDao.cargoVolumeSummary();
    }
}