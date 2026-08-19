package com.cargo.management.ui;

import com.cargo.management.model.User;
import com.cargo.management.service.AuthenticationService;
import com.cargo.management.service.CargoService;
import com.cargo.management.service.CustomerService;
import com.cargo.management.service.DashboardService;
import com.cargo.management.service.PortService;
import com.cargo.management.service.ShipmentService;
import com.cargo.management.service.VesselService;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class AppFrame extends JFrame {
    private final AuthenticationService authenticationService;
    private final DashboardService dashboardService;
    private final CustomerService customerService;
    private final PortService portService;
    private final VesselService vesselService;
    private final CargoService cargoService;
    private final ShipmentService shipmentService;

    public AppFrame() {
        super("Cargo and Vessel Management System");
        this.authenticationService = new AuthenticationService();
        this.dashboardService = new DashboardService();
        this.customerService = new CustomerService();
        this.portService = new PortService();
        this.vesselService = new VesselService();
        this.cargoService = new CargoService();
        this.shipmentService = new ShipmentService();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 760);
        setLocationRelativeTo(null);
        showLogin();
    }

    private void showLogin() {
        setContentPane(new LoginPanel(authenticationService, this::showDashboard));
        revalidate();
        repaint();
    }

    private void showDashboard(User user) {
        setContentPane(new DashboardPanel(
                user,
                dashboardService,
                customerService,
                portService,
                vesselService,
                cargoService,
                shipmentService,
                this::showLogin
        ));
        revalidate();
        repaint();
    }

    public static void open() {
        SwingUtilities.invokeLater(() -> new AppFrame().setVisible(true));
    }
}
