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
        ),
        EffectType.ROOM to listOf(
            s("Floor lamp, right|lamp light,floor lamp,standing lamp,warm lamp,living room lamp,lamp glow,room light"),
            s("Floor lamp, left|lamp light,floor lamp,left lamp,warm lamp,lamp glow"),
            s("Hanging lamp|pendant lamp,ceiling light,hanging light,kitchen lamp,lamp from the ceiling,light bulb"),
            s("Desk lamp|desk light,study lamp,reading lamp,table light"),
            s("Low table lamp|bedside lamp,table lamp,night lamp,side lamp,small lamp"),
            s("Candle|candle light,candle glow,candle flame,single candle,romantic light"),
            s("Two candles|candles,two candle,candle light,dinner candles"),
            s("Swinging lantern|lantern,oil lamp,swinging light,hanging lantern,camp lantern,old lamp"),
            s("Fireplace glow|fireplace,fire light,hearth,cosy fire,warm fire glow,campfire light"),
            s("Window moonlight|moonlight,moon beam,night window light,blue window light,moon through window,night light"),
            s("Window sunlight|sunlight window,sun beam,morning light,day light,sunshine through window,warm window light"),
            s("Street light|street lamp,streetlight,street light at night,lamp post,road light"),
            s("Neon sign, pink|neon,neon sign,neon pink,neon light,night club,sign light"),
            s("Neon sign, blue|neon,neon sign,neon blue,neon light,cyber light"),
            s("TV light|tv glow,television light,screen light,flickering tv,movie night,blue tv light"),
            s("Phone screen glow|phone light,phone screen,screen glow,face light,texting at night,smartphone glow"),
            s("Flashlight beam|flashlight,torch,torch light,search light,beam,searching in the dark"),
            s("Car headlights|headlights,car lights,car coming,approaching car,high beam"),
            s("Spotlight|spot light,stage light,focus light,interrogation light,focus on person"),
            s("Stage lights|stage spotlights,concert light,party lights,moving beams,club lights,show lights"),
            s("Light shafts with dust|god rays,light rays,dust in light,sun rays,dusty light,volumetric light,sunbeams"),
            s("Dim room, warm lamp|dim light,dark room,moody room,evening room,low light,warm dark"),
            s("Night room, blue|night room,bedroom night,midnight blue,moon room,dark blue room,night scene"),
            s("Warm evening glow|evening light,golden hour,warm glow,sunset glow,cosy evening"),
            s("Cosy lamp, dark corners|cosy room,cosy lamp,lamp and shadow,warm room,reading corner"),
            s("Fairy lights|string lights,christmas lights,twinkle lights,party lights,decor lights,bulbs"),
            s("Disco sparkles|disco ball,disco,party sparkle,glitter,club sparkle,mirror ball"),
            s("Sunset through window|sunset window,orange window light,late afternoon,evening sun,sunset light"),
            s("Red emergency room light|red light,emergency light,danger room,alarm light,red room,panic light")
        ),
        EffectType.SHIELD to listOf(
            s("Golden dome|protective dome,force field,safe bubble,golden bubble,shield dome,protection bubble,safe space"),
            s("Blue energy dome|blue shield,energy dome,force field blue,barrier,sci-fi shield"),
            s("Purple dome|purple shield,magic dome,magic barrier,purple bubble"),
            s("Green dome|green shield,safe dome,healing dome,green bubble"),
            s("Red dome|red shield,danger dome,red barrier,red bubble"),
            s("Glass dome|glass bubble,clear dome,glass shield,transparent dome,snow globe"),
            s("Pulsing barrier|pulsing shield,barrier pulse,energy pulse dome,flickering shield"),
            s("Hexagon force field|hex shield,hexagon,honeycomb,force field,sci-fi barrier,hex grid"),
            s("Cracking shield|shield cracking,cracked dome,breaking barrier,glass cracking,cracks"),
            s("Shield breaking|shield break,shatter,shattering barrier,breaking dome,glass shatter,broken shield"),
            s("Wall shield|energy wall,barrier wall,glowing panel,shield wall,invisible wall,glass wall"),
            s("Impact ripples|ripple dome,hit shield,shield hit,shield impact,barrier hit,defence"),
            s("Halo|halo ring,angel halo,ring above head,holy,saint,glow ring"),
            s("Magic circle on the floor|summoning circle,rune circle,floor circle,ritual circle,spell circle,magic ring"),
            s("Bubble around the person|person bubble,aura bubble,personal space,boundary,protective bubble,personal boundary")
        ),
        EffectType.BEACON to listOf(
            s("Amber beacon|warning light,rotating light,amber light,yellow alarm,beacon,siren light,flashing light,alert light"),
            s("Red beacon|red siren,red warning light,alarm beacon,rotating red,emergency"),
            s("Blue beacon|blue siren,police light blue,blue warning light"),
            s("Police lights|police,red and blue,police siren,emergency vehicle,cop lights,siren"),
            s("Green beacon|green light,all clear,safe light,go light"),
            s("Flashing corners|corner lights,police corners,flash corners,alternating lights,emergency flash"),
            s("Pulsing alarm glow|alarm glow,warning pulse,ceiling alarm,danger pulse,amber pulse"),
            s("Sweeping siren|ceiling siren,sweeping light,scanning light,searchlight,radar light"),
            s("Red and blue strobe|strobe,flashing screen,emergency strobe,police strobe,flashing red blue")
        ),
        EffectType.SOUNDVIZ to listOf(
            s("Equaliser bars, bottom|equalizer,equaliser,music bars,audio bars,sound bars,spectrum,audio visualiser,music visualizer"),
            s("Equaliser bars, centre|mirrored bars,centre bars,audio spectrum,voice bars,center bars"),
            s("Equaliser bars, top|top bars,hanging bars,ceiling bars,top equalizer"),
            s("Wave line|sound wave,audio wave,waveform,voice wave,sine wave,oscilloscope,sine line"),
            s("Side sound waves|side waveform,edge sound,audio spikes,sound spikes,loud sound,orange waves,shield sound,sound hitting"),
            s("Circular bars|circle equalizer,round spectrum,circular visualizer,radial bars,circle audio"),
            s("Dot bars|dot equalizer,led bars,pixel bars,dot spectrum,led meter"),
            s("Radio waves|radio rings,signal waves,broadcast,expanding rings,sonar rings,transmit"),
            s("Beat ring|beat pulse,bass ring,pulse ring,bass hit,heartbeat ring,beat circle")
        ),
        EffectType.AURA to listOf(
            s("Chest pulse rings|chest glow,heart pulse,anxiety chest,chest ripple,feeling in the chest,emotion pulse,rings pulse,tight chest"),
            s("Heart glow|heartbeat glow,red glow,love glow,pounding heart,heart pulse glow,heartbeat"),
            s("Golden swirl|swirling ribbons,golden swirl,flowing energy,memory swirl,magic ribbons,gold orbit,spiral energy"),
            s("Floating orbs|orbs,glowing orbs,light orbs,floating lights,spirit orbs,soft orbs"),
            s("Golden tear drops|golden drops,tears,falling drops,golden rain,memory drops,liquid gold,tear drops"),
            s("Thought bubble|thinking,thought cloud,thinking bubble,mind cloud,overthinking,thoughts,tangled thoughts"),
            s("Purple orb|purple light,notification orb,small orb,magic orb,message orb,mystery orb,floating orb"),
            s("Orbiting sparks|head sparks,dizzy,spinning sparks,halo sparks,mind spin,racing thoughts"),
            s("Calm breathing glow|breathing,calm,soft pulse,relax,peaceful glow,slow glow,body settles"),
            s("Anxious flicker|anxiety,stress,panic,nervous,tension glow,flooding,overwhelmed,flicker"),
            s("Rising golden particles|rising particles,gold sparkles,ascending,hope,healing,uplifting,golden dust rising"),
            s("Rising steam|steam,mug steam,hot drink,coffee steam,tea steam,hot food,cooking steam,steaming cup")
        ),
        EffectType.BLUR to listOf(
            s("Soft blur|gaussian blur,blur,soft focus,dreamy blur,background blur,blurry"),
            s("Heavy blur|strong blur,big blur,very blurry,out of focus,censor blur,privacy blur"),
            s("Motion blur, sideways|horizontal blur,directional blur,speed blur,whip pan,pan blur,fast movement"),
            s("Motion blur, up and down|vertical blur,directional blur,falling blur,tilt blur"),
            s("Motion blur, diagonal|diagonal blur,directional blur,angled blur,speed blur"),
            s("Zoom blur|radial blur,zoom blur,speed zoom,warp speed,hyper zoom,radial zoom"),
            s("Spin blur|rotational blur,spinning blur,twirl blur,rotate blur,dizzy spin"),
            s("Shake blur|jitter blur,camera shake blur,vibration blur,earthquake blur,rumble blur"),
            s("Pulsing blur|breathing blur,pulse blur,blur in and out,throb"),
            s("Tilt-shift|tilt shift,miniature,toy town,focus band,selective focus,depth of field"),
            s("Edge blur|vignette blur,blurred edges,focus on the middle,portrait blur,lens blur,soft edges"),
            s("Centre strip focus|strip focus,vertical focus,focus strip,focus on centre"),
            s("Focus in|rack focus,focus pull,blurry to sharp,focus reveal,unblur,becoming clear"),
            s("Focus out|blur out,sharp to blurry,fade out of focus,losing focus,going blurry"),
            s("Double vision|ghost image,drunk,double image,doubled,dizzy double,echo vision"),
            s("Dizzy blur|dizzy,woozy,faint,swirling vision,concussion,head spin")
        ),
        EffectType.FILTER to listOf(
            s("Negative|inverted colours,invert,negative,reverse colours,inverse"),
            s("Black and white|true black and white,b&w,monochrome,grayscale,greyscale,no colour"),
            s("High-contrast black and white|noir,film noir,sin city,dramatic black and white,hard b&w"),
            s("Soft faded black and white|faded black and white,old photo,soft grey,vintage grey"),
            s("Sepia|old photo,brown,vintage,antique,history,old film brown"),
            s("Night vision|green night vision,night vision camera,military,spy,infrared green,security cam"),
            s("Thermal vision|thermal camera,heat vision,predator,heat map,infrared heat,thermal"),
            s("X-ray|xray,x ray,scan,medical scan,skeleton,bones"),
            s("Colour shift|channel swap,weird colours,psychedelic,wrong colours,glitch colours"),
            s("Blood red|red mono,red tint,horror red,all red,danger red"),
            s("Cyanotype blueprint|blueprint,cyan print,blue print,blue mono,technical drawing"),
            s("Purple and orange|duotone,purple orange,sunset duotone,two tone"),
            s("Teal and orange|cinema,movie look,blockbuster,cinematic,orange teal,teal orange"),
            s("Pink and blue|duotone,vaporwave,synthwave,retro neon,pink blue"),
            s("Green and yellow|duotone,toxic,acid,radioactive,spring,jungle tone"),
            s("Red and black|duotone,villain,dark red,evil,war,red black"),
            s("Blue and gold|duotone,royal,luxury,gold blue,regal,egypt"),
            s("Cool blue tone|cold,winter,ice,cool tone,blue tint,sad blue"),
            s("Warm orange tone|warm,summer,sunny,golden,warm tint,cosy tone"),
            s("Vivid colours|saturated,punchy,bright colours,vibrant,colourful,pop"),
            s("Faded matte|matte,washed out,low contrast,film fade,soft matte,hazy"),
            s("Bleach bypass|desaturated,gritty,war film,war movie,washed,harsh look"),
            s("Cross-process|cross processing,retro film,lomo,toy camera,odd colours"),
            s("Dark night|night,dim,dark tone,moody dark,midnight,low light"),
            s("Overexposed|bright,blown out,overexposure,heaven,white light,dream bright"),
            s("Gold glow|golden tone,gold,golden hour,warm gold,glory"),
            s("Eerie green|green tint,sick green,ghost green,mystery green,horror green"),
            s("Dream pink|pink tint,rose,romantic,dreamy pink,soft pink,pastel")
        ),
        EffectType.STREETLIGHT to listOf(
            s("Faulty lamp flicker|street light,streetlight,street lamp light,lamp ray,light ray,flickering light,flickering lamp,faulty lamp,broken lamp,blinking light,horror lamp,cone of light"),
            s("Steady blink on and off|blink,blinking light,steady blink,on off,rhythm blink,lamp blink,street lamp blinking"),
            s("Stutter bursts|stutter,flicker burst,short circuit,sparking lamp,electric flicker"),
            s("Slow fade in and out|slow pulse,fading light,breathing light,dimming lamp,fade light"),
            s("Steady ray, no blink|steady street light,lamp ray,spotlight cone,light cone,light from above,ray of light"),
            s("Two rays, faulty flicker|two lamps,double street lights,two street lamps,two light rays,left and right light")
        ),
        EffectType.BEAT to listOf(
            s("Beat flash|flash on beat,beat flash,music flash,bass flash,rhythm flash,beat drop,flash to the music"),
            s("Beat zoom|zoom on beat,beat zoom,music zoom,pulse zoom,bass zoom,punch on beat,heartbeat zoom"),
            s("Beat shake|shake on beat,bass shake,music shake,beat shake,rhythm shake,subwoofer"),
            s("Beat bounce|bounce on beat,dance bounce,beat bounce,music bounce,bob"),
            s("Beat vignette|vignette pulse,dark pulse,edge pulse,beat edges,pulsing vignette"),
            s("Beat colour flash|rainbow flash,colour flash,party flash,rhythm colours,beat colours,disco flash"),
            s("Beat rings|ring pulse,shockwave on beat,beat rings,expanding rings,music rings,bass rings"),
            s("Beat strobe|strobe on beat,every second beat,half time flash,slow strobe"),
            s("Beat glow|glow pulse,light pulse,music glow,beat light,pulse light"),
            s("Beat bars|equalizer on beat,jumping bars,music bars,bass bars,bounce bars"),
            s("Beat zoom and flash|zoom flash,punch flash,drop effect,beat drop,hit effect,impact beat"),
            s("Beat sway|sway on beat,slow sway,bar sway,side to side,groove,rhythm sway")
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
