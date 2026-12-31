package com.example.model

import androidx.compose.runtime.Immutable

@Immutable
data class CountryInfo(
    val iso: String,
    val nameFr: String,
    val dialCode: String,
    val isFeaturedAfrica: Boolean = false
) {
    val flagEmoji: String
        get() {
            if (iso.length != 2) return "🌍"
            val first = Character.codePointAt(iso.uppercase(), 0) - 0x41 + 0x1F1E6
            val second = Character.codePointAt(iso.uppercase(), 1) - 0x41 + 0x1F1E6
            return String(Character.toChars(first)) + String(Character.toChars(second))
        }

    val wallets: List<WalletMethod>
        get() = WalletDirectory.walletsForCountry(iso)
}

@Immutable
data class WalletMethod(
    val id: String,
    val name: String,
    val shortCode: String,
    val subtitle: String
)

object WalletDirectory {
    // RDC wallets explicitly requested by the user
    private val rdcWallets = listOf(
        WalletMethod("mpesa_cd", "M-Pesa", "MP", "Vodacom RDC"),
        WalletMethod("orange_cd", "Orange Money", "OM", "Orange RDC"),
        WalletMethod("airtel_cd", "Airtel Money", "AM", "Airtel RDC"),
        WalletMethod("afrimoney_cd", "Afrimoney", "AF", "Africell RDC")
    )

    private val ivoryCoastWallets = listOf(
        WalletMethod("orange_ci", "Orange Money", "OM", "Côte d'Ivoire"),
        WalletMethod("mtn_ci", "MTN MoMo", "MT", "Côte d'Ivoire"),
        WalletMethod("moov_ci", "Moov Money", "MV", "Côte d'Ivoire"),
        WalletMethod("wave_ci", "Wave", "WV", "Transfert instantané")
    )

    private val senegalWallets = listOf(
        WalletMethod("wave_sn", "Wave", "WV", "Sénégal"),
        WalletMethod("orange_sn", "Orange Money", "OM", "Sénégal"),
        WalletMethod("free_sn", "Free Money", "FM", "Sénégal"),
        WalletMethod("emoney_sn", "E-Money", "EM", "Expresso")
    )

    private val cameroonWallets = listOf(
        WalletMethod("mtn_cm", "MTN MoMo", "MT", "Cameroun"),
        WalletMethod("orange_cm", "Orange Money", "OM", "Cameroun"),
        WalletMethod("eu_cm", "Express Union", "EU", "Mobile")
    )

    private val kenyaWallets = listOf(
        WalletMethod("mpesa_ke", "M-Pesa", "MP", "Safaricom"),
        WalletMethod("airtel_ke", "Airtel Money", "AM", "Kenya"),
        WalletMethod("tkash_ke", "T-Kash", "TK", "Telkom")
    )

    private val tanzaniaWallets = listOf(
        WalletMethod("mpesa_tz", "M-Pesa", "MP", "Vodacom"),
        WalletMethod("airtel_tz", "Airtel Money", "AM", "Tanzanie"),
        WalletMethod("tigo_tz", "Tigo Pesa", "TP", "Mixx by Yas"),
        WalletMethod("halo_tz", "HaloPesa", "HP", "Halotel")
    )

    private val ugandaRwandaWallets = listOf(
        WalletMethod("mtn_e", "MTN MoMo", "MT", "Mobile Money"),
        WalletMethod("airtel_e", "Airtel Money", "AM", "Mobile Money")
    )

    private val burundiWallets = listOf(
        WalletMethod("lumicash", "Lumicash", "LC", "Lumitel"),
        WalletMethod("ecocash_bi", "EcoCash", "EC", "Econet Leo"),
        WalletMethod("mpesa_bi", "M-Pesa", "MP", "Burundi")
    )

    private val congoBrazzaWallets = listOf(
        WalletMethod("mtn_cg", "MTN MoMo", "MT", "Congo"),
        WalletMethod("airtel_cg", "Airtel Money", "AM", "Congo")
    )

    private val gabonWallets = listOf(
        WalletMethod("airtel_ga", "Airtel Money", "AM", "Gabon"),
        WalletMethod("moov_ga", "Moov Money", "MV", "Gabon")
    )

