package com.dawnchorus.model

/**
 * East Asian / Chinese Woodland & Garden Bird Pack (东亚山林与园林晨鸣鸟类包).
 * Modular collection organized by batches so new regional birds can be appended cleanly.
 */
object EastAsianBirdPack {

    val pack: BirdPack = BirdPack(
        id = "east_asia_woodland",
        titleEn = "East Asian Woodland & Garden Chorus",
        titleZh = "东亚山林与园林晨鸣包",
        birds = listOf(
            // --- Batch 1 ---
            Bird(
                uuid = "0021",
                name = "Manchurian Bush Warbler",
                nameZh = "强脚树莺",
                latinName = "Horornis canturians",
                text = "Slender and long-tailed, the Manchurian Bush Warbler wears warm rufous-olive upperparts, a crisp creamy eyebrow stripe above a dark eye-line, buff-washed flanks, and notably sturdy pinkish-brown legs that give the species its Chinese name. Unusually among songbirds, males can be nearly a third larger than females. Though it skulks unseen deep in mountain scrub and bamboo thickets, at spring daybreak its soft opening whistle suddenly explodes into a ringing cascade that echoes across entire valleys.",
                textZh = "强脚树莺身形修长匀称，披着温润的棕褐色背羽与狭长平展的赤褐尾羽，眼上方衬有一道清晰的淡黄眉纹，并生有一双与其小巧体型相比格外粗健的浅肉褐色双脚（“强脚”因此得名）；在鸣禽中颇为罕见的是，其雄鸟体型往往比雌鸟大出近三分之一。它们常年潜行于山地密灌与竹丛下层觅食昆虫，虽极善隐匿难见真容，但每逢春季破晓，雄鸟先吹出一声低缓悠长的铺垫哨音，随即骤然迸发出清越铿锵的高亢连音，穿透整片山谷。",
                group = "EastAsia",
                soundResName = "manchurian_bush_warbler_loop",
                soundSections = listOf(
                    SoundSection(true, 1100),
                    SoundSection(false, 1600),
                    SoundSection(true, 800)
                ),
                chirpLengthMs = 3800,
                infoCardImage = "manchurianbushwarbler",
                faceImage = "birdfaces_manchurianbushwarbler",
                iconImage = "birdicons_manchurianbushwarbler",
                iconMirroredImage = "birdicons_manchurianbushwarbler_mirrored",
                about = AboutScreenConstants(0.36f, 0.17f, false, 4.149f, 0.128f, -3f, -0.10f, -0.12f),
                alarm = AlarmScreenConstants(0.33f, 0.156f, 0.39f, 0.92f),
                inkAbout = AboutScreenConstants(0.36f, 0.17f, false, 4.2197f, 0.0821f, -3.0f, -0.1f, -0.12f),
                credit = BirdMediaCredit(
                    illustrationEn = "Digital Gouache (Sam Ticknor style homage)",
                    illustrationZh = "数字水粉重制（致敬原版笔触）",
                    photoCredit = "Thibaud Aronson (iNaturalist, CC BY-SA 4.0)",
                    audioCredit = "Andrew Bazdyrev (iNaturalist, CC BY 4.0)"
                )
            ),
            Bird(
                uuid = "0022",
                name = "Collared Owlet",
                nameZh = "领鸺鹠",
                latinName = "Taenioptynx brodiei",
                text = "Measuring barely 15 centimeters, the Collared Owlet is Asia’s smallest owl—no bigger than a fist. Its rounded, tuftless brown head is finely speckled with buff, framing fierce lemon-yellow eyes above a white breast streaked with rufous blotches, while a bold black-and-ochre collar on the back of its neck mimics a pair of glaring eyes to deter predators from behind. Active by dawn and daylight, it cocks its short barred tail when excited and sends a gentle, ocarina-like four-note whistle—‘toot… toot-toot… toot’—drifting through misty mountain woods.",
                textZh = "领鸺鹠身长仅约 15 厘米，如拳头般精巧，是亚洲体型最小的森林猫头鹰。它圆润无耳羽的灰褐色头部密布细碎淡斑，柠檬黄双眸上方衬着淡白眉纹，白色胸腹缀有暖栗色纵斑；后颈更生有一对酷似大眼睛的黑底黄边“假眼斑”，能震慑从背后偷袭的天敌。与多数夜行猛禽不同，领鸺鹠在破晓与白昼同样活跃，警觉时常轻快翘动短尾，其鸣声宛如陶笛般圆润空灵的四连音慢哨（“呼——呼呼——呼”），隔着林间晨雾常被误认为温婉的鸣禽。",
                group = "EastAsia",
                soundResName = "collared_owlet_loop",
                soundSections = listOf(
                    SoundSection(true, 350),
                    SoundSection(false, 600),
                    SoundSection(true, 200),
                    SoundSection(false, 1500),
                    SoundSection(true, 200),
                    SoundSection(false, 500),
                    SoundSection(true, 350),
                    SoundSection(false, 600),
                    SoundSection(true, 200)
                ),
                chirpLengthMs = 4800,
                infoCardImage = "collaredowlet",
                faceImage = "birdfaces_collaredowlet",
                iconImage = "birdicons_collaredowlet",
                iconMirroredImage = "birdicons_collaredowlet_mirrored",
                about = AboutScreenConstants(0.25f, 0.323f, true, 4.261f, 0.696f, 6f, -0.14f, -0.10f),
                alarm = AlarmScreenConstants(0.23f, 0.297f, 0.38f, 0.89f),
                inkAbout = AboutScreenConstants(0.25f, 0.323f, true, 4.2825f, 0.5362f, 6.0f, -0.14f, -0.1f),
                credit = BirdMediaCredit(
                    illustrationEn = "Digital Gouache (Sam Ticknor style homage)",
                    illustrationZh = "数字水粉重制（致敬原版笔触）",
                    photoCredit = "JJ Harrison (Wikimedia, CC BY-SA 4.0)",
                    audioCredit = "Cheng-Te Hsu (iNaturalist, CC BY 4.0)"
                )
            ),
            Bird(
                uuid = "0023",
                name = "Light-vented Bulbul",
                nameZh = "白头鹎",
                latinName = "Pycnonotus sinensis",
                text = "Sleek and elongated, the Light-vented Bulbul is unmistakable for the fluffy snowy-white patch crowning the back of its jet-black head, paired with a neat white cheek spot, a smoky grey-brown breast band over a pale belly, and bright olive-green wing and tail edges. Fond of insects, camphor berries, and winter camellia nectar, it has expanded its range steadily northward across China in recent decades. Gregarious and lively, it is among the earliest singers to greet sunrise from garden treetops with a bubbling, cheerful warble.",
                textZh = "白头鹎身姿修长利落，乌黑额顶与颊部面罩后方覆着大片蓬松雪白的枕羽（民间亲切称为“白头翁”），耳后点缀清晰白斑，灰橄榄色背翼与长尾镶着明快的黄绿色羽缘，灰褐胸带下方则是洁净的浅白腹羽。它们既捕食昆虫，也喜爱樟树浆果与山茶花蜜，近几十年来分布版图更一路向中国北方扩展；性情活泼合群的它们每逢晨光初露便率先立于园林高枝，唱起如珠落玉盘般清脆欢快的日常晨歌。",
                group = "EastAsia",
                soundResName = "light_vented_bulbul_loop",
                soundSections = listOf(
                    SoundSection(false, 400),
                    SoundSection(true, 750)
                ),
                chirpLengthMs = 1350,
                infoCardImage = "lightventedbulbul",
                faceImage = "birdfaces_lightventedbulbul",
                iconImage = "birdicons_lightventedbulbul",
                iconMirroredImage = "birdicons_lightventedbulbul_mirrored",
                about = AboutScreenConstants(0.34f, 0.296f, false, 4.466f, 0.099f, 13f, -0.12f, -0.08f),
                alarm = AlarmScreenConstants(0.31f, 0.270f, 0.44f, 0.93f),
                inkAbout = AboutScreenConstants(0.34f, 0.296f, false, 4.5022f, 0.1062f, 13.0f, -0.12f, -0.08f),
                credit = BirdMediaCredit(
                    illustrationEn = "Digital Gouache (Sam Ticknor style homage)",
                    illustrationZh = "数字水粉重制（致敬原版笔触）",
                    photoCredit = "Thibaud Aronson (iNaturalist, CC BY-SA 4.0)",
                    audioCredit = "b3x88xjwrdusjs9 (iNaturalist, CC BY-SA 4.0)"
                )
            ),
            Bird(
                uuid = "0024",
                name = "Chinese Blackbird",
                nameZh = "乌鸫",
                latinName = "Turdus mandarinus",
                text = "Sporting a classic slender, long-tailed thrush silhouette, the adult male Chinese Blackbird wears velvety matte charcoal-black plumage set off by a brilliant golden-orange bill and eye-ring, while females show warmer dark-brown tones. Celebrated in classical Chinese literature as the ‘hundred-tongue bird’ for its extraordinary vocal repertoire and knack for mimicking other species, it hops across leaf litter for earthworms and berries by day—and perches high on treetops or rooftops at first light to pour out unhurried, flute-like solos.",
                textZh = "乌鸫具有典型鸫科修长挺拔的流线体态与长尾，成年雄鸟通体披着天鹅绒般深邃哑光的乌黑羽衣，与明艳的金橘色嘴喙和眼圈相映成趣（雌鸟羽色则略偏深褐）。它们白天常在落叶层与草坪间跳跃寻觅蚯蚓与浆果，在古典文献中素有“百舌”美誉——不仅曲目醇厚多变，更擅长模仿其他鸟鸣与环境声响；黎明微亮时，雄鸟常独立于树冠顶端或屋脊最高处，从容吹奏出悠扬动人、如长笛独奏般的晨间旋律。",
                group = "EastAsia",
                soundResName = "chinese_blackbird_loop",
                soundSections = listOf(
                    SoundSection(true, 1350),
                    SoundSection(false, 1000),
                    SoundSection(true, 1450)
                ),
                chirpLengthMs = 4100,
                infoCardImage = "chineseblackbird",
                faceImage = "birdfaces_chineseblackbird",
                iconImage = "birdicons_chineseblackbird",
                iconMirroredImage = "birdicons_chineseblackbird_mirrored",
                about = AboutScreenConstants(0.36f, 0.351f, true, 4.717f, 0.513f, -1f, -0.12f, -0.08f),
                alarm = AlarmScreenConstants(0.33f, 0.321f, 0.35f, 0.94f),
                inkAbout = AboutScreenConstants(0.36f, 0.351f, true, 4.6379f, 0.6025f, -1.0f, -0.12f, -0.08f),
                credit = BirdMediaCredit(
                    illustrationEn = "Digital Gouache (Sam Ticknor style homage)",
                    illustrationZh = "数字水粉重制（致敬原版笔触）",
                    photoCredit = "孙娇 Jiao Sun (iNaturalist, CC BY 4.0)",
                    audioCredit = "Yi CHEN (iNaturalist, CC BY 4.0)"
                )
            ),
            // --- Batch 2 ---
            Bird(
                uuid = "0025",
                name = "Mountain Tailorbird",
                nameZh = "栗头织叶莺",
                latinName = "Phyllergates cucullatus",
                text = "Tiny, restless, and brightly patterned, the Mountain Tailorbird—now classified among the bush-warblers rather than true tailorbirds—sports a vivid orange-chestnut forecrown, a crisp white eyebrow over a slate-grey nape, an olive-green back and cocked narrow tail, and a silvery-white throat that gives way to a brilliant lemon-yellow belly. Armed with a needle-slender bill for gleaning insects in misty montane bamboo and broadleaf undergrowth, it announces dawn with a surprisingly pure, undulating high-pitched whistled warble.",
                textZh = "栗头织叶莺（分类学现亦称金头拟缝叶莺，隶属树莺科）体态纤巧灵动，额顶覆着一抹鲜亮的橙栗色羽冠，细白眉纹衬于灰蓝颈侧之上，背翼与常轻快翘起的狭长尾羽呈明快橄榄绿，银白喉胸向下过渡为明艳的柠檬黄腹羽，喙则如绣花针般细长尖锐。它们常穿梭于山地常绿阔叶林与竹林灌丛间搜寻昆虫，虽身形袖珍隐秘，破晓时分却能唱出清越起伏、宛如银笛颤音般极具穿透力的高音晨歌。",
                group = "EastAsia",
                soundResName = "mountain_tailorbird_loop",
                soundSections = listOf(
                    SoundSection(true, 650),
                    SoundSection(false, 1650),
                    SoundSection(true, 450)
                ),
                chirpLengthMs = 3050,
                infoCardImage = "mountaintailorbird",
                faceImage = "birdfaces_mountaintailorbird",
                iconImage = "birdicons_mountaintailorbird",
                iconMirroredImage = "birdicons_mountaintailorbird_mirrored",
                about = AboutScreenConstants(0.33f, 0.189f, false, 5.183f, 0.137f, -2f, -0.10f, -0.10f),
                alarm = AlarmScreenConstants(0.30f, 0.172f, 0.47f, 0.92f),
                inkAbout = AboutScreenConstants(0.33f, 0.189f, false, 5.1024f, 0.0824f, -2.0f, -0.1f, -0.1f),
                credit = BirdMediaCredit(
                    illustrationEn = "Digital Gouache (Sam Ticknor style homage)",
                    illustrationZh = "数字水粉重制（致敬原版笔触）",
                    photoCredit = "Nathan Ruser (iNaturalist, CC BY 4.0)",
                    audioCredit = "lunarjade (iNaturalist, CC BY 4.0)"
                )
            ),
            Bird(
                uuid = "0026",
                name = "Black-throated Bushtit",
                nameZh = "红头长尾山雀",
                latinName = "Aegithalos concinnus",
                text = "Weighing scarcely six grams—roughly the weight of a coin—the Black-throated Bushtit is an irresistibly round puffball trailing a long, white-edged slate tail. Its bright chestnut crown, bold black ‘bandit’ mask around pale yellow eyes, crisp white moustache framing a round black throat bib, and rich chestnut breast band make it one of East Asia’s most colorful miniature songbirds. Highly social flocks dart acrobatically through branches at dawn while exchanging silvery ‘si-si-si’ contact trills, and pairs weave stretchy mossy pouch nests bound with spider silk.",
                textZh = "红头长尾山雀体长仅约 10 厘米、体重不过五六克，圆滚滚的蓬松身躯拖着一柄修长的白缘黑灰尾羽，是东亚林间最讨喜的“小肥啾”之一。它头戴鲜亮栗红羽帽，浅黄眼眸横贯宽阔的黑色“侠客面罩”，洁白颏须中央缀着一枚醒目的圆形黑喉斑，配以栗红胸带与蓝灰背翼，配色精妙绝伦。它们极富社会性，清晨常结成十余只的小群在枝叶间倒挂翻飞，彼此以轻盈细碎的“唧—唧—丝丝”颤音热闹呼应，繁殖期还会用苔藓、地衣与蛛丝编织富有弹性的精致袋状巢。",
                group = "EastAsia",
                soundResName = "black_throated_bushtit_loop",
                soundSections = listOf(
                    SoundSection(true, 400),
                    SoundSection(false, 400),
                    SoundSection(true, 350),
                    SoundSection(false, 650),
                    SoundSection(true, 250)
                ),
                chirpLengthMs = 2350,
                infoCardImage = "blackthroatedbushtit",
                faceImage = "birdfaces_blackthroatedbushtit",
                iconImage = "birdicons_blackthroatedbushtit",
                iconMirroredImage = "birdicons_blackthroatedbushtit_mirrored",
                about = AboutScreenConstants(0.34f, 0.252f, true, 5.391f, 0.489f, -1f, -0.12f, -0.10f),
                alarm = AlarmScreenConstants(0.31f, 0.230f, 0.37f, 0.92f),
                inkAbout = AboutScreenConstants(0.34f, 0.252f, true, 5.4868f, 0.532f, -1.0f, -0.12f, -0.1f),
                credit = BirdMediaCredit(
                    illustrationEn = "Digital Gouache (Sam Ticknor style homage)",
                    illustrationZh = "数字水粉重制（致敬原版笔触）",
                    photoCredit = "Zinogre (iNaturalist, CC BY-SA 4.0)",
                    audioCredit = "Ben Costamagna (iNaturalist, CC BY 4.0)"
                )
            )
        )
    )
}
