package com.loloapps.flowedit

/**
 * The looks ("styles") of every effect, and the search over all of them.
 * A style is written "Name|other words people may type". Style 0 of the old effects is the look they always had.
 */
object EffectCatalog {
    class Style(val name: String, val keys: String)
    class Hit(val type: EffectType, val style: Int, val title: String)

    private fun s(text: String): Style {
        val p = text.split("|")
        return Style(p[0], if (p.size > 1) p[1] else "")
    }

    private val table: Map<EffectType, List<Style>> = mapOf(
        EffectType.SNOW to listOf(
            s("Classic soft dots|snow overlay,falling snow,snowfall,falling snow from the sky"),
            s("Crystal snowflakes|snowflake,snowflakes,crystal,six-arm,ice crystal,flake"),
            s("Six-point snow stars|star flakes,snow stars,star snowflakes"),
            s("Big fluffy flakes|fluffy,big snow,heavy snowfall,large flakes,heavy snow"),
            s("Ice pellets and hail|hail,sleet,ice particles,frost particles,ice particles blowing in the wind,freezing wind effect"),
            s("Mixed flakes|mixed snow,snowfall,snow accumulation,snow falling from tree branches"),
            s("Blizzard (sideways)|blizzard,snowstorm,sideways snowfall,wind-blown snow,snow gusts,wind and snow,snow and wind combination,snow dust blowing in the wind"),
            s("Swirling snow|swirl,snow swirl,swirling snow,blizzard and snow swirl combination"),
            s("Snow close to the camera|snowflakes passing close to camera,close flakes,blurry snow,depth snow"),
            s("Light flurries|light snowfall,snow flurries,gentle snow,snowflakes floating in the air,floating snowflakes")
        ),
        EffectType.RAIN to listOf(
            s("Classic rain|rain overlay,rain,rainfall"),
            s("Thin streaks|light rainfall,light rain,continuous rain"),
            s("Heavy downpour|heavy rain,heavy rainfall,rainstorm,storm rain,downpour"),
            s("Slanted wind-driven|slanted rain,wind-driven rain,wind and rain,falling rain and wind combination"),
            s("Fine drizzle|drizzling rain,drizzle,mist rain"),
            s("Tropical rain|tropical rain,monsoon"),
            s("Rain with splashes|rain and water splash combination,splash,puddle,water splashing"),
            s("Drops on the screen|rain drops on screen,rain on glass,rainy window,wet glass,rainwater flowing down glass,droplets on window,water running down a wall"),
            s("Rain and lightning|thunderstorm,rain and lightning combination,thunderstorm and heavy rain combination,storm"),
            s("Rain close to the camera|big drops,close rain,depth rain")
        ),
        EffectType.LEAVES to listOf(
            s("Classic pointed leaves|falling leaves,leaf"),
            s("Maple leaves|maple,autumn leaves"),
            s("Oak leaves|oak"),
            s("Round green leaves|green leaves,spring leaves,birch,aspen"),
            s("Dry curled leaves|dry leaves,dry leaves blowing across the ground,dead leaves"),
            s("Mixed autumn leaves|autumn,fall leaves,autumn wind and falling leaves combination,wind and falling leaves combination"),
            s("Leaves blowing sideways|leaves blowing in the wind,wind-blown leaves,leaves flying across the screen,flying leaves,leaves rustling"),
            s("Swirling whirl of leaves|leaves swirling in the air,leaf vortex,leaf whirlwind"),
            s("Leaves close to the camera|big leaves,leaf passing close")
        ),
        EffectType.PETALS to listOf(
            s("Classic petals|falling petals,flower petals"),
            s("Cherry blossom|sakura,spring breeze and flower petals combination,blossom"),
            s("Red rose petals|rose petals,rose"),
            s("White petals|wedding petals,white flowers"),
            s("Petals blowing sideways|flower petals blowing in the wind")
        ),
        EffectType.SMOKE to listOf(
            s("Classic smoke|smoke overlay,smoke"),
            s("Black smoke|dark smoke,smoke black"),
            s("White smoke and steam|white smoke,steam rising,steam clouds,steam"),
            s("Battlefield smoke|war smoke,battlefield"),
            s("Smoke blowing sideways|smoke drifting,smoke blowing sideways,smoke swirling in the wind,smoke drifting across the scene"),
            s("Thin smoke trails|thin smoke trails,smoke rising"),
            s("Chimney and campfire smoke|chimney smoke,campfire smoke,fire smoke"),
            s("Smoke and flying embers|smoke and flying embers combination,fire and rising smoke combination,smoke billowing,thick smoke rolling")
        ),
        EffectType.FOG to listOf(
            s("Classic fog|fog overlay,fog,mist"),
            s("Thick fog|thick fog"),
            s("Thin mist|thin fog,mist effect,moving mist,misty cloud movement,cold morning mist"),
            s("Ground fog|ground fog,rolling fog,fog drifting across the scene"),
            s("Fog rolling in|fog rolling in,fog moving across water,fog and moving clouds combination"),
            s("Creepy green fog|creepy fog,horror fog")
        ),
        EffectType.EMBERS to listOf(
            s("Classic embers|embers,flying embers"),
            s("Fire sparks flying|fire sparks,sparks flying,burning particles"),
            s("Glowing embers drifting|glowing embers,burning embers floating,embers floating"),
            s("Ash and embers|ash falling,ash blowing in the wind,volcanic ash falling")
        ),
        EffectType.DUST to listOf(
            s("Classic dust|dust particles,dust"),
            s("Dust floating in sunlight|dust floating in sunlight,floating dust,floating micro dust particles,atmospheric particles,floating particles"),
            s("Sandstorm|desert sandstorm,dust storm,blowing sand,sand particles in the air,wind and flying sand combination,desert wind and dust combination,flying sand"),
            s("Dust clouds|dust blowing across the ground,wind and dust combination,earthquake dust,ground impact dust"),
            s("Floating pollen|pollen,floating pollen"),
            s("Falling ash|ash particles,ash falling,volcanic ash"),
            s("Ancient dust atmosphere|ancient dust,ancient ruins atmosphere,historical dust")
        ),
        EffectType.BIRDS to listOf(
            s("Flock of birds|birds flying across the sky,birds"),
            s("Bats flying|bats flying across the scene,bat"),
            s("Butterflies|butterflies flying,butterfly"),
            s("Swarm of tiny insects|tiny flying insects,flying swarm of insects,insects,bugs"),
            s("Dandelion seeds|floating dandelion seeds,floating seeds in the wind,seeds"),
            s("Feathers|flying feathers,falling feathers,feather"),
            s("Flying paper|flying paper,pages turning in the wind,paper")
        ),
        EffectType.BUBBLES to listOf(
            s("Classic bubbles|bubble overlay,bubbles"),
            s("Underwater bubbles|underwater bubbles,bubbles rising"),
            s("Underwater floating particles|underwater floating particles,plankton")
        ),
        EffectType.LIGHTS to listOf(
            s("Camera flash|camera flash effect,photo flash,flash"),
            s("White flash|white flash transition,fade to white flash"),
            s("Black flash|black flash transition,dark flash"),
            s("Bright light flash|bright light,bright light flash"),
            s("Lens flare|lens flare,sun flare"),
            s("Anamorphic lens flare|anamorphic,streak flare,horizontal flare"),
            s("Light sweep|light sweep,shine sweep"),
            s("God rays|light rays,sunlight rays,god rays,light rays through fog,sunbeams moving through trees,sunlight breaking through clouds"),
            s("Light burst|light burst,burst"),
            s("Rainbow light|rainbow,rainbow light"),
            s("Prism|prism effect,prism"),
            s("Pulsating glow|pulsating glow,glowing light,pulse glow"),
            s("Neon glow|neon glow,neon,cyberpunk glow"),
            s("Electric glow|electric glow")
        ),
        EffectType.GLITCH to listOf(
            s("RGB split|rgb split,chromatic aberration,rgb glitch,rgb split transition"),
            s("Digital glitch blocks|digital glitch,glitch,glitch transition,digital noise,pixel distortion"),
            s("VHS glitch|vhs glitch,vhs,tape glitch"),
            s("TV static|tv static,static,noise"),
            s("Signal interference|signal interference,interference"),
            s("Screen tear|screen tear,tear"),
            s("Pixel blocks|pixel blocks,pixel dissolve,mosaic"),
            s("Scan lines|scan lines,scanlines"),
            s("Datamosh blocks|datamosh,datamosh effect,datamosh blocks"),
            s("Digital wave|digital wave,wave lines,holographic distortion"),
            s("Chromatic edges|chromatic edges,color fringe")
        ),
        EffectType.FILMFX to listOf(
            s("Film grain|film grain,grain,historical film grain"),
            s("Old film scratches|old film scratches,scratches"),
            s("Film dust|film dust,dust and hair"),
            s("Film flicker|film flicker,exposure flicker,brightness pulse"),
            s("Super 8 film|super 8 film effect,super 8"),
            s("16mm film|16mm film effect,16mm"),
            s("35mm film|35mm film effect,35mm"),
            s("VHS tape|vhs tape effect,vhs tape"),
            s("Retro television|retro television effect,old tv,retro tv"),
            s("Old camera sepia|old camera effect,vintage film effect,sepia effect,old photo"),
            s("Historical footage|historical footage,archive footage,old newsreel")
        ),
        EffectType.GRADE to listOf(
            s("Warm look|warm color grade,warm"),
            s("Cool look|cool color grade,cool"),
            s("Golden hour|golden hour effect,golden hour,sunrise"),
            s("Blue hour|blue hour effect,blue hour,dusk"),
            s("Teal and orange|teal and orange grade,teal orange,cinematic color grade"),
            s("Night vision|night vision effect,night vision,green night"),
            s("Faded grey (almost black and white)|black and white effect,monochrome effect,desaturated effect,black and white,b&w,monochrome"),
            s("Cinematic fade|cinematic fade,lifted blacks,matte"),
            s("High contrast dark|high contrast effect,shadow crush,dark look"),
            s("Duotone blue and pink|duotone effect,tritone effect,duotone"),
            s("Sunset|sunset,sunset look"),
            s("Moonlight|moonlight,night,blue night"),
            s("Horror green|horror green,sickly green"),
            s("Dreamy glow|dreamy glow,soft glow,ethereal glow,highlight bloom")
        ),
        EffectType.TEXTURE to listOf(
            s("Paper|paper texture,newspaper texture,old paper"),
            s("Parchment|parchment texture,old map,ancient scroll,ancient manuscript"),
            s("Grunge|grunge texture,dirty"),
            s("Scratched|scratched texture,scratch"),
            s("Rust|rust texture,rusty"),
            s("Concrete and stone|concrete texture,stone texture,marble texture"),
            s("Cracks|cracked stone effect,ground crack effect,ground cracking,cracks,ice cracking effect"),
            s("Frost and frosted glass|frost overlay,frosted glass effect,frost,freezing effect,glass texture")
        ),
        EffectType.FRAMES to listOf(
            s("Cinema black bars|cinematic black bars,letterbox,black bars"),
            s("Thin white border|film border,border,white border"),
            s("Polaroid frame|polaroid frame,polaroid,photo frame"),
            s("Vintage photo frame|vintage photo frame,old photo frame"),
            s("Film strip|film strip overlay,film strip,film reel"),
            s("Camera viewfinder|camera viewfinder,viewfinder,recording frame effect"),
            s("Split line|split frame,split screen"),
            s("Box outline (use the box)|picture-in-picture frame,floating video frame,box frame,outline"),
            s("Dark rounded corners|rounded frame overlay,dark vignette,vignette")
        ),
        EffectType.HUD to listOf(
            s("Crosshair|crosshair overlay,crosshair,target"),
            s("Target lock|target lock effect,target lock,lock on,focus tracking effect,object tracking effect"),
            s("Radar sweep|radar sweep,radar scan,radar"),
            s("Sonar pulse|sonar pulse,sonar,satellite scan"),
            s("Technical grid|technical grid,measurement grid,grid"),
            s("Blueprint|blueprint overlay,blueprint,holographic map"),
            s("Digital rain|binary code rain,matrix code effect,matrix,code rain"),
            s("Scanning line|scientific scan effect,scan line,scanner,brain scan effect"),
            s("Loading bar|loading screen effect,progress bar animation,loading bar,progress bar"),
            s("Heartbeat monitor|heartbeat monitor,ecg waveform,ecg,medical monitor effect,heart monitor"),
            s("Security camera|security camera effect,surveillance footage effect,cctv timestamp effect,cctv,surveillance"),
            s("Data network|neural network effect,data visualization effect,glowing circuit lines,digital dashboard effect,network")
        ),
        EffectType.ENERGY to listOf(
            s("Energy aura|energy aura,blue energy aura,red energy aura,purple energy aura,green energy aura,supernatural aura,aura"),
            s("Shockwave ring|shockwave,shockwave ring,energy wave,energy wave expansion"),
            s("Impact ripple|impact ripple,impact burst"),
            s("Energy burst|energy burst,white energy burst,black energy burst,cosmic energy burst,star explosion,explosion"),
            s("Energy pulse|energy pulse,pulse"),
            s("Force field|force field,energy shield,magnetic field effect"),
            s("Magic circle|magic circle,spell casting effect,summoning"),
            s("Spell dust|magical dust,enchanted light,floating runes,magic particles"),
            s("Lightning bolt|electric arc,electric sparks bolt,electricity flow"),
            s("Electric crackle|electric sparks,crackle"),
            s("Portal|magical portal,portal opening,portal closing,wormhole,time travel tunnel,dimensional shift"),
            s("Teleport beam|teleportation effect,teleport,beam"),
            s("Disintegration|disintegration effect,particle reformation,object vanishing,thanos")
        ),
        EffectType.CAMERA to listOf(
            s("Handheld shake|handheld camera shake,camera shake,cinematic camera movement"),
            s("Micro shake|micro shake,tiny shake"),
            s("Impact shake|impact shake,explosion shake,hit shake"),
            s("Slow push in|camera push in,zoom in effect,push in,slow zoom in"),
            s("Slow pull out|camera pull out,zoom out effect,pull out,slow zoom out"),
            s("Whip pan|camera whip pan,whip pan,swipe"),
            s("Dolly zoom|dolly zoom,vertigo effect,vertigo"),
            s("Slow drift|drift,float camera"),
            s("Rumble|earthquake shake,rumble,engine shake")
        ),
        EffectType.SPARKLE to listOf(
            s("Sparkles|sparkle overlay,sparkles,twinkle"),
            s("Glitter|glitter effect,glitter"),
            s("Golden particles|golden particles,gold particles,gold dust"),
            s("Magic particles|magic particles,fairy dust"),
            s("Floating particles|floating particles,particles,bokeh particles"),
            s("Fairy dust trail|magic trail,particle trail,light trail,neon trail")
        ),
        EffectType.FIRE to listOf(
            s("Flames|flame overlay,fire,flames,fire flames flickering"),
            s("Large dancing flames|large flames dancing,big fire,bonfire"),
            s("Fire ring|fire ring,ring of fire"),
            s("Fire wall|fire wall,wall of fire,fire along the bottom"),
            s("Heat shimmer|heat haze,heat wave distortion,heat waves,hot air distortion,rising hot air,warm air shimmer,desert heat haze"),
            s("Lava glow|lava flow,lava flowing,molten metal effect,volcanic eruption,eruption smoke"),
            s("Torch light|medieval torch lighting,torch,firelight flickering on surroundings,ancient firelight"),
            s("Explosion|fire explosion,smoke explosion,dust explosion,explosion flash")
        ),
        EffectType.SPACE to listOf(
            s("Starfield|starfield,stars,night sky"),
            s("Warp speed|space warp,warp speed,hyperspace"),
            s("Meteor shower|meteor shower,meteors,falling stars"),
            s("Nebula cloud|nebula cloud,nebula,cosmic dust,galaxy overlay"),
            s("Galaxy swirl|galaxy swirl,spiral galaxy,vortex effect,black hole"),
            s("Solar flare|solar flare,sunlight bloom,sun flare"),
            s("Eclipse|eclipse shadow,eclipse"),
            s("Orbiting rings|orbital motion,atom orbit animation,planetary glow,orbit")
        ),
        EffectType.WIND to listOf(
            s("Wind streaks|wind effect,wind streaks,wind lines,wind trails,horizontal wind streaks,gentle breeze,continuous wind flow,visible airflow"),
            s("Strong gusts|strong wind,heavy wind gusts,sudden wind gust,heavy wind distortion"),
            s("Vertical wind streaks|vertical wind streaks,updraft"),
            s("Wind swirls|swirling wind,circular wind movement,wind swirl"),
            s("Whirlwind|small whirlwind,dust devils,dust devil,rotating wind vortex"),
            s("Tornado|tornado,tornado vortex,funnel"),
            s("Wind toward the camera|wind blowing towards camera,rushing wind"),
            s("Wind away from the camera|wind blowing away from camera")
        ),
        EffectType.LIGHTNING to listOf(
            s("Sky flash|lightning flash,thunder flash,lightning storm"),
            s("Bolt strike|lightning strike,lightning bolt,bolt"),
            s("Repeated strikes|repeated lightning strikes,lightning storm repeated"),
            s("Distant lightning|distant lightning,lightning in the clouds,thundercloud movement"),
            s("Lightning across the sky|lightning across the sky,sky lightning"),
            s("Thunder flash edges|thunder flash edges")
        ),
        EffectType.WATER to listOf(
            s("Water ripples|water ripple,gentle water ripples,gentle lake ripples,ripples,reflection ripple,ripple distortion"),
            s("Water splash|water splashing,water splash,sea spray splash,splash"),
            s("Water droplets on glass|water droplets,water dripping,water droplets falling,droplets"),
            s("Underwater light|underwater effect,underwater caustics,water surface light,volumetric water rays,underwater light rays,ocean depth effect,deep sea darkness,underwater current"),
            s("Ocean spray|ocean spray,sea spray,ocean foam movement"),
            s("Ocean waves|ocean waves,rolling sea waves,waves,water waves,flowing river,flowing water surface,waterfall flow,moving stream")
        ),
        EffectType.MOOD to listOf(
            s("Dream sequence|dream sequence effect,dream,dreamy,astral projection effect"),
            s("Nightmare|nightmare effect,nightmare"),
            s("Flashback|memory flashback,flashback"),
            s("Memory fade|memory fade,fade memory"),
            s("Tension build-up|tension build-up,tension,suspense"),
            s("Dramatic reveal|dramatic reveal,cinematic reveal light,suspense reveal,golden glow reveal"),
            s("Mystery shadows|mystery shadow,moving shadow,shadow overlay,dramatic shadow sweep,silhouette effect"),
            s("Ominous darkness|ominous darkness,darkness"),
            s("Horror flicker|horror flicker,flicker horror"),
            s("Ghost glow|ghost appearance,ghost disappearance,ghost,eerie light"),
            s("Supernatural aura|supernatural aura,spooky aura"),
            s("Eerie green light|eerie light,eerie green"),
            s("Danger red pulse|red alert lighting,danger,red alert"),
            s("Candlelight flicker|candlelight flicker,candle"),
            s("Ancient ruins atmosphere|ancient ruins atmosphere,ancient dust atmosphere,medieval atmosphere"),
            s("Desert heat haze|desert heat haze,hot desert"),
            s("Burning edges|burning paper effect,burning edges,burn")
        )
    )