    private val ghanaWallets = listOf(
        WalletMethod("mtn_gh", "MTN MoMo", "MT", "Ghana"),
        WalletMethod("telecel_gh", "Telecel Cash", "TC", "Ghana"),
        WalletMethod("at_gh", "AT Money", "AT", "AirtelTigo")
    )

    private val nigeriaWallets = listOf(
        WalletMethod("opay_ng", "OPay", "OP", "Nigeria"),
        WalletMethod("palmpay_ng", "PalmPay", "PP", "Nigeria"),
        WalletMethod("momo_ng", "MoMo PSB", "MT", "MTN Nigeria"),
        WalletMethod("bank_ng", "Virement bancaire", "VB", "NIBSS Instant")
    )

    private val westAfricaOrangeMoov = listOf(
        WalletMethod("orange_wa", "Orange Money", "OM", "Mobile Money"),
        WalletMethod("moov_wa", "Moov Money", "MV", "Mobile Money"),
        WalletMethod("wave_wa", "Wave", "WV", "Portefeuille mobile")
    )

    private val northAfricaWallets = listOf(
        WalletMethod("card_na", "Carte bancaire", "CB", "Visa / Mastercard"),
        WalletMethod("cash_na", "Wallet mobile", "WM", "Paiement local"),
        WalletMethod("bank_na", "Virement bancaire", "VB", "Banque locale")
    )

    private val southernAfricaWallets = listOf(
        WalletMethod("mpesa_sa", "M-Pesa / eWallet", "MP", "Portefeuille local"),
        WalletMethod("mtn_sa", "MTN MoMo", "MT", "Mobile Money"),
        WalletMethod("card_sa", "Visa / Mastercard", "CB", "Carte bancaire")
    )

    private val angolaWallets = listOf(
        WalletMethod("multicaixa", "Multicaixa Express", "MX", "Angola"),
        WalletMethod("unitel_money", "Unitel Money", "UM", "Angola"),
        WalletMethod("afri_ao", "Afrimoney", "AF", "Africell Angola")
    )

    private val globalDefaultWallets = listOf(
        WalletMethod("card_global", "Visa / Mastercard", "CB", "Carte internationale"),
        WalletMethod("paypal_global", "PayPal", "PP", "Portefeuille numérique"),
        WalletMethod("mobile_pay", "Apple / Google Pay", "GP", "Paiement mobile"),
        WalletMethod("bank_global", "Virement SEPA / SWIFT", "VB", "Transfert bancaire")
    )

    fun walletsForCountry(iso: String): List<WalletMethod> = when (iso.uppercase()) {
        "CD" -> rdcWallets
        "CI" -> ivoryCoastWallets
        "SN" -> senegalWallets
        "CM" -> cameroonWallets
        "KE" -> kenyaWallets
        "TZ" -> tanzaniaWallets
        "UG", "RW" -> ugandaRwandaWallets
        "BI" -> burundiWallets
        "CG" -> congoBrazzaWallets
        "GA" -> gabonWallets
        "GH" -> ghanaWallets
        "NG" -> nigeriaWallets
        "AO" -> angolaWallets
        "ML", "BF", "GN", "TG", "BJ", "NE" -> westAfricaOrangeMoov
        "MA", "DZ", "TN", "EG" -> northAfricaWallets
        "ZA", "ZM", "MZ", "MW", "ZW", "NA", "BW" -> southernAfricaWallets
        "CF", "TD", "MG", "SL", "GM" -> listOf(
            WalletMethod("orange_af", "Orange Money", "OM", "Mobile Money"),
            WalletMethod("airtel_af", "Airtel Money", "AM", "Mobile Money"),
            WalletMethod("afri_af", "Afrimoney", "AF", "Mobile Money")
        )
        else -> globalDefaultWallets
    }
}

object CountryDirectory {
    val defaultCountry: CountryInfo
        get() = allCountries.first { it.iso == "CD" }

    fun findByIso(iso: String): CountryInfo =
        allCountries.firstOrNull { it.iso.equals(iso, ignoreCase = true) } ?: defaultCountry

