package adventure.enchants;
import adventure.characters.Ability;
import adventure.enchants.Enchantment.Rarity;
import adventure.enchants.Enchantment.Type;
import adventure.world.NodeType;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** offers three eligible enchant rewards after a completed fight */
public final class EnchantFactory {
    /** rarity-specific enchant pools; static effects appear at exactly one tier */
    private static final Type[] BASIC={Type.RESOURCE,Type.DAMAGE,Type.BLOCK}; //common and rare
    private static final Type[] EPIC={Type.RESOURCE,Type.DAMAGE,Type.BLOCK,Type.SURGE,Type.AP_REDUCE}; //epic-only ap reduction
    private static final Type[] LEGENDARY={Type.RESOURCE,Type.DAMAGE,Type.BLOCK,Type.SURGE,Type.REPEAT,Type.FREE_ONCE,Type.GOLD_DAMAGE}; //strong specials
    /** utility class */
    private EnchantFactory() {}
    /** rolls an eligible three-choice reward
     * @param kind encounter difficulty
     * @param random seeded random generator
     * @param applied current card enchantments
     * @param cards current class abilities
     * @return eligible offers, or empty list when all cards are full
     */
    public static List<Enchantment> offer(NodeType kind,Random random,CardEnchantments applied,Ability[] cards) {
        if(!applied.hasSpace()) return List.of();
        List<Enchantment> offers=new ArrayList<>(); //distinct reward choices
        for(int attempt=0;attempt<300&&offers.size()<3;attempt++) {
            Rarity rarity=rarity(kind,random); //encounter rarity roll
            Type[] pool=switch(rarity) {
                case COMMON,RARE -> BASIC;
                case EPIC -> EPIC;
                case LEGENDARY -> LEGENDARY;
            }; //effects permitted at rolled rarity
            Type type=pool[random.nextInt(pool.length)]; //effect type
            int value=switch(type) {
                case RESOURCE -> 3+rarity.ordinal()*3+random.nextInt(3);
                case DAMAGE -> 8+rarity.ordinal()*8+random.nextInt(5);
                case BLOCK -> 3+rarity.ordinal()*3+random.nextInt(3);
                case SURGE -> 35+rarity.ordinal()*15+random.nextInt(8);
                default -> 1;
            };
            Enchantment enchant=new Enchantment(type,rarity,value); //candidate offer
            if(offers.stream().anyMatch(e->e.type()==type)) continue;
            boolean eligible=false; //at least one target can use reward
            for(int i=0;i<cards.length;i++) if(applied.canBind(i,cards[i],enchant)) eligible=true;
            if(eligible) offers.add(enchant);
        }
        return List.copyOf(offers);
    }
    /** rarity weights favor elite/boss rewards
     * @param kind encounter type
     * @param random roll generator
     * @return rarity tier
     */
    private static Rarity rarity(NodeType kind,Random random) {
        int roll=random.nextInt(100); //rarity roll
        if(kind==NodeType.BOSS) return roll<20?Rarity.COMMON:roll<58?Rarity.RARE:roll<88?Rarity.EPIC:Rarity.LEGENDARY;
        if(kind==NodeType.ELITE) return roll<40?Rarity.COMMON:roll<78?Rarity.RARE:roll<96?Rarity.EPIC:Rarity.LEGENDARY;
        return roll<65?Rarity.COMMON:roll<93?Rarity.RARE:roll<99?Rarity.EPIC:Rarity.LEGENDARY;
    }
}


