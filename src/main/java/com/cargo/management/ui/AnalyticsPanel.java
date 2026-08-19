package com.cargo.management.ui;

import com.cargo.management.service.AnalyticsService;
import com.cargo.management.service.ExportService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AnalyticsPanel extends JPanel {
    private final AnalyticsService analyticsService;
    private final ExportService exportService;

    public AnalyticsPanel(AnalyticsService analyticsService) {
        this(analyticsService, new ExportService());
    }

    public AnalyticsPanel(AnalyticsService analyticsService, ExportService exportService) {
        this.analyticsService = analyticsService;
        this.exportService = exportService;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Shipments", buildShipmentsTab());
        tabs.addTab("Cargo", buildCargoTab());
        tabs.addTab("Vessels", buildVesselsTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildShipmentsTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        // Stats cards
        JPanel stats = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        Map<String, Long> byStatus = analyticsService.shipmentsPerStatus();
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long inProgress = byStatus.entrySet().stream()
                .filter(e -> !e.getKey().equals("DELIVERED") && !e.getKey().equals("CANCELLED"))
                .mapToLong(Map.Entry::getValue).sum();
        stats.add(statCard("Total", total, new Color(52, 73, 94)));
        stats.add(statCard("In Progress", inProgress, new Color(41, 128, 185)));
        stats.add(statCard("Delivered", byStatus.getOrDefault("DELIVERED", 0L), new Color(46, 204, 113)));
        stats.add(statCard("Cancelled", byStatus.getOrDefault("CANCELLED", 0L), new Color(231, 76, 60)));
        panel.add(stats, BorderLayout.NORTH);

        // Charts in tabs
        JTabbedPane chartTabs = new JTabbedPane();

        Map<String, Long> statusData = analyticsService.shipmentsPerStatus();
        chartTabs.addTab("By Status", buildBarChart("Shipments by Status", statusData));

        Map<String, Long> monthData = analyticsService.shipmentsPerMonth();
        chartTabs.addTab("By Month", buildBarChart("Shipments by Month", monthData));

        Map<String, Long> customerData = analyticsService.shipmentsPerCustomer();
        chartTabs.addTab("Per Customer", buildBarChart("Shipments per Customer", customerData));

        List<Object[]> timeline = analyticsService.shipmentsTimeline();
        String[] timelineColumns = {"Month", "Total", "Completed", "In Progress", "Cancelled"};
        DefaultTableModel timelineModel = new DefaultTableModel(timelineColumns, 0);
        for (Object[] row : timeline) {
            timelineModel.addRow(row);
        }
        JTable timelineTable = new JTable(timelineModel);
        timelineTable.setFillsViewportHeight(true);
        chartTabs.addTab("Timeline", new JScrollPane(timelineTable));

        panel.add(chartTabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCargoTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        List<Object[]> volumeSummary = analyticsService.cargoVolumeSummary();
        String[] columns = {"Cargo Type", "Count", "Total Weight", "Avg Weight"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        for (Object[] row : volumeSummary) {
            model.addRow(row);
        }
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel summary = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        long totalCount = volumeSummary.stream().mapToLong(r -> (Long) r[1]).sum();
        double totalWeight = volumeSummary.stream()
                .mapToDouble(r -> (Double) r[2]).sum();
        summary.add(statCard("Cargo Records", totalCount, new Color(52, 73, 94)));
        summary.add(statCard("Total Weight (kg)", (long) totalWeight, new Color(41, 128, 185)));
        panel.add(summary, BorderLayout.NORTH);

        Map<String, Long> cargoTypeData = analyticsService.cargoPerType();
        panel.add(buildBarChart("Cargo by Type", cargoTypeData), BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildVesselsTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        Map<String, Long> vesselStatus = analyticsService.vesselsPerStatus();
        long total = vesselStatus.values().stream().mapToLong(Long::longValue).sum();
        long available = vesselStatus.getOrDefault("AVAILABLE", 0L);
        long inTransit = vesselStatus.getOrDefault("IN_TRANSIT", 0L);

        JPanel stats = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        stats.add(statCard("Total Vessels", total, new Color(52, 73, 94)));
        stats.add(statCard("Available", available, new Color(46, 204, 113)));
        stats.add(statCard("In Transit", inTransit, new Color(41, 128, 185)));
        panel.add(stats, BorderLayout.NORTH);

        panel.add(buildBarChart("Vessels by Status", vesselStatus), BorderLayout.CENTER);
        return panel;
    }

    private JPanel statCard(String label, long value, Color color) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(218, 224, 232)),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));
        panel.setPreferredSize(new Dimension(160, 60));

        JLabel valueLabel = new JLabel(String.valueOf(value));
        valueLabel.setFont(valueLabel.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        valueLabel.setForeground(color);

        JLabel nameLabel = new JLabel(label);
        nameLabel.setForeground(new Color(87, 97, 112));

        panel.add(valueLabel, BorderLayout.NORTH);
        panel.add(nameLabel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildBarChart(String title, Map<String, Long> data) {
        JPanel chartPanel = new BarChartPanel(title, data);
        chartPanel.setBorder(BorderFactory.createTitledBorder("Chart"));
        JPanel wrapper = new JPanel(new BorderLayout());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton exportPdf = new JButton("Export PDF");
        JButton exportExcel = new JButton("Export Excel");
        controls.add(exportPdf);
        controls.add(exportExcel);
        wrapper.add(controls, BorderLayout.NORTH);
        wrapper.add(chartPanel, BorderLayout.CENTER);

        exportPdf.addActionListener(e -> {
            try {
                List<Object[]> rows = data.entrySet().stream()
                        .map(entry -> new Object[]{entry.getKey(), entry.getValue()})
                        .collect(java.util.stream.Collectors.toList());
                Path path = exportService.exportDataToPdf(title,
                        List.of("Category", "Count"), rows);
                JOptionPane.showMessageDialog(this, "Report exported to:\n" + path.toAbsolutePath(),
                        "Export Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        exportExcel.addActionListener(e -> {
            try {
                List<Object[]> rows = data.entrySet().stream()
                        .map(entry -> new Object[]{entry.getKey(), entry.getValue()})
                        .collect(java.util.stream.Collectors.toList());
                Path path = exportService.exportDataToExcel(title,
                        List.of("Category", "Count"), rows);
                JOptionPane.showMessageDialog(this, "Report exported to:\n" + path.toAbsolutePath(),
                        "Export Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        return wrapper;
    }

    private static class BarChartPanel extends JPanel {
        private final String title;
        private final Map<String, Long> data;
        private final Color[] COLORS = {
                new Color(52, 152, 219),
                new Color(46, 204, 113),
                new Color(231, 76, 60),
                new Color(241, 196, 15),
                new Color(155, 89, 182),
                new Color(26, 188, 156),
                new Color(230, 126, 34),
                new Color(52, 73, 94),
                new Color(149, 165, 166),
                new Color(243, 156, 18)
        };

        BarChartPanel(String title, Map<String, Long> data) {
            this.title = title;
            this.data = data;
            setPreferredSize(new Dimension(600, 300));
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int padding = 50;
            int labelSpace = 60;

            g2.setColor(new Color(52, 73, 94));
            g2.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
            g2.drawString(title, padding, 25);

            if (data == null || data.isEmpty()) {
                g2.setColor(Color.GRAY);
                g2.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
                g2.drawString("No data available", width / 2 - 50, height / 2);
                return;
            }

            int chartHeight = height - padding - labelSpace;
            int chartWidth = width - 2 * padding;
            int numBars = data.size();
            int barWidth = Math.min(60, Math.max(15, chartWidth / (numBars * 2)));
            int gap = Math.max(5, (chartWidth - numBars * barWidth) / Math.max(1, numBars - 1));

            long maxValue = data.values().stream().mapToLong(Long::longValue).max().orElse(1);
            maxValue = Math.max(maxValue, 1);

            int x = padding + gap / 2;
            int colorIndex = 0;

            for (Map.Entry<String, Long> entry : data.entrySet()) {
                int barHeight = (int) ((entry.getValue() / (double) maxValue) * (chartHeight - 20));
                int y = padding + 25 + (chartHeight - 20 - barHeight);

                g2.setColor(COLORS[colorIndex % COLORS.length]);
                g2.fillRect(x, y, barWidth, barHeight);
                g2.setColor(COLORS[colorIndex % COLORS.length].darker());
                g2.drawRect(x, y, barWidth, barHeight);

                g2.setColor(new Color(52, 73, 94));
                g2.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 11));
                String valueText = String.valueOf(entry.getValue());
                int textX = x + (barWidth - g2.getFontMetrics().stringWidth(valueText)) / 2;
                g2.drawString(valueText, textX, y - 4);

                g2.setColor(new Color(87, 97, 112));
                g2.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 10));
                String label = entry.getKey();
                if (label.length() > 14) label = label.substring(0, 14) + "...";
                int labelX = x + (barWidth - g2.getFontMetrics().stringWidth(label)) / 2;
                g2.drawString(label, labelX, padding + 25 + chartHeight - 5);

                x += barWidth + gap;
                colorIndex++;
            }

            g2.setColor(new Color(200, 200, 200));
            g2.drawLine(padding, padding + 25 + chartHeight - 20, width - padding, padding + 25 + chartHeight - 20);
        }
    }
}