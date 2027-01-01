package com.loloapps.flowedit

import com.loloapps.flowedit.render.BuiltinSounds

/** Which built-in sounds fit which effect or sticker (shown as quick choices). */
object SoundMatch {
    private val known: Set<String> by lazy { BuiltinSounds.list.map { it.id }.toSet() }

    private fun keep(ids: List<String>): List<BuiltinSound> {
        val byId = BuiltinSounds.list.associateBy { it.id }
        return ids.distinct().filter { it in known }.mapNotNull { byId[it] }
    }

    private fun s1(vararg n: String) = n.map { "s1_$it" }
    private fun s2(vararg n: String) = n.map { "s2_$it" }

    fun forEffect(t: EffectType): List<BuiltinSound> = keep(
        when (t) {
            EffectType.SNOW, EffectType.GENTLE_SNOW, EffectType.SNOW_BREEZE -> s1("snowfall", "wind_gentle", "wind_cold", "blizzard")
            EffectType.RAIN, EffectType.DRIZZLE -> s1("rain_light", "rain_steady", "rain_drizzle", "rain_roof", "rain_window", "rain_leaves")
            EffectType.STORM -> s1("storm_rain", "thunder_near", "storm_wind", "rain_downpour", "thunder_roll")
            EffectType.BLIZZARD -> s1("blizzard", "wind_cold", "wind_howl")
            EffectType.FOG -> s1("fog", "mist", "foghorn")
            EffectType.LEAVES, EffectType.PETALS -> s1("wind_leaves", "wind_trees", "wind_gentle", "amb_meadow")
            EffectType.DUST -> s1("sand_wind", "dust_storm", "wind_desert")
            EffectType.EMBERS, EffectType.ASH -> s1("fire_embers", "fire_small", "fire_camp")
            EffectType.SPARKS -> s2("el_sparks", "el_spark", "el_arc")
            EffectType.FIREFLIES -> s1("amb_quiet_night", "bug_crickets_many", "amb_forest_night")
            EffectType.STARS, EffectType.SHOOTING_STARS, EffectType.GOLD_DUST, EffectType.SPARKLE -> s2("mg_sparkle", "mg_dust", "mg_chime", "mg_sparkle_long")
            EffectType.BUBBLES -> s1("water_bubbles", "water_rising", "water_pond")
            EffectType.CONFETTI -> s2("boom_firecrackers", "crowd_cheer", "crowd_applause", "mg_chime")
            EffectType.FIREWORKS -> s2("boom_firework", "boom_firework_rise", "boom_firecrackers", "crowd_cheer")
            EffectType.FILM, EffectType.FILMFX, EffectType.FILM_BURN, EffectType.SEPIA -> s2("tech_projector", "tech_static", "tech_tape_rewind")
            EffectType.VIGNETTE, EffectType.TINT, EffectType.GRADE, EffectType.NIGHT_TINT -> s1("amb_quiet_night", "amb_room_tone", "fog")
            EffectType.GLOW, EffectType.AURA -> s2("mg_aura", "mg_crystal", "mg_enchant", "mg_shield")
            EffectType.FLICKER, EffectType.STROBE, EffectType.LIGHTS, EffectType.STREETLIGHT -> s2("el_bulb", "el_neon", "el_short", "el_surge")
            EffectType.TV_LINES, EffectType.GLITCH_LINES, EffectType.GLITCH -> s2("tech_static", "sf_glitch", "tech_radio_tune")
            EffectType.SHAKE, EffectType.QUAKE, EffectType.JOLT -> s1("quake", "tremor", "rock_fall") + s2("imp_thump", "imp_boom")
            EffectType.PULSE, EffectType.BEAT -> s2("hr_heartbeat", "hr_pulse", "bd_heart", "bd_heart_fast")
            EffectType.SWAY, EffectType.WOBBLE, EffectType.FLOAT, EffectType.BOUNCE -> s2("wh_med", "wh_slow", "wh_pass")
            EffectType.FLASH -> s2("tech_flash", "tech_shutter", "tech_flash_charge")
            EffectType.CLOUDS, EffectType.WIND -> s1("wind_far", "wind_breeze", "wind_gentle", "wind_strong_gust", "wind_howl", "wind_trees")
            EffectType.SMOKE, EffectType.SMOKE_DRIFT -> s1("smoke_hiss", "steam_hiss", "fire_small")
            EffectType.BOKEH, EffectType.LIGHT_LEAK, EffectType.SUN_RAYS, EffectType.SUN_GLARE -> s2("mg_chime", "mg_enchant") + s1("amb_meadow")
            EffectType.ALERT -> s2("al_alert", "al_klaxon", "al_smoke", "al_burglar", "al_police")
            EffectType.CINEMA -> s2("imp_cinematic", "imp_deep", "rise_hit_med")
            EffectType.BIRDS -> s1("bird_chorus", "bird_sparrows", "bird_song", "bird_robin", "bird_swallow")
            EffectType.WHITE_EDGE, EffectType.SHAKY_EDGE, EffectType.RUSH_EDGES, EffectType.FEAR_EDGES -> s2("hr_stinger", "hr_heartbeat_fast", "hr_dissonance", "hr_jump")
            EffectType.BROKEN_SCREEN -> s2("imp_glass_big", "imp_glass", "el_short")
            EffectType.REC_FRAME -> s2("tech_ping", "tech_shutter", "tech_ping_two")
            EffectType.AUDIO_WAVE, EffectType.SOUNDVIZ -> s2("tech_hdd", "tech_data", "sf_scan")
            EffectType.PUNCH -> s2("imp_punch", "imp_punch_hard", "imp_kick", "imp_slap")
            EffectType.FRAMES, EffectType.TEXTURE -> s2("tech_shutter", "tech_projector")
            EffectType.HUD -> s2("sf_blips", "sf_scan", "tech_loading", "tech_data", "sf_radar")
            EffectType.ENERGY -> s2("mg_powerup", "mg_charge", "el_hum", "sf_charge", "el_surge")
            EffectType.CAMERA -> s2("tech_shutter", "tech_shutter_burst", "wh_fast")
            EffectType.FIRE -> s1("fire_roaring", "fire_camp", "fire_bonfire", "fire_small", "fire_wildfire", "fire_whoosh")
            EffectType.SPACE -> s2("sf_space", "sf_blackhole", "sf_hyper", "sf_asteroid")
            EffectType.LIGHTNING -> s2("mg_lightning", "el_arc") + s1("lightning", "thunder_close", "thunder_near")
            EffectType.WATER -> s1("water_lake", "water_river", "water_waterfall", "water_ripples", "water_surf")
            EffectType.MOOD -> s2("hr_drone_low", "hr_drone_mid", "mg_aura", "sf_alien")
            EffectType.ROOM -> s2("el_bulb", "el_neon", "room_tone") + s1("amb_room_tone")
            EffectType.SHIELD -> s2("sf_forcefield", "mg_shield", "sf_hit_shield", "bt_shield")
            EffectType.BEACON -> s2("al_alert", "al_klaxon", "sf_radar", "al_police")
            EffectType.BLUR -> s2("wh_slow", "wh_long", "sf_hyper")
            EffectType.FILTER -> s2("tech_ping", "tech_radio_tune", "tech_projector")
            else -> s2("wh_med", "mg_sparkle", "tech_ping")
        }
    )

