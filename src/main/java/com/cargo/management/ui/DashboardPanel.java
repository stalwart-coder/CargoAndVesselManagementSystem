package com.cargo.management.ui;

import com.cargo.management.model.User;
import com.cargo.management.service.AccessControlService;
import com.cargo.management.service.AnalyticsService;
import com.cargo.management.service.CargoService;
import com.cargo.management.service.CustomerService;
import com.cargo.management.service.DashboardService;
import com.cargo.management.service.DashboardSummary;
import com.cargo.management.service.NotificationService;
import com.cargo.management.service.PortService;
import com.cargo.management.service.ShipmentService;
import com.cargo.management.service.VesselService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

public class DashboardPanel extends JPanel {
    private final User user;
    private final DashboardService dashboardService;
    private final CustomerService customerService;
    private final PortService portService;
    private final VesselService vesselService;
    private final CargoService cargoService;
    private final ShipmentService shipmentService;
    private final AnalyticsService analyticsService;
    private final NotificationService notificationService;
    private final AccessControlService accessControlService;

    public DashboardPanel(User user, DashboardService dashboardService, CustomerService customerService,
                          PortService portService, VesselService vesselService, CargoService cargoService,
                          ShipmentService shipmentService, Runnable onLogout) {
        this.user = user;
        this.dashboardService = dashboardService;
        this.customerService = customerService;
        this.portService = portService;
        this.vesselService = vesselService;
        this.cargoService = cargoService;
        this.shipmentService = shipmentService;
        this.analyticsService = new AnalyticsService();
        this.notificationService = new NotificationService();
        this.accessControlService = new AccessControlService();

        setLayout(new BorderLayout(0, 0));
        setBackground(new Color(244, 246, 249));
        add(buildHeader(onLogout), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
    }

    private JPanel buildHeader(Runnable onLogout) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        header.setBackground(new Color(34, 43, 54));

        JLabel title = new JLabel("Cargo and Vessel Management System");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        header.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        JLabel userLabel = new JLabel(user.getUsername() + " - " + user.getRole());
        userLabel.setForeground(new Color(229, 235, 245));

        long unreadCount = 0;
        try {
            unreadCount = notificationService.countUnread(user.getId());
        } catch (Exception e) {
            // Ignore - notifications may not be available
        }

        JButton notificationsButton = new JButton("Notifications" + (unreadCount > 0 ? " (" + unreadCount + ")" : ""));
        notificationsButton.addActionListener(event -> showNotifications());
        JButton logout = new JButton("Logout");
        logout.addActionListener(event -> onLogout.run());
        actions.add(userLabel);
        actions.add(notificationsButton);
        actions.add(logout);
        header.add(actions, BorderLayout.EAST);

        return header;
    }

    private void showNotifications() {
        JTabbedPane dialogTabs = new JTabbedPane();
        dialogTabs.addTab("My Notifications", new NotificationsPanel(notificationService, user.getId()));
        if (accessControlService.hasPermission(user, AccessControlService.Permission.VIEW_AUDIT_LOGS)) {
            dialogTabs.addTab("Audit Logs", buildAuditLogPanel());
        }
        JOptionPane.showMessageDialog(this, dialogTabs, "Notifications & Audit", JOptionPane.PLAIN_MESSAGE);
    }

    private JPanel buildAuditLogPanel() {
        com.cargo.management.dao.AuditLogDao auditLogDao = new com.cargo.management.dao.AuditLogDao();
        String[] columns = {"ID", "User ID", "Action", "Entity", "Details", "Created At"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        try {
            var logs = auditLogDao.findRecent(100);
            for (var log : logs) {
                model.addRow(new Object[]{
                        log.getId(),
                        log.getUserId() != null ? log.getUserId() : "System",
                        log.getAction(),
                        log.getEntityType() != null ? log.getEntityType() : "",
                        log.getDetails() != null ? log.getDetails() : "",
                        log.getCreatedAt()
                });
            }
        } catch (Exception e) {
            // Ignore
        }
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(16, 16));
        content.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        content.setOpaque(false);

        try {
            DashboardSummary summary = dashboardService.getSummary();
            content.add(buildSummary(summary), BorderLayout.NORTH);

            JTabbedPane tabs = new JTabbedPane();
            if (accessControlService.hasPermission(user, AccessControlService.Permission.MANAGE_CUSTOMERS)) {
                tabs.addTab("Customers", new CustomerPanel(customerService, user));
            } else {
                tabs.addTab("Customers", new JLabel("Access restricted. Contact your administrator for access."));
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.MANAGE_PORTS)) {
                tabs.addTab("Ports", new PortPanel(portService, user));
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.MANAGE_VESSELS)) {
                tabs.addTab("Vessels", new VesselPanel(vesselService, portService, user));
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.MANAGE_CARGO)) {
                tabs.addTab("Cargo", new CargoPanel(cargoService, customerService, portService, user));
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.MANAGE_SHIPMENTS)
                    || accessControlService.hasPermission(user, AccessControlService.Permission.VIEW_ALL_SHIPMENTS)
                    || accessControlService.hasPermission(user, AccessControlService.Permission.VIEW_OWN_SHIPMENTS)) {
                tabs.addTab("Shipments", new ShipmentPanel(user, shipmentService, customerService, cargoService,
                        vesselService, portService));
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.VIEW_ALL_SHIPMENTS)
                    || accessControlService.hasPermission(user, AccessControlService.Permission.VIEW_OWN_SHIPMENTS)) {
                tabs.addTab("Tracking", new TrackingPanel(shipmentService, customerService, cargoService,
                        vesselService, portService));
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.VIEW_REPORTS)) {
                tabs.addTab("Reports", new ReportsPanel());
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.VIEW_ANALYTICS)) {
                tabs.addTab("Analytics", new AnalyticsPanel(analyticsService));
            }
            if (accessControlService.hasPermission(user, AccessControlService.Permission.MANAGE_EMAIL_SETTINGS)) {
                tabs.addTab("Email Settings", new EmailSettingsPanel());
            }

            content.add(tabs, BorderLayout.CENTER);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
        }

        return content;
    }

    private JPanel buildSummary(DashboardSummary summary) {
        JPanel summaryPanel = new JPanel(new GridLayout(1, 6, 12, 0));
        summaryPanel.setOpaque(false);
        summaryPanel.add(metric("Users", summary.getUsers()));
        summaryPanel.add(metric("Customers", summary.getCustomers()));
        summaryPanel.add(metric("Ports", summary.getPorts()));
        summaryPanel.add(metric("Vessels", summary.getVessels()));
        summaryPanel.add(metric("Cargo", summary.getCargo()));
        summaryPanel.add(metric("Shipments", summary.getShipments()));
        return summaryPanel;
    }

    private JPanel metric(String label, long value) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(218, 224, 232)),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        JLabel valueLabel = new JLabel(String.valueOf(value));
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 24f));
        JLabel textLabel = new JLabel(label);
        textLabel.setForeground(new Color(87, 97, 112));

        panel.add(valueLabel, BorderLayout.NORTH);
        panel.add(textLabel, BorderLayout.SOUTH);
        return panel;
    }
}