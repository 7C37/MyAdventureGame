package adventure.enchants;

/** one permanent enchant applied to a specific ability */
public record Enchantment(Type type,Rarity rarity,int value) {
    /** enchant categories */
    public enum Type { RESOURCE, DAMAGE, REPEAT, BLOCK, SURGE, AP_REDUCE, FREE_ONCE, GOLD_DAMAGE }
    /** strength and drop rarity */
    public enum Rarity { COMMON,RARE,EPIC,LEGENDARY }
    /** validates a rolled enchant */
    public Enchantment {
        if(type==null||rarity==null||value<0) throw new IllegalArgumentException("Invalid enchant");
        if((type==Type.REPEAT||type==Type.AP_REDUCE||type==Type.FREE_ONCE||type==Type.GOLD_DAMAGE)&&value!=1)
            throw new IllegalArgumentException("Invalid special enchant value");
        if(!availableAt(type,rarity)) throw new IllegalArgumentException("Enchantment not available at this rarity");
    }
    /** checks which rarities may generate each enchant
     * @param type enchant category
     * @param rarity offered quality
     * @return true for a legal rarity
     */
    public static boolean availableAt(Type type,Rarity rarity) {
        if(type==null||rarity==null) return false;
        return switch(type) {
            case AP_REDUCE -> rarity==Rarity.EPIC; //static -1 ap bonus
            case REPEAT,FREE_ONCE,GOLD_DAMAGE -> rarity==Rarity.LEGENDARY; //strong static effects
            case SURGE -> rarity==Rarity.EPIC||rarity==Rarity.LEGENDARY; //scaling high-tier effect
            default -> true; //resource, damage, and block scale through all tiers
        };
    }
    /** name shown on rewards and cards */
    public String name() {
        return switch(type) {
            case RESOURCE -> "Quick Charge";
            case DAMAGE -> "Sharpened";
            case REPEAT -> "Echo";
            case BLOCK -> "Fortified";
            case SURGE -> "Overcharge";
            case AP_REDUCE -> "Efficient";
            case FREE_ONCE -> "Free Action";
            case GOLD_DAMAGE -> "Golden Strike";
        };
    }
    /** full modifier description */
    public String description() {
        return switch(type) {
            case RESOURCE -> "+"+value+" resource gain per cast";
            case DAMAGE -> "+"+value+"% damage per cast";
            case REPEAT -> "+1 cast for the same AP and resource cost";
            case BLOCK -> "+"+value+" block per cast";
            case SURGE -> "+"+value+"% damage and resource cost";
            case AP_REDUCE -> "-1 AP cost (minimum 1)";
            case FREE_ONCE -> "0 AP cost, usable once per turn";
            case GOLD_DAMAGE -> "+1 damage per 15 gold saved";
        };
    }
    /** shorter label suitable for card surfaces */
    public String shortName() {
        return switch(type) {
            case RESOURCE -> "+"+value+" RES";
            case DAMAGE -> "+"+value+"% DMG";
            case REPEAT -> "+1 CAST";
            case BLOCK -> "+"+value+" BLK";
            case SURGE -> "+"+value+"% SURGE";
            case AP_REDUCE -> "-1 AP";
            case FREE_ONCE -> "FREE 1/T";
            case GOLD_DAMAGE -> "GOLD HIT";
        };
    }
    /** icon from installed card icon assets */
    public String icon() {
        return switch(type) {
            case RESOURCE -> "Blue3.png";
            case DAMAGE -> "Red13.png";
            case REPEAT -> "Purple11.png";
            case BLOCK -> "Green3.png";
            case SURGE -> "Yellow11.png";
            case AP_REDUCE -> "White14.png";
            case FREE_ONCE -> "White7.png";
            case GOLD_DAMAGE -> "Yellow11.png";
        };
    }
}