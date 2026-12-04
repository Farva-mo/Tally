package com.example.tally;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * 12 - Home. A cross-group activity feed: your net balance across every group, and the most
 * recent expenses logged anywhere, newest first. Distinct from {@link GroupsHomeActivity},
 * which lists the groups themselves.
 */
public class HomeFeedActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home_feed);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.nav_groups).setOnClickListener(v ->
                GroupNav.openTop(this, GroupsHomeActivity.class));
        findViewById(R.id.nav_profile).setOnClickListener(v ->
                GroupNav.openTop(this, ProfileSettingsActivity.class));

        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-read expenses every time this screen becomes visible -- adding one and coming
        // back here (without recreating the Activity) must show it immediately.
        refresh();
    }

    private void refresh() {
        List<Expense> allExpenses = ExpenseStore.list(this);
        bindNetBalance(allExpenses);
        bindFeed(allExpenses);
    }

    private void bindNetBalance(List<Expense> allExpenses) {
        Map<String, Long> balances = BalanceCalculator.balances(allExpenses);
        long youBalance = balances.containsKey("You") ? balances.get("You") : 0L;
        TextView balance = findViewById(R.id.text_home_net_balance);
        TextView detail = findViewById(R.id.text_home_net_detail);
        if (balance != null) balance.setText(formatMoney(youBalance));
        if (detail != null) {
            detail.setText(youBalance >= 0
                    ? getString(R.string.home_net_detail_owed)
                    : getString(R.string.home_net_detail_owe));
        }
    }

    private void bindFeed(List<Expense> allExpenses) {
        List<Expense> sorted = new ArrayList<>(allExpenses);
        Collections.sort(sorted, (a, b) -> Long.compare(b.createdAt, a.createdAt));

        LinearLayout container = findViewById(R.id.layout_home_feed);
        if (container == null) return;
        container.removeAllViews();

        if (sorted.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.home_feed_empty);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, 32, 0, 32);
            empty.setTextColor(getColor(R.color.tally_text_secondary));
            container.addView(empty);
            return;
        }

        for (Expense expense : sorted) {
            Group group = GroupStore.get(this, expense.groupId);
            String groupName = group != null ? group.name : expense.groupId;

            TextView title = new TextView(this);
            title.setText(getString(R.string.home_feed_row_fmt, groupName, expense.description));
            title.setTextColor(getColor(R.color.tally_text_primary));
            title.setTextSize(14f);
            title.setPadding(0, 16, 0, 0);
            container.addView(title);

            TextView detail = new TextView(this);
            detail.setText(getString(R.string.home_feed_detail_fmt,
                    expense.paidBy, formatMoney(expense.amountCents)));
            detail.setTextColor(getColor(R.color.tally_text_secondary));
            detail.setTextSize(12f);
            detail.setPadding(0, 2, 0, 16);
            container.addView(detail);

            android.view.View divider = new android.view.View(this);
            divider.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
            divider.setBackgroundColor(getColor(R.color.tally_border));
            container.addView(divider);
        }
    }

    private String formatMoney(long cents) {
        return String.format(Locale.US, "%s$%.2f",
                cents >= 0 ? "+" : "-", Math.abs(cents) / 100.0);
    }
}
