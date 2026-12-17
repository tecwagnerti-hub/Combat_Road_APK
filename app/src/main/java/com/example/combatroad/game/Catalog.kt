package com.example.combatroad.game

import com.example.combatroad.model.*

data class WeatherMeta(
    val id: WeatherType,
    val label: String,
    val shortLabel: String,
    val description: String,
    val gripMult: Float,
    val fogNear: Float,
    val fogFar: Float,
    val fogDensityMult: Float,
    val lightMult: Float,
    val skyTintHex: Int,
    val fogTintHex: Int,
    val particleColorHex: Int,
    val accentHex: Int
)

data class PowerUpMeta(
    val type: PowerUpType,
    val name: String,
    val role: String,
    val colorHex: Int,
    val glowHex: Int,
    val canFireBackward: Boolean
)

data class RacerCountryProfile(
    val name: String,
    val countryCode: CountryCode,
    val countryName: String
)

private fun hex(s: String): Int {
    val clean = s.removePrefix("#")
    val rgb = clean.toLong(16).toInt()
    return (0xFF shl 24) or (rgb and 0x00FFFFFF)
}

object Catalog {

    val WEATHER_CATALOG: List<WeatherMeta> = listOf(
        WeatherMeta(
            WeatherType.CLEAR, "Céu Limpo", "Limpo",
            "Asfalto seco com sol aberto, visibilidade total e 100% de aderência.",
            1.0f, 240f, 1280f, 1.0f, 1.0f,
            hex("#60A5FA"), hex("#BAE6FD"), 0xFFFFFFFF.toInt(), hex("#FACC15")
        ),
        WeatherMeta(
            WeatherType.RAIN, "Chuva Intensa", "Chuva",
            "Céu fechado sem sol, asfalto molhado, spray nos pneus e 88% de aderência.",
            0.88f, 68f, 360f, 0.3f, 0.72f,
            hex("#1E293B"), hex("#475569"), 0xFFBAE6FD.toInt(), hex("#38BDF8")
        ),
        WeatherMeta(
            WeatherType.STORM, "Tempestade", "Tempestade",
            "Chuva torrencial escura com raios, spray pesado e pista escorregadia (83%).",
            0.83f, 40f, 215f, 0.18f, 0.56f,
            hex("#0B1120"), hex("#1E293B"), 0xFF93C5FD.toInt(), hex("#818CF8")
        ),
        WeatherMeta(
            WeatherType.SNOW, "Nevasca", "Neve",
            "Céu cinza fechado com neve intensa, baixa visibilidade e asfalto congelado (80%).",
            0.80f, 42f, 225f, 0.19f, 0.78f,
            hex("#64748B"), hex("#CBD5E1"), 0xFFF8FAFC.toInt(), hex("#BAE6FD")
        ),
        WeatherMeta(
            WeatherType.SANDSTORM, "Tempestade de Areia", "Areia",
            "Ventania densa de poeira cobrindo o céu e reduzindo o alcance visual (89%).",
            0.89f, 26f, 155f, 0.13f, 0.78f,
            hex("#92400E"), hex("#D97706"), 0xFFFCD34D.toInt(), hex("#F59E0B")
        ),
        WeatherMeta(
            WeatherType.FOG, "Neblina Densa", "Neblina",
            "Cerração espessa que oculta as curvas à frente e exige leitura das placas (93%).",
            0.93f, 8f, 82f, 0.068f, 0.74f,
            hex("#64748B"), hex("#CBD5E1"), 0xFFE2E8F0.toInt(), hex("#94A3B8")
        ),
        WeatherMeta(
            WeatherType.NIGHT, "Noite Estrelada", "Noite",
            "Céu estrelado tropical de verão com lua, faróis acesos e ótima visibilidade (99%).",
            0.99f, 120f, 680f, 0.0f, 0.44f,
            hex("#030712"), hex("#0B132B"), 0xFFE0F2FE.toInt(), hex("#818CF8")
        )
    )

    val WEATHER_META: Map<WeatherType, WeatherMeta> = WEATHER_CATALOG.associateBy { it.id }

    val STANDARD_CAR_CATEGORIES: List<CarCategoryId> = listOf(
        CarCategoryId.D, CarCategoryId.C, CarCategoryId.B, CarCategoryId.A
    )

    val ALL_CAR_CATEGORIES: List<CarCategoryId> = CarCategoryId.entries

