package top.ligoudaner.classpoints.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import top.ligoudaner.classpoints.db.AppDatabase;
import top.ligoudaner.classpoints.model.PokemonRedemption;
import top.ligoudaner.classpoints.model.Student;
import top.ligoudaner.classpoints.util.PokemonCatalog;
import top.ligoudaner.classpoints.util.PokemonCatalog.Pokemon;
import top.ligoudaner.classpoints.util.PokemonCatalog.Tier;
import top.ligoudaner.classpoints.util.PokemonRewards;

final class PokemonRewardDialog {
    private final Context context;
    private final AppDatabase db;
    private final Student student;
    private final Button entry;
    private final PokemonRewards rewards;

    PokemonRewardDialog(Context context, AppDatabase db, Student student, Button entry) {
        this.context = context;
        this.db = db;
        this.student = student;
        this.entry = entry;
        rewards = new PokemonRewards(context, db);
    }

    void refreshEntry() {
        entry.setText("宝可梦兑换 · " + PokemonRewards.format(rewards.balance(student.id)) + " 分");
    }

    void show() {
        open(false);
    }

    private void open(boolean history) {
        List<PokemonRedemption> records = db.pokemonRedemptionDao().history(student.id);
        Set<Integer> owned = new HashSet<>();
        for (PokemonRedemption record : records) {
            if (record.revokedAt == null) {
                owned.add(record.pokemonId);
            }
        }

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), 0, dp(24), dp(12));

        TextView summary = text("兑换余额 " + PokemonRewards.format(rewards.balance(student.id))
                + " 分 · 已领养 " + owned.size() + "/" + PokemonCatalog.ALL.size(), 15);
        summary.setPadding(0, dp(8), 0, dp(8));
        content.addView(summary);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(student.name + (history ? " · 兑换记录" : " · 宝可梦图鉴"))
                .setView(scroll)
                .setNeutralButton(history ? "返回图鉴" : "兑换记录", (d, which) -> open(!history))
                .setNegativeButton("关闭", null)
                .create();

        if (history) {
            addHistory(content, records, dialog);
        } else {
            addCatalog(content, owned, dialog);
        }
        dialog.show();
    }

    private void addCatalog(LinearLayout content, Set<Integer> owned, AlertDialog dialog) {
        double balance = rewards.balance(student.id);
        Tier previous = null;
        for (Pokemon pokemon : PokemonCatalog.ALL) {
            if (pokemon.tier != previous) {
                TextView heading = text(pokemon.tier.label, 14);
                heading.setTypeface(null, Typeface.BOLD);
                heading.setPadding(0, dp(12), 0, dp(4));
                content.addView(heading);
                previous = pokemon.tier;
            }
            int cost = rewards.cost(pokemon.tier);
            boolean collected = owned.contains(pokemon.id);
            String status = collected ? "已领养" : cost + " 分";
            if (!collected && balance < cost) {
                status += " · 还差 " + PokemonRewards.format(cost - balance) + " 分";
            }
            View row = addRow(content, pokemon, status);
            String previewStatus = pokemon.tier.label + " · " + status;
            row.setOnClickListener(v -> {
                AlertDialog.Builder preview = artworkPreview(pokemon, previewStatus);
                if (!collected && balance >= cost) {
                    preview.setPositiveButton("兑换", (d, which) -> confirmRedemption(pokemon, cost, dialog));
                }
                preview.show();
            });
        }
    }

    private void addHistory(LinearLayout content, List<PokemonRedemption> records, AlertDialog dialog) {
        if (records.isEmpty()) {
            content.addView(text("暂无兑换记录", 16));
        }
        for (PokemonRedemption record : records) {
            Pokemon pokemon = PokemonCatalog.find(record.pokemonId);
            Date date = new Date(record.redeemedAt);
            String status = DateFormat.getDateFormat(context).format(date) + " "
                    + DateFormat.getTimeFormat(context).format(date)
                    + "\n" + (record.revokedAt == null ? "已兑换 · " : "已撤销 · 已退还 ") + record.cost + " 分";
            View row = addRow(content, pokemon, status);
            row.setOnClickListener(v -> {
                AlertDialog.Builder preview = artworkPreview(pokemon, status);
                if (record.revokedAt == null) {
                    preview.setPositiveButton("撤销兑换", (d, which) -> confirmRevoke(record, pokemon, dialog));
                }
                preview.show();
            });
        }
    }

    private AlertDialog.Builder artworkPreview(Pokemon pokemon, String status) {
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(8), dp(24), dp(12));

        ImageView artwork = new ImageView(context);
        artwork.setImageResource(pokemon.artwork);
        artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artwork.setContentDescription(pokemon.name + "大图");
        int screenHeight = context.getResources().getConfiguration().screenHeightDp;
        int imageHeight = Math.min(320, screenHeight * 45 / 100);
        content.addView(artwork, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(imageHeight)));

        TextView caption = text(status, 15);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(0, dp(12), 0, 0);
        content.addView(caption);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);
        return new AlertDialog.Builder(context)
                .setTitle(pokemon.name)
                .setView(scroll)
                .setNegativeButton("关闭", null);
    }

    private View addRow(LinearLayout content, Pokemon pokemon, String status) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(60));
        TypedValue background = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, background, true)) {
            row.setBackgroundResource(background.resourceId);
        }
        ImageView image = new ImageView(context);
        image.setImageResource(pokemon.sprite);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(image, new LinearLayout.LayoutParams(dp(56), dp(52)));
        TextView label = text(pokemon.name + "\n" + status, 16);
        label.setPadding(dp(10), dp(6), 0, dp(6));
        row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        content.addView(row);
        return row;
    }

    private void confirmRedemption(Pokemon pokemon, int cost, AlertDialog parent) {
        new AlertDialog.Builder(context)
                .setTitle("兑换" + pokemon.name)
                .setMessage("为 " + student.name + "（学号 " + student.id + "）兑换，需扣除 " + cost + " 兑换积分。")
                .setNegativeButton("取消", null)
                .setPositiveButton("确认兑换", (dialog, which) -> {
                    PokemonRewards.Result result = rewards.redeem(student.id, pokemon, cost);
                    switch (result) {
                        case REDEEMED: notifyUser("已领养" + pokemon.name); break;
                        case ALREADY_OWNED: notifyUser("这只宝可梦已经领养"); break;
                        case INSUFFICIENT: notifyUser("兑换积分不足"); break;
                        case PRICE_CHANGED: notifyUser("价格已更新，请重新确认"); break;
                        case STUDENT_MISSING: notifyUser("学生已不在当前班级"); break;
                    }
                    refreshEntry();
                    parent.dismiss();
                    open(false);
                })
                .show();
    }

    private void confirmRevoke(PokemonRedemption record, Pokemon pokemon, AlertDialog parent) {
        new AlertDialog.Builder(context)
                .setTitle("撤销" + pokemon.name + "的兑换")
                .setMessage("从 " + student.name + " 的图鉴移除" + pokemon.name + "，并退还 " + record.cost + " 兑换积分。")
                .setNegativeButton("取消", null)
                .setPositiveButton("确认撤销", (dialog, which) -> {
                    int updated = db.pokemonRedemptionDao().revoke(student.id, record.id, System.currentTimeMillis());
                    notifyUser(updated == 0 ? "这条兑换已撤销" : "已退还 " + record.cost + " 分");
                    refreshEntry();
                    parent.dismiss();
                    open(true);
                })
                .show();
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        return view;
    }

    private void notifyUser(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
