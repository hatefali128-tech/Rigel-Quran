package ir.fena.rigel_quran

/** ظاهر صفحهٔ آیه: پالت‌ها، فونت‌ها و جلوه‌های ورود متن. پس‌زمینه در assets/scene.html است. */
object VerseStyle {

    const val DESIGN_COUNT = 1001

    class Palette(
        val name: String,
        val bg1: String, val bg2: String, val a: String, val b: String,
        val gold: String, val glow: String,
        val text: String, val sub: String, val font: String
    ) {
        fun toJs() = "['$bg1','$bg2','$a','$b','$gold','$glow']"
    }

    private const val AMIRI = "Amiri.ttf"
    private const val SHAHRZAD = "Shahrzad.ttf"
    private const val KING = "King.otf"
    private const val ZAR = "Noor_Zar.ttf"

    private fun p(name: String, colors: String, font: String): Palette {
        val c = colors.split(' ')
        return Palette(name, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], font)
    }

    // bg1 bg2 a b gold glow text sub
    val palettes = listOf(
        p("Isfahan Turquoise", "#04202c #0a4a5c #0f8b8d #1d4e89 #e8b84b #7ee8fa #fffaf0 #bdf3f5", AMIRI),
        p("Lapis & Gold", "#070b2a #152268 #1f3fa6 #0e7c86 #f2c14e #9fc0ff #fff8e1 #cfdcff", SHAHRZAD),
        p("Ruby Garden", "#24050f #5a0f24 #a4133c #7a3b69 #f4c95d #ffb3c1 #fff3ec #ffd0d8", AMIRI),
        p("Emerald Paradise", "#03180f #0b4028 #128a5a #6a8d2f #e6c35c #a8f0c6 #f7fff2 #c9f2d9", SHAHRZAD),
        p("Amethyst Night", "#120828 #35156a #6a32c9 #b0368f #f0c674 #d8b4ff #fdf7ff #e6d5ff", AMIRI),
        p("Saffron Dusk", "#241004 #6a2c08 #c8641a #8f2d1e #ffd166 #ffc089 #fff9e8 #ffe2b8", SHAHRZAD),
        p("Kashan Rose", "#2a0a1e #6d1f4a #c2457a #2f7f86 #f6d28b #ffc2e0 #fff5fa #ffd6ea", AMIRI),
        p("Persian Peacock", "#021b24 #06485a #00a6a6 #5b2a86 #f7b538 #8ff7e8 #f4fffd #c2fbf1", KING),
        p("Pearl Indigo", "#0d1030 #2a2f6e #4f5bd5 #2aa1b3 #e9d8a6 #c6ccff #ffffff #dfe2ff", SHAHRZAD),
        p("Pomegranate", "#1f0606 #651414 #c1272d #d9752b #f9d776 #ffb199 #fff6ee #ffd9c9", AMIRI),
        p("Cedar & Copper", "#0f1a12 #243d2b #3f7a52 #b5651d #e9b872 #c8e6b0 #fdf8ec #e2efd0", ZAR),
        p("Midnight Sapphire", "#020617 #0b1f4d #1d4ed8 #6d28d9 #fbbf24 #93c5fd #f8fbff #c7ddff", AMIRI),
        p("Desert Rose", "#2b1610 #6e3b2c #c97b63 #3e7c74 #f3d5a0 #ffd7c2 #fffaf4 #ffe5d6", SHAHRZAD),
        p("Jade Lantern", "#001d1a #004d43 #009b77 #c44536 #ffcf56 #9dffdc #f5fffa #c6ffe9", KING),
        p("Royal Plum", "#1a0620 #4b1256 #8e2a8b #d1495b #edc967 #f3b6ff #fff6ff #f6d5fb", AMIRI),
        p("Caspian Blue", "#031926 #0b4f6c #01baef #20639b #f6d55c #b5ecff #f7fdff #d0f1ff", SHAHRZAD),
        p("Olive Scripture", "#1a1806 #45400f #8a8a20 #9c4a1a #f1d37e #e8efa0 #fffdea #f0f0c4", ZAR),
        p("Crimson & Navy", "#08102b #16265c #b81d4b #274c9b #f5c26b #ff9fb8 #fff7f2 #ffd5de", AMIRI),
        p("Aurora", "#04121f #0c3b4a #14b8a6 #7c3aed #fde68a #a5f3fc #f5feff #d5f9ff", SHAHRZAD),
        p("Antique Manuscript", "#1d1408 #4a3418 #8c6239 #2e5e6e #e7c77d #f5deb3 #fff6dd #f3dfb5", AMIRI),
        p("Coral Reef", "#06202a #0f5560 #ef6f6c #17a398 #ffe0a3 #ffc6bd #fffaf6 #ffe0da", KING),
        p("Silver Moon", "#0a0f1a #222c44 #4a5d8a #3b7a8c #d9dee8 #cfe0ff #ffffff #dbe5fa", SHAHRZAD),
        p("Tabriz Carpet", "#200a0a #571a17 #9e2a2b #1b4965 #e9c46a #f4a793 #fff5e6 #f8d9b8", AMIRI),
        p("Spring Meadow", "#0b1f14 #1f5136 #43aa8b #d1495b #f9c74f #cdf7b8 #fbfff6 #e0fbd3", SHAHRZAD)
    )

    // نام خانواده‌های طرح (به همان ترتیب scene.html)
    val patternNames = listOf(
        "Girih Stars", "Shamseh", "Islimi Vines", "Rosette Lattice", "Mihrab", "Mandala",
        "Fan Tiles", "Twelve Stars", "Carpet", "Kaleidoscope", "Dome", "Flower of Life"
    )

    // ============== جلوه‌های ورود واژه‌ها (مثل پاورپوینت) ==============
    private val effects = listOf(
        "0%{opacity:0;transform:translateY(36px)}100%{opacity:1;transform:none}",
        "0%{opacity:0;transform:scale(.2)}70%{opacity:1;transform:scale(1.12)}100%{opacity:1;transform:none}",
        "0%{opacity:0;transform:perspective(600px) rotateX(-90deg)}100%{opacity:1;transform:none}",
        "0%{opacity:0;transform:perspective(600px) rotateY(90deg)}100%{opacity:1;transform:none}",
        "0%{opacity:0;transform:scale(2.4);filter:blur(10px)}100%{opacity:1;transform:none;filter:blur(0)}",
        "0%{opacity:0;transform:translateY(-70px)}60%{opacity:1;transform:translateY(8px)}100%{opacity:1;transform:none}",
        "0%{opacity:0;transform:translateX(-60px) skewX(20deg)}100%{opacity:1;transform:none}",
        "0%{opacity:0;transform:rotate(-25deg) translateY(30px) scale(.6)}100%{opacity:1;transform:none}"
    )

    fun html(
        pal: Palette, effect: Int, verse: String, bismillah: String,
        translation: String, rtl: Boolean, info: String
    ): String {
        val outline = "-1px -1px 0 ${pal.bg1},1px -1px 0 ${pal.bg1},-1px 1px 0 ${pal.bg1},1px 1px 0 ${pal.bg1},0 3px 8px #000"
        val words = verse.split(' ').filter { it.isNotEmpty() }
        val step = minOf(90, 1400 / maxOf(words.size, 1))
        val spans = words.mapIndexed { i, w ->
            "<span class=\"w\" style=\"animation-delay:${250 + i * step}ms\">$w</span>"
        }.joinToString(" ")
        val bism = if (bismillah.isNotEmpty()) "<div class=\"bism\">$bismillah</div>" else ""
        val tr = if (translation.isNotEmpty())
            "<div class=\"tr\" dir=\"${if (rtl) "rtl" else "ltr"}\">$translation</div>" else ""

        return """
            <!DOCTYPE html><html dir="rtl"><head><meta charset="UTF-8">
            <meta name="viewport" content="width=device-width,initial-scale=1"><style>
            @font-face{font-family:'Q';src:url('file:///android_asset/fonts/${pal.font}')}
            @font-face{font-family:'S';src:url('file:///android_asset/fonts/Shahrzad.ttf')}
            html,body{margin:0;height:100%;overflow:hidden;background:transparent}
            body{display:flex;align-items:center;justify-content:center;text-align:center;font-family:'Q','S',serif}
            #box{width:88%}
            .bism{font-size:.8em;color:${pal.gold};text-shadow:$outline,0 0 18px ${pal.gold};margin-bottom:.2em;animation:soft 1s both}
            .verse{color:${pal.text};line-height:1.95;text-shadow:$outline,0 0 16px ${pal.a}}
            .w{display:inline-block;animation:in .7s cubic-bezier(.2,.8,.2,1) both}
            .line{width:240px;height:2px;margin:.25em auto;background:linear-gradient(90deg,transparent,${pal.gold},transparent);animation:grow 1s .4s both}
            .tr{font-family:'S',serif;font-size:.72em;line-height:1.6;color:${pal.sub};text-shadow:$outline;animation:soft .9s .7s both}
            .info{display:inline-block;margin-top:.7em;padding:.15em 1.2em;border:1px solid ${pal.gold};border-radius:40px;background:${pal.bg1}cc;color:${pal.gold};font:16px sans-serif;letter-spacing:1px;animation:soft .8s .5s both}
            @keyframes in{${effects[effect % effects.size]}}
            @keyframes soft{0%{opacity:0;transform:translateY(18px)}100%{opacity:1;transform:none}}
            @keyframes grow{0%{opacity:0;transform:scaleX(0)}100%{opacity:1;transform:none}}
            </style></head><body><div id="box">
            $bism<div class="verse">$spans</div><div class="line"></div>$tr
            <div class="info" dir="ltr">$info</div></div>
            <script>
            (function(){var b=document.getElementById('box');
            function fit(){var s=44;b.style.fontSize=s+'px';while(b.offsetHeight>innerHeight*.94&&s>14){s-=2;b.style.fontSize=s+'px'}}
            fit();if(document.fonts&&document.fonts.ready)document.fonts.ready.then(fit);window.onresize=fit})();
            </script></body></html>
        """.trimIndent()
    }
}
