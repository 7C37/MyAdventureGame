package adventure.gui;
import java.nio.file.Files;
import java.nio.file.Path;

/** selects enhanced or text-only gui based on the complete optional media set */
public final class AssetMode {
    /** required optional media filenames from the verified working build */
    private static final String[] REQUIRED={
        "assets/audio/music/battle.wav",
        "assets/audio/music/exploration.wav",
        "assets/audio/sfx/Blackhole.wav",
        "assets/audio/sfx/Block.wav",
        "assets/audio/sfx/CantDoSomething.wav",
        "assets/audio/sfx/ClickSound.wav",
        "assets/audio/sfx/EnemyDefeat.wav",
        "assets/audio/sfx/EnemyHitYou.wav",
        "assets/audio/sfx/EquipOff.wav",
        "assets/audio/sfx/EquipOn.wav",
        "assets/audio/sfx/Fireball.wav",
        "assets/audio/sfx/Heal.wav",
        "assets/audio/sfx/LightningStrike.wav",
        "assets/audio/sfx/Melee.wav",
        "assets/audio/sfx/PlayerDeath.wav",
        "assets/audio/sfx/PurchaseItem.wav",
        "assets/audio/sfx/ZoneMovement.wav",
        "assets/audio/sfx/gotHit.wav",
        "assets/images/backgrounds/Cave.png",
        "assets/images/backgrounds/MainMenu.png",
        "assets/images/backgrounds/TheForestPieces/1.png",
        "assets/images/backgrounds/TheForestPieces/2.png",
        "assets/images/backgrounds/TheForestPieces/3.png",
        "assets/images/backgrounds/TheForestPieces/4.png",
        "assets/images/backgrounds/TheTomb1280x.png",
        "assets/images/characters/RogueAttack.png",
        "assets/images/characters/RogueDeath.png",
        "assets/images/characters/RogueDefend.png",
        "assets/images/characters/RogueHurt.png",
        "assets/images/characters/RogueIdle.png",
        "assets/images/characters/WarriorAttack.png",
        "assets/images/characters/WarriorDeath.png",
        "assets/images/characters/WarriorDefend.png",
        "assets/images/characters/WarriorHurt.png",
        "assets/images/characters/WarriorIdle.png",
        "assets/images/characters/WizardCast.png",
        "assets/images/characters/WizardDeath.png",
        "assets/images/characters/WizardHurt.png",
        "assets/images/characters/WizardIdle.png",
        "assets/images/enemies/EnemyAttack.png",
        "assets/images/enemies/EnemyDeath.png",
        "assets/images/enemies/EnemyHurt.png",
        "assets/images/enemies/EnemyIdle.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/bone_hound/strips/bone_hound_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/bone_hound/strips/bone_hound_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/bone_hound/strips/bone_hound_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/bone_hound/strips/bone_hound_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/kobold_miner/strips/kobold_miner_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/kobold_miner/strips/kobold_miner_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/kobold_miner/strips/kobold_miner_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/kobold_miner/strips/kobold_miner_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/living_armor/strips/living_armor_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/living_armor/strips/living_armor_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/living_armor/strips/living_armor_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Cave_Dungeon/living_armor/strips/living_armor_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/flytrap_walker/strips/flytrap_walker_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/flytrap_walker/strips/flytrap_walker_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/flytrap_walker/strips/flytrap_walker_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/flytrap_walker/strips/flytrap_walker_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/moss_golem/strips/moss_golem_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/moss_golem/strips/moss_golem_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/moss_golem/strips/moss_golem_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/moss_golem/strips/moss_golem_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/mushroom_folk/strips/mushroom_folk_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/mushroom_folk/strips/mushroom_folk_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/mushroom_folk/strips/mushroom_folk_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Forest/mushroom_folk/strips/mushroom_folk_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Night/wraith/strips/wraith_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Night/wraith/strips/wraith_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Night/wraith/strips/wraith_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Night/wraith/strips/wraith_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Volcanic/flame_skull/strips/flame_skull_attack_left_5f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Volcanic/flame_skull/strips/flame_skull_death_left_6f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Volcanic/flame_skull/strips/flame_skull_hurt_left_3f.png",
        "assets/images/enemies/MonstersCreatures/01_Monsters_Volcanic/flame_skull/strips/flame_skull_idle_left_4f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/bone_archmage/strips/bone_archmage_death_8f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/bone_archmage/strips/bone_archmage_hurt_3f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/bone_archmage/strips/bone_archmage_idle_4f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/bone_archmage/strips/bone_archmage_orb_barrage_6f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/dragon_whelp/strips/dragon_whelp_death_8f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/dragon_whelp/strips/dragon_whelp_fire_breath_6f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/dragon_whelp/strips/dragon_whelp_hurt_3f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/dragon_whelp/strips/dragon_whelp_idle_4f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/golem_king/strips/golem_king_death_8f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/golem_king/strips/golem_king_fist_quake_6f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/golem_king/strips/golem_king_hurt_3f.png",
        "assets/images/enemies/MonstersCreatures/02_Bosses/golem_king/strips/golem_king_idle_4f.png",
        "assets/images/items/item201.png",
        "assets/images/items/item205.png",
        "assets/images/items/item207.png",
        "assets/images/items/item220.png",
        "assets/images/items/item222.png",
        "assets/images/items/item226.png",
        "assets/images/items/item231.png",
        "assets/images/items/item237.png",
        "assets/images/items/item241.png",
        "assets/images/items/item247.png",
        "assets/images/items/item254.png",
        "assets/images/items/item259.png",
        "assets/images/items/item571.png",
        "assets/images/items/item577.png",
        "assets/images/items/item586.png",
        "assets/images/items/item596.png",
        "assets/images/ui/cards/cost_gems/cost_0.png",
        "assets/images/ui/cards/cost_gems/cost_1.png",
        "assets/images/ui/cards/cost_gems/cost_2.png",
        "assets/images/ui/cards/cost_gems/cost_3.png",
        "assets/images/ui/cards/cost_gems/cost_4.png",
        "assets/images/ui/cards/cost_gems/cost_5.png",
        "assets/images/ui/cards/cost_gems/cost_6.png",
        "assets/images/ui/cards/cost_gems/cost_7.png",
        "assets/images/ui/cards/cost_gems/cost_8.png",
        "assets/images/ui/cards/cost_gems/cost_9.png",
        "assets/images/ui/cards/frames/frame_fullart_common.png",
        "assets/images/ui/cards/icons/Blue3.png",
        "assets/images/ui/cards/icons/Green1.png",
        "assets/images/ui/cards/icons/Green15.png",
        "assets/images/ui/cards/icons/Green3.png",
        "assets/images/ui/cards/icons/Purple11.png",
        "assets/images/ui/cards/icons/Purple12.png",
        "assets/images/ui/cards/icons/Purple14.png",
        "assets/images/ui/cards/icons/Red13.png",
        "assets/images/ui/cards/icons/Red15.png",
        "assets/images/ui/cards/icons/Red4.png",
        "assets/images/ui/cards/icons/Red5.png",
        "assets/images/ui/cards/icons/White11.png",
        "assets/images/ui/cards/icons/White14.png",
        "assets/images/ui/cards/icons/White3.png",
        "assets/images/ui/cards/icons/White4.png",
        "assets/images/ui/cards/icons/White7.png",
        "assets/images/ui/cards/icons/Yellow11.png"
    };
    /** assets are checked once when the application starts */
    private static final int missing=checkMissing(); //files missing or empty
    /** chosen presentation, independent of whether files are available */
    private static boolean illustrated=missing==0; //start enhanced only with full assets
    /** prevents instances */
    private AssetMode() {}
    /** verifies the curated working media folder, without loading audio or images
     * @return number of missing or empty optional files
     */
    private static int checkMissing() {
        int count=0; //unavailable media files
        for(String name:REQUIRED) {
            Path path=Path.of(name); //path relative to project root
            try {
                if(!Files.isRegularFile(path)||Files.size(path)==0) count++;
            } catch(Exception e) { count++; }
        }
        return count;
    }
    /** checks whether enhanced mode can be selected
     * @return true when every required optional asset is present
     */
    public static boolean canUseIllustratedMode() { return missing==0; }
    /** checks which mode should currently be drawn
     * @return true if illustrated mode is selected and available
     */
    public static boolean hasFullAssets() { return canUseIllustratedMode()&&illustrated; }
    /** changes the presentation without altering game state
     * @param enabled true for illustrated mode, false for text mode
     */
    public static void setIllustratedMode(boolean enabled) {
        illustrated=enabled&&canUseIllustratedMode(); //never permit missing assets
    }
    /** reports incomplete media sets without preventing the game from launching
     * @return number of optional files missing
     */
    public static int missingCount() { return missing; }
    /** checks how many optional media files the enhanced version expects
     * @return number of expected files
     */
    public static int requiredCount() { return REQUIRED.length; }
}

