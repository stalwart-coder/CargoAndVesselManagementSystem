package com.cargo.management.ui;

import com.cargo.management.model.Notification;
import com.cargo.management.service.NotificationService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

public class NotificationsPanel extends JPanel {
    private final NotificationService notificationService;
    private final long userId;
    private final DefaultTableModel tableModel;
    private final JTable table;

    public NotificationsPanel(NotificationService notificationService, long userId) {
        this.notificationService = notificationService;
        this.userId = userId;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columnNames = {"ID", "Date/Time", "Title", "Message", "Status"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadNotifications();

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton markReadButton = new JButton("Mark Selected Read");
        JButton markAllReadButton = new JButton("Mark All Read");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(markReadButton);
        buttonPanel.add(markAllReadButton);
        buttonPanel.add(refreshButton);

        markReadButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow >= 0) {
                Long notificationId = (Long) tableModel.getValueAt(table.convertRowIndexToModel(selectedRow), 0);
                notificationService.markAsRead(notificationId);
                loadNotifications();
            } else {
                JOptionPane.showMessageDialog(this, "Please select a notification to mark as read.",
                        "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        markAllReadButton.addActionListener(e -> {
            notificationService.markAllAsRead(userId);
            loadNotifications();
        });

        refreshButton.addActionListener(e -> loadNotifications());

        return buttonPanel;
    }

    private void loadNotifications() {
        tableModel.setRowCount(0);
        List<Notification> notifications = notificationService.listForUser(userId);
        for (Notification notification : notifications) {
            tableModel.addRow(new Object[]{
                    notification.getId(),
                    notification.getCreatedAt(),
                    notification.getTitle(),
                    notification.getMessage(),
                    notification.isRead() ? "Read" : "Unread"
            });
        }
    }
}