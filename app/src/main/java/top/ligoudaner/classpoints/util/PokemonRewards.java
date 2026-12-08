package top.ligoudaner.classpoints.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.DecimalFormat;
import java.util.HashSet;
import java.util.Set;

import top.ligoudaner.classpoints.db.AppDatabase;
import top.ligoudaner.classpoints.model.PointRecord;
import top.ligoudaner.classpoints.model.PokemonRedemption;
import top.ligoudaner.classpoints.model.Rule;
import top.ligoudaner.classpoints.model.Student;
import java.util.List;

public final class PokemonRewards {
    public enum Result { REDEEMED, ALREADY_OWNED, INSUFFICIENT, PRICE_CHANGED, STUDENT_MISSING }

    private final AppDatabase db;
    private final SharedPreferences preferences;

    public PokemonRewards(Context context, AppDatabase db) {
        this.db = db;
        preferences = context.getSharedPreferences("pokemon_rewards", Context.MODE_PRIVATE);
    }

    public static String ruleKey(Rule rule) {
        return rule.category + "\n" + rule.description;
    }

    public Set<String> eligibleRules() {
        Set<String> defaults = new HashSet<>();
        for (Rule rule : RuleManager.getPositiveRules()) {
            defaults.add(ruleKey(rule));
        }
        return new HashSet<>(preferences.getStringSet("eligible_rules", defaults));
    }

    public void saveEligibleRules(Set<String> rules) {
        preferences.edit().putStringSet("eligible_rules", new HashSet<>(rules)).apply();
    }

    private void assignCredits(PointRecord record, Set<String> eligible) {
        if (record.points <= 0) {
            return;
        }
        for (Rule rule : RuleManager.getRulesByCategory(record.category)) {
            if (rule.score == record.points && rule.description.equals(record.subCategory)
                    && eligible.contains(ruleKey(rule))) {
                record.rewardCredits = rule.score;
                return;
            }
        }
    }

    public int score(List<Integer> studentIds, Rule rule, boolean fromWeb) {
        Set<String> eligible = eligibleRules();
        return db.runInTransaction(() -> {
            int updated = 0;
            long timestamp = System.currentTimeMillis();
            String week = DateUtils.getWeekIdentifier();
            for (int id : studentIds) {
                Student student = db.studentDao().getStudentById(id);
                if (student == null) {
                    continue;
                }
                student.currentWeeklyPoints += rule.score;
                if (fromWeb) {
                    student.totalPoints += rule.score;
                }
                PointRecord record = new PointRecord(id, rule.category, rule.description, rule.score, timestamp, week);
                assignCredits(record, eligible);
                db.studentDao().update(student);
                db.pointRecordDao().insert(record);
                updated++;
            }
            return updated;
        });
    }

    public int cost(PokemonCatalog.Tier tier) {
        return preferences.getInt(tier.name(), tier.defaultCost);
    }

    public void saveCosts(int[] costs) {
        SharedPreferences.Editor editor = preferences.edit();
        for (PokemonCatalog.Tier tier : PokemonCatalog.Tier.values()) {
            editor.putInt(tier.name(), costs[tier.ordinal()]);
        }
        editor.apply();
    }

    public double balance(int studentId) {
        return db.pointRecordDao().earnedRewards(studentId) - db.pokemonRedemptionDao().spent(studentId);
    }

    public Result redeem(int studentId, PokemonCatalog.Pokemon pokemon, int quotedCost) {
        return db.runInTransaction(() -> {
            if (db.studentDao().getStudentById(studentId) == null) {
                return Result.STUDENT_MISSING;
            }
            if (db.pokemonRedemptionDao().owns(studentId, pokemon.id)) {
                return Result.ALREADY_OWNED;
            }
            if (cost(pokemon.tier) != quotedCost) {
                return Result.PRICE_CHANGED;
            }
            if (balance(studentId) < quotedCost) {
                return Result.INSUFFICIENT;
            }
            db.pokemonRedemptionDao().insert(
                    new PokemonRedemption(studentId, pokemon.id, quotedCost, System.currentTimeMillis()));
            return Result.REDEEMED;
        });
    }

    public static String format(double points) {
        return new DecimalFormat("0.##").format(points);
    }
}
