package com.easysync.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.easysync.app.ui.ApiPage;
import com.easysync.app.ui.HomePage;
import com.easysync.app.ui.Icons;
import com.easysync.app.ui.PageHost;
import com.easysync.app.ui.RecordsPage;
import com.easysync.app.ui.SettingsPage;
import com.easysync.app.ui.Theme;
import com.easysync.app.ui.UiKit;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * App shell: navigation, state loading and the actions the pages ask for.
 * Page building lives in the ui package.
 */
public class MainActivity extends Activity implements PageHost {
    private static final String STATE_PAGE = "state_page";
    private static final String STATE_FILTER = "state_filter";
    private static final int NAV_HEIGHT_DP = 60;

    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private final BroadcastReceiver updateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadSnapshot();
        }
    };

    private Page currentPage = Page.HOME;
    private int recordsFilter = RecordsPage.ALL;
    private boolean testInFlight;
    private boolean clearing;
    private boolean receiverRegistered;

    private ScrollView pageScrollView;
    private LinearLayout pageContent;
    private LinearLayout navBar;
    private NavTab navHome;
    private NavTab navApi;
    private NavTab navRecords;
    private NavTab navSettings;

    private HomePage homePage;
    private ApiPage apiPage;
    private RecordsPage recordsPage;
    private SettingsPage settingsPage;

    private SyncStore.Snapshot snapshot;
    private boolean listenerEnabled;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window window = getWindow();
        window.setStatusBarColor(Theme.CANVAS);
        window.setNavigationBarColor(Theme.SURFACE);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        if (savedInstanceState != null) {
            int page = savedInstanceState.getInt(STATE_PAGE, Page.HOME.ordinal());
            currentPage = Page.values()[Math.max(0, Math.min(Page.values().length - 1, page))];
            recordsFilter = savedInstanceState.getInt(STATE_FILTER, RecordsPage.ALL);
        }

        homePage = new HomePage(this, this);
        apiPage = new ApiPage(this, this);
        recordsPage = new RecordsPage(this, this);
        settingsPage = new SettingsPage(this, this);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Theme.CANVAS);

        pageScrollView = new ScrollView(this);
        pageScrollView.setFillViewport(true);
        pageScrollView.setClipToPadding(false);
        pageScrollView.setVerticalScrollBarEnabled(false);

        pageContent = new LinearLayout(this);
        pageContent.setOrientation(LinearLayout.VERTICAL);
        pageScrollView.addView(pageContent, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(pageScrollView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(bottomNav(), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM));

        // Android 15+ draws edge to edge: pad for the system bars.
        applyInsets(0, 0);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            applyInsets(top, bottom);
            return insets;
        });

        setContentView(root);
        root.requestApplyInsets();
        renderPage(currentPage);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PAGE, currentPage.ordinal());
        outState.putInt(STATE_FILTER, recordsFilter);
    }

    private void applyInsets(int top, int bottom) {
        int horizontal = Theme.dp(this, 20);
        pageContent.setPadding(horizontal, top + Theme.dp(this, 24), horizontal,
                bottom + Theme.dp(this, NAV_HEIGHT_DP) + Theme.dp(this, 40));
        if (navBar != null) {
            navBar.setPadding(0, 0, 0, bottom);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(SyncEngine.ACTION_SYNC_UPDATED);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(updateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(updateReceiver, filter);
            }
            receiverRegistered = true;
        }
        loadSnapshot();
        SyncEngine.flushPending(this);
        SyncWorker.scheduleRetry(this);
    }

    @Override
    protected void onPause() {
        if (receiverRegistered) {
            unregisterReceiver(updateReceiver);
            receiverRegistered = false;
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        loader.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (currentPage != Page.HOME) {
            openHome();
            return;
        }
        super.onBackPressed();
    }

    private void renderPage(Page page) {
        currentPage = page;
        pageContent.removeAllViews();
        View pageView;
        switch (page) {
            case API:
                pageView = apiPage;
                break;
            case RECORDS:
                pageView = recordsPage;
                break;
            case SETTINGS:
                pageView = settingsPage;
                break;
            case HOME:
            default:
                pageView = homePage;
                break;
        }
        if (pageView.getParent() instanceof ViewGroup) {
            ((ViewGroup) pageView.getParent()).removeView(pageView);
        }
        pageContent.addView(pageView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setBottomNavSelected(page);
        pageScrollView.post(() -> pageScrollView.scrollTo(0, 0));
        bindCurrent();
    }

    private void loadSnapshot() {
        loader.execute(() -> {
            SyncStore.Snapshot loaded = SyncStore.snapshot(getApplicationContext());
            boolean enabled = isNotificationListenerEnabled() || loaded.listenerConnected;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                snapshot = loaded;
                listenerEnabled = enabled;
                bindCurrent();
            });
        });
    }

    private void bindCurrent() {
        if (snapshot == null) {
            return;
        }
        switch (currentPage) {
            case API:
                apiPage.bind(snapshot);
                break;
            case RECORDS:
                recordsPage.bind(snapshot.events, recordsFilter);
                break;
            case SETTINGS:
                settingsPage.bind(snapshot, listenerEnabled);
                break;
            case HOME:
            default:
                homePage.bind(snapshot, listenerEnabled);
                break;
        }
    }

    // ───────────────────────── PageHost ─────────────────────────

    @Override
    public void openHome() {
        renderPage(Page.HOME);
    }

    @Override
    public void openApi() {
        renderPage(Page.API);
    }

    @Override
    public void openRecords() {
        renderPage(Page.RECORDS);
    }

    @Override
    public void openSettings() {
        renderPage(Page.SETTINGS);
    }

    @Override
    public void setRecordsFilter(int filter) {
        recordsFilter = filter;
        if (currentPage == Page.RECORDS && snapshot != null) {
            recordsPage.bind(snapshot.events, recordsFilter);
        }
    }

    @Override
    public void saveEndpoint(String raw) {
        EndpointPolicy.Validation validation = EndpointPolicy.validate(raw);
        if (!validation.ok) {
            Toast.makeText(this, validation.error, Toast.LENGTH_LONG).show();
            return;
        }
        SyncStore.saveEndpoint(this, validation.endpoint);
        SyncEngine.flushPending(this);
        SyncWorker.scheduleSendNow(this);
        loadSnapshot();
        Toast.makeText(this, validation.endpoint.isEmpty() ? "ล้าง endpoint แล้ว" : "บันทึก endpoint แล้ว",
                Toast.LENGTH_SHORT).show();
    }

    @Override
    public void testConnection(String raw) {
        if (testInFlight) {
            return;
        }
        EndpointPolicy.Validation validation = EndpointPolicy.validate(raw);
        if (validation.ok && !validation.endpoint.isEmpty()) {
            // Save the tested URL so the queue uses it after the test.
            SyncStore.saveEndpoint(this, validation.endpoint);
        }
        testInFlight = true;
        apiPage.setTesting(true);
        SyncEngine.testConnection(this, raw, result -> runOnUiThread(() -> {
            testInFlight = false;
            apiPage.setTesting(false);
            loadSnapshot();
        }));
    }

    @Override
    public boolean isTestInFlight() {
        return testInFlight;
    }

    @Override
    public void retryQueue() {
        SyncEngine.retryAll(this);
        SyncWorker.scheduleSendNow(this);
        Toast.makeText(this, "กำลังลองส่งคิวที่ค้างอยู่", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void clearAllData() {
        if (clearing) {
            return;
        }
        SyncStore.Snapshot current = snapshot;
        int history = current == null ? 0 : current.events.size();
        int queued = current == null ? 0 : current.queue.queued();
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("ล้างรายการทั้งหมด?")
                .setMessage("จะลบ " + history + " รายการในประวัติ และ " + queued + " รายการในคิวรอส่ง\n"
                        + "ข้อมูลที่ลบแล้วกู้คืนไม่ได้")
                .setNegativeButton("ยกเลิก", null)
                .setPositiveButton("ลบข้อมูล", (d, which) -> clearNow())
                .create();
        dialog.setOnShowListener(shown -> {
            // Cancel is the default action, so an accidental tap does nothing.
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
        });
        dialog.show();
    }

    private void clearNow() {
        if (clearing) {
            return;
        }
        clearing = true;
        loader.execute(() -> {
            SyncStore.clearEvents(getApplicationContext());
            runOnUiThread(() -> {
                clearing = false;
                loadSnapshot();
                Toast.makeText(this, "ล้างรายการแล้ว", Toast.LENGTH_SHORT).show();
            });
        });
    }

    @Override
    public void openNotificationAccess() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (Exception ignored) {
            openAppSettings();
        }
    }

    @Override
    public void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (Exception ignored) {
            openAppSettings();
        }
    }

    private void openAppSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
        }
    }

    private boolean isNotificationListenerEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.toLowerCase(Locale.ROOT)
                .contains(getPackageName().toLowerCase(Locale.ROOT));
    }

    // ───────────────────────── Bottom nav ─────────────────────────

    private View bottomNav() {
        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.VERTICAL);
        navBar.setBackgroundColor(Theme.SURFACE);
        navBar.addView(UiKit.hairline(this));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(Theme.dp(this, 8), 0, Theme.dp(this, 8), 0);

        navHome = navTab("หน้าแรก", Icons.HOME);
        navApi = navTab("API", Icons.API);
        navRecords = navTab("รายการ", Icons.LIST);
        navSettings = navTab("ตั้งค่า", Icons.SETTINGS);

        navHome.root.setOnClickListener(view -> openHome());
        navApi.root.setOnClickListener(view -> openApi());
        navRecords.root.setOnClickListener(view -> openRecords());
        navSettings.root.setOnClickListener(view -> openSettings());

        tabs.addView(navHome.root, new LinearLayout.LayoutParams(0, Theme.dp(this, NAV_HEIGHT_DP), 1f));
        tabs.addView(navApi.root, new LinearLayout.LayoutParams(0, Theme.dp(this, NAV_HEIGHT_DP), 1f));
        tabs.addView(navRecords.root, new LinearLayout.LayoutParams(0, Theme.dp(this, NAV_HEIGHT_DP), 1f));
        tabs.addView(navSettings.root, new LinearLayout.LayoutParams(0, Theme.dp(this, NAV_HEIGHT_DP), 1f));
        navBar.addView(tabs, UiKit.matchWidth());
        return navBar;
    }

    private NavTab navTab(String label, int iconType) {
        NavTab tab = new NavTab();
        tab.iconType = iconType;
        tab.root = new LinearLayout(this);
        tab.root.setOrientation(LinearLayout.VERTICAL);
        tab.root.setGravity(Gravity.CENTER);
        tab.root.setClickable(true);
        tab.root.setFocusable(true);

        tab.icon = new Icons.IconView(this, iconType, Theme.MUTED);
        tab.root.addView(tab.icon, new LinearLayout.LayoutParams(
                Theme.dp(this, 24), Theme.dp(this, 24)));

        tab.label = UiKit.text(this, label, 11, Theme.MUTED, Theme.MEDIUM);
        tab.label.setPadding(0, Theme.dp(this, 3), 0, 0);
        tab.root.addView(tab.label, UiKit.wrap());
        return tab;
    }

    private void setBottomNavSelected(Page page) {
        setNavTab(navHome, page == Page.HOME);
        setNavTab(navApi, page == Page.API);
        setNavTab(navRecords, page == Page.RECORDS);
        setNavTab(navSettings, page == Page.SETTINGS);
    }

    private void setNavTab(NavTab tab, boolean selected) {
        if (tab == null) {
            return;
        }
        int color = selected ? Theme.INK : Theme.MUTED;
        tab.icon.set(tab.iconType, color);
        tab.label.setTextColor(color);
        tab.label.setTypeface(selected ? android.graphics.Typeface.DEFAULT_BOLD : Theme.MEDIUM);
    }

    private static final class NavTab {
        LinearLayout root;
        Icons.IconView icon;
        TextView label;
        int iconType;
    }

    private enum Page {
        HOME,
        API,
        RECORDS,
        SETTINGS
    }
}
