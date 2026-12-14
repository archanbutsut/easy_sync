package com.easysync.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.easysync.app.EndpointPolicy;
import com.easysync.app.SyncStore;
import com.easysync.app.TestResult;

/** Endpoint form with an immediate, detailed result of the connection test. */
public final class ApiPage extends LinearLayout {
    public static final String MOCK_ENDPOINT = "http://127.0.0.1:3000/easysync/webhook";

    private final PageHost host;
    private final EditText endpointInput;
    private final TextView saveButton;
    private final TextView testButton;
    private final LinearLayout resultCard;
    private final TextView resultTitle;
    private final TextView resultMeta;
    private final TextView resultMessage;
    private final TextView resultDetail;
    private final TextView resultTime;

    private boolean testing;

    public ApiPage(Context context, PageHost host) {
        super(context);
        this.host = host;
        setOrientation(VERTICAL);

        addView(pageHeader(context), UiKit.matchWidth());
        addView(UiKit.spacer(context, 28));

        TextView helper = UiKit.text(context,
                "ใส่ URL ของ API คุณ หรือ paste Discord webhook เพื่อส่งเป็น embed\n"
                        + "API จริงต้องใช้ https:// เท่านั้น", 14, Theme.INK_SOFT, Typeface.DEFAULT);
        helper.setLineSpacing(Theme.dp(context, 2), 1f);
        addView(helper, UiKit.matchWidth());

        TextView fieldLabel = UiKit.text(context, "Endpoint URL", 12, Theme.MUTED, Theme.MEDIUM);
        fieldLabel.setPadding(0, Theme.dp(context, 24), 0, Theme.dp(context, 8));
        addView(fieldLabel, UiKit.matchWidth());

        endpointInput = new EditText(context);
        endpointInput.setSingleLine(true);
        endpointInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        endpointInput.setTextSize(14);
        endpointInput.setTextColor(Theme.INK);
        endpointInput.setHintTextColor(Theme.MUTED);
        endpointInput.setHint("https://discord.com/api/webhooks/...");
        endpointInput.setPadding(Theme.dp(context, 16), 0, Theme.dp(context, 16), 0);
        endpointInput.setBackground(Theme.pressableStroke(
                context, Theme.SURFACE, Theme.SURFACE, Theme.HAIRLINE_STRONG, 12));
        endpointInput.setMinHeight(Theme.dp(context, 52));
        addView(endpointInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 52)));

        saveButton = UiKit.button(context, "บันทึก endpoint", true,
                view -> host.saveEndpoint(currentEndpoint()));
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 52));
        saveParams.setMargins(0, Theme.dp(context, 20), 0, 0);
        addView(saveButton, saveParams);

        testButton = UiKit.button(context, "ทดสอบการเชื่อมต่อ", false,
                view -> host.testConnection(currentEndpoint()));
        LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 52));
        testParams.setMargins(0, Theme.dp(context, 10), 0, 0);
        addView(testButton, testParams);

        LinearLayout mockRow = new LinearLayout(context);
        mockRow.setOrientation(HORIZONTAL);
        mockRow.setGravity(Gravity.CENTER_HORIZONTAL);
        mockRow.addView(UiKit.underlined(context, "ใช้ Mock API ผ่าน ADB", view -> {
            endpointInput.setText(MOCK_ENDPOINT);
            host.saveEndpoint(MOCK_ENDPOINT);
        }), UiKit.wrap());
        addView(mockRow, UiKit.matchWidth());

        addView(UiKit.spacer(context, 28));
        addView(UiKit.hairline(context));
        addView(UiKit.spacer(context, 22));

        TextView resultLabel = UiKit.text(context, "ผลการทดสอบล่าสุด", 12, Theme.MUTED, Theme.MEDIUM);
        addView(resultLabel, UiKit.matchWidth());

        resultCard = new LinearLayout(context);
        resultCard.setOrientation(VERTICAL);
        resultCard.setPadding(Theme.dp(context, 16), Theme.dp(context, 14),
                Theme.dp(context, 16), Theme.dp(context, 14));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, Theme.dp(context, 10), 0, 0);

        resultTitle = UiKit.text(context, "ยังไม่ได้ทดสอบ", 15, Theme.INK, Theme.MEDIUM);
        resultCard.addView(resultTitle, UiKit.matchWidth());

        resultMeta = UiKit.amount(context, "", 12, Theme.MUTED, Typeface.DEFAULT);
        resultMeta.setPadding(0, Theme.dp(context, 4), 0, 0);
        resultCard.addView(resultMeta, UiKit.matchWidth());

        resultMessage = UiKit.text(context, "", 13, Theme.INK_SOFT, Typeface.DEFAULT);
        resultMessage.setPadding(0, Theme.dp(context, 8), 0, 0);
        resultMessage.setLineSpacing(Theme.dp(context, 2), 1f);
        resultCard.addView(resultMessage, UiKit.matchWidth());

        resultDetail = UiKit.text(context, "", 12, Theme.MUTED, Typeface.DEFAULT);
        resultDetail.setPadding(0, Theme.dp(context, 6), 0, 0);
        resultDetail.setLineSpacing(Theme.dp(context, 2), 1f);
        resultDetail.setVisibility(GONE);
        resultCard.addView(resultDetail, UiKit.matchWidth());

        resultTime = UiKit.text(context, "", 12, Theme.MUTED, Typeface.DEFAULT);
        resultTime.setPadding(0, Theme.dp(context, 8), 0, 0);
        resultCard.addView(resultTime, UiKit.matchWidth());

        addView(resultCard, cardParams);
        resultCard.setBackground(Theme.stroked(context, Theme.SURFACE, Theme.HAIRLINE_STRONG, 12));
        addView(UiKit.spacer(context, 32));
    }

    private View pageHeader(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(VERTICAL);
        TextView title = UiKit.text(context, "API", 32, Theme.INK, Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-0.01f);
        box.addView(title, UiKit.wrap());
        TextView desc = UiKit.text(context,
                "ปลายทางที่รับข้อมูลรายการ รองรับ API ของคุณและ Discord webhook",
                14, Theme.MUTED, Typeface.DEFAULT);
        desc.setPadding(0, Theme.dp(context, 8), 0, 0);
        desc.setLineSpacing(Theme.dp(context, 2), 1f);
        box.addView(desc, UiKit.matchWidth());
        return box;
    }

    public String currentEndpoint() {
        return endpointInput.getText().toString().trim();
    }

    public void setEndpointText(String endpoint) {
        endpointInput.setText(endpoint);
    }

    public void setTesting(boolean testing) {
        this.testing = testing;
        testButton.setEnabled(!testing);
        testButton.setAlpha(testing ? 0.55f : 1f);
        testButton.setText(testing ? "กำลังทดสอบ…" : "ทดสอบการเชื่อมต่อ");
        if (testing) {
            resultCard.setBackground(Theme.stroked(getContext(), Theme.SURFACE, Theme.HAIRLINE_STRONG, 12));
            resultTitle.setText("กำลังทดสอบการเชื่อมต่อ…");
            resultMeta.setText("");
            resultMessage.setText("กำลังรอคำตอบจากเซิร์ฟเวอร์");
            resultDetail.setVisibility(GONE);
            resultTime.setText("");
        }
    }

    public boolean isTesting() {
        return testing;
    }

    public void bind(SyncStore.Snapshot snapshot) {
        Context context = getContext();
        if (snapshot != null && !endpointInput.hasFocus()) {
            endpointInput.setText(snapshot.endpoint);
        }
        if (testing) {
            return;
        }
        renderResult(context, snapshot == null ? null : snapshot.testResult);
    }

    private void renderResult(Context context, TestResult result) {
        if (result == null) {
            resultCard.setBackground(Theme.stroked(context, Theme.SURFACE, Theme.HAIRLINE_STRONG, 12));
            resultTitle.setTextColor(Theme.INK);
            resultTitle.setText("ยังไม่ได้ทดสอบ");
            resultMeta.setText("");
            resultMessage.setText("กดปุ่มทดสอบการเชื่อมต่อ เพื่อตรวจว่า endpoint รับข้อมูลได้");
            resultDetail.setVisibility(GONE);
            resultTime.setText("");
            return;
        }

        boolean success = result.success;
        int wash = success ? android.graphics.Color.rgb(240, 248, 244) : Theme.DANGER_WASH;
        int stroke = success
                ? android.graphics.Color.argb(90, 14, 128, 84)
                : android.graphics.Color.argb(90, 196, 52, 44);
        resultCard.setBackground(Theme.stroked(context, wash, stroke, 12));

        resultTitle.setTextColor(success ? Theme.POSITIVE : Theme.NEGATIVE);
        resultTitle.setText(success ? "สำเร็จ" : "ไม่สำเร็จ");

        StringBuilder meta = new StringBuilder();
        meta.append(success ? "Success" : "Failed");
        if (result.code > 0) {
            meta.append(" • HTTP ").append(result.code);
        }
        meta.append(" • ").append(result.latencyMs).append(" ms");
        resultMeta.setText(meta.toString());

        resultMessage.setText(result.message);
        EndpointPolicy.Validation validation = null;
        if (!success) {
            // Show the security hint next to an insecure URL error.
            validation = EndpointPolicy.validate(endpointInput.getText().toString().trim());
        }
        boolean showDetail = result.detail != null && !result.detail.trim().isEmpty();
        if (showDetail) {
            resultDetail.setText("Response: " + result.detail);
            resultDetail.setVisibility(VISIBLE);
        } else if (validation != null && !validation.ok) {
            resultDetail.setText(validation.error);
            resultDetail.setVisibility(VISIBLE);
        } else {
            resultDetail.setVisibility(GONE);
        }
        resultTime.setText("ทดสอบเมื่อ " + Format.dateTime(result.testedAt));
    }
}
