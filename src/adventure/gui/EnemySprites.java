package adventure.gui;

/** maps backend enemy names to their animated artwork */
public final class EnemySprites {
    /** root folder for creature pack */
    private static final String ROOT="assets/images/enemies/MonstersCreatures/"; //asset location

    /** prevents utility class instances */
    private EnemySprites() {}
    /** loads the sprite matching a backend enemy
     * @param name actual enemy name
     * @return animated enemy sprite
     */
    public static SpritePanel create(String name) {
        return switch(name) {
            case "Bat Swarm" -> bat();
            case "Kobold Miner" -> monster("01_Monsters_Cave_Dungeon","kobold_miner",16,16,11);
            case "Living Armor" -> monster("01_Monsters_Cave_Dungeon","living_armor",16,32,6);
            case "Golem King" -> boss("golem_king",64,3,"fist_quake_6f");
            case "Mushroom Folk" -> monster("01_Monsters_Forest","mushroom_folk",16,32,6);
            case "Flytrap Walker" -> monster("01_Monsters_Forest","flytrap_walker",16,32,6);
            case "Moss Golem" -> monster("01_Monsters_Forest","moss_golem",32,32,6);
            case "Baby Dragon" -> boss("dragon_whelp",48,4,"fire_breath_6f");
            case "Bone Hound" -> monster("01_Monsters_Cave_Dungeon","bone_hound",32,32,6);
            case "Wraith" -> monster("01_Monsters_Night","wraith",16,32,6);
            case "Flame Skull" -> monster("01_Monsters_Volcanic","flame_skull",16,16,11);
            case "Undead King" -> boss("bone_archmage",48,4,"orb_barrage_6f");
            default -> {
                System.err.println("Unknown enemy artwork: "+name); //safe fallback
                yield bat();
            }
        };
    }
    /** loads the existing bat strips, which already work in combat
     * @return bat animation
     */
    private static SpritePanel bat() {
        String path="assets/images/enemies/Enemy"; //renamed bat strips
        SpritePanel sprite=new SpritePanel(path+"Idle.png",16,16,11);
        sprite.register("attack",path+"Attack.png",16,16,false);
        sprite.register("hurt",path+"Hurt.png",16,16,false);
        sprite.register("death",path+"Death.png",16,16,false);
        return sprite;
    }
    /** loads normal or elite creature left-facing animations
     * @param folder creature region
     * @param name filename prefix
     * @param width frame width
     * @param height frame height
     * @param zoom screen scale
     * @return animated creature
     */
    private static SpritePanel monster(String folder,String name,int width,int height,int zoom) {
        String path=ROOT+folder+"/"+name+"/strips/"+name+"_"; //sprite prefix
        SpritePanel sprite=new SpritePanel(path+"idle_left_4f.png",width,height,zoom);
        sprite.register("attack",path+"attack_left_5f.png",width,height,false);
        sprite.register("hurt",path+"hurt_left_3f.png",width,height,false);
        sprite.register("death",path+"death_left_6f.png",width,height,false);
        return sprite;
    }
    /** loads larger boss animations
     * @param name boss asset folder
     * @param size boss frame size
     * @param zoom display scale
     * @param attack chosen boss attack strip
     * @return animated boss
     */
    private static SpritePanel boss(String name,int size,int zoom,String attack) {
        String path=ROOT+"02_Bosses/"+name+"/strips/"+name+"_"; //boss prefix
        SpritePanel sprite=new SpritePanel(path+"idle_4f.png",size,size,zoom);
        sprite.register("attack",path+attack+".png",size,size,false);
        sprite.register("hurt",path+"hurt_3f.png",size,size,false);
        sprite.register("death",path+"death_8f.png",size,size,false);
        return sprite;
    }
}


