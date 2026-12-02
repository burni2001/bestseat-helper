package tv.bestseat.helper;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Detail page of a helper: description, main switch, state and the helper's settings.
 * Below the list, a hint for the focused row.
 */
public final class DetailActivity extends Activity {

    static final String EXTRA_ID = "helper";
    /** Key of a setting whose own page (switch and attached rows) is shown. */
    static final String EXTRA_SUB = "sub";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = this::refreshLoop;
    private Helper helper;
    private StatusView status;
    private TextView details;
    /** Main switch of the helper; null for actions (e.g. Refresh home screen). */
    private Switch mainToggle;
    private final List<Setting> settings = new ArrayList<>();
    private final List<Switch> toggles = new ArrayList<>();
    /** Value text of a setting that opens its own page instead of showing a switch, else null. */
    private final List<TextView> linkValues = new ArrayList<>();
    private String sub;
    private final List<TextView> choiceArrows = new ArrayList<>();
    private final List<Choice> choices = new ArrayList<>();
    private final List<TextView> choiceValues = new ArrayList<>();
    private final List<Switch> choiceToggles = new ArrayList<>();
    private final List<View> choiceRowViews = new ArrayList<>();
    /** Index of the switch the choice row hangs below, else -1. */
    private final List<Integer> choiceAnchorIndex = new ArrayList<>();
    private static final float DISABLED_ALPHA = 0.35f;
    private Hint hint;
    private FrameLayout hintBarHolder;
    /** Row that grants the helper's missing permission; hidden while nothing is missing. */
    private LinearLayout fixRow;
    private TextView fixTitle;
    private TextView fixValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Hub.init(this);
        helper = HelperRegistry.byId(String.valueOf(getIntent().getStringExtra(EXTRA_ID)));
        if (helper == null) {
            finish();
            return;
        }

        Ui.apply(this);
        sub = getIntent().getStringExtra(EXTRA_SUB);
        int step = getIntent().getIntExtra(Setup.EXTRA_STEP, -1);
        Ui.Shell shell = Ui.shell(this, helper.title(), Categories.glyph(helper));
        if (sub != null) {
            for (Setting s : helper.settings()) {
                if (s.key.equals(sub)) shell.title.setText(s.title);
            }
        }
        LinearLayout column = shell.list;
        FrameLayout root = shell.root;
        hintBarHolder = shell.hintHolder;
        if (step >= 0) {
            shell.title.setText(Setup.progress(step) + " · " + helper.title());
        }

        hint = new Hint(this);
        View firstRow = null;

        // Main switch at the top: without it the state read as if the helper turned itself on.
        if (!helper.isAction() && sub == null) {
            LinearLayout mainRow = Ui.row(this);
            mainRow.addView(Ui.text(this, helper.title(), 17, Ui.TEXT, true), Ui.fill());
            mainToggle = Ui.toggle(this);
            mainRow.addView(mainToggle);
            mainRow.setOnClickListener(v -> {
                Prefs.setEnabled(this, helper, !Prefs.enabled(this, helper));
                Hub.sync(this);
                show();
            });
            hint.attach(mainRow, helper::description);
            LinearLayout.LayoutParams mainParams = rowParams();
            mainParams.bottomMargin = dp(18);
            column.addView(mainRow, mainParams);
            firstRow = mainRow;
        }