    val CARS_CATALOG: List<CarSpec> = listOf(
        // Classe D
        CarSpec("uno-firma", "Fiat Uno Mille c/ Escada", CarCategoryId.D, "Compacto Lenda", CarBodyStyle.UNO,
            "Peso-pena de 840 kg com carroceria quadrada, agilidade urbana e escada aerodinâmica no teto.",
            hex("#F8FAFC"), hex("#1E293B"), hex("#EF4444"), gearCount = 5, stats = CarStats(50, 45, 78, 54)),
        CarSpec("kombi-turbo", "VW Kombi Turbo Tunada", CarCategoryId.D, "Samba Widebody", CarBodyStyle.KOMBI,
            "Kombi T1 Samba rebaixada com widebody, aerofólio, rodas deep-dish e motor boxer turbo.",
            hex("#A9101C"), hex("#0B0F17"), hex("#E2E8F0"), gearCount = 4, stats = CarStats(50, 42, 64, 84)),
        CarSpec("crossfox-16", "VW CrossFox 1.6", CarCategoryId.D, "Hatch Aventureiro", CarBodyStyle.CROSSFOX,
            "Suspensão elevada, estepe na tampa traseira e rack de teto para ignorar zebras e terra.",
            hex("#F97316"), hex("#1E293B"), hex("#E2E8F0"), gearCount = 5, stats = CarStats(50, 46, 69, 84)),
        CarSpec("kuroi-low", "Chevy Impala '64 Low", CarCategoryId.D, "Lowrider Clássico", CarBodyStyle.LOWRIDER,
            "Barca americana rebaixada com para-choques cromados, suspensão larga e presença pesada.",
            hex("#2563EB"), hex("#E2E8F0"), hex("#FACC15"), gearCount = 4, stats = CarStats(51, 46, 73, 76)),
        CarSpec("fiat-toro", "Fiat Toro 2.0 Turbo", CarCategoryId.D, "SUP Cabine Dupla", CarBodyStyle.TORO,
            "Picape monobloco 2.0 turbo diesel com tração integral e alta resistência a colisões laterais.",
            hex("#9F1239"), hex("#0F172A"), hex("#38BDF8"), gearCount = 6, stats = CarStats(51, 47, 66, 94)),
        CarSpec("chevy-astra-20", "Astra 2.0 GSi", CarCategoryId.D, "Hatch 2.0 16V", CarBodyStyle.ASTRA20,
            "2.0 16V de 136 cv com saias laterais esportivas, chassi neutro e retomada firme.",
            hex("#CBD5E1"), hex("#1E293B"), hex("#DC2626"), gearCount = 5, stats = CarStats(52, 49, 79, 64)),
        CarSpec("vortex-hatch", "VW Golf GTI", CarCategoryId.D, "Hot Hatch Euro", CarBodyStyle.POPULAR,
            "Hot hatch alemão 2.0 TSI com grade colmeia, friso GTI, aerofólio bipartido e duplo escapamento.",
            hex("#DC2626"), hex("#0F172A"), hex("#F8FAFC"), gearCount = 5, stats = CarStats(52, 51, 82, 54)),
        CarSpec("gol-99-tunado", "Chevrolet Celta Tunado", CarCategoryId.D, "Street Tuner Widebody", CarBodyStyle.GOL99,
            "Hatch leve de 940 kg transformado com widebody, gaiola interna, aerofólio preto e difusor duplo.",
            hex("#CBD5E1"), hex("#141820"), hex("#FACC15"), gearCount = 5, stats = CarStats(53, 52, 84, 48)),
        CarSpec("opel-astra-gt", "Opel Astra GT", CarCategoryId.D, "Cupê Alemão", CarBodyStyle.ASTRAGT,
            "Cupê europeu aerodinâmico de acerto firme, asa traseira limpa e velocidade final de ponta na classe.",
            hex("#0EA5E9"), hex("#0F172A"), hex("#FACC15"), gearCount = 5, stats = CarStats(54, 53, 79, 68)),
        CarSpec("fusca-1600", "VW Fusca 1600", CarCategoryId.D, "Boxer Traseiro", CarBodyStyle.BEETLE,
            "Besouro lendário de motor traseiro boxer 1.6, topo da Classe D em agilidade e aço reforçado.",
            hex("#0EA5E9"), hex("#F8FAFC"), hex("#FACC15"), gearCount = 4, stats = CarStats(55, 41, 98, 77)),

        // Classe C
        CarSpec("brutus-4x4", "Jeep Wrangler Rubicon", CarCategoryId.C, "Jipe 4x4 Trilha", CarBodyStyle.OFFROAD,
            "Grade de 7 fendas, torque de reduzida e pneus lameiros que ignoram zebras e acostamento.",
            hex("#65A30D"), hex("#14191F"), hex("#F97316"), gearCount = 6, stats = CarStats(58, 58, 72, 94)),
        CarSpec("ranger-x4", "Ford F-150 SVT Raptor", CarCategoryId.C, "Picape Baja V8", CarBodyStyle.PICKUP,
            "Picape larga V8/EcoBoost de longo curso com caçamba aberta e blindagem pesada de 2,5 toneladas.",
            hex("#0284C7"), hex("#1E293B"), hex("#FACC15"), gearCount = 6, stats = CarStats(59, 60, 68, 96)),
        CarSpec("rusty-rat", "Ford Model A Rat '32", CarCategoryId.C, "Rat Rod V8", CarBodyStyle.RAT,
            "Hot rod leve de aço cru sem para-lamas com V8 exposto, escapes laterais e traseira arisca.",
            hex("#7C4A2D"), hex("#3F2E26"), hex("#F59E0B"), gearCount = 4, stats = CarStats(59, 61, 64, 74)),
        CarSpec("gol-gl-turbo", "VW Gol GL Turbo Tunado", CarCategoryId.C, "Quadrado AP Turbo", CarBodyStyle.GOLGL,
            "AP 1.8 forjado de 960 kg com capô preto ventilado, travas esportivas e guelras no para-lama.",
            hex("#58CC18"), hex("#141820"), hex("#FACC15"), gearCount = 5, stats = CarStats(60, 63, 70, 46)),
        CarSpec("bmw-m3-e30", "BMW M3 E30", CarCategoryId.C, "Clássico Grupo A", CarBodyStyle.BMWE30,
            "Para-lamas quadrados de homologação DTM, 2.3 aspirado girador e o chassi mais preciso da Classe C.",
            hex("#DC2626"), hex("#F8FAFC"), hex("#1D4ED8"), gearCount = 5, stats = CarStats(61, 63, 88, 64)),
        CarSpec("mustang-1960", "Ford Mustang 1960s Fastback", CarCategoryId.C, "Pony Car V8", CarBodyStyle.MUSTANG60,
            "Fastback clássico com faixas duplas de corrida, V8 289 estridente e traseira solta no drift.",
            hex("#1D4ED8"), hex("#F8FAFC"), hex("#EF4444"), gearCount = 4, stats = CarStats(62, 64, 68, 78)),
        CarSpec("camaro-ss-69-rat", "Camaro SS '69 Rat", CarCategoryId.C, "Rat Muscle Supercharged", CarBodyStyle.CAMARORAT,
            "Pátina enferrujada com blower cromado saltando do capô, pneu traseiro largo e arrancada brutal.",
            hex("#6B4226"), hex("#27272A"), hex("#F59E0B"), gearCount = 4, stats = CarStats(62, 67, 62, 81)),
        CarSpec("titan-v8", "Dodge Charger R/T '70", CarCategoryId.C, "Muscle Hemi V8", CarBodyStyle.MUSCLE,
            "Muscle clássico 426 Hemi de faróis ocultos e supercharger exposto para dominar retas e choques.",
            hex("#DC2626"), hex("#18181B"), hex("#F59E0B"), gearCount = 4, stats = CarStats(63, 66, 64, 86)),
        CarSpec("atlas-suv", "Range Rover Sport SVR", CarCategoryId.C, "SUV V8 Supercharged", CarBodyStyle.SUV,
            "Utilitário britânico V8 de 575 cv: passa de 260 km/h com tração integral e massa impenetrável.",
            hex("#1E293B"), hex("#090D16"), hex("#10B981"), gearCount = 8, stats = CarStats(64, 68, 72, 90)),

        // Classe B
        CarSpec("audi-tts", "Audi TTS Quattro", CarCategoryId.B, "Cupê AWD Turbo", CarBodyStyle.AUDITTS,
            "Tração Quattro precisa com 2.0 TFSI forte, quatro saídas de escape e retomada limpa.",
            hex("#FACC15"), hex("#090D16"), hex("#38BDF8"), gearCount = 6, stats = CarStats(75, 79, 88, 74)),
        CarSpec("duna-rally", "Subaru Impreza WRX STI", CarCategoryId.B, "Rally WRC", CarBodyStyle.RALLY,
            "Boxer turbo AWD com entrada de ar no capô, 4 faróis de milha e tração explosiva na terra e chuva.",
            hex("#1D4ED8"), hex("#0F172A"), hex("#FACC15"), gearCount = 6, stats = CarStats(75, 81, 84, 82)),
        CarSpec("sakura-drift", "Nissan Skyline GT-R R34", CarCategoryId.B, "JDM Twin-Turbo", CarBodyStyle.DRIFT,
            "Lenda japonesa RB26 biturbo com lanternas quádruplas redondas e traseira domável no drift.",
            hex("#0284C7"), hex("#090D16"), hex("#F472B6"), gearCount = 6, stats = CarStats(77, 80, 82, 78)),
        CarSpec("honda-nsx", "Honda NSX", CarCategoryId.B, "Central VTEC", CarBodyStyle.NSX,
            "Chassi em alumínio, motor central de alta rotação e cockpit inspirado em caça F-16.",
            hex("#EF4444"), hex("#090D16"), hex("#F8FAFC"), gearCount = 5, stats = CarStats(77, 77, 91, 60)),
        CarSpec("trovao-dtm", "BMW M3 E46 GTR", CarCategoryId.B, "Turismo DTM V8", CarBodyStyle.TOURING,
            "Bólido V8 de homologação com caixas de roda alargadas e downforce cirúrgico em alta.",
            hex("#E2E8F0"), hex("#1D4ED8"), hex("#EF4444"), gearCount = 6, stats = CarStats(78, 82, 89, 70)),
        CarSpec("valkyrie-wagon", "Audi RS6 Avant", CarCategoryId.B, "Perua V8 Biturbo", CarBodyStyle.WAGON,
            "Station wagon V8 biturbo de 600+ cv com tração Quattro, escapes ovais e 305 km/h na Autobahn.",
            hex("#1D4ED8"), hex("#E2E8F0"), hex("#38BDF8"), gearCount = 8, stats = CarStats(79, 84, 76, 88)),
        CarSpec("veloce-gt", "Porsche 911 GT3 RS", CarCategoryId.B, "Cupê GT3", CarBodyStyle.GT,
            "Aspirado de 9.000 rpm, asa pescoço de cisne e precisão imbatível em tangências rápidas.",
            hex("#F8FAFC"), hex("#DC2626"), hex("#F59E0B"), gearCount = 7, stats = CarStats(80, 86, 95, 62)),
        CarSpec("monza-twin", "Ferrari F40 Twin-Turbo", CarCategoryId.B, "Superesportivo V8", CarBodyStyle.SPORT,
            "Cunha italiana biturbo de 1.250 kg com asa integrada e 324 km/h de velocidade máxima.",
            hex("#DC2626"), hex("#090D16"), hex("#FACC15"), gearCount = 5, stats = CarStats(82, 84, 83, 58)),

        // Classe A
        CarSpec("ford-gt", "Ford GT", CarCategoryId.A, "Supercar Le Mans", CarBodyStyle.FORDGT,
            "Lenda de Le Mans do GT40 Mk II ao Ford GT 2021 de carbono com arcos vazados e V6 biturbo.",
            hex("#DC2626"), hex("#F8FAFC"), hex("#F8FAFC"), gearCount = 6, stats = CarStats(92, 92, 91, 78)),
        CarSpec("mirage-f1", "McLaren F1 Monoposto", CarCategoryId.A, "Fórmula GP", CarBodyStyle.OPENWHEEL,
            "Monoposto de 795 kg com rodas expostas, Halo e pressão aerodinâmica extrema nas curvas.",
            hex("#F97316"), hex("#0F172A"), hex("#38BDF8"), gearCount = 8, stats = CarStats(93, 94, 100, 50)),
        CarSpec("valkyrie-gtr", "Aston Martin Valkyrie AMR", CarCategoryId.A, "Hipercarro Venturi", CarBodyStyle.TRACKCAR,
            "V12 de 11.000 rpm com túneis Venturi sob o assoalho e peso de protótipo de pista.",
            hex("#065F46"), hex("#090D16"), hex("#A3E635"), gearCount = 7, stats = CarStats(94, 95, 96, 64)),
        CarSpec("hyperion-x", "Porsche 919 Hybrid", CarCategoryId.A, "Protótipo LMP1", CarBodyStyle.HYPER,
            "Protótipo híbrido de Le Mans com apenas 880 kg, barbatana dorsal e recuperação instantânea.",
            hex("#F8FAFC"), hex("#E11D48"), hex("#0F172A"), gearCount = 7, stats = CarStats(95, 96, 92, 72)),
        CarSpec("solaris-zero", "Rimac Nevera EV", CarCategoryId.A, "Hipercarro Elétrico", CarBodyStyle.FUTURE,
            "Quatro motores elétricos de 2.360 Nm e 2,26 toneladas: recordista mundial de 0–100 km/h (1,85s).",
            hex("#0EA5E9"), hex("#0B1120"), hex("#F472B6"), gearCount = 1, stats = CarStats(96, 100, 82, 84)),
        CarSpec("koenigsegg-agera-r", "Koenigsegg Agera R", CarCategoryId.A, "Hipercarro Biturbo", CarBodyStyle.AGERAR,
            "V8 biturbo sueco de 1.140 cv com asa ativa superior para ultrapassar 420 km/h.",
            hex("#F8FAFC"), hex("#090D16"), hex("#EF4444"), gearCount = 7, stats = CarStats(98, 97, 87, 60)),
        CarSpec("spectre-jet", "Koenigsegg Jesko Absolut", CarCategoryId.A, "Recordista V8", CarBodyStyle.WINGCAR,
            "Arrasto mínimo com duplo estabilizador traseiro e câmbio de 9 marchas para o topo absoluto.",
            hex("#CBD5E1"), hex("#090D16"), hex("#F97316"), gearCount = 9, stats = CarStats(100, 98, 85, 68)),

        // Brazuka (21 carros)
        CarSpec("fiat-uno-mille-br", "Fiat Uno Mille 1.0 (1992)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 Firma", CarBodyStyle.UNO,
            "Lenda urbana indestrutível com escada no teto, peso-pena e agilidade implacável no racha de rua.",
            hex("#DC2626"), hex("#18181B"), hex("#FACC15"), gearCount = 5, engineTorqueMult = 1.15f, stats = CarStats(52, 53, 87, 43)),
        CarSpec("vw-gol-quadrado-br", "VW Gol \"Quadrado\" 1.0 (1991)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 Quadrado", CarBodyStyle.GOL_QUADRADO_BR,
            "Sucesso histórico das ruas brasileiras, acerto equilibrado e chassi leve pronto para qualquer traçado.",
            hex("#94A3B8"), hex("#0F172A"), hex("#EF4444"), gearCount = 5, stats = CarStats(52, 52, 77, 60)),
        CarSpec("chevy-corsa-wind-br", "Chevrolet Corsa Wind 1.0 (1995)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 MPFI", CarBodyStyle.CORSA_WIND,
            "Compacto super aderente com frente presa ao asfalto e direção precisa nas curvas de alta.",
            hex("#2563EB"), hex("#0F172A"), hex("#FACC15"), gearCount = 5, stats = CarStats(51, 51, 88, 55)),
        CarSpec("fiat-palio-br", "Fiat Palio 1.0 (1997)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 Fiasa", CarBodyStyle.PALIO_BR,
            "Hatch estável de suspensão firme e ótima aderência lateral para contornar curvas sem sustos.",
            hex("#DC2626"), hex("#1E293B"), hex("#F8FAFC"), gearCount = 5, stats = CarStats(51, 49, 82, 70)),
        CarSpec("ford-ka-baratinha-br", "Ford Ka \"Baratinha\" 1.0 (1998)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 Baratinha", CarBodyStyle.KA_BARATINHA,
            "Entre-eixos curto e aderência de kart para apontar no ápice das curvas mais fechadas.",
            hex("#0284C7"), hex("#0F172A"), hex("#FACC15"), gearCount = 5, stats = CarStats(51, 52, 91, 46)),
        CarSpec("renault-clio-br", "Renault Clio 1.0 (2001)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 16V", CarBodyStyle.CLIO_BR,
            "Compacto equilibrado de 16 válvulas com resposta rápida entre retas e curvas técnicas.",
            hex("#CBD5E1"), hex("#0F172A"), hex("#22D3EE"), gearCount = 5, stats = CarStats(53, 52, 86, 58)),
        CarSpec("peugeot-206-br", "Peugeot 206 1.4 (2002)", CarCategoryId.BRAZUKA, "Brazuka · 1.4 Hatch", CarBodyStyle.PEUGEOT_206,
            "Traseira arisca e ágil de estilo francês que entra de lado nas tangências rápidas.",
            hex("#1D4ED8"), hex("#090D16"), hex("#F8FAFC"), gearCount = 5, stats = CarStats(54, 52, 90, 51)),
        CarSpec("chevy-celta-br", "Chevrolet Celta 1.0 (2001)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 VHC", CarBodyStyle.CELTA_BR,
            "Leve, arisco e equilibrado nos 845 kg com arranque forte para acompanhar qualquer pelotão.",
            hex("#EF4444"), hex("#090D16"), hex("#FACC15"), gearCount = 5, stats = CarStats(52, 54, 81, 45)),
        CarSpec("ford-fiesta-chorao-br", "Ford Fiesta \"Chorão\" 1.0 (1998)", CarCategoryId.BRAZUKA, "Brazuka · 1.0 Rocam", CarBodyStyle.FIESTA_CHORAO,
            "Acerto plantado e aderente com mecânica valente Rocam para manter linha limpa no asfalto.",
            hex("#047857"), hex("#0F172A"), hex("#FDE047"), gearCount = 5, stats = CarStats(52, 49, 84, 61)),
        CarSpec("fiat-147-br", "Fiat 147 1.3 Álcool (1982)", CarCategoryId.BRAZUKA, "Brazuka · 1.3 Álcool", CarBodyStyle.FIAT147,
            "Pioneiro leve a álcool, nervoso de saída e divertido para provocar escorregadas nas curvas.",
            hex("#EA580C"), hex("#FEF3C7"), hex("#1E293B"), gearCount = 4, stats = CarStats(51, 53, 78, 54)),
        CarSpec("chevy-chevette-br", "Chevrolet Chevette 1.4 (1984)", CarCategoryId.BRAZUKA, "Brazuka · 1.4 RWD", CarBodyStyle.CHEVETTE,
            "Rei do drift nacional com tração traseira solta e retomada forte nas saídas de curva.",
            hex("#B91C1C"), hex("#18181B"), hex("#FACC15"), gearCount = 4, stats = CarStats(53, 53, 72, 65)),
        CarSpec("vw-brasilia-br", "VW Brasília 1.3 (1980)", CarCategoryId.BRAZUKA, "Brazuka · 1.3 Boxer", CarBodyStyle.BRASILIA,
            "Clássica de traseira leve que adora deslizar de lado e aguenta toque na disputa por posição.",
            hex("#EAB308"), hex("#1E293B"), hex("#F8FAFC"), gearCount = 4, stats = CarStats(52, 51, 67, 78)),
        CarSpec("ford-corcel-br", "Ford Corcel II 1.4 (1981)", CarCategoryId.BRAZUKA, "Brazuka · 1.4 Cupê", CarBodyStyle.CORCEL,
            "Cupê aderente e firme no chão com ótima velocidade final e blindagem reforçada.",
            hex("#1E3A8A"), hex("#E2E8F0"), hex("#F59E0B"), gearCount = 4, stats = CarStats(54, 49, 74, 80)),
        CarSpec("vw-variant-br", "VW Variant 1.3 (1980)", CarCategoryId.BRAZUKA, "Brazuka · 1.3 Perua", CarBodyStyle.VARIANT,
            "Perua boxer resistente com traseira solta nas tangências e carroceria sólida nos empurrões.",
            hex("#15803D"), hex("#FEF3C7"), hex("#F59E0B"), gearCount = 4, stats = CarStats(51, 50, 65, 88)),
        CarSpec("fiat-elba-br", "Fiat Elba 1.3 (1987)", CarCategoryId.BRAZUKA, "Brazuka · 1.3 Perua", CarBodyStyle.ELBA,
            "Perua equilibrada e resistente, firme na pista e consistente nas retas longas.",
            hex("#475569"), hex("#0F172A"), hex("#EF4444"), gearCount = 5, stats = CarStats(53, 50, 69, 84)),
        CarSpec("fiat-premio-br", "Fiat Prêmio 1.3 (1988)", CarCategoryId.BRAZUKA, "Brazuka · 1.3 Sedã", CarBodyStyle.PREMIO_BR,
            "Sedã equilibrado com boa distribuição de peso para acelerar forte sem perder controle.",
            hex("#7C2D12"), hex("#1E293B"), hex("#FACC15"), gearCount = 5, stats = CarStats(53, 49, 74, 73)),
        CarSpec("vw-voyage-quadrado-br", "VW Voyage \"Quadrado\" 1.5 (1984)", CarCategoryId.BRAZUKA, "Brazuka · 1.5 AP", CarBodyStyle.VOYAGE,
            "Sedã quadrado equilibrado com motor AP de alta final e excelente estabilidade nas avenidas.",
            hex("#0284C7"), hex("#0F172A"), hex("#FACC15"), gearCount = 5, stats = CarStats(55, 50, 75, 68)),
        CarSpec("chevy-prisma-br", "Chevrolet Prisma 1.4 (2005)", CarCategoryId.BRAZUKA, "Brazuka · 1.4 EconoFlex", CarBodyStyle.SEDAN_BR,
            "Sedã aderente e esperto de retomada com motor 1.4 Econo.Flex ágil nas ultrapassagens.",
            hex("#334155"), hex("#090D16"), hex("#38BDF8"), gearCount = 5, stats = CarStats(54, 54, 80, 61)),
        CarSpec("fiat-punto-br", "Fiat Punto 1.4 (2005)", CarCategoryId.BRAZUKA, "Brazuka · 1.4 Italiano", CarBodyStyle.PUNTO_BR,
            "Hatch super aderente de bitola larga que devora curvas rápidas grudado no asfalto.",
            hex("#E11D48"), hex("#090D16"), hex("#FACC15"), gearCount = 5, stats = CarStats(54, 51, 87, 68)),
        CarSpec("vw-saveiro-paredao-br", "VW Saveiro Paredão 1.8 (2002)", CarCategoryId.BRAZUKA, "Brazuka · Paredão Som", CarBodyStyle.SAVEIRO_PAREDAO,
            "Picape 1.8 AP pesada na caçamba com Paredão de Som, ótima saída de traseira e blindagem alta.",
            hex("#F8FAFC"), hex("#090D16"), hex("#22D3EE"), gearCount = 5, stats = CarStats(55, 53, 71, 84)),
        CarSpec("vw-fusca-br", "VW Fusca 1300 (1980)", CarCategoryId.BRAZUKA, "Brazuka · 1.3 Boxer Lenda", CarBodyStyle.BEETLE,
            "Maior ícone automotivo do país e o mais afiado dos Brazukas nas curvas, retomadas e disputas de rua.",
            hex("#0EA5E9"), hex("#F8FAFC"), hex("#FACC15"), gearCount = 4, engineTorqueMult = 1.34f, stats = CarStats(55, 52, 88, 78))
    )

