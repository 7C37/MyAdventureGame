package adventure.items;
import java.util.List;

/** immutable equipment w/ slot, rarity, art, and modifiers */
public class Equipment {
    /** equipment slots */
    public enum Slot { HELMET,ARMOR,LEGGINGS,RING }
    /** item quality */
    public enum Rarity { COMMON,RARE,EPIC,LEGENDARY }
    /** supported gear effects */
    public enum Stat { DAMAGE_TAKEN,DAMAGE_DEALT,GOLD_GAIN,BLOCK,MAX_HEALTH,RESOURCE_GAIN,AP }
    /** single flat or percentage effect */
    public record Modifier(Stat stat,int value,boolean percent) {
        /** validates a modifier */
        public Modifier {
            if(stat==null||value<=0||(stat==Stat.AP&&percent)) throw new IllegalArgumentException("Invalid modifier");
        }
        /** formats a modifier for menus */
        @Override public String toString() {
            String amount=(stat==Stat.DAMAGE_TAKEN?"-":"+")+value+(percent?"%":""); //signed amount
            String label=switch(stat) {
                case DAMAGE_TAKEN -> "damage taken";
                case DAMAGE_DEALT -> "damage dealt";
                case GOLD_GAIN -> "gold gained";
                case BLOCK -> "block";
                case MAX_HEALTH -> "max HP";
                case RESOURCE_GAIN -> "resource gained";
                case AP -> "AP";
            };
            return amount+" "+label;
        }
    }
    /** item data */
    private final String name; //display name
    private final Slot slot; //equipment slot
    private final Rarity rarity; //quality tier
    private final List<Modifier> modifiers; //unique effects
    private final String icon; //item png filename
    private final int price; //gold price
    /** creates a generated item
     * @param name display name
     * @param slot wearable slot
     * @param rarity item rarity
     * @param modifiers item bonuses
     * @param icon sprite filename
     * @param price gold price
     */
    public Equipment(String name,Slot slot,Rarity rarity,List<Modifier> modifiers,String icon,int price) {
        if(name==null||name.isBlank()||slot==null||rarity==null||modifiers==null||modifiers.isEmpty()||icon==null||icon.isBlank()||price<0) throw new IllegalArgumentException("Invalid gear");
        for(Modifier modifier:modifiers) {
            if(modifier.stat()==Stat.AP&&(slot!=Slot.RING||rarity.ordinal()<Rarity.EPIC.ordinal()||modifier.value()!=1)) throw new IllegalArgumentException("AP requires epic/legendary ring");
            if(modifier.stat()==Stat.GOLD_GAIN&&!modifier.percent()) throw new IllegalArgumentException("Gold gain must be percent");
        }
        if(modifiers.stream().map(Modifier::stat).distinct().count()!=modifiers.size()) throw new IllegalArgumentException("Duplicate item effects");
        this.name=name;
        this.slot=slot;
        this.rarity=rarity;
        this.modifiers=List.copyOf(modifiers);
        this.icon=icon;
        this.price=price;
    }
    /** gets name */
    public String getName() { return name; }
    /** gets slot */
    public Slot getSlot() { return slot; }
    /** gets rarity */
    public Rarity getRarity() { return rarity; }
    /** gets bonuses */
    public List<Modifier> getModifiers() { return modifiers; }
    /** gets image filename */
    public String getIcon() { return icon; }
    /** gets price */
    public int getPrice() { return price; }
    /** formats rarity and bonuses */
    @Override public String toString() {
        return "["+rarity+"] "+name+" ("+slot+") - "+String.join(", ",modifiers.stream().map(Modifier::toString).toList());
    }
}
