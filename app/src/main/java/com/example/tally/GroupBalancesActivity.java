package com.example.tally;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;

/**
 * 05 - Group balances. Shows real balances for the group, computed from stored expenses.
 */
public class GroupBalancesActivity extends AppCompatActivity {

    static final String EXTRA_JUST_JOINED = "just_joined";

    private String groupId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_group_balances);
        String extraGroupId = getIntent().getStringExtra(Extras.GROUP_ID);
        groupId = extraGroupId != null ? extraGroupId : "cocoa-beach";

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        GroupNav.bindBackAndRail(this);

        if (getIntent().getBooleanExtra(EXTRA_JUST_JOINED, false)) {
            String message = getString(R.string.joined_banner_fmt,
                    getString(R.string.group_name_cocoa_beach));
            Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_LONG).show();
        }

        // The landscape layout merges Balances + Settle up into one screen, so it has
        // neither the portrait tabs nor a dedicated "Settle up" button.
        View tabBalances = findViewById(R.id.tab_balances);
        if (tabBalances != null) {
            GroupNav.bindTabs(this);
        }

        View settleUpButton = findViewById(R.id.button_settle_up);
        if (settleUpButton != null) {
            settleUpButton.setOnClickListener(v -> {
                Intent intent = new Intent(this, SettleUpActivity.class);
                intent.putExtra(Extras.GROUP_ID, groupId);
                startActivity(intent);
            });
        }

        findViewById(R.id.button_add_expense).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddExpenseActivity.class);
            intent.putExtra(Extras.GROUP_ID, groupId);
            startActivity(intent);
        });

        View markAllSettled = findViewById(R.id.button_mark_all_settled);
        if (markAllSettled != null) {
            markAllSettled.setOnClickListener(v -> {
                markAllSettled.setVisibility(View.GONE);
                android.widget.LinearLayout paymentContainer =
                        findViewById(R.id.layout_group_payment_container);
                if (paymentContainer != null) paymentContainer.setVisibility(View.GONE);
                android.widget.Toast.makeText(this, "Marked as settled",
                        android.widget.Toast.LENGTH_SHORT).show();
            });
        }

        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-read balances every time this screen becomes visible, not just on first create --
        // adding an expense and returning here (without recreating the Activity) must show the
        // updated numbers immediately.
        refresh();
    }

    /** Re-reads expenses and re-binds every balance-dependent view. Safe to call repeatedly. */
    private void refresh() {
        Group group = GroupStore.get(this, groupId);
        if (group != null) {
            android.widget.TextView title = findViewById(R.id.text_group_title);
            if (title != null) title.setText(group.name);
        }
        java.util.List<Expense> expenses = ExpenseStore.listForGroup(this, groupId);
        java.util.Map<String, Long> balances = BalanceCalculator.balances(expenses);
        long youBalance = balances.containsKey("You") ? balances.get("You") : 0L;
        android.widget.TextView net = findViewById(R.id.text_net_balance);
        android.widget.TextView detail = findViewById(R.id.text_net_detail);
        if (net != null) net.setText(formatMoney(youBalance));
        if (detail != null) {
            detail.setText(youBalance >= 0 ? "People owe you" : "You owe people");
        }

        android.widget.TextView bigBalance = findViewById(R.id.text_net_balance_big);
        if (bigBalance != null) {
            bigBalance.setText(formatMoney(youBalance));
            bigBalance.setTextColor(bigBalance.getContext().getColor(
                    youBalance >= 0 ? R.color.tally_primary : R.color.tally_negative));
        }
        android.widget.TextView bigSubtitle = findViewById(R.id.text_net_balance_subtitle);
        if (bigSubtitle != null) {
            long paidByYou = 0;
            long yourShare = 0;
            for (Expense expense : expenses) {
                if ("You".equals(expense.paidBy)) {
                    paidByYou += expense.amountCents;
                }
                if (!expense.splitWith.isEmpty() && expense.splitWith.contains("You")) {
                    yourShare += expense.amountCents / expense.splitWith.size();
                }
            }
            bigSubtitle.setText(getString(R.string.net_balance_detail_fmt,
                    String.format(java.util.Locale.US, "%.2f", paidByYou / 100.0),
                    String.format(java.util.Locale.US, "%.2f", yourShare / 100.0)));
        }

        bindMemberBalance(R.id.text_member_balance_you, balances, "You");
        bindMemberBalance(R.id.text_member_balance_ethan, balances, "Ethan");
        bindMemberBalance(R.id.text_member_balance_mohammad, balances, "Mohammad");
        bindMemberBalance(R.id.text_member_balance_jordan, balances, "Jordan");
        bindMemberBalance(R.id.text_member_balance_priya, balances, "Priya");

        // Only the landscape layout has a settlement-plan preview pane.
        bindSettlementPreview(BalanceCalculator.settlements(expenses));
    }

    /** Landscape-only settlement-plan preview pane; no-op (null container) in portrait. */
    private void bindSettlementPreview(java.util.List<BalanceCalculator.Settlement> settlements) {
        android.widget.LinearLayout container = findViewById(R.id.layout_group_payment_container);
        if (container == null) return;
        container.removeAllViews();
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        for (BalanceCalculator.Settlement settlement : settlements) {
            View card = inflater.inflate(R.layout.item_group_payment, container, false);
            android.widget.TextView route = card.findViewById(R.id.text_payment_route);
            android.widget.TextView amount = card.findViewById(R.id.text_payment_amount);
            route.setText(settlement.from + " → " + settlement.to);
            amount.setText(String.format(java.util.Locale.US, "$%.2f",
                    settlement.amountCents / 100.0));
            container.addView(card);
        }
        View markAllSettled = findViewById(R.id.button_mark_all_settled);
        if (markAllSettled != null) {
            markAllSettled.setVisibility(settlements.isEmpty() ? View.GONE : View.VISIBLE);
        }
        container.setVisibility(settlements.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void bindMemberBalance(int viewId, java.util.Map<String, Long> balances, String member) {
        android.widget.TextView view = findViewById(viewId);
        if (view != null) {
            view.setText(formatMoney(balances.containsKey(member) ? balances.get(member) : 0L));
            view.setTextColor(view.getContext().getColor(
                    balances.containsKey(member) && balances.get(member) >= 0
                            ? R.color.tally_primary : R.color.tally_negative));
        }
    }

    private String formatMoney(long cents) {
        java.util.Locale locale = java.util.Locale.US;
        return String.format(locale, "%s$%.2f",
                cents >= 0 ? "+" : "-",
                Math.abs(cents) / 100.0);
    }
}
