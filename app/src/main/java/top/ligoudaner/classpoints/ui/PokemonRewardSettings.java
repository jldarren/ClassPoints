package top.ligoudaner.classpoints.ui;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.List;
import java.util.Set;

import top.ligoudaner.classpoints.model.Rule;
import top.ligoudaner.classpoints.util.PokemonCatalog.Tier;
import top.ligoudaner.classpoints.util.PokemonRewards;
import top.ligoudaner.classpoints.util.RuleManager;

public final class PokemonRewardSettings {
    private final Context context;
    private final PokemonRewards rewards;

    public PokemonRewardSettings(Context context, PokemonRewards rewards) {
        this.context = context;
        this.rewards = rewards;
    }

    public void show() {
        new AlertDialog.Builder(context)
                .setTitle("宝可梦兑换设置")
                .setItems(new String[]{"可赚取兑换积分的细则", "各档兑换价格"},
                        (dialog, which) -> {
                            if (which == 0) {
                                showRules();
                            } else {
                                showPrices();
                            }
                        })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void showRules() {
        List<Rule> rules = RuleManager.getPositiveRules();
        Set<String> eligible = rewards.eligibleRules();
        String[] labels = new String[rules.size()];
        boolean[] checked = new boolean[rules.size()];
        for (int i = 0; i < rules.size(); i++) {
            Rule rule = rules.get(i);
            labels[i] = rule.category + " · " + rule;
            checked[i] = eligible.contains(PokemonRewards.ruleKey(rule));
        }
        new AlertDialog.Builder(context)
                .setTitle("勾选可赚取兑换积分的细则")
                .setMultiChoiceItems(labels, checked, (dialog, which, selected) -> {
                    String key = PokemonRewards.ruleKey(rules.get(which));
                    if (selected) {
                        eligible.add(key);
                    } else {
                        eligible.remove(key);
                    }
                })
                .setPositiveButton("保存", (dialog, which) -> rewards.saveEligibleRules(eligible))
                .setNegativeButton("取消", null)
                .show();
    }

    private void showPrices() {
        LinearLayout fields = new LinearLayout(context);
        fields.setOrientation(LinearLayout.VERTICAL);
        int inset = Math.round(24 * context.getResources().getDisplayMetrics().density);
        fields.setPadding(inset, 0, inset, 0);
        Tier[] tiers = Tier.values();
        EditText[] inputs = new EditText[tiers.length];
        for (Tier tier : tiers) {
            com.google.android.material.textfield.TextInputLayout field =
                    new com.google.android.material.textfield.TextInputLayout(context);
            field.setHint(tier.label + "（积分）");
            EditText input = new com.google.android.material.textfield.TextInputEditText(field.getContext());
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            input.setText(String.valueOf(rewards.cost(tier)));
            field.addView(input);
            fields.addView(field);
            inputs[tier.ordinal()] = input;
        }
        ScrollView scroll = new ScrollView(context);
        scroll.addView(fields);
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("各档兑换价格")
                .setView(scroll)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int[] costs = new int[tiers.length];
            int previous = 0;
            for (int i = 0; i < tiers.length; i++) {
                try {
                    costs[i] = Integer.parseInt(inputs[i].getText().toString().trim());
                } catch (NumberFormatException e) {
                    costs[i] = 0;
                }
                if (costs[i] <= previous) {
                    inputs[i].setError(i == 0 ? "请输入正整数" : "价格须高于上一档");
                    inputs[i].requestFocus();
                    return;
                }
                previous = costs[i];
            }
            rewards.saveCosts(costs);
            Toast.makeText(context, "已保存兑换价格", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
    }
}
