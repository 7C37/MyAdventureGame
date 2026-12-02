package adventure.combat;

/** enemy w/ repeating attack and block intents */
public class Enemy {
    /** enemy name */
    private final String name; //enemy label
    /** max hp */
    private final int maxHealth; //health cap
    /** base attack */
    private final int damage; //initial attack strength
    /** base defensive intent */
    private final int baseBlockGain; //zone-specific starting block
    /** whether this enemy is a boss */
    private final boolean boss; //affects ai aggression
    /** current hp */
    private int health; //current hp
    /** current block */
    private int block; //enemy shield
    /** current turn */
    private int turn=1; //intent cycle

    /** creates enemy
     * @param name enemy label
     * @param hp starting hp
     * @param damage attack dmg
     */
    public Enemy(String name,int hp,int damage) { this(name,hp,damage,16,false); }
    /** creates enemy with optional boss behavior
     * @param name enemy name
     * @param hp starting health
     * @param damage attack strength
     * @param boss whether this is a boss
     */
    public Enemy(String name,int hp,int damage,boolean boss) { this(name,hp,damage,16,boss); }
    /** creates enemy with zone-specific base block
     * @param name enemy name
     * @param hp starting health
     * @param damage starting attack damage
     * @param baseBlockGain starting defensive intent
     * @param boss whether this is a boss
     */
    public Enemy(String name,int hp,int damage,int baseBlockGain,boolean boss) {
        if(name==null||name.isBlank()||hp<=0||damage<0||baseBlockGain<0) throw new IllegalArgumentException("Invalid enemy stats");
        this.name=name;
        maxHealth=hp;
        health=hp;
        this.damage=damage;
        this.baseBlockGain=baseBlockGain;
        this.boss=boss;
    }

    /** takes dmg after block
     * @param amount incoming dmg
     * @return hp lost
     */
    public int takeDamage(int amount) {
        int hit=Math.max(0,amount); //incoming dmg
        int absorbed=Math.min(block,hit); //blocked dmg
        block-=absorbed;
        int dealt=Math.min(health,hit-absorbed); //actual hp loss
        health-=dealt;
        return dealt;
    }

    /** adds enemy block
     * @param amount block gain
     */
    public void addBlock(int amount) {
        if(amount>0) block+=amount;
    }

    /** checks next action
     * @return true for attack
     */
    public boolean willAttack() { return turn%3!=0; }

    /** describes visible intent
     * @return intent label
     */
    public String getIntent() {
        return willAttack()?"Attack ("+getDamage()+" dmg)":"Defend (+"+getBlockGain()+" block)";
    }
    /** advances enemy intent and its scaling every second turn */
    public void nextTurn() { turn++; }
    /** gets the current enemy turn */
    public int getTurn() { return turn; }
    /** increases attack and shield strength after every two turns */
    private int growth() { return ((turn-1)/2)*2; }
    /** gets current defense gain for a defend intent */
    public int getBlockGain() { return baseBlockGain+growth(); }

    /** checks enemy survival
     * @return true if alive
     */
    public boolean isAlive() { return health>0; }

    /** gets enemy name
     * @return name
     */
    public String getName() { return name; }

    /** gets attack power including fight duration scaling
     * @return current damage
     */
    public int getDamage() { return damage+growth(); }

    /** shows enemy status
     * @return health and block
     */
    @Override
    public String toString() {
        return name+" | HP: "+health+"/"+maxHealth+" | Block: "+block;
    }

    /** gets current hp
     * @return remaining hp
     */
    public int getHealth() { return health; }

    /** gets max hp
     * @return health cap
     */
    public int getMaxHealth() { return maxHealth; }

    /** gets remaining persistent enemy shield */
    public int getBlock() { return block; }
    /** checks boss aggression for ai scoring */
    public boolean isBoss() { return boss; }
    /** instantly defeats enemy for testing */
    public void debugDefeat() { health=0; }

}

