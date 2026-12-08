package top.ligoudaner.classpoints.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "pokemon_redemptions",
        foreignKeys = @ForeignKey(entity = Student.class, parentColumns = "id",
                childColumns = "studentId", onDelete = ForeignKey.CASCADE),
        indices = @Index("studentId"))
public class PokemonRedemption {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public int studentId;
    public int pokemonId;
    public int cost;
    public long redeemedAt;
    public Long revokedAt;

    public PokemonRedemption(int studentId, int pokemonId, int cost, long redeemedAt) {
        this.studentId = studentId;
        this.pokemonId = pokemonId;
        this.cost = cost;
        this.redeemedAt = redeemedAt;
    }
}