    val POLICE_RANGER_SPEC = CarSpec(
        "police-ranger-br", "Ford Ranger Polícia", CarCategoryId.BRAZUKA, "Interceptor Policial",
        CarBodyStyle.RANGER_POLICE,
        "Viatura Ford Ranger equipada com giroflex e power-ups táticos.",
        hex("#0F172A"), hex("#F8FAFC"), hex("#EF4444"), gearCount = 5, stats = CarStats(52, 52, 78, 18)
    )

    val TRAFFIC_CAR_SPECS: List<CarSpec> = listOf(
        CarSpec("traffic-uno", "Tráfego Urbano", CarCategoryId.BRAZUKA, "Civil", CarBodyStyle.UNO, "",
            hex("#94A3B8"), hex("#1E293B"), hex("#CBD5E1"), gearCount = 5, stats = CarStats(40, 35, 70, 60)),
        CarSpec("traffic-sedan", "Tráfego Urbano", CarCategoryId.BRAZUKA, "Civil", CarBodyStyle.VOYAGE, "",
            hex("#334155"), hex("#0F172A"), hex("#94A3B8"), gearCount = 5, stats = CarStats(40, 35, 70, 60)),
        CarSpec("traffic-hatch", "Tráfego Urbano", CarCategoryId.BRAZUKA, "Civil", CarBodyStyle.CORSA_WIND, "",
            hex("#E2E8F0"), hex("#1E293B"), hex("#64748B"), gearCount = 5, stats = CarStats(40, 35, 70, 60)),
        CarSpec("traffic-kombi", "Tráfego Urbano", CarCategoryId.BRAZUKA, "Civil", CarBodyStyle.KOMBI, "",
            hex("#D97706"), hex("#FEF3C7"), hex("#475569"), gearCount = 4, stats = CarStats(38, 32, 64, 72))
    )

    private fun cp(x: Float, y: Float, z: Float) = TrackControlPoint(x, y, z)
    private fun zone(s: Float, e: Float) = TrackZoneRange(s, e)

