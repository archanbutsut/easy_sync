package com.easysync.app.ui;

/** Actions a page can ask MainActivity to do. */
public interface PageHost {
    void openHome();

    void openApi();

    void openRecords();

    void openSettings();

    void openNotificationAccess();

    void openBatterySettings();

    void retryQueue();

    void saveEndpoint(String endpoint);

    void testConnection(String endpoint);

    void clearAllData();

    void setRecordsFilter(int filter);

    boolean isTestInFlight();
}