    private val byCategory = mapOf(
        "Alerts" to s2("tech_ping", "tech_ping_two", "al_alert", "tech_error"),
        "Warning" to s2("al_alert", "al_klaxon", "al_smoke", "tech_error", "al_buzzer"),
        "Arrows" to s2("wh_fast", "wh_med", "wh_up", "wh_down"),
        "Highlights" to s2("mg_sparkle", "mg_chime", "tech_ping", "mg_dust"),
        "Time" to s1("clock_tick") + s2("hr_ticktock", "al_clock", "tech_ping"),
        "Sound" to s2("tech_ping", "wh_fast", "bd_clap"),
        "Chat" to s2("tech_ping", "tech_ping_two", "tech_mouse"),
        "Video" to s2("tech_shutter", "tech_projector", "tech_flash", "tech_tape_rewind"),
        "Fx" to s2("mg_cast", "mg_sparkle", "sf_laser", "wh_fast"),
        "Money" to s1("coin_drop", "keys_jingle") + s2("tech_success", "mg_chime"),
        "Learn" to s2("tech_success", "tech_ping", "tech_ping_two", "mg_chime"),
        "Tech" to s2("sf_blips", "tech_data", "tech_loading", "tech_ping"),
        "Achieve" to s2("tech_success", "mg_chime", "crowd_applause", "bt_fanfare", "crowd_cheer_small"),
        "Faces" to s2("bd_gasp", "bd_sigh", "crowd_gasp", "crowd_cheer_small", "bd_clap"),
        "Callout" to s2("wh_fast", "tech_ping", "imp_tap", "wh_med"),
        "Symbols" to s2("tech_ping", "mg_chime", "tech_ping_two"),
        "Hands" to s2("bd_clap", "bd_claps", "bd_snap", "imp_slap", "bd_rub"),
        "Objects" to s1("glass_clink", "coin_drop", "keys_jingle", "clock_tick", "button"),
        "Animals" to s1("bird_sparrows", "bird_chorus", "an_purr", "an_frogs", "bug_bees", "water_splash"),
        "Food" to s2("bd_swallow", "tech_ping", "bd_clap") + s1("glass_clink", "water_pour", "fire_sizzle"),
        "Transport" to s2("veh_car_pass", "veh_horn_pass", "en_idle", "veh_train_pass", "veh_plane_fly", "sf_engine"),
        "Shapes" to s2("wh_fast", "tech_ping", "imp_tap"),
        "Emoji" to s2("tech_ping", "wh_fast", "mg_sparkle"),
        "Animated" to s2("wh_fast", "mg_sparkle", "tech_ping")
    )

