package com.example.tally;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * 07 - Settle up. Shows the minimal set of payments that clears every balance in the group.
 */
public class SettleUpActivity extends AppCompatActivity {

    private String groupId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settle_up);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        GroupNav.bind(this);

        findViewById(R.id.button_history).setOnClickListener(v ->
                GroupNav.openTop(this, ExpenseHistoryActivity.class));

        groupId = getIntent().getStringExtra(Extras.GROUP_ID);
        if (groupId == null) groupId = "cocoa-beach";
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-read settlements every time this screen becomes visible -- adding an expense and
        // coming back here (without recreating the Activity) must show it immediately.
        refresh();
    }

    private void refresh() {
        List<Expense> expenses = ExpenseStore.listForGroup(this, groupId);
        List<BalanceCalculator.Settlement> settlements = BalanceCalculator.settlements(expenses);
        bindPayments(settlements);
    }

    /** Builds one card per real settlement -- no fixed limit on how many can show. */
    private void bindPayments(List<BalanceCalculator.Settlement> settlements) {
        LinearLayout container = findViewById(R.id.layout_payment_container);
        if (container == null) return;
        container.removeAllViews();

        if (settlements.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.settle_up_empty);
            empty.setTextColor(getColor(R.color.tally_text_secondary));
            empty.setPadding(0, 24, 0, 24);
            container.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (BalanceCalculator.Settlement settlement : settlements) {
            View card = inflater.inflate(R.layout.item_settle_payment, container, false);
            TextView route = card.findViewById(R.id.text_payment_route);
            TextView amount = card.findViewById(R.id.text_payment_amount);
            route.setText(settlement.from + " pays " + settlement.to);
            amount.setText(String.format(Locale.US, "$%.2f", settlement.amountCents / 100.0));
            card.findViewById(R.id.button_mark_settled).setOnClickListener(v -> {
                card.setVisibility(View.GONE);
                Toast.makeText(this, "Marked as settled", Toast.LENGTH_SHORT).show();
            });
            container.addView(card);
        }
    }
}