    /** Extra search words for the effects that have no list of looks. */
    private val plainKeys: Map<EffectType, String> = mapOf(
        EffectType.GENTLE_SNOW to "gentle snow,snow flurries,light snowfall",
        EffectType.BLIZZARD to "blizzard,snowstorm",
        EffectType.STORM to "storm,rainstorm,thunderstorm",
        EffectType.DRIZZLE to "drizzle,drizzling rain",
        EffectType.FIREWORKS to "fireworks,celebration",
        EffectType.SHOOTING_STARS to "shooting stars,meteor,falling star",
        EffectType.CONFETTI to "confetti,party",
        EffectType.FIREFLIES to "fireflies,fireflies floating,glow bugs",
        EffectType.STARS to "twinkling stars,starfield,stars",
        EffectType.SHAKE to "camera shake,shake",
        EffectType.QUAKE to "earthquake shake,earthquake distortion,earthquake",
        EffectType.PULSE to "heartbeat zoom,beat zoom effect,heartbeat",
        EffectType.PUNCH to "punch zoom,impact zoom,zoom punch",
        EffectType.FLASH to "flash,flash transition",
        EffectType.STROBE to "strobe",
        EffectType.CINEMA to "cinema bars,black bars,letterbox",
        EffectType.VIGNETTE to "dark vignette,vignette,radial vignette,light vignette",
        EffectType.GLOW to "soft glow,glow,glowing light",
        EffectType.SUN_RAYS to "sun rays,god rays,light rays",
        EffectType.SUN_GLARE to "sun glare,lens flare,sun flare",
        EffectType.LIGHT_LEAK to "light leak,light leak transition",
        EffectType.FILM_BURN to "film burn,film burn transition",
        EffectType.FILM to "old film,film grain,vintage film",
        EffectType.SEPIA to "sepia,old photo",
        EffectType.NIGHT_TINT to "night blue tint,night",
        EffectType.BROKEN_SCREEN to "broken screen,glass break transition,shatter transition,cracked screen",
        EffectType.REC_FRAME to "camera rec frame,rec,recording",
        EffectType.TV_LINES to "tv lines,scan lines",
        EffectType.GLITCH_LINES to "glitch lines,glitch",
        EffectType.AUDIO_WAVE to "sound wave,audio spectrum,music visualizer,equalizer animation,sound wave visualization,audio reactive glow",
        EffectType.CLOUDS to "drifting clouds,fast-moving clouds,slow-moving clouds,rolling clouds,storm clouds,dark storm clouds,cloudy sky movement,cloud texture,moonlit clouds drifting",
        EffectType.ASH to "falling ash,ash",
        EffectType.SNOW_BREEZE to "snow breeze,wind-blown snow",
        EffectType.SMOKE_DRIFT to "smoke breeze,smoke drifting",
        EffectType.SHAKY_EDGE to "shaky white edge,hand drawn border",
        EffectType.RUSH_EDGES to "rush edges,speed lines,fast motion effect,rushing",
        EffectType.FEAR_EDGES to "fear edges,panic"
    )

