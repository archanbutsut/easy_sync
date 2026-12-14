package com.easysync.app;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class SyncNotificationListenerService extends NotificationListenerService {
    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        SyncStore.setListenerConnected(this, true);
        SyncEngine.broadcast(this);
    }

    @Override
    public void onListenerDisconnected() {
        SyncStore.setListenerConnected(this, false);
        SyncEngine.broadcast(this);
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification statusBarNotification) {
        SyncEvent event = BankNotificationParser.parse(this, statusBarNotification);
        if (event != null) {
            SyncEngine.handleNotification(this, event);
        }
    }
}