        // State as a flat info block, with a thin line below.
        details = Ui.text(this, "", 14, Ui.TEXT_DIM, false);
        status = new StatusView(this, 17);
        fixRow = Ui.row(this);
        fixTitle = Ui.text(this, "", 17, Ui.TEXT, true);
        fixValue = Ui.dimText(this, "", 16);
        boolean page = sub == null;
        if (page && helper.showsStatus()) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        status.view.setPadding(dp(20), 0, dp(20), 0);
        panel.addView(status.view);
        details.setMaxLines(2);
        details.setPadding(dp(38), dp(4), dp(20), 0);
        panel.addView(details);
        View divider = new View(this);
        divider.setBackgroundColor(Ui.ROW);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dividerParams.topMargin = dp(18);
        panel.addView(divider, dividerParams);
        LinearLayout.LayoutParams panelParams = rowParams();
        panelParams.bottomMargin = dp(18);
        column.addView(panel, panelParams);
        }

        fixRow.addView(fixTitle, Ui.fill());
        fixRow.addView(fixValue);
        fixRow.setOnClickListener(v -> {
            String id = PermissionFix.missing(this, helper);
            if (id != null) {
                PermissionFix.fix(this, id, this::show);
            }
        });
        hint.attach(fixRow, () -> {
            String id = PermissionFix.missing(this, helper);
            return id == null ? "" : PermissionFix.hint(this, id);
        });
        LinearLayout.LayoutParams fixParams = rowParams();
        fixParams.bottomMargin = dp(18);
        if (page) column.addView(fixRow, fixParams);

        // Build all rows first, then place them: choice rows with afterSetting go directly below
        // their switch (e.g. "Netflix key target" below "Netflix key").
        List<View> settingRows = new ArrayList<>();
        List<String> settingKeys = new ArrayList<>();
        List<View> choiceRows = new ArrayList<>();
        List<String> choiceAnchors = new ArrayList<>();
        // A setting with attached rows (e.g. "Netflix key" with its target) opens its own page.
        List<String> fullKeys = new ArrayList<>();
        for (Setting s : helper.settings()) {
            fullKeys.add(s.key);
        }
        List<String> anchoredKeys = new ArrayList<>();
        for (Choice c : helper.choices()) {
            if (fullKeys.contains(c.afterSetting)) anchoredKeys.add(c.afterSetting);
        }
        List<Setting> allSettings = new ArrayList<>();
        for (Setting s : helper.settings()) {
            // Switches that belong to a setting's page show only there.
            if (sub == null ? s.parent == null : s.key.equals(sub) || sub.equals(s.parent)) allSettings.add(s);
        }
        List<Choice> allChoices = new ArrayList<>();
        for (Choice c : helper.choices()) {
            boolean anchored = anchoredKeys.contains(c.afterSetting);
            if (sub == null ? !anchored : anchored && c.afterSetting.equals(sub)) allChoices.add(c);
        }
        List<String> keys = new ArrayList<>();
        for (Setting s : allSettings) {
            keys.add(s.key);
        }
        for (Choice c : allChoices) {
            choiceAnchors.add(keys.contains(c.afterSetting) ? c.afterSetting : null);
        }
        // A switch with attached rows forms a block: 2 dp gap, nearly square inner corners,
        // attached rows greyed out while the switch is off.
        for (Setting s : allSettings) {
            LinearLayout row = Ui.row(this);
            row.addView(Ui.text(this, s.title, 17, Ui.TEXT, true), Ui.fill());
            Switch toggle = null;
            TextView linkValue = null;
            if (sub == null && anchoredKeys.contains(s.key)) {
                // Opens the setting's own page: value and arrow instead of a switch.
                linkValue = Ui.dimText(this, "", 17);
                row.addView(linkValue);
                row.addView(Ui.chevron(this));
                Ui.setOpens(row, true);
                row.setOnClickListener(v -> startActivity(new android.content.Intent(this, DetailActivity.class)
                        .putExtra(EXTRA_ID, helper.id()).putExtra(EXTRA_SUB, s.key)));
            } else {
                toggle = Ui.toggle(this);
                row.addView(toggle);
                row.setOnClickListener(v -> {
                boolean value = !Prefs.setting(this, helper, s);
                Prefs.setSetting(this, helper, s.key, value);
                helper.onSettingChanged(s.key, value);
                // Accessibility events can change with the setting.
                Hub.updateAccessibility();
                show();
                });
            }
            hint.attach(row, () -> Prefs.setting(this, helper, s) ? s.hintOn : s.hintOff);
            settings.add(s);
            toggles.add(toggle);
            linkValues.add(linkValue);
            settingRows.add(row);
            settingKeys.add(s.key);
        }

        for (int ci = 0; ci < allChoices.size(); ci++) {
            Choice c = allChoices.get(ci);
            String anchor = choiceAnchors.get(ci);
            LinearLayout row = Ui.row(this);
            choiceAnchorIndex.add(anchor == null ? -1 : keys.indexOf(anchor));
            row.addView(Ui.text(this, c.title, 17, Ui.TEXT, true), Ui.fill());
            TextView value = Ui.dimText(this, "", 16);
            value.setPadding(dp(16), 0, 0, 0);
            // Long values (e.g. a key mapping) must not squeeze the title out of the row.
            value.setMaxWidth(dp(190));
            row.addView(value);
            TextView arrow = Ui.chevron(this);
            row.addView(arrow);
            choiceArrows.add(arrow);
            // With only "On"/"Off", the row shows a switch instead of the text.
            Switch choiceToggle = Ui.toggle(this);
            choiceToggle.setVisibility(View.GONE);
            row.addView(choiceToggle);
            choiceToggles.add(choiceToggle);
            row.setOnClickListener(v -> c.open.open(this, this::show));
            hint.attach(row, c.hint);
            choices.add(c);
            choiceValues.add(value);
            choiceRows.add(row);
            choiceRowViews.add(row);
        }

        List<View> ordered = new ArrayList<>();
        for (int i = 0; i < settingRows.size(); i++) {
            ordered.add(settingRows.get(i));
            // Attached rows go below the last switch of their setting's page.
            boolean more = i + 1 < allSettings.size() && allSettings.get(i + 1).parent != null;
            if (more) continue;
            for (int j = 0; j < choiceRows.size(); j++) {
                if (sub != null ? sub.equals(choiceAnchors.get(j)) : settingKeys.get(i).equals(choiceAnchors.get(j))) {
                    ordered.add(choiceRows.get(j));
                }
            }
        }
        for (int j = 0; j < choiceRows.size(); j++) {
            if (choiceAnchors.get(j) == null) {
                ordered.add(choiceRows.get(j));
            }
        }
        for (View row : ordered) {
            column.addView(row, rowParams());
            if (firstRow == null) {
                firstRow = row;
            }
        }

        hintBarHolder.addView(hint.view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        String note = helper.detailNote();
        if (note != null) {
            TextView noteView = Ui.text(this, note, 13, Ui.TEXT_DIM, false);
            noteView.setPadding(dp(20), dp(14), dp(20), 0);
            column.addView(noteView);
        }
        if (step >= 0) {
            column.addView(Setup.footer(this, step));
        }

        setContentView(root);
        if (firstRow != null) {
            firstRow.requestFocus();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(refresh);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    private void refreshLoop() {
        show();
        handler.postDelayed(refresh, 1000);
    }

    private void show() {
        Status s = Hub.status(helper);
        if (status.view.getParent() != null) status.set(s);
        if (mainToggle != null) {
            mainToggle.setChecked(Prefs.enabled(this, helper));
        }
        details.setText(s.detail == null ? "" : s.detail);
        String missing = Prefs.enabled(this, helper) ? PermissionFix.missing(this, helper) : null;
        boolean showFix = missing != null;
        fixRow.setVisibility(showFix ? View.VISIBLE : View.GONE);
        if (showFix) {
            fixTitle.setText("Grant " + PermissionFix.title(missing));
            fixValue.setText(PermissionFix.busy(missing) ? "Waiting for the TV…" : "");
        }
        details.setVisibility(s.detail == null || s.detail.isEmpty() ? View.GONE : View.VISIBLE);
        for (int i = 0; i < settings.size(); i++) {
            boolean on = Prefs.setting(this, helper, settings.get(i));
            if (toggles.get(i) != null) toggles.get(i).setChecked(on);
            if (linkValues.get(i) != null) linkValues.get(i).setText(on ? "On" : "Off");
        }
        for (int i = 0; i < choices.size(); i++) {
            String v = choices.get(i).value.get();
            boolean onOff = "On".equals(v) || "Off".equals(v);
            choiceValues.get(i).setText(v);
            choiceValues.get(i).setVisibility(onOff ? View.GONE : View.VISIBLE);
            choiceToggles.get(i).setVisibility(onOff ? View.VISIBLE : View.GONE);
            choiceToggles.get(i).setChecked("On".equals(v));
            boolean opens = !onOff && !v.isEmpty();
            choiceArrows.get(i).setVisibility(opens ? View.VISIBLE : View.GONE);
            Ui.setOpens(choiceRowViews.get(i), opens);
            int anchor = choiceAnchorIndex.get(i);
            if (anchor >= 0) {
                boolean on = Prefs.setting(this, helper, settings.get(anchor));
                // "Set in TVQuickActions" on: the target is set there, so this row is greyed out.
                String tqaKey = settings.get(anchor).key + "_tqa";
                for (Setting t : helper.settings()) {
                    if (t.key.equals(tqaKey) && Prefs.setting(this, helper, t)) on = false;
                }
                View row = choiceRowViews.get(i);
                row.setAlpha(on ? 1f : DISABLED_ALPHA);
                row.setFocusable(on);
            }
        }
        hint.refresh();
    }

    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        return Ui.rightOpens(this, event) || super.dispatchKeyEvent(event);
    }

    private LinearLayout.LayoutParams rowParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(7);
        return params;
    }

    private int dp(int value) {
        return Ui.dp(this, value);
    }
}