    fun styles(t: EffectType): List<Style> = table[t] ?: emptyList()

    fun hasStyles(t: EffectType): Boolean = styles(t).size > 1

    /** Effects whose pieces can be pushed left or right by the wind slider. */
    fun hasLean(t: EffectType): Boolean = when (t) {
        EffectType.SNOW, EffectType.RAIN, EffectType.LEAVES, EffectType.PETALS, EffectType.SMOKE, EffectType.BIRDS,
        EffectType.DUST, EffectType.WIND, EffectType.FOG, EffectType.EMBERS, EffectType.BUBBLES -> true
        else -> false
    }

    fun styleName(e: Effect): String {
        val l = styles(e.type)
        return if (l.size > 1 && e.style in l.indices) l[e.style].name else ""
    }

    /** The name shown in lists: the effect, and its look when it has several. */
    fun title(e: Effect): String {
        val n = styleName(e)
        return if (n.isEmpty()) e.type.label else e.type.label + " · " + n
    }

    /** Looks for every word you type in the effect name, its look and the other names people use. */
    fun search(query: String): List<Hit> {
        val words = query.lowercase().trim().split(" ").filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val out = ArrayList<Hit>()
        for (t in EffectType.values()) {
            val list = styles(t)
            if (list.size > 1) {
                for (i in list.indices) {
                    val hay = (t.label + " " + t.group + " " + list[i].name + " " + list[i].keys).lowercase()
                    if (words.all { hay.contains(it) }) out.add(Hit(t, i, t.label + " · " + list[i].name))
                }
            } else {
                val hay = (t.label + " " + t.group + " " + (plainKeys[t] ?: "")).lowercase()
                if (words.all { hay.contains(it) }) out.add(Hit(t, 0, t.label))
            }
        }
        val q = query.lowercase().trim()
        return out.sortedBy { if (it.title.lowercase().contains(q)) 0 else 1 }.take(48)
    }
}
