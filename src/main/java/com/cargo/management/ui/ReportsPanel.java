package com.cargo.management.ui;

import com.cargo.management.dao.ReportsDao;
import com.cargo.management.service.ExportService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;
import java.util.Vector;

public class ReportsPanel extends JPanel {

    private final ReportsDao reportsDao;
    private final ExportService exportService;
    private final JComboBox<String> reportSelector;
    private final JTable reportTable;
    private final DefaultTableModel tableModel;

    public ReportsPanel() {
        this(new ExportService());
    }

    public ReportsPanel(ExportService exportService) {
        this.reportsDao = new ReportsDao();
        this.exportService = exportService;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Report selection and export buttons
        JPanel topPanel = new JPanel(new BorderLayout(10, 5));
        JPanel selectorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selectorPanel.add(new JLabel("Select Report:"));
        String[] reports = {
                "Vessels by Status",
                "Cargo by Type",
                "Shipments by Status",
                "Shipments per Customer",
                "Shipments by Port"
        };
        reportSelector = new JComboBox<>(reports);
        reportSelector.addActionListener(e -> loadReport());
        selectorPanel.add(reportSelector);
        topPanel.add(selectorPanel, BorderLayout.WEST);

        JPanel exportPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton exportPdfButton = new JButton("Export PDF");
        JButton exportExcelButton = new JButton("Export Excel");
        exportPanel.add(exportPdfButton);
        exportPanel.add(exportExcelButton);
        topPanel.add(exportPanel, BorderLayout.EAST);

        exportPdfButton.addActionListener(e -> exportPdf());
        exportExcelButton.addActionListener(e -> exportExcel());

        add(topPanel, BorderLayout.NORTH);

        // Report display table
        tableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        reportTable = new JTable(tableModel);
        reportTable.setFillsViewportHeight(true);
        add(new JScrollPane(reportTable), BorderLayout.CENTER);

        // Load initial report
        loadReport();
    }

    private void exportPdf() {
        try {
            String reportName = (String) reportSelector.getSelectedItem();
            if (reportName == null || reportTable.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No data to export.", "Export", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Path path = exportService.exportTableToPdf(reportTable, reportName);
            JOptionPane.showMessageDialog(this, "Report exported to:\n" + path.toAbsolutePath(),
                    "Export Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "PDF export failed: " + e.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportExcel() {
        try {
            String reportName = (String) reportSelector.getSelectedItem();
            if (reportName == null || reportTable.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No data to export.", "Export", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Path path = exportService.exportTableToExcel(reportTable, reportName);
            JOptionPane.showMessageDialog(this, "Report exported to:\n" + path.toAbsolutePath(),
                    "Export Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Excel export failed: " + e.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadReport() {
        String selectedReport = (String) reportSelector.getSelectedItem();
        if (selectedReport == null) {
            return;
        }

        try {
            switch (selectedReport) {
                case "Vessels by Status":
                    displayReport(
                            new String[]{"Status", "Vessel Count"},
                            reportsDao.getVesselReport()
                    );
                    break;
                case "Cargo by Type":
                    displayReport(
                            new String[]{"Cargo Type", "Count", "Total Weight"},
                            reportsDao.getCargoReport()
                    );
                    break;
                case "Shipments by Status":
                    displayReport(
                            new String[]{"Shipment Status", "Count"},
                            reportsDao.getShipmentStatusReport()
                    );
                    break;
                case "Shipments per Customer":
                    displayReport(
                            new String[]{"Customer Name", "Shipment Count"},
                            reportsDao.getCustomerShipmentReport()
                    );
                    break;
                case "Shipments by Port":
                    displayReport(
                            new String[]{"Port Name", "Outgoing Shipments", "Incoming Shipments"},
                            reportsDao.getPortShipmentsReport()
                    );
                    break;
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading report: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void displayReport(String[] headers, List<Object[]> data) {
        Vector<String> headerVector = new Vector<>();
        for (String header : headers) {
            headerVector.add(header);
        }

        Vector<Vector<Object>> dataVector = new Vector<>();
        for (Object[] row : data) {
            Vector<Object> rowVector = new Vector<>();
            for (Object cell : row) {
                rowVector.add(cell);
            }
            dataVector.add(rowVector);
        }
        tableModel.setDataVector(dataVector, headerVector);
    }
}