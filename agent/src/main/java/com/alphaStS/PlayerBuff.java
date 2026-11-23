package com.alphaStS;

public record PlayerBuff(long mask, String name) {
    public final static PlayerBuff BARRICADE = new PlayerBuff(1, "Barricade");
    public final static PlayerBuff CORRUPTION = new PlayerBuff(1L << 1, "Corruption");
    public final static PlayerBuff COLOSSUS = new PlayerBuff(1L << 2, "Colossus");
    public final static PlayerBuff REAPER_FORM = new PlayerBuff(1L << 3, "Reaper Form");

    public final static PlayerBuff AKABEKO = new PlayerBuff(1L << 32, "Akabeko");
    public final static PlayerBuff ART_OF_WAR = new PlayerBuff(1L << 33, "Art of War");
    public final static PlayerBuff CENTENNIAL_PUZZLE = new PlayerBuff(1L << 34, "Centennial Puzzle");
    public final static PlayerBuff NECRONOMICON = new PlayerBuff(1L << 35, "Necronomicon");
    public final static PlayerBuff BLASPHEMY = new PlayerBuff(1L << 36, "Blasphemy");
    public final static PlayerBuff END_TURN_IMMEDIATELY = new PlayerBuff(1L << 37, "End Turn Immediately");
    public final static PlayerBuff TAKE_ANOTHER_TURN = new PlayerBuff(1L << 38, "Take Another Turn");
    public final static PlayerBuff WRIST_BLADE = new PlayerBuff(1L << 39, "Wrist Blade");
    public final static PlayerBuff NO_CARD_DRAW_FOR_THE_TURN = new PlayerBuff(1L << 40, "No Card Draw For The Turn");
    public final static PlayerBuff SEEKING_EDGE = new PlayerBuff(1L << 41, "Seeking Edge");
    public final static PlayerBuff UNSETTLING_LAMP = new PlayerBuff(1L << 42, "Unsettling Lamp");
    public final static PlayerBuff HEX = new PlayerBuff(1L << 43, "Hex");
    public final static PlayerBuff MASTER_PLANNER = new PlayerBuff(1L << 44, "Master Planner");
    public final static PlayerBuff ENTANGLED = new PlayerBuff(1L << 45, "Entangled");
    public final static PlayerBuff MUSIC_BOX = new PlayerBuff(1L << 46, "Music Box");
    public final static PlayerBuff THROWING_AXE = new PlayerBuff(1L << 47, "Throwing Axe");
    public final static PlayerBuff RUINED_HELMET = new PlayerBuff(1L << 48, "Ruined Helmet");
    public final static PlayerBuff SPECTRAL_KNIGHT_HEX = new PlayerBuff(1L << 49, "Spectral Knight Hex");
    public final static PlayerBuff BOUND_CARD_PLAYED = new PlayerBuff(1L << 50, "Bound Card Played");
    public final static PlayerBuff MASTER_REALITY = new PlayerBuff(1L << 51, "Master Reality");
    public final static PlayerBuff TENDER = new PlayerBuff(1L << 52, "Tender");
    public final static PlayerBuff AMNESIA = new PlayerBuff(1L << 53, "Amnesia");
    public final static PlayerBuff WAH_MELODY = new PlayerBuff(1L << 54, "Wah Melody");
    public final static PlayerBuff CHO_MELODY = new PlayerBuff(1L << 55, "Cho Melody");
    public final static PlayerBuff KI_MELODY = new PlayerBuff(1L << 56, "Ki Melody");

    public final static PlayerBuff[] BUFFS = new PlayerBuff[] {
            BARRICADE,
            CORRUPTION,
            COLOSSUS,
            REAPER_FORM,
            AKABEKO,
            ART_OF_WAR,
            CENTENNIAL_PUZZLE,
            NECRONOMICON,
            BLASPHEMY,
            END_TURN_IMMEDIATELY,
            TAKE_ANOTHER_TURN,
            WRIST_BLADE,
            NO_CARD_DRAW_FOR_THE_TURN,
            UNSETTLING_LAMP,
            HEX,
            ENTANGLED,
            MUSIC_BOX,
            THROWING_AXE,
            RUINED_HELMET,
            SPECTRAL_KNIGHT_HEX,
            BOUND_CARD_PLAYED,
            MASTER_REALITY,
            AMNESIA,
            WAH_MELODY,
            CHO_MELODY,
            KI_MELODY,
    };
}
