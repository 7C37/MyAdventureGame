package adventure.items;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import adventure.items.Equipment.*;

/** rolls stage-scaled gear using slot-specific modifiers and rarity weights */
public final class EquipmentFactory {
    /** allowed modifiers per equipment slot */
    private static final Stat[] HELMET={Stat.MAX_HEALTH,Stat.RESOURCE_GAIN,Stat.BLOCK};
    private static final Stat[] ARMOR={Stat.DAMAGE_TAKEN,Stat.MAX_HEALTH,Stat.BLOCK};
    private static final Stat[] LEGS={Stat.GOLD_GAIN,Stat.RESOURCE_GAIN,Stat.DAMAGE_DEALT};
    private static final Stat[] RING={Stat.DAMAGE_DEALT,Stat.GOLD_GAIN,Stat.RESOURCE_GAIN,Stat.AP};
    /** fixed sprite picks, one icon per slot and rarity */
    private static final int[][] ICONS={{201,205,207,220},{222,226,231,237},{241,247,254,259},{571,577,586,596}};
    /** prevents instances */
    private EquipmentFactory() {}
    /** creates a complete shop inventory, one item per slot
     * @param stage stage number 1-3
     * @param random run random generator
     * @return fixed shop stock
     */
    public static List<Equipment> shop(int stage,Random random) {
        List<Equipment> stock=new ArrayList<>(); //one item per slot
        for(Slot slot:Slot.values()) stock.add(roll(slot,stage,random,null));
        return stock;
    }
    /** creates one item w/ optional minimum rarity
     * @param slot slot type
     * @param stage zone number
     * @param random random generator
     * @param minimum rarity floor for elite drops, or null
     * @return rolled equipment
     */
    public static Equipment roll(Slot slot,int stage,Random random,Rarity minimum) {
        if(slot==null||random==null||stage<1||stage>3) throw new IllegalArgumentException("Invalid gear roll");
        Rarity rarity=rollRarity(stage,random); //quality tier
        if(minimum!=null&&rarity.ordinal()<minimum.ordinal()) rarity=minimum;
        int amount=rarity==Rarity.COMMON?1:rarity==Rarity.LEGENDARY?3:2; //modifier count
        Stat[] allowed=switch(slot) {
            case HELMET -> HELMET;
            case ARMOR -> ARMOR;
            case LEGGINGS -> LEGS;
            case RING -> RING;
        };
        List<Modifier> effects=new ArrayList<>(); //rolled bonuses
        if(slot==Slot.RING&&rarity.ordinal()>=Rarity.EPIC.ordinal()&&random.nextInt(100)<(rarity==Rarity.LEGENDARY?25:5)) effects.add(new Modifier(Stat.AP,1,false)); //rare ap effect
        while(effects.size()<amount) {
            Stat selected=allowed[random.nextInt(allowed.length)]; //slot-specific effect
            if(selected==Stat.AP||effects.stream().anyMatch(m->m.stat()==selected)) continue;
            boolean percent=selected==Stat.GOLD_GAIN||random.nextBoolean(); //flat or percent
            int value=rollValue(selected,percent,stage,rarity,random); //scaled magnitude
            effects.add(new Modifier(selected,value,percent));
        }
        int rarityIndex=rarity.ordinal(); //icon and price tier
        String[] prefixes={"Worn","Fine","Enchanted","Mythic"}; //quality names
        String[] slotNames={"Helm","Armor","Leggings","Ring"}; //item titles
        String icon="item"+ICONS[slot.ordinal()][rarityIndex]+".png"; //original items folder
        int[] bases={12,24,46,85}; //shop base prices
        int price=bases[rarityIndex]+(stage-1)*(9+rarityIndex*7)+random.nextInt(6); //scales with stage
        return new Equipment(prefixes[rarityIndex]+" "+slotNames[slot.ordinal()],slot,rarity,effects,icon,price);
    }
    /** chooses rarity using stage-specific weights
     * @param stage current stage
     * @param random random generator
     * @return weighted rarity
     */
    private static Rarity rollRarity(int stage,Random random) {
        int chance=random.nextInt(100); //percentage roll
        int[] common={65,35,15},rare={94,80,60},epic={99,97,92}; //cumulative boundaries
        if(chance<common[stage-1]) return Rarity.COMMON;
        if(chance<rare[stage-1]) return Rarity.RARE;
        if(chance<epic[stage-1]) return Rarity.EPIC;
        return Rarity.LEGENDARY;
    }
    /** rolls numerical strength, keeping AP restricted to +1
     * @param stat modifier category
     * @param percent percent or flat value
     * @param stage current zone
     * @param rarity quality tier
     * @param random random generator
     * @return positive magnitude
     */
    private static int rollValue(Stat stat,boolean percent,int stage,Rarity rarity,Random random) {
        int rank=rarity.ordinal(); //rarity strength
        if(percent) {
            int base=switch(stat) {
                case DAMAGE_TAKEN -> 3;
                case GOLD_GAIN -> 6;
                case DAMAGE_DEALT,BLOCK,RESOURCE_GAIN -> 4;
                case MAX_HEALTH -> 5;
                default -> 0;
            };
            return base+rank*4+(stage-1)*2+random.nextInt(4); //percentage amount
        }
        int base=switch(stat) {
            case DAMAGE_TAKEN -> 1;
            case DAMAGE_DEALT,BLOCK,RESOURCE_GAIN -> 2;
            case MAX_HEALTH -> 5;
            default -> 1;
        };
        return base+rank*(stat==Stat.MAX_HEALTH?4:1)+(stage-1)+random.nextInt(2); //flat amount
    }
}