    val TRACKS_CATALOG: List<TrackSpec> = listOf(
        TrackSpec(
            id = "costa-do-sol", name = "Monte Carlo Costa", location = "Monte Carlo · Mônaco",
            theme = TrackTheme.COASTAL, defaultWeather = WeatherType.CLEAR,
            description = "Circuito urbano inspirado em Mônaco: subida até o Cassino, grampos técnicos à beira-mar, túnel costeiro e chicane do porto.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 1.0f, windX = 5.4f, windZ = -3.8f,
            skyTopHex = hex("#1D4ED8"), skyHorizonHex = hex("#FB923C"), fogHex = hex("#FDBA74"),
            groundHex = hex("#D99B52"), roadHex = hex("#2A2F3D"), curbPrimaryHex = hex("#EF4444"),
            curbSecondaryHex = hex("#F8FAFC"), accentLightHex = hex("#FDE047"),
            tunnelZones = listOf(zone(0.54f, 0.65f)),
            controlPoints = listOf(
                cp(0f, 0f, 0f), cp(0f, 0f, 217f), cp(91f, 7.4f, 366f), cp(245f, 15.5f, 419f),
                cp(389f, 17.1f, 327f), cp(361f, 12.3f, 197f), cp(222f, 9.0f, 178f), cp(188f, 4.9f, 43f),
                cp(366f, 3.3f, 19f), cp(467f, 3.3f, -130f), cp(366f, 2.5f, -284f), cp(236f, 1.6f, -231f),
                cp(163f, 1.6f, -350f), cp(29f, 0.9f, -279f), cp(3f, 0f, -140f)
            )
        ),
        TrackSpec(
            id = "interlagos", name = "Autódromo de Interlagos", location = "São Paulo · Brasil",
            theme = TrackTheme.INTERLAGOS, defaultWeather = WeatherType.RAIN,
            description = "O lendário traçado brasileiro: mergulhe no S do Senna, acelere na Curva do Sol e Reta Oposta e suba forte pela Junção.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 1.03f, windX = 2.0f, windZ = -2.4f,
            skyTopHex = hex("#0284C7"), skyHorizonHex = hex("#FDE68A"), fogHex = hex("#BAE6FD"),
            groundHex = hex("#3F8F45"), roadHex = hex("#262B36"), curbPrimaryHex = hex("#16A34A"),
            curbSecondaryHex = hex("#FACC15"), accentLightHex = hex("#4ADE80"),
            controlPoints = listOf(
                cp(0f, 8.1f, 0f), cp(0f, 9.0f, 217f), cp(-53f, 4.9f, 332f), cp(-19f, 1.6f, 437f),
                cp(-140f, 0.9f, 533f), cp(-307f, 1.6f, 494f), cp(-403f, 2.5f, 350f), cp(-403f, 3.3f, 105f),
                cp(-394f, 4.1f, -140f), cp(-298f, 1.6f, -293f), cp(-222f, 1.6f, -211f), cp(-206f, 3.3f, -82f),
                cp(-264f, 4.1f, 73f), cp(-215f, 4.9f, 178f), cp(-130f, 4.1f, 115f), cp(-105f, 3.3f, -19f),
                cp(-130f, 1.6f, -149f), cp(-101f, 1.6f, -264f), cp(-9f, 4.1f, -254f), cp(0f, 6.5f, -119f)
            )
        ),
        TrackSpec(
            id = "canion-dourado", name = "Laguna Seca Canyon", location = "Califórnia · Estados Unidos",
            theme = TrackTheme.CANYON, defaultWeather = WeatherType.SANDSTORM,
            description = "Inspirado em Laguna Seca: grampo Andretti na abertura, subida íngreme até 28m e o famoso mergulho em S do Saca-Rolhas.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 0.97f, windX = -5.8f, windZ = -4.6f,
            skyTopHex = hex("#7C2D12"), skyHorizonHex = hex("#F59E0B"), fogHex = hex("#F59E0B"),
            groundHex = hex("#B45309"), roadHex = hex("#33292A"), curbPrimaryHex = hex("#F59E0B"),
            curbSecondaryHex = hex("#1E293B"), accentLightHex = hex("#FDBA74"),
            controlPoints = listOf(
                cp(0f, 1.6f, 0f), cp(0f, 2.5f, 236f), cp(-119f, 2.5f, 361f), cp(-254f, 4.1f, 250f),
                cp(-245f, 5.8f, 43f), cp(-130f, 9.0f, -130f), cp(110f, 14.6f, -254f), cp(350f, 22.8f, -236f),
                cp(476f, 20.4f, -82f), cp(375f, 12.3f, 62f), cp(494f, 6.5f, 206f), cp(398f, 4.1f, 366f),
                cp(236f, 2.5f, 350f), cp(206f, 1.6f, 178f), cp(197f, 1.6f, -14f), cp(149f, 1.6f, -174f),
                cp(14f, 1.6f, -158f)
            )
        ),
        TrackSpec(
            id = "metropole-neon", name = "Suzuka & Tóquio Express", location = "Suzuka / Tóquio · Japão",
            theme = TrackTheme.NEON, defaultWeather = WeatherType.STORM,
            description = "Traçado japonês noturno inspirado em Suzuka: sequência serpenteante dos Esses, curva Spoon veloz, 130R e chicane Casio.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 1.0f, windX = 2.5f, windZ = 2.8f,
            skyTopHex = hex("#090D1F"), skyHorizonHex = hex("#4338CA"), fogHex = hex("#312E81"),
            groundHex = hex("#13172B"), roadHex = hex("#1E2436"), curbPrimaryHex = hex("#06B6D4"),
            curbSecondaryHex = hex("#F43F5E"), accentLightHex = hex("#22D3EE"),
            controlPoints = listOf(
                cp(0f, 0f, 0f), cp(0f, 1.6f, 254f), cp(135f, 5.8f, 398f), cp(53f, 8.1f, 533f),
                cp(183f, 9.8f, 668f), cp(105f, 7.4f, 817f), cp(259f, 4.9f, 913f), cp(432f, 3.3f, 831f),
                cp(394f, 1.6f, 634f), cp(538f, 4.1f, 494f), cp(643f, 9.0f, 270f), cp(558f, 10.6f, 34f),
                cp(380f, 7.4f, 14f), cp(279f, 4.9f, -174f), cp(178f, 2.5f, -366f), cp(-9f, 0.9f, -360f),
                cp(34f, 0.9f, -206f), cp(-9f, 0f, -110f)
            )
        ),
        TrackSpec(
            id = "pico-glacial", name = "Red Bull Ring Alpino", location = "Spielberg · Áustria",
            theme = TrackTheme.ALPINE, defaultWeather = WeatherType.SNOW,
            description = "Circuito austríaco de alta montanha com três longas retas em subida até 31m, freadas fortes nos grampos e curvas velozes na neve.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 0.85f, windX = 6.2f, windZ = 4.0f,
            skyTopHex = hex("#1E3A8A"), skyHorizonHex = hex("#CBD5E1"), fogHex = hex("#CBD5E1"),
            groundHex = hex("#E2E8F0"), roadHex = hex("#283244"), curbPrimaryHex = hex("#38BDF8"),
            curbSecondaryHex = hex("#F8FAFC"), accentLightHex = hex("#7DD3FC"),
            controlPoints = listOf(
                cp(0f, 4.9f, 0f), cp(0f, 9.8f, 322f), cp(178f, 17.9f, 414f), cp(457f, 25.3f, 318f),
                cp(543f, 22.8f, 149f), cp(403f, 17.1f, 82f), cp(259f, 11.4f, 135f), cp(178f, 7.4f, -39f),
                cp(302f, 4.9f, -240f), cp(158f, 3.3f, -355f), cp(14f, 4.1f, -215f)
            )
        ),
        TrackSpec(
            id = "floresta-esmeralda", name = "Autódromo de Monza", location = "Monza · Itália",
            theme = TrackTheme.FOREST, defaultWeather = WeatherType.FOG,
            description = "O Templo da Velocidade italiano entre pinheiros centenários: Rettifilo longo, chicanes Prima Variante e Ascari e a parabólica final.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 0.96f, windX = -2.6f, windZ = 3.1f,
            skyTopHex = hex("#0F766E"), skyHorizonHex = hex("#FDE047"), fogHex = hex("#99F6E4"),
            groundHex = hex("#2D5A36"), roadHex = hex("#272C33"), curbPrimaryHex = hex("#F97316"),
            curbSecondaryHex = hex("#F8FAFC"), accentLightHex = hex("#34D399"),
            controlPoints = listOf(
                cp(0f, 1.6f, -119f), cp(0f, 2.5f, 270f), cp(-53f, 3.3f, 409f), cp(62f, 4.1f, 510f),
                cp(245f, 7.4f, 529f), cp(380f, 9.0f, 398f), cp(322f, 6.5f, 240f), cp(446f, 4.9f, 144f),
                cp(524f, 7.4f, 5f), cp(457f, 9.8f, -158f), cp(341f, 7.4f, -245f), cp(254f, 4.9f, -167f),
                cp(158f, 3.3f, -264f), cp(78f, 2.5f, -419f), cp(-62f, 1.6f, -355f), cp(-11f, 1.6f, -226f)
            )
        ),
        TrackSpec(
            id = "viaduto-tunel", name = "Spa-Francorchamps Viaduto", location = "Stavelot · Bélgica",
            theme = TrackTheme.VIADUCT, defaultWeather = WeatherType.RAIN,
            description = "Inspirado nas Ardenas belgas: grampo La Source, escalada em viaduto pela Eau Rouge, vale Pouhon e túnel veloz de Blanchimont.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 1.0f, windX = 3.4f, windZ = -2.2f,
            skyTopHex = hex("#0F172A"), skyHorizonHex = hex("#F97316"), fogHex = hex("#475569"),
            groundHex = hex("#1E293B"), roadHex = hex("#252B3B"), curbPrimaryHex = hex("#06B6D4"),
            curbSecondaryHex = hex("#FACC15"), accentLightHex = hex("#38BDF8"),
            viaductZones = listOf(zone(0.14f, 0.36f)),
            tunnelZones = listOf(zone(0.72f, 0.87f)),
            controlPoints = listOf(
                cp(0f, 3.3f, 0f), cp(0f, 3.3f, 178f), cp(-130f, 2.5f, 245f), cp(-215f, 1.6f, 110f),
                cp(-144f, 3.3f, -62f), cp(-43f, 12.3f, -226f), cp(82f, 20.4f, -360f), cp(284f, 20.4f, -437f),
                cp(446f, 16.3f, -350f), cp(499f, 12.3f, -206f), cp(366f, 7.4f, -82f), cp(485f, 5.8f, 82f),
                cp(437f, 4.1f, 254f), cp(254f, 3.3f, 332f), cp(149f, 3.3f, 206f), cp(144f, 3.3f, 43f),
                cp(115f, 3.3f, -130f), cp(9f, 3.3f, -130f)
            )
        ),
        TrackSpec(
            id = "neo-seul-cyberpunk", name = "Neo-Seul Megacidade 8", location = "Neo-Seul · Coreia do Sul",
            theme = TrackTheme.CYBERPUNK, defaultWeather = WeatherType.NIGHT,
            description = "Circuito em 8 numa metrópole cyberpunk: lojas e prédios iluminados, túnel sob viaduto e looping 360° estilo Globo da Morte com turbina na entrada.",
            roadWidth = 20f, defaultLaps = 3, gripFactor = 1.0f, windX = 2.2f, windZ = -2.6f,
            skyTopHex = hex("#050314"), skyHorizonHex = hex("#4C1D95"), fogHex = hex("#1E1038"),
            groundHex = hex("#0B0F1A"), roadHex = hex("#171C2B"), curbPrimaryHex = hex("#06B6D4"),
            curbSecondaryHex = hex("#EC4899"), accentLightHex = hex("#22D3EE"),
            tunnelZones = listOf(zone(0.052f, 0.148f)),
            viaductZones = listOf(zone(0.405f, 0.625f)),
            loopZones = listOf(TrackLoopZone(0.695f, 0.785f, 45f, 14)),
            controlPoints = listOf(
                cp(0f, 0f, -80f), cp(0f, 0f, 90f), cp(0f, 0f, 260f), cp(0f, 0f, 440f),
                cp(95f, 0.6f, 615f), cp(295f, 1.8f, 675f), cp(475f, 4.2f, 565f), cp(485f, 7.4f, 375f),
                cp(335f, 11.4f, 268f), cp(155f, 14.0f, 260f), cp(0f, 14.4f, 260f), cp(-165f, 14.0f, 260f),
                cp(-355f, 10.8f, 280f), cp(-450f, 2.2f, 185f), cp(-450f, 1.5f, 72f), cp(-488f, 1.5f, 50f),
                cp(-488f, 1.5f, -85f), cp(-405f, 1.0f, -230f), cp(-210f, 0.3f, -345f), cp(-20f, 0f, -335f),
                cp(0f, 0f, -215f)
            )
        ),

        // 5 Pistas Brasileiras Ponto-a-Ponto (Racha de Rua)
        TrackSpec(
            id = "rio-atlantica", name = "Av. Atlântica & Niemeyer", location = "Rio de Janeiro · RJ",
            theme = TrackTheme.RIO_COAST, defaultWeather = WeatherType.CLEAR, isPointToPoint = true,
            description = "Ponto a ponto à beira-mar no Rio: Copacabana, Cristo Redentor, Pão de Açúcar, viaduto costeiro e Av. Niemeyer até São Conrado.",
            roadWidth = 22f, defaultLaps = 1, gripFactor = 1.0f, windX = 4.2f, windZ = -2.4f,
            skyTopHex = hex("#0284C7"), skyHorizonHex = hex("#FDE68A"), fogHex = hex("#BAE6FD"),
            groundHex = hex("#C2B280"), roadHex = hex("#252A36"), curbPrimaryHex = hex("#FACC15"),
            curbSecondaryHex = hex("#16A34A"), accentLightHex = hex("#38BDF8"),
            viaductZones = listOf(zone(0.24f, 0.38f)),
            tunnelZones = listOf(zone(0.45f, 0.56f)),
            controlPoints = listOf(
                cp(0f, 1.2f, -290f), cp(0f, 1.2f, 319f), cp(17f, 1.4f, 899f), cp(84f, 1.8f, 1421f),
                cp(268f, 4.1f, 1914f), cp(551f, 13.0f, 2262f), cp(943f, 17.1f, 2349f), cp(1334f, 11.8f, 2117f),
                cp(1624f, 7.7f, 1711f), cp(2001f, 10.0f, 1334f), cp(2494f, 17.7f, 1247f), cp(2958f, 26.0f, 1537f),
                cp(3248f, 28.3f, 2001f), cp(3596f, 21.2f, 2436f), cp(4089f, 12.4f, 2596f), cp(4611f, 5.3f, 2378f),
                cp(5104f, 2.4f, 2146f), cp(5626f, 1.8f, 2117f)
            )
        ),
        TrackSpec(
            id = "sp-paulista-minhocao", name = "Av. Paulista & Minhocão", location = "São Paulo · SP",
            theme = TrackTheme.PAULISTA, defaultWeather = WeatherType.RAIN, isPointToPoint = true,
            description = "Largada na Av. Paulista pelo vão do MASP, descida pela Consolação, longo viaduto do Minhocão e túnel rumo à Marginal.",
            roadWidth = 22f, defaultLaps = 1, gripFactor = 1.01f, windX = -2.0f, windZ = 2.5f,
            skyTopHex = hex("#0F172A"), skyHorizonHex = hex("#F97316"), fogHex = hex("#475569"),
            groundHex = hex("#1E293B"), roadHex = hex("#232834"), curbPrimaryHex = hex("#F59E0B"),
            curbSecondaryHex = hex("#F8FAFC"), accentLightHex = hex("#FACC15"),
            viaductZones = listOf(zone(0.34f, 0.66f)),
            tunnelZones = listOf(zone(0.73f, 0.82f)),
            controlPoints = listOf(
                cp(0f, 4.7f, -290f), cp(0f, 4.7f, 348f), cp(26f, 4.7f, 928f), cp(-35f, 3.5f, 1508f),
                cp(-232f, 2.4f, 2001f), cp(-551f, 7.7f, 2349f), cp(-841f, 15.9f, 2697f), cp(-928f, 17.7f, 3248f),
                cp(-754f, 17.7f, 3828f), cp(-406f, 17.1f, 4321f), cp(87f, 14.2f, 4640f), cp(609f, 6.5f, 4727f),
                cp(1131f, 1.8f, 4524f), cp(1624f, 1.8f, 4176f), cp(2088f, 2.4f, 3973f), cp(2581f, 2.4f, 3944f)
            )
        ),
        TrackSpec(
            id = "sc-serra-rastro", name = "Serra do Rio do Rastro", location = "Bom Jardim da Serra · SC",
            theme = TrackTheme.SERRA_RASTRO, defaultWeather = WeatherType.CLEAR, isPointToPoint = true,
            description = "Escalada épica na serra catarinense entre paredões de pedra, animais rurais cruzando a via, mirantes e dois viadutos sobre o vale.",
            roadWidth = 20f, defaultLaps = 1, gripFactor = 0.96f, windX = 5.5f, windZ = 3.4f,
            skyTopHex = hex("#1E3A8A"), skyHorizonHex = hex("#CBD5E1"), fogHex = hex("#94A3B8"),
            groundHex = hex("#365314"), roadHex = hex("#252B36"), curbPrimaryHex = hex("#EF4444"),
            curbSecondaryHex = hex("#FACC15"), accentLightHex = hex("#FDE047"),
            viaductZones = listOf(zone(0.36f, 0.49f), zone(0.68f, 0.80f)),
            controlPoints = listOf(
                cp(0f, 4.7f, -290f), cp(0f, 5.9f, 319f), cp(116f, 10.0f, 783f), cp(377f, 15.3f, 1102f),
                cp(638f, 20.7f, 899f), cp(754f, 25.4f, 493f), cp(1044f, 29.5f, 319f), cp(1392f, 34.2f, 551f),
                cp(1566f, 39.5f, 986f), cp(1392f, 44.3f, 1421f), cp(1624f, 49.0f, 1798f), cp(2059f, 53.1f, 1827f),
                cp(2378f, 56.6f, 1479f), cp(2726f, 60.2f, 1392f), cp(3161f, 63.7f, 1653f), cp(3596f, 66.7f, 1972f),
                cp(4089f, 67.9f, 2146f)
            )
        ),
        TrackSpec(
            id = "rn-ponte-navarro", name = "Via Costeira & Ponte Navarro", location = "Natal · RN",
            theme = TrackTheme.NATAL_BRIDGE, defaultWeather = WeatherType.CLEAR, isPointToPoint = true,
            description = "Racha à beira das dunas douradas e coqueiros da Via Costeira até cruzar a imponente ponte estaiada Newton Navarro.",
            roadWidth = 22f, defaultLaps = 1, gripFactor = 1.0f, windX = 6.4f, windZ = -2.0f,
            skyTopHex = hex("#0369A1"), skyHorizonHex = hex("#FDE047"), fogHex = hex("#E0F2FE"),
            groundHex = hex("#D4A359"), roadHex = hex("#282E3B"), curbPrimaryHex = hex("#06B6D4"),
            curbSecondaryHex = hex("#F8FAFC"), accentLightHex = hex("#22D3EE"),
            viaductZones = listOf(zone(0.48f, 0.78f)),
            controlPoints = listOf(
                cp(0f, 1.8f, -290f), cp(0f, 1.8f, 377f), cp(-58f, 2.4f, 957f), cp(-232f, 4.1f, 1479f),
                cp(-493f, 4.7f, 1972f), cp(-609f, 3.5f, 2523f), cp(-435f, 5.3f, 3074f), cp(-116f, 12.4f, 3509f),
                cp(319f, 23.0f, 3857f), cp(841f, 28.3f, 4031f), cp(1392f, 27.1f, 4060f), cp(1914f, 17.7f, 3973f),
                cp(2436f, 5.9f, 3828f), cp(2958f, 3.0f, 3712f), cp(3480f, 2.4f, 3770f)
            )
        ),
        TrackSpec(
            id = "df-eixao-jk", name = "Eixão Monumental & Ponte JK", location = "Brasília · DF",
            theme = TrackTheme.BRASILIA_EIXAO, defaultWeather = WeatherType.CLEAR, isPointToPoint = true,
            description = "Aceleração pura nas faixas largas do Eixão, túnel sob a Esplanada, Lago Paranoá e travessia pelos três arcos brancos da Ponte JK.",
            roadWidth = 24f, defaultLaps = 1, gripFactor = 1.02f, windX = 3.0f, windZ = 2.2f,
            skyTopHex = hex("#1D4ED8"), skyHorizonHex = hex("#FB923C"), fogHex = hex("#FED7AA"),
            groundHex = hex("#9A6B3F"), roadHex = hex("#242936"), curbPrimaryHex = hex("#16A34A"),
            curbSecondaryHex = hex("#FACC15"), accentLightHex = hex("#FACC15"),
            tunnelZones = listOf(zone(0.34f, 0.44f)),
            viaductZones = listOf(zone(0.62f, 0.85f)),
            controlPoints = listOf(
                cp(0f, 2.4f, -290f), cp(0f, 2.4f, 406f), cp(0f, 2.4f, 1044f), cp(35f, 1.8f, 1653f),
                cp(203f, 0.9f, 2204f), cp(551f, 0.9f, 2668f), cp(1015f, 3.0f, 2842f), cp(1479f, 4.1f, 2697f),
                cp(1856f, 5.3f, 2349f), cp(2291f, 10.6f, 2146f), cp(2813f, 16.5f, 2117f), cp(3364f, 17.1f, 2146f),
                cp(3886f, 11.8f, 2233f), cp(4408f, 4.1f, 2407f), cp(4930f, 3.0f, 2639f)
            )
        )
    )

