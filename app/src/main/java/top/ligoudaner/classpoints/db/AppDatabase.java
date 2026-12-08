package top.ligoudaner.classpoints.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import top.ligoudaner.classpoints.model.PointRecord;
import top.ligoudaner.classpoints.model.Student;
import top.ligoudaner.classpoints.model.PokemonRedemption;

@Database(entities = {Student.class, PointRecord.class, PokemonRedemption.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract StudentDao studentDao();
    public abstract PointRecordDao pointRecordDao();
    public abstract PokemonRedemptionDao pokemonRedemptionDao();

    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE point_records ADD COLUMN rewardCredits REAL NOT NULL DEFAULT 0");
            db.execSQL("CREATE TABLE pokemon_redemptions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "studentId INTEGER NOT NULL, pokemonId INTEGER NOT NULL, cost INTEGER NOT NULL, "
                    + "redeemedAt INTEGER NOT NULL, revokedAt INTEGER, "
                    + "FOREIGN KEY(studentId) REFERENCES students(id) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX index_pokemon_redemptions_studentId ON pokemon_redemptions(studentId)");
        }
    };

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "class_points_db")
                            .addMigrations(MIGRATION_1_2)
                            .allowMainThreadQueries() // Simplification for this project
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
