package tv.bestseat.helper;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Main page: one row per helper with name.
 * The row opens the helper's detail page; the switch next to it turns the helper on and off.
 * Below: Permissions, Setup wizard, Backup and About.
 */
public final class MainActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = this::refreshLoop;
    private final List<Helper> helpers = new ArrayList<>();
    private Hint hint;
    private View firstRow;
    /** Glyph of the group whose rows are being built. */
    private int glyph;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Hub.init(this);
        if (!Setup.done(this)) {
            Setup.go(this, 0);
            return;
        }

        Ui.apply(this);
        Ui.Shell shell = Ui.shell(this, "Best Seat Helper", IconDrawable.REMOTE);
        LinearLayout column = shell.list;
        FrameLayout root = shell.root;

        hint = new Hint(this);
        hint.icon = shell.icon;
        // One heading per group, its rows below; the big icon follows the focused group.
        for (String name : Categories.NAMES) {
            boolean general = Categories.GENERAL.equals(name);
            List<Helper> group = Categories.helpers(name);
            if (!general && group.isEmpty()) continue;
            column.addView(Ui.section(this, name, column.getChildCount() == 0));
            glyph = Categories.glyph(name);
            if (general) {
                generalRows(column);
            } else {
                for (Helper h : group) {
                    column.addView(helperRow(h), rowParams());
                }
            }
        }
        shell.hintHolder.addView(hint.view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(root);
        if (firstRow != null) firstRow.requestFocus();
    }

    private View plainRow(LinearLayout column, int glyph, String title, String hintText, Runnable click) {
        LinearLayout row = Ui.row(this);
        row.addView(Ui.text(this, title, 17, Ui.TEXT, true), Ui.fill());
        row.setOnClickListener(v -> click.run());
        hint.attach(row, () -> hintText, this.glyph);
        column.addView(row, rowParams());
        if (firstRow == null) firstRow = row;
        return row;
    }

    private void generalRows(LinearLayout column) {
        plainRow(column, IconDrawable.SHIELD, "Permissions",
                "Check which permissions are granted and how to grant the missing ones.",
                () -> Dialogs.permissions(this));
        plainRow(column, IconDrawable.REFRESH, "Setup wizard", "Run the setup for this TV again.",
                () -> Setup.go(this, 0));
        plainRow(column, IconDrawable.BACKUP, "Backup", "Save your settings to the TV or restore them.",
                () -> Backup.show(this));
        plainRow(column, IconDrawable.INFO, "About", "Show version, creator and credits.",
                () -> Dialogs.about(this));
    }

    private View helperRow(Helper h) {
        LinearLayout row = Ui.row(this);

        row.addView(Ui.text(this, h.title(), 17, Ui.TEXT, true), Ui.fill());
        if (!h.isAction()) {
            row.addView(Ui.chevron(this));
            Ui.setOpens(row, true);
        }

        helpers.add(h);

        // The row opens the helper's settings; the switch next to it turns the helper on and off.
        row.setOnClickListener(v -> {
            if (h.isAction()) {
                h.runAction(this);
                show();
            } else {
                openDetail(h);
            }
        });
        hint.attach(row, () -> h.isAction() ? h.description() + " " + h.actionHint()
                : "Open the settings for " + h.title() + ".", glyph);
        if (firstRow == null) {
            firstRow = row;
        }

        return row;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return Ui.rightOpens(this, event) || super.dispatchKeyEvent(event);
    }

    private void openDetail(Helper h) {
        startActivity(new Intent(this, DetailActivity.class).putExtra(DetailActivity.EXTRA_ID, h.id()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        Hub.sync(this);
        handler.post(refresh);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    /** Refreshes the display every second while the app is in front. */
    private void refreshLoop() {
        show();
        handler.postDelayed(refresh, 1000);
    }

    private void show() {
        hint.refresh();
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