    val STANDARD_TRACKS_CATALOG: List<TrackSpec> = TRACKS_CATALOG.filter { !it.isPointToPoint }
    val STREET_TRACKS_CATALOG: List<TrackSpec> = TRACKS_CATALOG.filter { it.isPointToPoint }

    val POWERUP_META: Map<PowerUpType, PowerUpMeta> = mapOf(
        PowerUpType.NITRO to PowerUpMeta(PowerUpType.NITRO, "Nitro", "Turbo Máximo", hex("#06B6D4"), hex("#67E8F9"), false),
        PowerUpType.SHUNT to PowerUpMeta(PowerUpType.SHUNT, "Míssil Shunt", "Míssil Perseguidor", hex("#EF4444"), hex("#FCA5A5"), true),
        PowerUpType.BARGE to PowerUpMeta(PowerUpType.BARGE, "Barge EMP", "Pulso ao Redor", hex("#A855F7"), hex("#D8B4FE"), false),
        PowerUpType.SHIELD to PowerUpMeta(PowerUpType.SHIELD, "Escudo", "Defesa Hexagonal", hex("#10B981"), hex("#6EE7B7"), false),
        PowerUpType.BOLT to PowerUpMeta(PowerUpType.BOLT, "Bolt Plasma", "3 Tiros Retos (Só Frente)", hex("#F59E0B"), hex("#FDE047"), false),
        PowerUpType.MINE to PowerUpMeta(PowerUpType.MINE, "Mina", "Armadilha Pista", hex("#FB923C"), hex("#FED7AA"), true),
        PowerUpType.REPAIR to PowerUpMeta(PowerUpType.REPAIR, "Reparo", "+55 Blindagem", hex("#22C55E"), hex("#86EFAC"), false),
        PowerUpType.SNOWBALL to PowerUpMeta(PowerUpType.SNOWBALL, "Bolas de Neve", "3–5 Esferas no 1º (15s)", hex("#38BDF8"), hex("#E0F2FE"), false)
    )

    val AI_RACER_PROFILES: List<RacerCountryProfile> = listOf(
        RacerCountryProfile("Marco Bellini", CountryCode.IT, "Itália"),
        RacerCountryProfile("Kenji Sato", CountryCode.JP, "Japão"),
        RacerCountryProfile("Lukas Weber", CountryCode.DE, "Alemanha"),
        RacerCountryProfile("Oliver Sterling", CountryCode.GB, "Reino Unido"),
        RacerCountryProfile("Antoine Moreau", CountryCode.FR, "França"),
        RacerCountryProfile("Mateo Navarro", CountryCode.ES, "Espanha"),
        RacerCountryProfile("Ryan Miller", CountryCode.US, "Estados Unidos"),
        RacerCountryProfile("Santiago Pereyra", CountryCode.AR, "Argentina"),
        RacerCountryProfile("Erik Lindqvist", CountryCode.SE, "Suécia"),
        RacerCountryProfile("Mikael Korhonen", CountryCode.FI, "Finlândia"),
        RacerCountryProfile("Diogo Almeida", CountryCode.PT, "Portugal")
    )

