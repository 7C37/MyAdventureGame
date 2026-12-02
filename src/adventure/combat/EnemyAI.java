package adventure.combat;
import adventure.characters.GameCharacter;

/** utility-based enemy ai scores offense and defense from the current battle state */
public final class EnemyAI {
    /** scored decision made before the player's turn */
    public record Decision(boolean attack,int attackScore,int defendScore,String reason) {}
    /** prevents utility instances */
    private EnemyAI() {}
    /** evaluates attack and defend using health, existing shields, and lethal damage
     * @param enemy active foe
     * @param hero current player
     * @param heroBlock persistent player block
     * @return chosen action and both scores
     */
    public static Decision choose(Enemy enemy,GameCharacter hero,int heroBlock) {
        if(enemy==null||hero==null) throw new IllegalArgumentException("Missing AI combatant");
        int shield=Math.max(0,heroBlock); //existing hero protection
        int projected=hero.incomingDamage(Math.max(0,enemy.getDamage()-shield)); //damage if attacking now
        int enemyMissing=enemy.getMaxHealth()-enemy.getHealth(); //enemy damage sustained
        int heroMissing=hero.getMaxHealth()-hero.getHealth(); //player damage sustained
        int attack=52+Math.min(18,heroMissing*18/hero.getMaxHealth()); //favor attack if hero is wounded
        attack-=Math.min(48,shield*48/Math.max(1,enemy.getDamage())); //avoid attacking into high block
        if(projected>=hero.getHealth()&&projected>0) attack+=90; //try to finish off the hero
        if(enemy.getBlock()>=enemy.getBlockGain()) attack+=18; //already has defense
        if(enemy.isBoss()) attack+=12; //bosses are more aggressive
        if(enemy.getDamage()==0) attack-=70; //zero-damage attack offers no value
        int defend=32+Math.min(35,enemyMissing*40/enemy.getMaxHealth()); //protect wounded enemies
        if(enemy.getBlock()<enemy.getBlockGain()) defend+=13; //needs a useful shield
        if(enemy.getBlock()>=2*enemy.getBlockGain()) defend-=30; //avoid excessive defense
        if(shield>=enemy.getDamage()) defend+=12; //avoid a fully blocked attack
        boolean chooseAttack=attack>=defend; //attack on equal scores
        String reason=chooseAttack?(projected>=hero.getHealth()&&projected>0?"lethal opportunity":"pressure the hero")
            :(shield>=enemy.getDamage()?"hero is protected":"protect low health");
        return new Decision(chooseAttack,attack,defend,reason);
    }
}
