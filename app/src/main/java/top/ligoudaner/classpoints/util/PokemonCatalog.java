package top.ligoudaner.classpoints.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import top.ligoudaner.classpoints.R;

// Names, front sprites and artwork by National Pokédex number:
// https://github.com/NightCatSama/pokedex
public final class PokemonCatalog {
    public enum Tier {
        COMMON("普通", 10),
        RARE("稀有", 25),
        SUPER_RARE("超稀有", 50),
        LEGENDARY("传说／幻之", 100);

        public final String label;
        public final int defaultCost;

        Tier(String label, int defaultCost) {
            this.label = label;
            this.defaultCost = defaultCost;
        }
    }

    public static final class Pokemon {
        public final int id;
        public final String name;
        public final Tier tier;
        public final int sprite;
        public final int artwork;

        private Pokemon(int id, String name, Tier tier, int sprite, int artwork) {
            this.id = id;
            this.name = name;
            this.tier = tier;
            this.sprite = sprite;
            this.artwork = artwork;
        }
    }

    public static final List<Pokemon> ALL = Collections.unmodifiableList(Arrays.asList(
            new Pokemon(16, "波波", Tier.COMMON, R.drawable.pokemon_16, R.drawable.pokemon_art_16),
            new Pokemon(19, "小拉达", Tier.COMMON, R.drawable.pokemon_19, R.drawable.pokemon_art_19),
            new Pokemon(25, "皮卡丘", Tier.COMMON, R.drawable.pokemon_25, R.drawable.pokemon_art_25),
            new Pokemon(1, "妙蛙种子", Tier.RARE, R.drawable.pokemon_1, R.drawable.pokemon_art_1),
            new Pokemon(4, "小火龙", Tier.RARE, R.drawable.pokemon_4, R.drawable.pokemon_art_4),
            new Pokemon(7, "杰尼龟", Tier.RARE, R.drawable.pokemon_7, R.drawable.pokemon_art_7),
            new Pokemon(133, "伊布", Tier.RARE, R.drawable.pokemon_133, R.drawable.pokemon_art_133),
            new Pokemon(147, "迷你龙", Tier.SUPER_RARE, R.drawable.pokemon_147, R.drawable.pokemon_art_147),
            new Pokemon(149, "快龙", Tier.SUPER_RARE, R.drawable.pokemon_149, R.drawable.pokemon_art_149),
            new Pokemon(144, "急冻鸟", Tier.LEGENDARY, R.drawable.pokemon_144, R.drawable.pokemon_art_144),
            new Pokemon(145, "闪电鸟", Tier.LEGENDARY, R.drawable.pokemon_145, R.drawable.pokemon_art_145),
            new Pokemon(146, "火焰鸟", Tier.LEGENDARY, R.drawable.pokemon_146, R.drawable.pokemon_art_146),
            new Pokemon(150, "超梦", Tier.LEGENDARY, R.drawable.pokemon_150, R.drawable.pokemon_art_150),
            new Pokemon(151, "梦幻", Tier.LEGENDARY, R.drawable.pokemon_151, R.drawable.pokemon_art_151)
    ));

    private PokemonCatalog() {}

    public static Pokemon find(int id) {
        for (Pokemon pokemon : ALL) {
            if (pokemon.id == id) {
                return pokemon;
            }
        }
        throw new IllegalArgumentException("Unknown Pokémon ID " + id);
    }
}