    // Comprehensive worldwide country dial code list (featured RDC + Africa first, then global A-Z)
    val allCountries: List<CountryInfo> = listOf(
        // Featured RDC & neighboring / major African markets
        CountryInfo("CD", "RD Congo (Congo-Kinshasa)", "+243", true),
        CountryInfo("CG", "Congo-Brazzaville", "+242", true),
        CountryInfo("AO", "Angola", "+244", true),
        CountryInfo("BI", "Burundi", "+257", true),
        CountryInfo("RW", "Rwanda", "+250", true),
        CountryInfo("UG", "Ouganda", "+256", true),
        CountryInfo("TZ", "Tanzanie", "+255", true),
        CountryInfo("KE", "Kenya", "+254", true),
        CountryInfo("ZM", "Zambie", "+260", true),
        CountryInfo("GA", "Gabon", "+241", true),
        CountryInfo("CM", "Cameroun", "+237", true),
        CountryInfo("CF", "Centrafrique", "+236", true),
        CountryInfo("TD", "Tchad", "+235", true),
        CountryInfo("CI", "Côte d'Ivoire", "+225", true),
        CountryInfo("SN", "Sénégal", "+221", true),
        CountryInfo("ML", "Mali", "+223", true),
        CountryInfo("BF", "Burkina Faso", "+226", true),
        CountryInfo("GN", "Guinée", "+224", true),
        CountryInfo("TG", "Togo", "+228", true),
        CountryInfo("BJ", "Bénin", "+229", true),
        CountryInfo("NE", "Niger", "+227", true),
        CountryInfo("GH", "Ghana", "+233", true),
        CountryInfo("NG", "Nigeria", "+234", true),
        CountryInfo("ZA", "Afrique du Sud", "+27", true),
        CountryInfo("MA", "Maroc", "+212", true),
        CountryInfo("DZ", "Algérie", "+213", true),
        CountryInfo("TN", "Tunisie", "+216", true),
        CountryInfo("EG", "Égypte", "+20", true),
        CountryInfo("MG", "Madagascar", "+261", true),

        // Worldwide countries (A–Z in French)
        CountryInfo("AF", "Afghanistan", "+93"),
        CountryInfo("AL", "Albanie", "+355"),
        CountryInfo("DE", "Allemagne", "+49"),
        CountryInfo("AD", "Andorre", "+376"),
        CountryInfo("AG", "Antigua-et-Barbuda", "+1268"),
        CountryInfo("SA", "Arabie saoudite", "+966"),
        CountryInfo("AR", "Argentine", "+54"),
        CountryInfo("AM", "Arménie", "+374"),
        CountryInfo("AU", "Australie", "+61"),
        CountryInfo("AT", "Autriche", "+43"),
        CountryInfo("AZ", "Azerbaïdjan", "+994"),
        CountryInfo("BS", "Bahamas", "+1242"),
        CountryInfo("BH", "Bahreïn", "+973"),
        CountryInfo("BD", "Bangladesh", "+880"),
        CountryInfo("BB", "Barbade", "+1246"),
        CountryInfo("BE", "Belgique", "+32"),
        CountryInfo("BZ", "Belize", "+501"),
        CountryInfo("BT", "Bhoutan", "+975"),
        CountryInfo("BY", "Biélorussie", "+375"),
        CountryInfo("MM", "Birmanie (Myanmar)", "+95"),
        CountryInfo("BO", "Bolivie", "+591"),
        CountryInfo("BA", "Bosnie-Herzégovine", "+387"),
        CountryInfo("BW", "Botswana", "+267"),
        CountryInfo("BR", "Brésil", "+55"),
        CountryInfo("BN", "Brunei", "+673"),
        CountryInfo("BG", "Bulgarie", "+359"),
        CountryInfo("KH", "Cambodge", "+855"),
        CountryInfo("CA", "Canada", "+1"),
        CountryInfo("CV", "Cap-Vert", "+238"),
        CountryInfo("CL", "Chili", "+56"),
        CountryInfo("CN", "Chine", "+86"),
        CountryInfo("CY", "Chypre", "+357"),
        CountryInfo("CO", "Colombie", "+57"),
        CountryInfo("KM", "Comores", "+269"),
        CountryInfo("KP", "Corée du Nord", "+850"),
        CountryInfo("KR", "Corée du Sud", "+82"),
        CountryInfo("CR", "Costa Rica", "+506"),
        CountryInfo("HR", "Croatie", "+385"),
        CountryInfo("CU", "Cuba", "+53"),
        CountryInfo("DK", "Danemark", "+45"),
        CountryInfo("DJ", "Djibouti", "+253"),
        CountryInfo("DM", "Dominique", "+1767"),
        CountryInfo("AE", "Émirats arabes unis", "+971"),
        CountryInfo("EC", "Équateur", "+593"),
        CountryInfo("ER", "Érythrée", "+291"),
        CountryInfo("ES", "Espagne", "+34"),
        CountryInfo("EE", "Estonie", "+372"),
        CountryInfo("SZ", "Eswatini", "+268"),
        CountryInfo("US", "États-Unis", "+1"),
        CountryInfo("ET", "Éthiopie", "+251"),
        CountryInfo("FJ", "Fidji", "+679"),
        CountryInfo("FI", "Finlande", "+358"),
        CountryInfo("FR", "France", "+33"),
        CountryInfo("GM", "Gambie", "+220"),
        CountryInfo("GE", "Géorgie", "+995"),
        CountryInfo("GR", "Grèce", "+30"),
        CountryInfo("GD", "Grenade", "+1473"),
        CountryInfo("GT", "Guatemala", "+502"),
        CountryInfo("GW", "Guinée-Bissau", "+245"),
        CountryInfo("GQ", "Guinée équatoriale", "+240"),
        CountryInfo("GY", "Guyana", "+592"),
        CountryInfo("HT", "Haïti", "+509"),
        CountryInfo("HN", "Honduras", "+504"),
        CountryInfo("HK", "Hong Kong", "+852"),
        CountryInfo("HU", "Hongrie", "+36"),
        CountryInfo("IN", "Inde", "+91"),
        CountryInfo("ID", "Indonésie", "+62"),
        CountryInfo("IQ", "Irak", "+964"),
        CountryInfo("IR", "Iran", "+98"),
        CountryInfo("IE", "Irlande", "+353"),
        CountryInfo("IS", "Islande", "+354"),
        CountryInfo("IL", "Israël", "+972"),
        CountryInfo("IT", "Italie", "+39"),
        CountryInfo("JM", "Jamaïque", "+1876"),
        CountryInfo("JP", "Japon", "+81"),
        CountryInfo("JO", "Jordanie", "+962"),
        CountryInfo("KZ", "Kazakhstan", "+7"),
        CountryInfo("KG", "Kirghizistan", "+996"),
        CountryInfo("KI", "Kiribati", "+686"),
        CountryInfo("XK", "Kosovo", "+383"),
        CountryInfo("KW", "Koweït", "+965"),
        CountryInfo("LA", "Laos", "+856"),
        CountryInfo("LS", "Lesotho", "+266"),
        CountryInfo("LV", "Lettonie", "+371"),
        CountryInfo("LB", "Liban", "+961"),
        CountryInfo("LR", "Liberia", "+231"),
        CountryInfo("LY", "Libye", "+218"),
        CountryInfo("LI", "Liechtenstein", "+423"),
        CountryInfo("LT", "Lituanie", "+370"),
        CountryInfo("LU", "Luxembourg", "+352"),
        CountryInfo("MO", "Macao", "+853"),
        CountryInfo("MK", "Macédoine du Nord", "+389"),
        CountryInfo("MY", "Malaisie", "+60"),
        CountryInfo("MW", "Malawi", "+265"),
        CountryInfo("MV", "Maldives", "+960"),
        CountryInfo("MT", "Malte", "+356"),
        CountryInfo("MU", "Maurice", "+230"),
        CountryInfo("MR", "Mauritanie", "+222"),
        CountryInfo("MX", "Mexique", "+52"),
        CountryInfo("FM", "Micronésie", "+691"),
        CountryInfo("MD", "Moldavie", "+373"),
        CountryInfo("MC", "Monaco", "+377"),
        CountryInfo("MN", "Mongolie", "+976"),
        CountryInfo("ME", "Monténégro", "+382"),
        CountryInfo("MZ", "Mozambique", "+258"),
        CountryInfo("NA", "Namibie", "+264"),
        CountryInfo("NR", "Nauru", "+674"),
        CountryInfo("NP", "Népal", "+977"),
        CountryInfo("NI", "Nicaragua", "+505"),
        CountryInfo("NO", "Norvège", "+47"),
        CountryInfo("NZ", "Nouvelle-Zélande", "+64"),
        CountryInfo("OM", "Oman", "+968"),
        CountryInfo("UZ", "Ouzbékistan", "+998"),
        CountryInfo("PK", "Pakistan", "+92"),
        CountryInfo("PW", "Palaos", "+680"),
        CountryInfo("PS", "Palestine", "+970"),
        CountryInfo("PA", "Panama", "+507"),
        CountryInfo("PG", "Papouasie-Nouvelle-Guinée", "+675"),
        CountryInfo("PY", "Paraguay", "+595"),
        CountryInfo("NL", "Pays-Bas", "+31"),
        CountryInfo("PE", "Pérou", "+51"),
        CountryInfo("PH", "Philippines", "+63"),
        CountryInfo("PL", "Pologne", "+48"),
        CountryInfo("PT", "Portugal", "+351"),
        CountryInfo("QA", "Qatar", "+974"),
        CountryInfo("DO", "République dominicaine", "+1809"),
        CountryInfo("CZ", "République tchèque", "+420"),
        CountryInfo("RO", "Roumanie", "+40"),
        CountryInfo("GB", "Royaume-Uni", "+44"),
        CountryInfo("RU", "Russie", "+7"),
        CountryInfo("KN", "Saint-Christophe-et-Niévès", "+1869"),
        CountryInfo("LC", "Sainte-Lucie", "+1758"),
        CountryInfo("SM", "Saint-Marin", "+378"),
        CountryInfo("VC", "Saint-Vincent-et-les-Grenadines", "+1784"),
        CountryInfo("SV", "Salvador", "+503"),
        CountryInfo("WS", "Samoa", "+685"),
        CountryInfo("ST", "Sao Tomé-et-Principe", "+239"),
        CountryInfo("RS", "Serbie", "+381"),
        CountryInfo("SC", "Seychelles", "+248"),
        CountryInfo("SL", "Sierra Leone", "+232"),
        CountryInfo("SG", "Singapour", "+65"),
        CountryInfo("SK", "Slovaquie", "+421"),
        CountryInfo("SI", "Slovénie", "+386"),
        CountryInfo("SB", "Salomon", "+677"),
        CountryInfo("SO", "Somalie", "+252"),
        CountryInfo("SD", "Soudan", "+249"),
        CountryInfo("SS", "Soudan du Sud", "+211"),
        CountryInfo("LK", "Sri Lanka", "+94"),
        CountryInfo("SE", "Suède", "+46"),
        CountryInfo("CH", "Suisse", "+41"),
        CountryInfo("SR", "Suriname", "+597"),
        CountryInfo("SY", "Syrie", "+963"),
        CountryInfo("TJ", "Tadjikistan", "+992"),
        CountryInfo("TW", "Taïwan", "+886"),
        CountryInfo("TL", "Timor oriental", "+670"),
        CountryInfo("TO", "Tonga", "+676"),
        CountryInfo("TT", "Trinité-et-Tobago", "+1868"),
        CountryInfo("TM", "Turkménistan", "+993"),
        CountryInfo("TR", "Turquie", "+90"),
        CountryInfo("TV", "Tuvalu", "+688"),
        CountryInfo("UA", "Ukraine", "+380"),
        CountryInfo("UY", "Uruguay", "+598"),
        CountryInfo("VU", "Vanuatu", "+678"),
        CountryInfo("VA", "Vatican", "+379"),
        CountryInfo("VE", "Venezuela", "+58"),
        CountryInfo("VN", "Viêt Nam", "+84"),
        CountryInfo("YE", "Yémen", "+967"),
        CountryInfo("ZW", "Zimbabwe", "+263")
    )
}
