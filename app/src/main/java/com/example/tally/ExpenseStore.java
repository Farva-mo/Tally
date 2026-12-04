package com.example.tally;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class ExpenseStore {
    private static final String PREFS_NAME = "tally_expenses";
    private static final String KEY_EXPENSES = "expenses";
    private static final String KEY_SEEDED = "seeded";

    private ExpenseStore() {
    }

    static void save(Context context, Expense expense) {
        List<Expense> expenses = list(context);
        expenses.add(expense);
        JSONArray json = new JSONArray();
        try {
            for (Expense item : expenses) {
                json.put(item.toJson());
            }
        } catch (JSONException ignored) {
            return;
        }
        prefs(context).edit().putString(KEY_EXPENSES, json.toString()).apply();
    }

    static List<Expense> list(Context context) {
        seedIfNeeded(context);
        List<Expense> expenses = new ArrayList<>();
        String raw = prefs(context).getString(KEY_EXPENSES, "[]");
        try {
            JSONArray json = new JSONArray(raw);
            for (int i = 0; i < json.length(); i++) {
                JSONObject item = json.optJSONObject(i);
                if (item != null) {
                    expenses.add(Expense.fromJson(item));
                }
            }
        } catch (JSONException ignored) {
        }
        return expenses;
    }

    static List<Expense> listForGroup(Context context, String groupId) {
        List<Expense> result = new ArrayList<>();
        for (Expense expense : list(context)) {
            if (groupId == null || groupId.equals(expense.groupId)) {
                result.add(expense);
            }
        }
        return result;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Seeds a few realistic expenses per sample group on first launch, so the app demos well
     * out of the box instead of showing empty lists and $0.00 everywhere. Dinner Club is
     * deliberately left with none, to also show the "no expenses yet" / all-settled state.
     * Every seeded expense is paid by "You", matching the only payer the real UI can produce.
     */
    private static void seedIfNeeded(Context context) {
        SharedPreferences prefs = prefs(context);
        if (prefs.getBoolean(KEY_SEEDED, false)) {
            return;
        }
        // Set this before saving: save() -> list() -> seedIfNeeded() would otherwise recurse,
        // since the flag isn't flipped until after the loop.
        prefs.edit().putBoolean(KEY_SEEDED, true).apply();

        long now = System.currentTimeMillis();
        long day = 24L * 60 * 60 * 1000;
        List<Expense> expenses = new ArrayList<>();

        // Cocoa Beach trip -- 5 people, biggest trip, everyone participates.
        expenses.add(new Expense("seed-cb-1", "cocoa-beach", "Beach house rental", 45000, "You",
                members("You", "Ethan", "Mohammad", "Jordan", "Priya"), now - 9 * day, "Housing"));
        expenses.add(new Expense("seed-cb-2", "cocoa-beach", "Groceries", 12000, "You",
                members("You", "Ethan", "Mohammad", "Jordan", "Priya"), now - 8 * day, "Food"));
        expenses.add(new Expense("seed-cb-3", "cocoa-beach", "Snorkeling tour", 21000, "You",
                members("You", "Ethan", "Jordan"), now - 7 * day, "Activities"));
        expenses.add(new Expense("seed-cb-4", "cocoa-beach", "Dinner out", 18000, "You",
                members("You", "Mohammad", "Priya"), now - 6 * day, "Food"));
        expenses.add(new Expense("seed-cb-5", "cocoa-beach", "Gas for rental car", 6000, "You",
                members("You", "Ethan", "Mohammad", "Jordan", "Priya"), now - 5 * day, "Transport"));

        // Cabin Weekend -- smaller group, moderate balances.
        expenses.add(new Expense("seed-cw-1", "cabin-weekend", "Firewood & supplies", 4500, "You",
                members("You", "Ethan", "Mohammad"), now - 4 * day, "Supplies"));
        expenses.add(new Expense("seed-cw-2", "cabin-weekend", "Pizza night", 6300, "You",
                members("You", "Jordan", "Priya"), now - 3 * day, "Food"));
        expenses.add(new Expense("seed-cw-3", "cabin-weekend", "Board game cafe", 3600, "You",
                members("You", "Ethan", "Jordan"), now - 2 * day, "Activities"));

        // Dinner Club -- intentionally empty: shows the all-settled / no-expenses-yet state.

        for (Expense expense : expenses) {
            save(context, expense);
        }
    }

    private static List<String> members(String... names) {
        List<String> list = new ArrayList<>();
        for (String name : names) {
            list.add(name);
        }
        return list;
    }
}
