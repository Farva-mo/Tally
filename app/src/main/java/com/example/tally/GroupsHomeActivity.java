package com.example.tally;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;

import java.util.List;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * 03 - Groups (home). Lists every real group, with real computed balances.
 */
public class GroupsHomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_groups_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.nav_home).setOnClickListener(v ->
                startActivity(new Intent(this, HomeFeedActivity.class)));
        findViewById(R.id.nav_profile).setOnClickListener(v ->
                GroupNav.openTop(this, ProfileSettingsActivity.class));

        findViewById(R.id.button_new_group).setOnClickListener(v ->
                startActivity(new Intent(this, NewGroupActivity.class)));

        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-read groups/balances every time this screen becomes visible -- adding an expense
        // or a group and coming back here (without recreating the Activity) must show it
        // immediately.
        refresh();
    }

    /** Builds one card per real group -- no fixed limit on how many can show. */
    private void refresh() {
        List<Group> groups = GroupStore.list(this);
        long totalOwed = 0;
        long totalOwe = 0;
        for (Group group : groups) {
            long youBalance = groupBalance(group.id);
            if (youBalance > 0) totalOwed += youBalance;
            if (youBalance < 0) totalOwe += -youBalance;
        }
        bindTotal(R.id.text_home_owed_total, totalOwed);
        bindTotal(R.id.text_home_owe_total, totalOwe);

        LinearLayout container = findViewById(R.id.layout_groups_container);
        if (container == null) return;
        container.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Group group : groups) {
            View card = inflater.inflate(R.layout.item_group_card, container, false);
            ((TextView) card.findViewById(R.id.text_group_name_placeholder)).setText(group.name);

            int expenseCount = ExpenseStore.listForGroup(this, group.id).size();
            TextView meta = card.findViewById(R.id.text_group_meta);
            if (meta != null) {
                meta.setText(getString(R.string.group_expense_count_fmt, expenseCount));
            }

            long youBalance = groupBalance(group.id);
            TextView balanceView = card.findViewById(R.id.text_group_balance_placeholder);
            if (balanceView != null) {
                balanceView.setText(formatSignedMoney(youBalance));
                int colorRes = youBalance > 0 ? R.color.tally_primary
                        : youBalance < 0 ? R.color.tally_negative
                        : R.color.tally_text_secondary;
                balanceView.setTextColor(getColor(colorRes));
            }
            card.setOnClickListener(v -> openGroup(group.id));
            container.addView(card);
        }
    }

    private void openGroup(String groupId) {
        Intent intent = new Intent(this, GroupBalancesActivity.class);
        intent.putExtra(Extras.GROUP_ID, groupId);
        startActivity(intent);
    }

    private long groupBalance(String groupId) {
        java.util.Map<String, Long> balances =
                BalanceCalculator.balances(ExpenseStore.listForGroup(this, groupId));
        return balances.containsKey("You") ? balances.get("You") : 0L;
    }

    private void bindTotal(int viewId, long cents) {
        TextView view = findViewById(viewId);
        if (view != null) {
            view.setText(String.format(java.util.Locale.US, "$%.2f", cents / 100.0));
        }
    }

    private String formatSignedMoney(long cents) {
        if (cents == 0) {
            return "$0.00";
        }
        return String.format(java.util.Locale.US, "%s$%.2f",
                cents > 0 ? "+" : "-", Math.abs(cents) / 100.0);
    }
}
