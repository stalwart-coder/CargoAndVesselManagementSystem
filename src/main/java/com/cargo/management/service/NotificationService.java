package com.cargo.management.service;

import com.cargo.management.dao.NotificationDao;
import com.cargo.management.model.Notification;

import java.util.List;

public class NotificationService {
    private final NotificationDao notificationDao;

    public NotificationService() {
        this(new NotificationDao());
    }

    public NotificationService(NotificationDao notificationDao) {
        this.notificationDao = notificationDao;
    }

    public List<Notification> listForUser(long userId) {
        return notificationDao.findByUser(userId);
    }

    public List<Notification> listUnreadForUser(long userId) {
        return notificationDao.findUnreadByUser(userId);
    }

    public long countUnread(long userId) {
        return notificationDao.countUnread(userId);
    }

    public Notification create(long userId, String title, String message) {
        if (userId <= 0) {
            throw new ValidationException("User id must be positive");
        }
        if (title == null || title.isBlank()) {
            throw new ValidationException("Notification title is required");
        }
        if (message == null || message.isBlank()) {
            throw new ValidationException("Notification message is required");
        }

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        return notificationDao.create(notification);
    }

    public boolean markAsRead(long notificationId) {
        if (notificationId <= 0) {
            throw new ValidationException("Notification id must be positive");
        }
        return notificationDao.markAsRead(notificationId);
    }

    public boolean markAllAsRead(long userId) {
        if (userId <= 0) {
            throw new ValidationException("User id must be positive");
        }
        return notificationDao.markAllAsRead(userId);
    }

    public boolean delete(long notificationId) {
        if (notificationId <= 0) {
            throw new ValidationException("Notification id must be positive");
        }
        return notificationDao.delete(notificationId);
    }
}