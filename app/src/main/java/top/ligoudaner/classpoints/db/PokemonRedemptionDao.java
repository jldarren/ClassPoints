package top.ligoudaner.classpoints.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import top.ligoudaner.classpoints.model.PokemonRedemption;

@Dao
public interface PokemonRedemptionDao {
    @Insert
    void insert(PokemonRedemption redemption);

    @Query("SELECT * FROM pokemon_redemptions WHERE studentId = :studentId ORDER BY id DESC")
    List<PokemonRedemption> history(int studentId);

    @Query("SELECT EXISTS(SELECT 1 FROM pokemon_redemptions WHERE studentId = :studentId AND pokemonId = :pokemonId AND revokedAt IS NULL)")
    boolean owns(int studentId, int pokemonId);

    @Query("SELECT COALESCE(SUM(cost), 0) FROM pokemon_redemptions WHERE studentId = :studentId AND revokedAt IS NULL")
    long spent(int studentId);

    @Query("UPDATE pokemon_redemptions SET revokedAt = :timestamp WHERE studentId = :studentId AND id = :id AND revokedAt IS NULL")
    int revoke(int studentId, long id, long timestamp);
}