    private val byWord = listOf(
        "fire" to s1("fire_small", "fire_whoosh"), "flame" to s1("fire_small", "fire_whoosh"),
        "bomb" to s2("boom_bomb", "boom_small"), "boom" to s2("boom_medium", "imp_boom"), "explo" to s2("boom_medium", "boom_big"),
        "heart" to s2("bd_heart", "bd_heart_fast", "tech_ping"),
        "clap" to s2("bd_clap", "bd_claps", "crowd_applause_small"), "applause" to s2("crowd_applause", "crowd_applause_small"),
        "cheer" to s2("crowd_cheer", "crowd_cheer_small"),
        "camera" to s2("tech_shutter", "tech_flash"), "photo" to s2("tech_shutter", "tech_flash"),
        "clock" to s1("clock_tick") + s2("hr_ticktock", "al_clock"), "alarm" to s2("al_clock", "al_burglar", "al_smoke"),
        "siren" to s2("al_police", "al_ambulance"), "bell" to s2("veh_tram", "bt_temple"),
        "phone" to s2("tech_ping", "tech_ping_two"), "mouse" to s2("tech_mouse"), "key" to s1("keys_jingle", "lock_key"),
        "lock" to s1("lock_click", "lock_key"), "door" to s1("door_open", "door_close", "door_creak_slow"),
        "coin" to s1("coin_drop"), "money" to s1("coin_drop"), "cash" to s1("coin_drop"),
        "lightning" to s2("mg_lightning") + s1("lightning"), "thunder" to s1("thunder_near", "thunder_close"),
        "rain" to s1("rain_light", "rain_steady"), "snow" to s1("snowfall"), "wind" to s1("wind_gentle"),
        "magic" to s2("mg_cast", "mg_sparkle"), "star" to s2("mg_sparkle", "mg_chime"), "sparkle" to s2("mg_sparkle", "mg_dust"),
        "sword" to s2("bt_sword_clash", "bt_sword_slash"), "shield" to s2("bt_shield", "mg_shield"), "arrow" to s2("wh_fast", "bt_arrow_shot"),
        "skull" to s2("hr_stinger", "hr_drone_low"), "ghost" to s2("hr_ghost", "hr_ghost_low"), "bat" to s1("an_bats"),
        "laser" to s2("sf_laser", "sf_blaster"), "robot" to s2("tech_servo", "sf_android"), "rocket" to s2("sf_engine", "sf_warp"),
        "car" to s2("veh_car_pass", "en_idle"), "train" to s2("veh_train_pass", "al_train_horn"), "plane" to s2("veh_plane_fly"),
        "water" to s1("water_splash", "water_river"), "drop" to s1("water_sink"), "bubble" to s1("water_bubbles"),
        "punch" to s2("imp_punch", "imp_punch_hard"), "break" to s2("imp_glass", "imp_glass_big"), "glass" to s2("imp_glass", "imp_glass_big"),
        "tick" to s2("tech_ping", "tech_success"), "check" to s2("tech_success", "tech_ping"), "cross" to s2("tech_error", "tech_fail"),
        "warning" to s2("al_alert", "al_klaxon"), "alert" to s2("al_alert", "tech_ping")
    )

    fun forPop(p: Pop): List<BuiltinSound> {
        val def = StickerArt.animatedDef(p.shape)
        val name = (def?.name ?: "").lowercase() + " " + (def?.keys ?: "").lowercase()
        val ids = ArrayList<String>()
        for ((w, l) in byWord) if (name.contains(w)) ids.addAll(l)
        ids.addAll(byCategory[def?.cat ?: if (p.shape == StickerArt.EMOJI) "Emoji" else "Shapes"] ?: emptyList())
        return keep(ids).take(8)
    }
}
