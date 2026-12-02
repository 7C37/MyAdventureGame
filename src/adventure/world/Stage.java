package adventure.world;
import adventure.combat.Enemy;

/** one zone w/ paths and themed encounters */
public class Stage {
    /** zone number */
    private final int number; //difficulty tier
    /** zone name */
    private final String name; //zone label
    /** boss name */
    private final String boss; //stage boss
    /** normal enemy options */
    private final String[] normals; //alternating foes
    /** elite enemy name */
    private final String elite; //elite foe
    /** regular encounter counter */
    private int normalCount; //cycles normal enemies

    /** sets zone data
     * @param number zone number (1-3)
     */
    public Stage(int number) {
        if(number<1||number>3) throw new IllegalArgumentException("Invalid stage");
        this.number=number;
        switch(number) {
            case 1 -> {
                name="The Underground";
                normals=new String[]{"Bat Swarm","Kobold Miner"};
                elite="Living Armor";
                boss="Golem King";
            }
            case 2 -> {
                name="The Underground Forest";
                normals=new String[]{"Mushroom Folk","Flytrap Walker"};
                elite="Moss Golem";
                boss="Baby Dragon";
            }
            default -> {
                name="The Tomb";
                normals=new String[]{"Bone Hound","Wraith"};
                elite="Flame Skull";
                boss="Undead King";
            }
        }
    }
    /** gets next node choices
     * @param row current path row
     * @return available locations
     */
    public NodeType[] getOptions(int row) {
        return switch(row) {
            case 0 -> new NodeType[]{NodeType.ENEMY,NodeType.TREASURE};
            case 1 -> new NodeType[]{NodeType.ENEMY,NodeType.REST};
            case 2 -> new NodeType[]{NodeType.ELITE,NodeType.SHOP};
            case 3 -> new NodeType[]{NodeType.BOSS};
            default -> new NodeType[0];
        };
    }
    /** creates foe scaled by stage
     * @param type encounter node
     * @return new enemy instance
     */
    public Enemy createEnemy(NodeType type) {
        int index=number-1; //stage difficulty offset
        int[] normalHP={174,230,286},normalDamage={12,16,20}; //normal foes
        int[] eliteHP={220,280,340},eliteDamage={15,21,26}; //elite foes
        int[] bossHP={256,330,406},bossDamage={15,20,24}; //stage bosses
        int[] defense={17,18,18}; //starting block intent by zone
        return switch(type) {
            case ENEMY -> {
                String foe=normals[normalCount%normals.length]; //next normal foe
                normalCount++;
                yield new Enemy(foe,normalHP[index],normalDamage[index],defense[index],false);
            }
            case ELITE -> new Enemy(elite,eliteHP[index],eliteDamage[index],defense[index],false);
            case BOSS -> new Enemy(boss,bossHP[index],bossDamage[index],defense[index],true);
            default -> throw new IllegalArgumentException("Not a combat node");
        };
    }
    /** gets stage name
     * @return stage label
     */
    public String getName() { return name; }
    /** gets stage number
     * @return zone tier
     */
    public int getNumber() { return number; }
}