    val BRAZILIAN_STREET_RACER_PROFILES: List<RacerCountryProfile> = listOf(
        RacerCountryProfile("Cabeção", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Zé da Manga", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Orelha Seca", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Caixa d'Água", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Banguelo", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Prosa Ruim", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Pé de Cana", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Tião", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Chupeta", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Zé Ruela", CountryCode.BR, "Brasil"),
        RacerCountryProfile("Canelinha", CountryCode.BR, "Brasil")
    )

    fun getRacerProfilesForMode(isStreetMode: Boolean): List<RacerCountryProfile> =
        if (isStreetMode) BRAZILIAN_STREET_RACER_PROFILES else AI_RACER_PROFILES

    fun getCountryCodeForRacer(name: String, isPlayer: Boolean = false): CountryCode {
        if (isPlayer) return CountryCode.BR
        BRAZILIAN_STREET_RACER_PROFILES.firstOrNull { it.name == name }?.let { return it.countryCode }
        AI_RACER_PROFILES.firstOrNull { it.name == name }?.let { return it.countryCode }
        return CountryCode.IT
    }

    private data class LiveryTriplet(val p: Int, val s: Int, val a: Int)

    private val RIVAL_LIVERIES = listOf(
        LiveryTriplet(hex("#E11D48"), hex("#0F172A"), hex("#38BDF8")),
        LiveryTriplet(hex("#0284C7"), hex("#F8FAFC"), hex("#FACC15")),
        LiveryTriplet(hex("#16A34A"), hex("#111827"), hex("#A3E635")),
        LiveryTriplet(hex("#9333EA"), hex("#090D16"), hex("#F472B6")),
        LiveryTriplet(hex("#EA580C"), hex("#1E293B"), hex("#22D3EE")),
        LiveryTriplet(hex("#FACC15"), hex("#18181B"), hex("#EF4444")),
        LiveryTriplet(hex("#0D9488"), hex("#F1F5F9"), hex("#FB923C")),
        LiveryTriplet(hex("#4F46E5"), hex("#0F172A"), hex("#2DD4BF")),
        LiveryTriplet(hex("#DB2777"), hex("#1E1B4B"), hex("#FDE047")),
        LiveryTriplet(hex("#65A30D"), hex("#0F172A"), hex("#38BDF8")),
        LiveryTriplet(hex("#F8FAFC"), hex("#1E293B"), hex("#EF4444"))
    )

    private fun pal(id: String, name: String, p: String, s: String, a: String) =
        CarColorPalette(id, name, hex(p), hex(s), hex(a))

    val CAR_COLOR_PALETTES_BY_ID: Map<String, List<CarColorPalette>> = mapOf(
        "vortex-hatch" to listOf(
            pal("vermelho-tornado", "Vermelho Tornado GTI", "#DC2626", "#0F172A", "#F8FAFC"),
            pal("next-level-18", "Next Level Branco", "#F1F5F9", "#111827", "#EF4444"),
            pal("liberty-walk", "Liberty Walk Widebody", "#64748B", "#111827", "#EF4444"),
            pal("dark-shine", "Dark Shine Amarelo", "#374151", "#EAB308", "#FACC15")
        ),
        "gol-99-tunado" to listOf(
            pal("prata-widebody", "Prata Dyno Widebody", "#CBD5E1", "#141820", "#FACC15"),
            pal("prata-magenta", "Prata Capô Preto & Pink", "#CBD5E1", "#EC4899", "#141820"),
            pal("preto-track", "Preto Ninja Track", "#181C24", "#F59E0B", "#EF4444"),
            pal("vermelho-vhc", "Vermelho Street Tuner", "#DC2626", "#141820", "#F8FAFC")
        ),
        "gol-gl-turbo" to listOf(
            pal("verde-limao-tunado", "Verde Limão Capô Preto", "#58CC18", "#141820", "#FACC15"),
            pal("prata-ap-turbo", "Prata AP Turbo", "#94A3B8", "#0F172A", "#EF4444"),
            pal("branco-gts", "Branco Star GTS", "#F1F5F9", "#181B22", "#DC2626"),
            pal("vermelho-gti", "Vermelho GTi Clássico", "#DC2626", "#181B22", "#94A3B8")
        ),
        "vw-gol-quadrado-br" to listOf(
            pal("prata-classico", "Prata Lunar '91", "#94A3B8", "#0F172A", "#EF4444"),
            pal("verde-limao-tunado", "Verde Limão Tunado", "#58CC18", "#141820", "#FACC15"),
            pal("branco-gts", "Branco Star", "#F1F5F9", "#181B22", "#DC2626"),
            pal("vermelho-gti", "Vermelho GTi", "#DC2626", "#181B22", "#94A3B8")
        ),
        "kuroi-low" to listOf(
            pal("azul-royal", "Azul Royal (Teto Branco)", "#2563EB", "#F8FAFC", "#CBD5E1"),
            pal("preto-ss", "Impala SS Preto", "#141820", "#090D16", "#CBD5E1"),
            pal("vinho-imperial", "Vinho Lowrider", "#9F1239", "#9F1239", "#FACC15"),
            pal("roxo-meia-noite", "Roxo Meia-Noite", "#6D28D9", "#6D28D9", "#F472B6"),
            pal("verde-menta", "Verde Menta Low", "#10B981", "#F8FAFC", "#F59E0B"),
            pal("perola-clean", "Pérola Clean", "#E2E8F0", "#E2E8F0", "#F59E0B")
        ),
        "uno-firma" to listOf(
            pal("branco-firma", "Branco Firma c/ Escada", "#F1F5F9", "#181B22", "#DC2626"),
            pal("vermelho-turbo-ie", "Uno Turbo i.e. Vermelho", "#DC2626", "#181B22", "#EF4444"),
            pal("prata-frota", "Prata Frota c/ Escada", "#94A3B8", "#0F172A", "#06B6D4"),
            pal("vermelho-mille", "Vermelho Mille c/ Escada", "#B91C1C", "#18181B", "#FACC15")
        ),
        "fiat-uno-mille-br" to listOf(
            pal("branco-firma", "Branco Firma c/ Escada", "#F1F5F9", "#181B22", "#DC2626"),
            pal("vermelho-turbo-ie", "Uno Turbo i.e. Vermelho", "#DC2626", "#181B22", "#EF4444"),
            pal("vermelho-mille", "Vermelho Mille c/ Escada", "#B91C1C", "#18181B", "#FACC15"),
            pal("prata-frota", "Prata Frota c/ Escada", "#94A3B8", "#0F172A", "#06B6D4")
        ),
        "chevy-astra-20" to listOf(
            pal("gsi-vermelho", "Astra GSi Vermelho", "#DC2626", "#181C24", "#F8FAFC"),
            pal("prata-tribal", "Astra Prata Tribal Azul", "#CBD5E1", "#2563EB", "#38BDF8"),
            pal("amarelo-widebody", "Astra Amarelo Intercooler", "#FACC15", "#111827", "#38BDF8"),
            pal("prata-euro", "Astra Prata Euro Widebody", "#D1D5DB", "#111827", "#94A3B8")
        ),
        "opel-astra-gt" to listOf(
            pal("azul-opc", "Opel Azul OPC", "#0EA5E9", "#0F172A", "#FACC15"),
            pal("prata-euro", "Opel Prata Euro Wide", "#D1D5DB", "#111827", "#38BDF8"),
            pal("amarelo-widebody", "Opel Amarelo Turbo", "#FACC15", "#111827", "#38BDF8"),
            pal("gsi-vermelho", "Opel Vermelho GSi", "#DC2626", "#181C24", "#F8FAFC")
        ),
        "fiat-toro" to listOf(
            pal("vermelho-volcano", "Vermelho Volcano", "#B91C1C", "#181C24", "#CBD5E1"),
            pal("preto-ranch", "Preto Ranch Cromada", "#141820", "#D8E2EC", "#94A3B8"),
            pal("azul-jazz", "Azul Jazz Ultra", "#1E3A8A", "#D8E2EC", "#38BDF8"),
            pal("prata-freedom", "Prata Freedom", "#CBD5E1", "#181C24", "#38BDF8")
        ),
        "crossfox-16" to listOf(
            pal("laranja-atacama", "Laranja Atacama", "#F97316", "#1E293B", "#E2E8F0"),
            pal("amarelo-imola", "Amarelo Ímola", "#EAB308", "#181B22", "#CBD5E1"),
            pal("prata-sargas", "Prata Sargas", "#CBD5E1", "#1E293B", "#F97316"),
            pal("vermelho-tornado", "Vermelho Tornado", "#DC2626", "#181B22", "#E2E8F0"),
            pal("preto-ninja", "Preto Ninja", "#1C2028", "#0F172A", "#CBD5E1")
        ),
        "fusca-1600" to listOf(
            pal("azul-classico", "Azul Clássico", "#0EA5E9", "#F8FAFC", "#FACC15"),
            pal("herbie-53", "Herbie #53 (Filme)", "#F8FAFC", "#DC2626", "#1D4ED8"),
            pal("fusca-policia", "Polícia Civil", "#18181B", "#F8FAFC", "#DC2626"),
            pal("fusca-tunado-xenon", "Tunado Luxo Xenon", "#0E241E", "#CBD5E1", "#38BDF8"),
            pal("bumblebee-bot", "Fusca Bee (Robô)", "#FACC15", "#18181B", "#38BDF8"),
            pal("fusca-rat-rod", "Rat Rod Baja", "#6B4226", "#27272A", "#F59E0B"),
            pal("fusca-taxi", "Táxi da Usina", "#EAB308", "#1D4ED8", "#F8FAFC"),
            pal("cereja-classico", "Cereja Clássico", "#BE123C", "#F8FAFC", "#FACC15")
        ),
        "titan-v8" to listOf(
            pal("vermelho-hemi", "Vermelho Hemi", "#DC2626", "#18181B", "#F59E0B"),
            pal("preto-interceptor", "Preto R/T", "#1E293B", "#090D16", "#F97316"),
            pal("laranja-general", "Laranja V8", "#EA580C", "#18181B", "#FACC15"),
            pal("azul-grabber", "Azul Petty", "#2563EB", "#F8FAFC", "#EF4444"),
            pal("amarelo-muscle", "Amarelo Top Banana", "#FACC15", "#090D16", "#EF4444"),
            pal("roxo-plum", "Plum Crazy", "#6D28D9", "#F8FAFC", "#22D3EE")
        ),
        "camaro-ss-69-rat" to listOf(
            pal("rat-blower", "Rat Pátina Blower", "#6B4226", "#27272A", "#F59E0B"),
            pal("ss-lemans-blue", "SS Azul Le Mans", "#1D4ED8", "#F8FAFC", "#CBD5E1"),
            pal("ss-gold-blower", "SS Ouro Supercharged", "#D97706", "#18181B", "#FACC15"),
            pal("ss-white-hugger", "SS Branco & Laranja", "#F1F5F9", "#EA580C", "#18181B"),
            pal("rs-restomod-grafite", "RS Restomod Grafite", "#374151", "#111827", "#B45309"),
            pal("rs-preto-azul", "RS Preto Faixa Azul", "#111827", "#2563EB", "#CBD5E1")
        ),
        "ranger-x4" to listOf(
            pal("azul-baja", "Azul Velocity", "#0284C7", "#1E293B", "#FACC15"),
            pal("verde-esmeralda", "Verde Baja", "#10B981", "#0F172A", "#FB923C"),
            pal("areia-deserto", "Areia Mojave", "#D97706", "#1C1917", "#38BDF8"),
            pal("vermelho-raptor", "Vermelho Code Orange", "#B91C1C", "#090D16", "#FDE047")
        ),
        "atlas-suv" to listOf(
            pal("preto-obsidian", "Preto Santorini", "#1E293B", "#090D16", "#10B981"),
            pal("ambar-biturbo", "Âmbar SVR", "#F59E0B", "#1E293B", "#38BDF8"),
            pal("branco-polar", "Branco Fuji", "#F1F5F9", "#0F172A", "#F59E0B"),
            pal("azul-cobalto", "Azul Estoril", "#1D4ED8", "#0F172A", "#F43F5E"),
            pal("verde-tatico", "Verde British", "#3F6212", "#14191F", "#FACC15")
        ),
        "valkyrie-wagon" to listOf(
            pal("azul-nogaro", "Azul Nogaro", "#1D4ED8", "#E2E8F0", "#38BDF8"),
            pal("cinza-nardo", "Cinza Nardo", "#64748B", "#0F172A", "#EF4444"),
            pal("verde-british", "Verde Sonoma", "#065F46", "#FDE047", "#F8FAFC"),
            pal("bordo-estate", "Bordô Avant", "#881337", "#0F172A", "#F59E0B")
        ),
        "brutus-4x4" to listOf(
            pal("oliva-trilha", "Verde Sarge", "#65A30D", "#14191F", "#F97316"),
            pal("mostarda-safari", "Amarelo Baja", "#CA8A04", "#1E293B", "#EF4444"),
            pal("azul-expedicao", "Azul Hydro", "#0369A1", "#0F172A", "#A3E635")
        ),
        "veloce-gt" to listOf(
            pal("branco-martini", "Branco Weissach", "#F8FAFC", "#DC2626", "#F59E0B"),
            pal("azul-gulf", "Azul Miami", "#38BDF8", "#F97316", "#0F172A"),
            pal("vermelho-corsa", "Vermelho Guards", "#DC2626", "#090D16", "#FACC15"),
            pal("amarelo-modena", "Amarelo Racing", "#FACC15", "#18181B", "#DC2626"),
            pal("prata-le-mans", "Prata GT", "#CBD5E1", "#1D4ED8", "#EF4444"),
            pal("verde-aston", "Verde Lizard", "#16A34A", "#090D16", "#F8FAFC")
        ),
        "duna-rally" to listOf(
            pal("azul-wrc", "Azul WRC 555", "#1D4ED8", "#0F172A", "#FACC15"),
            pal("ciano-rally", "Ciano Raid", "#06B6D4", "#0F172A", "#FACC15"),
            pal("vermelho-evo", "Vermelho Tarmac", "#DC2626", "#F8FAFC", "#18181B"),
            pal("laranja-dakar", "Laranja Rallycross", "#F97316", "#090D16", "#22D3EE"),
            pal("branco-neve", "Branco Monte Carlo", "#F8FAFC", "#0284C7", "#EF4444")
        ),
        "monza-twin" to listOf(
            pal("vermelho-corsa", "Rosso Corsa", "#DC2626", "#090D16", "#FACC15"),
            pal("amarelo-giallo", "Giallo Modena", "#EAB308", "#090D16", "#DC2626"),
            pal("azul-safira", "Blu Tour de France", "#2563EB", "#F8FAFC", "#FACC15"),
            pal("preto-nero", "Nero Daytona", "#1E293B", "#090D16", "#DC2626"),
            pal("branco-bianco", "Bianco Avus", "#F8FAFC", "#DC2626", "#0F172A"),
            pal("grafite-titanium", "Grigio Titanio", "#475569", "#090D16", "#F59E0B")
        ),
        "sakura-drift" to listOf(
            pal("azul-bayside", "Bayside Blue", "#0284C7", "#090D16", "#F472B6"),
            pal("prata-midnight", "Midnight Purple", "#7C3AED", "#0F172A", "#FACC15"),
            pal("rosa-sakura", "Rosa Tokyo", "#EC4899", "#18181B", "#22D3EE"),
            pal("branco-panda", "Branco V-Spec", "#F8FAFC", "#090D16", "#EF4444"),
            pal("verde-takumi", "Millennium Jade", "#15803D", "#090D16", "#FACC15"),
            pal("amarelo-rx", "Amarelo D1", "#EAB308", "#0F172A", "#EC4899")
        ),
        "trovao-dtm" to listOf(
            pal("prata-motorsport", "Prata Motorsport", "#E2E8F0", "#1D4ED8", "#EF4444"),
            pal("azul-laguna", "Azul Laguna Seca", "#0284C7", "#090D16", "#EF4444"),
            pal("preto-motorsport", "Preto Carbono", "#1E293B", "#FACC15", "#EF4444"),
            pal("vermelho-imola", "Vermelho Imola", "#DC2626", "#F8FAFC", "#0F172A"),
            pal("amarelo-phoenix", "Amarelo Phoenix", "#CA8A04", "#090D16", "#38BDF8")
        ),
        "hyperion-x" to listOf(
            pal("branco-hybrid", "Branco Le Mans", "#F8FAFC", "#E11D48", "#0F172A"),
            pal("preto-stealth", "Preto E-Hybrid", "#1E293B", "#090D16", "#22D3EE"),
            pal("laranja-lm", "Laranja Gulf", "#F97316", "#090D16", "#38BDF8"),
            pal("azul-cobalt", "Azul Cobalto", "#1D4ED8", "#090D16", "#FACC15"),
            pal("verde-lima", "Verde Acid", "#65A30D", "#090D16", "#F8FAFC"),
            pal("carmesim-gt", "Carmesim WEC", "#BE123C", "#18181B", "#38BDF8"),
            pal("dourado-sol", "Dourado Endurance", "#D97706", "#090D16", "#F8FAFC")
        ),
        "mirage-f1" to listOf(
            pal("papaia-gp", "Laranja Papaia", "#F97316", "#0F172A", "#38BDF8"),
            pal("vermelho-marlboro", "Vermelho Clássico", "#DC2626", "#F8FAFC", "#0F172A"),
            pal("prata-west", "Prata Cromado", "#CBD5E1", "#090D16", "#EF4444"),
            pal("azul-senna", "Azul Brasil", "#0284C7", "#FACC15", "#16A34A"),
            pal("violeta-mirage", "Violeta Mirage", "#7C3AED", "#E2E8F0", "#F43F5E"),
            pal("verde-aston-f1", "Verde Britânico", "#065F46", "#090D16", "#A3E635"),
            pal("preto-dourado", "Preto Dourado", "#1E293B", "#090D16", "#FACC15"),
            pal("branco-nippon", "Branco GP", "#F8FAFC", "#DC2626", "#0F172A")
        ),
        "solaris-zero" to listOf(
            pal("ciano-solaris", "Ciano Quântico", "#0EA5E9", "#0B1120", "#F472B6"),
            pal("branco-ion", "Branco Nevera", "#F8FAFC", "#0F172A", "#38BDF8"),
            pal("verde-kroatia", "Verde Elétrico", "#10B981", "#0B1120", "#FDE047"),
            pal("magenta-pulse", "Magenta Pulse", "#DB2777", "#090D16", "#22D3EE"),
            pal("amarelo-volt", "Amarelo Volt", "#EAB308", "#090D16", "#22D3EE"),
            pal("crimson-nova", "Carmesim Nova", "#E11D48", "#090D16", "#FACC15"),
            pal("indigo-zenith", "Índigo Zênite", "#4F46E5", "#0B1120", "#2DD4BF")
        ),
        "valkyrie-gtr" to listOf(
            pal("verde-aston-amr", "Verde Aston AMR", "#065F46", "#090D16", "#A3E635"),
            pal("azul-pista", "Azul Pista", "#2563EB", "#090D16", "#F97316"),
            pal("laranja-gtr", "Laranja AMR", "#EA580C", "#090D16", "#F8FAFC"),
            pal("branco-pro", "Branco Pró", "#F8FAFC", "#18181B", "#10B981"),
            pal("vermelho-track", "Vermelho Track", "#DC2626", "#090D16", "#38BDF8"),
            pal("roxo-phantom", "Roxo Phantom", "#7C3AED", "#090D16", "#FDE047")
        ),
        "spectre-jet" to listOf(
            pal("prata-absolut", "Prata Absolut", "#CBD5E1", "#090D16", "#F97316"),
            pal("carmesim-jet", "Carmesim Record", "#E11D48", "#0F172A", "#38BDF8"),
            pal("azul-mach", "Azul Mach", "#0284C7", "#090D16", "#FACC15"),
            pal("preto-stealth", "Preto Carbono", "#334155", "#090D16", "#22D3EE"),
            pal("dourado-supersonico", "Dourado Turbo", "#D97706", "#090D16", "#38BDF8"),
            pal("branco-orbital", "Branco Ghost", "#F8FAFC", "#1E293B", "#E11D48"),
            pal("verde-laser", "Verde Odin", "#16A34A", "#090D16", "#A3E635"),
            pal("ciano-plasma", "Ciano Plasma", "#06B6D4", "#0F172A", "#F97316")
        ),
        "kombi-turbo" to listOf(
            pal("cereja-tuner", "Cereja & Preto", "#A9101C", "#0B0F17", "#E2E8F0"),
            pal("maquina-misterios", "Máquina de Mistérios", "#06B6D4", "#84CC16", "#F97316"),
            pal("kombosa-stealth", "Kombosa Matte & Cromo", "#1C1E24", "#D8E2EC", "#FACC15"),
            pal("gunmetal-porsche", "Race-Taxi #5 Gunmetal", "#F8FAFC", "#475569", "#F97316"),
            pal("azul-futurista", "Futurista Azul LED", "#F1F5F9", "#1D4ED8", "#38BDF8"),
            pal("martini-wide", "Martini Widebody", "#F8FAFC", "#1D4ED8", "#EF4444"),
            pal("saia-blusa-azul", "Saia e Blusa Azul", "#0284C7", "#F8FAFC", "#F59E0B")
        ),
        "ford-gt" to listOf(
            pal("mark4-red-05", "Ford GT '05 Vermelho", "#DC2626", "#F8FAFC", "#F8FAFC"),
            pal("gulf-heritage", "Ford GT '06 Gulf #01", "#38BDF8", "#F97316", "#0F172A"),
            pal("gt40-mk2-gulf", "GT40 Mk II #1 Gulf '66", "#7DD3FC", "#F8FAFC", "#EF4444"),
            pal("gt40-mk2-amarelo", "GT40 Mk II #8 Amarelo '66", "#FACC15", "#18181B", "#18181B"),
            pal("branco-le-mans", "GT40 Mk II Branco '66", "#F8FAFC", "#18181B", "#18181B"),
            pal("gt40-mk1-crimson", "GT40 Mk I Crimson '66", "#991B1B", "#F8FAFC", "#F8FAFC"),
            pal("gt-2021-heritage-98", "Ford GT 2021 Heritage #98", "#F8FAFC", "#EA580C", "#18181B"),
            pal("gt-2021-midnight", "Ford GT 2021 Midnight", "#0F294A", "#18181B", "#EF4444")
        ),
        "vw-fusca-br" to listOf(
            pal("azul-classico", "Azul Clássico", "#0EA5E9", "#F8FAFC", "#FACC15"),
            pal("herbie-53", "Herbie #53 (Filme)", "#F8FAFC", "#DC2626", "#1D4ED8"),
            pal("fusca-policia", "Polícia Civil", "#18181B", "#F8FAFC", "#DC2626"),
            pal("fusca-tunado-xenon", "Tunado Luxo Xenon", "#0E241E", "#CBD5E1", "#38BDF8"),
            pal("bumblebee-bot", "Fusca Bee (Robô)", "#FACC15", "#18181B", "#38BDF8"),
            pal("fusca-rat-rod", "Rat Rod Baja", "#6B4226", "#27272A", "#F59E0B"),
            pal("fusca-taxi", "Táxi da Usina", "#EAB308", "#1D4ED8", "#F8FAFC"),
            pal("cereja-classico", "Cereja Clássico", "#BE123C", "#F8FAFC", "#FACC15")
        ),
        "vw-saveiro-paredao-br" to listOf(
            pal("branco-paredao", "Branco Cristal", "#F8FAFC", "#1E293B", "#22D3EE"),
            pal("vermelho-grave", "Vermelho Flash", "#DC2626", "#1E293B", "#FACC15"),
            pal("preto-bass", "Preto Ninja", "#18181B", "#0F172A", "#38BDF8"),
            pal("prata-reflex", "Prata Reflex", "#CBD5E1", "#1E293B", "#94A3B8"),
            pal("azul-laguna-sav", "Azul Indigo", "#1D4ED8", "#0F172A", "#93C5FD")
        )
    )

    fun getCarsByCategory(category: CarCategoryId): List<CarSpec> =
        CARS_CATALOG.filter { it.category == category }

    fun findCarById(carId: String): CarSpec =
        CARS_CATALOG.firstOrNull { it.id == carId } ?: CARS_CATALOG.first()

    fun findTrackById(trackId: String): TrackSpec =
        TRACKS_CATALOG.firstOrNull { it.id == trackId } ?: TRACKS_CATALOG.first()

    fun getCarColorPalettes(car: CarSpec): List<CarColorPalette> {
        if (car.bodyStyle == CarBodyStyle.RAT) return emptyList()
        val baseId = car.id.substringBefore("_rival_")
        return CAR_COLOR_PALETTES_BY_ID[baseId] ?: listOf(
            CarColorPalette("original", "Original", car.primaryHex, car.secondaryHex, car.accentHex),
            CarColorPalette("eclipse", "Eclipse", hex("#1E293B"), hex("#F8FAFC"), hex("#F59E0B")),
            CarColorPalette("cobalt", "Azul Cobalto", hex("#1D4ED8"), hex("#0F172A"), hex("#38BDF8")),
            CarColorPalette("crimson", "Carmesim", hex("#B91C1C"), hex("#18181B"), hex("#FACC15"))
        )
    }

    fun applyCarColorPalette(car: CarSpec, paletteId: String?): CarSpec {
        if (car.bodyStyle == CarBodyStyle.RAT || paletteId.isNullOrBlank()) return car
        val match = getCarColorPalettes(car).firstOrNull { it.id == paletteId } ?: return car
        return car.copy(
            paletteId = match.id,
            primaryHex = match.primaryHex,
            secondaryHex = match.secondaryHex,
            accentHex = match.accentHex
        )
    }

    fun buildGridOpponentSpecs(playerCar: CarSpec, count: Int = 11): List<CarSpec> {
        val categoryCars = getCarsByCategory(playerCar.category)
        val others = categoryCars.filter { it.id != playerCar.id }
        val midHighOrder = others.reversed() + playerCar
        val slotCars = List(count) { idx ->
            when {
                idx < 3 -> others.getOrElse((others.size - 1 - idx).coerceAtLeast(0)) { playerCar }
                idx >= 8 -> others.getOrElse((idx - 8) % others.size.coerceAtMost(4).coerceAtLeast(1)) { playerCar }
                else -> midHighOrder.getOrElse(idx % midHighOrder.size.coerceAtLeast(1)) { playerCar }
            }
        }
        return slotCars.mapIndexed { i, base ->
            val livery = RIVAL_LIVERIES[i % RIVAL_LIVERIES.size]
            val factoryPalettes = CAR_COLOR_PALETTES_BY_ID[base.id]
            val useFactoryOnly = base.category == CarCategoryId.BRAZUKA || base.category == CarCategoryId.D
            val factoryPick = if (useFactoryOnly && !factoryPalettes.isNullOrEmpty()) {
                factoryPalettes[(i + 1) % factoryPalettes.size]
            } else null
            val useStockPaint = i < 4 && factoryPick == null
            val pCol = factoryPick?.primaryHex ?: if (useStockPaint) base.primaryHex else livery.p
            val sCol = factoryPick?.secondaryHex ?: if (useStockPaint) base.secondaryHex else livery.s
            val aCol = factoryPick?.accentHex ?: if (useStockPaint) base.accentHex else livery.a
            val statOffset = (i % 3) - 1
            base.copy(
                id = "${base.id}_rival_$i",
                paletteId = factoryPick?.id ?: base.paletteId,
                primaryHex = pCol,
                secondaryHex = sCol,
                accentHex = aCol,
                stats = base.stats.copy(
                    speed = (base.stats.speed + statOffset).coerceIn(1, 100),
                    acceleration = (base.stats.acceleration - statOffset).coerceIn(1, 100)
                )
            )
        }
    }

    fun getBeetleSkin(spec: CarSpec): BeetleSkin {
        if (spec.bodyStyle != CarBodyStyle.BEETLE) return BeetleSkin.CLASSIC
        return when (spec.paletteId) {
            "herbie-53" -> BeetleSkin.HERBIE
            "fusca-policia" -> BeetleSkin.POLICE
            "fusca-tunado-xenon" -> BeetleSkin.TUNED_XENON
            "bumblebee-bot" -> BeetleSkin.BUMBLEBEE
            "fusca-rat-rod" -> BeetleSkin.RAT_ROD
            "fusca-taxi" -> BeetleSkin.TAXI
            "azul-classico" -> BeetleSkin.AZUL
            "cereja-classico" -> BeetleSkin.CLASSIC
            else -> {
                val pRgb = spec.primaryHex and 0x00FFFFFF
                val sRgb = spec.secondaryHex and 0x00FFFFFF
                when {
                    pRgb == 0xF8FAFC && sRgb == 0xDC2626 -> BeetleSkin.HERBIE
                    pRgb == 0x18181B && sRgb == 0xF8FAFC -> BeetleSkin.POLICE
                    pRgb == 0x0E241E -> BeetleSkin.TUNED_XENON
                    pRgb == 0xFACC15 -> BeetleSkin.BUMBLEBEE
                    pRgb == 0x6B4226 -> BeetleSkin.RAT_ROD
                    pRgb == 0xEAB308 -> BeetleSkin.TAXI
                    pRgb == 0x0EA5E9 -> BeetleSkin.AZUL
                    else -> BeetleSkin.CLASSIC
                }
            }
        }
    }

    fun getFordGtSkin(spec: CarSpec): FordGtSkin {
        if (spec.bodyStyle != CarBodyStyle.FORDGT) return FordGtSkin.GT05_MARK4_RED
        return when (spec.paletteId) {
            "mark4-red-05" -> FordGtSkin.GT05_MARK4_RED
            "gulf-heritage" -> FordGtSkin.GT06_GULF_01
            "gt40-mk2-gulf" -> FordGtSkin.MK2_GULF_1
            "gt40-mk2-amarelo" -> FordGtSkin.MK2_YELLOW_8
            "branco-le-mans" -> FordGtSkin.MK2_WHITE_66
            "gt40-mk1-crimson" -> FordGtSkin.MK1_CRIMSON_66
            "gt-2021-heritage-98" -> FordGtSkin.GT21_HERITAGE_98
            "gt-2021-midnight" -> FordGtSkin.GT21_MIDNIGHT_21
            else -> FordGtSkin.GT05_MARK4_RED
        }
    }

    fun getFordGtEra(skin: FordGtSkin): FordGtEra = when (skin) {
        FordGtSkin.GT21_HERITAGE_98, FordGtSkin.GT21_MIDNIGHT_21 -> FordGtEra.GT_2021
        FordGtSkin.MK2_GULF_1, FordGtSkin.MK2_YELLOW_8, FordGtSkin.MK2_WHITE_66, FordGtSkin.MK1_CRIMSON_66 -> FordGtEra.GT40_66
        else -> FordGtEra.GT_05
    }

    fun getCamaro69Skin(spec: CarSpec): Camaro69Skin {
        if (spec.bodyStyle != CarBodyStyle.CAMARORAT) return Camaro69Skin.RAT_BLOWER
        return when (spec.paletteId) {
            "rat-blower" -> Camaro69Skin.RAT_BLOWER
            "ss-lemans-blue" -> Camaro69Skin.SS_LEMANS_BLUE
            "ss-gold-blower" -> Camaro69Skin.SS_GOLD_BLOWER
            "ss-white-hugger" -> Camaro69Skin.SS_WHITE_HUGGER
            "rs-restomod-grafite" -> Camaro69Skin.RS_RESTOMOD_GRAFITE
            "rs-preto-azul" -> Camaro69Skin.RS_BLACK_BLUE
            else -> {
                val pRgb = spec.primaryHex and 0x00FFFFFF
                when (pRgb) {
                    0x6B4226 -> Camaro69Skin.RAT_BLOWER
                    0xD97706 -> Camaro69Skin.SS_GOLD_BLOWER
                    0xF1F5F9 -> Camaro69Skin.SS_WHITE_HUGGER
                    0x374151 -> Camaro69Skin.RS_RESTOMOD_GRAFITE
                    0x111827 -> Camaro69Skin.RS_BLACK_BLUE
                    else -> Camaro69Skin.SS_LEMANS_BLUE
                }
            }
        }
    }

    fun getUnoSkin(spec: CarSpec): UnoSkin {
        if (spec.bodyStyle != CarBodyStyle.UNO) return UnoSkin.FIRMA_ESCADA
        return when (spec.paletteId) {
            "vermelho-turbo-ie" -> UnoSkin.TURBO_IE
            "prata-frota" -> UnoSkin.PRATA_FROTA
            "vermelho-mille" -> UnoSkin.VERMELHO_ESCADA
            "branco-firma" -> UnoSkin.FIRMA_ESCADA
            else -> {
                val pRgb = spec.primaryHex and 0x00FFFFFF
                when {
                    spec.id.startsWith("fiat-uno-mille-br") && pRgb == 0xDC2626 -> UnoSkin.VERMELHO_ESCADA
                    pRgb == 0x94A3B8 -> UnoSkin.PRATA_FROTA
                    pRgb == 0xB91C1C -> UnoSkin.VERMELHO_ESCADA
                    pRgb == 0xDC2626 -> UnoSkin.TURBO_IE
                    else -> UnoSkin.FIRMA_ESCADA
                }
            }
        }
    }

    fun getAstraSkin(spec: CarSpec): AstraSkin {
        if (spec.bodyStyle != CarBodyStyle.ASTRA20 && spec.bodyStyle != CarBodyStyle.ASTRAGT) {
            return AstraSkin.GSI_VERMELHO
        }
        return when (spec.paletteId) {
            "gsi-vermelho" -> AstraSkin.GSI_VERMELHO
            "prata-tribal" -> AstraSkin.PRATA_TRIBAL
            "amarelo-widebody" -> AstraSkin.AMARELO_INTERCOOLER
            "prata-euro" -> AstraSkin.PRATA_EURO
            "azul-opc" -> AstraSkin.AZUL_OPC
            else -> if (spec.bodyStyle == CarBodyStyle.ASTRAGT) {
                AstraSkin.AZUL_OPC
            } else {
                val pRgb = spec.primaryHex and 0x00FFFFFF
                when (pRgb) {
                    0xDC2626 -> AstraSkin.GSI_VERMELHO
                    0xFACC15 -> AstraSkin.AMARELO_INTERCOOLER
                    0xD1D5DB -> AstraSkin.PRATA_EURO
                    else -> AstraSkin.PRATA_TRIBAL
                }
            }
        }
    }

    fun getToroSkin(spec: CarSpec): ToroSkin {
        if (spec.bodyStyle != CarBodyStyle.TORO) return ToroSkin.VERMELHO_VOLCANO
        return when (spec.paletteId) {
            "vermelho-volcano" -> ToroSkin.VERMELHO_VOLCANO
            "preto-ranch" -> ToroSkin.PRETO_RANCH
            "azul-jazz" -> ToroSkin.AZUL_JAZZ
            "prata-freedom" -> ToroSkin.PRATA_FREEDOM
            else -> when (spec.primaryHex and 0x00FFFFFF) {
                0x141820 -> ToroSkin.PRETO_RANCH
                0x1E3A8A -> ToroSkin.AZUL_JAZZ
                0xCBD5E1 -> ToroSkin.PRATA_FREEDOM
                else -> ToroSkin.VERMELHO_VOLCANO
            }
        }
    }

    fun getImpala64Skin(spec: CarSpec): Impala64Skin {
        if (spec.bodyStyle != CarBodyStyle.LOWRIDER) return Impala64Skin.AZUL_WHITE_TOP
        return when (spec.paletteId) {
            "azul-royal" -> Impala64Skin.AZUL_WHITE_TOP
            "preto-ss" -> Impala64Skin.PRETO_SS
            "vinho-imperial" -> Impala64Skin.VINHO_LOWRIDER
            "roxo-meia-noite" -> Impala64Skin.ROXO_LOWRIDER
            "verde-menta" -> Impala64Skin.VERDE_LOWRIDER
            "perola-clean" -> Impala64Skin.PEROLA_LOWRIDER
            else -> when (spec.primaryHex and 0x00FFFFFF) {
                0x141820 -> Impala64Skin.PRETO_SS
                0x9F1239 -> Impala64Skin.VINHO_LOWRIDER
                0x6D28D9, 0x7C3AED -> Impala64Skin.ROXO_LOWRIDER
                0x10B981 -> Impala64Skin.VERDE_LOWRIDER
                0xE2E8F0 -> Impala64Skin.PEROLA_LOWRIDER
                else -> Impala64Skin.AZUL_WHITE_TOP
            }
        }
    }

    fun getKombiSkin(spec: CarSpec): KombiSkin {
        if (spec.bodyStyle != CarBodyStyle.KOMBI) return KombiSkin.CEREJA_TUNER
        return when (spec.paletteId) {
            "cereja-tuner" -> KombiSkin.CEREJA_TUNER
            "maquina-misterios" -> KombiSkin.MAQUINA_MISTERIOS
            "kombosa-stealth" -> KombiSkin.KOMBOSA_MATTE
            "gunmetal-porsche" -> KombiSkin.RACE_TAXI_5
            "azul-futurista" -> KombiSkin.FUTURISTA_AZUL
            "martini-wide" -> KombiSkin.MARTINI_WIDE
            "saia-blusa-azul" -> KombiSkin.SAIA_BLUSA_AZUL
            else -> when (spec.primaryHex and 0x00FFFFFF) {
                0x06B6D4 -> KombiSkin.MAQUINA_MISTERIOS
                0x1C1E24 -> KombiSkin.KOMBOSA_MATTE
                0x64748B -> KombiSkin.RACE_TAXI_5
                0xF1F5F9 -> KombiSkin.FUTURISTA_AZUL
                0xF8FAFC -> KombiSkin.MARTINI_WIDE
                0x0284C7 -> KombiSkin.SAIA_BLUSA_AZUL
                else -> KombiSkin.CEREJA_TUNER
            }
        }
    }

    fun getCrossFoxSkin(spec: CarSpec): CrossFoxSkin {
        if (spec.bodyStyle != CarBodyStyle.CROSSFOX) return CrossFoxSkin.LARANJA_ATACAMA
        return when (spec.paletteId) {
            "laranja-atacama" -> CrossFoxSkin.LARANJA_ATACAMA
            "amarelo-imola" -> CrossFoxSkin.AMARELO_IMOLA
            "prata-sargas" -> CrossFoxSkin.PRATA_SARGAS
            "vermelho-tornado" -> CrossFoxSkin.VERMELHO_TORNADO
            "preto-ninja" -> CrossFoxSkin.PRETO_NINJA
            else -> when (spec.primaryHex and 0x00FFFFFF) {
                0xEAB308 -> CrossFoxSkin.AMARELO_IMOLA
                0xCBD5E1 -> CrossFoxSkin.PRATA_SARGAS
                0xDC2626 -> CrossFoxSkin.VERMELHO_TORNADO
                0x1C2028 -> CrossFoxSkin.PRETO_NINJA
                else -> CrossFoxSkin.LARANJA_ATACAMA
            }
        }
    }

    fun getGolfGtiSkin(spec: CarSpec): GolfGtiSkin {
        if (spec.bodyStyle != CarBodyStyle.POPULAR) return GolfGtiSkin.VERMELHO_TORNADO
        return when (spec.paletteId) {
            "vermelho-tornado" -> GolfGtiSkin.VERMELHO_TORNADO
            "next-level-18" -> GolfGtiSkin.NEXT_LEVEL_18
            "liberty-walk" -> GolfGtiSkin.LIBERTY_WALK
            "dark-shine" -> GolfGtiSkin.DARK_SHINE
            else -> when (spec.primaryHex and 0x00FFFFFF) {
                0xF1F5F9, 0xF8FAFC -> GolfGtiSkin.NEXT_LEVEL_18
                0x64748B, 0x475569 -> GolfGtiSkin.LIBERTY_WALK
                0x374151 -> GolfGtiSkin.DARK_SHINE
                else -> GolfGtiSkin.VERMELHO_TORNADO
            }
        }
    }

    fun getCeltaTunadoSkin(spec: CarSpec): CeltaTunadoSkin {
        if (spec.bodyStyle != CarBodyStyle.GOL99) return CeltaTunadoSkin.PRATA_WIDEBODY
        return when (spec.paletteId) {
            "prata-widebody" -> CeltaTunadoSkin.PRATA_WIDEBODY
            "prata-magenta" -> CeltaTunadoSkin.PRATA_MAGENTA
            "preto-track" -> CeltaTunadoSkin.PRETO_TRACK
            "vermelho-vhc" -> CeltaTunadoSkin.VERMELHO_VHC
            else -> when {
                (spec.secondaryHex and 0x00FFFFFF) == 0xEC4899 -> CeltaTunadoSkin.PRATA_MAGENTA
                (spec.primaryHex and 0x00FFFFFF) == 0x181C24 -> CeltaTunadoSkin.PRETO_TRACK
                (spec.primaryHex and 0x00FFFFFF) == 0xDC2626 -> CeltaTunadoSkin.VERMELHO_VHC
                else -> CeltaTunadoSkin.PRATA_WIDEBODY
            }
        }
    }

    fun getGolQuadradoSkin(spec: CarSpec): GolQuadradoSkin {
        if (spec.bodyStyle != CarBodyStyle.GOLGL && spec.bodyStyle != CarBodyStyle.GOL_QUADRADO_BR) {
            return GolQuadradoSkin.VERDE_LIMAO_TUNADO
        }
        return when (spec.paletteId) {
            "verde-limao-tunado" -> GolQuadradoSkin.VERDE_LIMAO_TUNADO
            "prata-ap-turbo" -> GolQuadradoSkin.PRATA_AP_TURBO
            "branco-gts" -> GolQuadradoSkin.BRANCO_GTS
            "vermelho-gti" -> GolQuadradoSkin.VERMELHO_GTI
            "prata-classico" -> GolQuadradoSkin.STOCK_PRATA_91
            else -> when (spec.primaryHex and 0x00FFFFFF) {
                0x58CC18 -> GolQuadradoSkin.VERDE_LIMAO_TUNADO
                0xF1F5F9 -> GolQuadradoSkin.BRANCO_GTS
                0xDC2626 -> GolQuadradoSkin.VERMELHO_GTI
                else -> if (spec.bodyStyle == CarBodyStyle.GOL_QUADRADO_BR) {
                    GolQuadradoSkin.STOCK_PRATA_91
                } else {
                    GolQuadradoSkin.PRATA_AP_TURBO
                }
            }
        }
    }
}
