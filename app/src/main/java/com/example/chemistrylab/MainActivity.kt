    package com.example.chemistrylab
    
    import android.os.Bundle
    import androidx.activity.ComponentActivity
    import androidx.activity.compose.setContent
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.*
    import androidx.compose.foundation.*
    import androidx.compose.foundation.gestures.detectDragGestures
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.LazyRow
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.geometry.CornerRadius
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.geometry.Size
    import androidx.compose.ui.graphics.*
    import androidx.compose.ui.graphics.drawscope.Stroke
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.text.font.FontFamily
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.compose.ui.window.Dialog
    import kotlinx.coroutines.Dispatchers
    import kotlinx.coroutines.delay
    import kotlinx.coroutines.launch
    import kotlinx.coroutines.withContext
    import org.json.JSONObject
    import java.net.HttpURLConnection
    import java.net.URL
    import java.net.URLEncoder
    import kotlin.math.*
    import kotlin.random.Random
    
    class MainActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent {
                ChemistryLabTheme {
                    ChemistryLabApp()
                }
            }
        }
    }
    
    // ============================================================================
    // THEME & COLORS
    // ============================================================================
    val DarkBg = Color(0xFF0B0F19)
    val CardBg = Color(0xFF161F30)
    val AccentCyan = Color(0xFF00E5FF)
    val AccentGreen = Color(0xFF00E676)
    val AccentPink = Color(0xFFFF4081)
    val AccentAmber = Color(0xFFFFD740)
    
    @Composable
    fun ChemistryLabTheme(content: @Composable () -> Unit) {
        val colorScheme = darkColorScheme(
            primary = AccentCyan,
            secondary = AccentGreen,
            tertiary = AccentPink,
            background = DarkBg,
            surface = CardBg,
            onPrimary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White
        )
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
    
    // ============================================================================
    // MAIN SCAFFOLD & NAVIGATION (NO LOGIN)
    // ============================================================================
    enum class LabScreen(val titleBn: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
        PERIODIC_TABLE("পর্যায় সারণি", Icons.Default.GridOn),
        TITRATION("টাইট্রেশন", Icons.Default.Science),
        REACTIONS("বিক্রিয়া", Icons.Default.AutoFixHigh),
        FLAME_TEST("শিখা পরীক্ষা", Icons.Default.LocalFireDepartment),
        MOLECULES("অণু দর্শক", Icons.Default.Hub)
    }
    
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ChemistryLabApp() {
        var currentScreen by remember { mutableStateOf(LabScreen.PERIODIC_TABLE) }
    
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Science,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    "রসায়ন গবেষণাগার (Chemistry Lab)",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    currentScreen.titleBn,
                                    fontSize = 12.sp,
                                    color = AccentCyan
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF111827))
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF111827)) {
                    LabScreen.entries.forEach { screen ->
                        NavigationBarItem(
                            selected = currentScreen == screen,
                            onClick = { currentScreen = screen },
                            icon = { Icon(screen.icon, contentDescription = screen.titleBn) },
                            label = {
                                Text(
                                    screen.titleBn,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentCyan,
                                selectedTextColor = AccentCyan,
                                indicatorColor = AccentCyan.copy(alpha = 0.15f),
                                unselectedIconColor = Color.Gray,
                                unselectedTextColor = Color.Gray
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DarkBg)
                    .padding(padding)
            ) {
                when (currentScreen) {
                    LabScreen.PERIODIC_TABLE -> PeriodicTableScreen()
                    LabScreen.TITRATION -> TitrationLabScreen()
                    LabScreen.REACTIONS -> ReactionMixerScreen()
                    LabScreen.FLAME_TEST -> FlameTestScreen()
                    LabScreen.MOLECULES -> MoleculeViewerScreen()
                }
            }
        }
    }
    
    // ============================================================================
    // 1. INTERACTIVE PERIODIC TABLE (পর্যায় সারণি)
    // ============================================================================
    data class ChemicalElement(
        val number: Int,
        val symbol: String,
        val nameBn: String,
        val nameEn: String,
        val mass: String,
        val category: String,
        val categoryColor: Color,
        val row: Int,
        val col: Int,
        val electronConfig: String,
        val shells: List<Int>,
        val stateBn: String,
        val usesBn: String
    )
    
    val CatAlkali = Color(0xFFFF5252)
    val CatAlkaline = Color(0xFFFFAB40)
    val CatTransition = Color(0xFF448AFF)
    val CatPostTransition = Color(0xFF26A69A)
    val CatMetalloid = Color(0xFFAB47BC)
    val CatNonMetal = Color(0xFF66BB6A)
    val CatHalogen = Color(0xFFFFEE58)
    val CatNoble = Color(0xFFEC407A)
    val CatLanthanide = Color(0xFF29B6F6)
    
    val periodicElements = listOf(
        ChemicalElement(1, "H", "হাইড্রোজেন", "Hydrogen", "1.008", "অধাতু", CatNonMetal, 1, 1, "1s¹", listOf(1), "গ্যাস", "রকেট জ্বালানি, অ্যামোনিয়া উৎপাদন এবং হাইড্রোজেনেশন প্রক্রিয়ায় ব্যবহৃত হয়।"),
        ChemicalElement(2, "He", "হিলিয়াম", "Helium", "4.0026", "নিষ্ক্রিয় গ্যাস", CatNoble, 1, 18, "1s²", listOf(2), "গ্যাস", "বেলুন ও এয়ারশিপে, এমআরআই (MRI) মেশিন শীতল রাখতে এবং ডুবুরিদের শ্বাসযন্ত্রে।"),
        ChemicalElement(3, "Li", "লিথিয়াম", "Lithium", "6.94", "ক্ষার ধাতু", CatAlkali, 2, 1, "[He] 2s¹", listOf(2, 1), "কঠিন", "মোবাইল ও ল্যাপটপের রিচার্জেবল লিথিয়াম-আয়ন ব্যাটারি এবং সিরামিক শিল্পে।"),
        ChemicalElement(4, "Be", "বেরিলিয়াম", "Beryllium", "9.0122", "মৃৎক্ষার ধাতু", CatAlkaline, 2, 2, "[He] 2s²", listOf(2, 2), "কঠিন", "মহাকাশযান, ক্ষেপণাস্ত্র এবং এক্স-রে টিউবের জানালা তৈরিতে।"),
        ChemicalElement(5, "B", "বোরন", "Boron", "10.81", "উপধাতু", CatMetalloid, 2, 13, "[He] 2s² 2p¹", listOf(2, 3), "কঠিন", "বোরোসিলিকেট গ্লাস (পাইরেক্স), ডিটারজেন্ট এবং কৃষিক্ষেত্রে সার হিসেবে।"),
        ChemicalElement(6, "C", "কার্বন", "Carbon", "12.011", "অধাতু", CatNonMetal, 2, 14, "[He] 2s² 2p²", listOf(2, 4), "কঠিন", "ইস্পাত তৈরি, পেন্সিলের শিস (গ্রাফাইট), অলংকার (হীরা) এবং সকল জৈব যৌগের মূল ভিত্তি।"),
        ChemicalElement(7, "N", "নাইট্রোজেন", "Nitrogen", "14.007", "অধাতু", CatNonMetal, 2, 15, "[He] 2s² 2p³", listOf(2, 5), "গ্যাস", "ইউরিয়া সার উৎপাদন, খাবার প্যাকেটজাতকরণ এবং তরল নাইট্রোজেন হিমায়ন কাজে।"),
        ChemicalElement(8, "O", "অক্সিজেন", "Oxygen", "15.999", "অধাতু", CatNonMetal, 2, 16, "[He] 2s² 2p⁴", listOf(2, 6), "গ্যাস", "প্রাণীর শ্বসন, হাসপাতালের অক্সিজেন সিলিন্ডার, দহন এবং ইস্পাত গলানোতে।"),
        ChemicalElement(9, "F", "ফ্লোরিন", "Fluorine", "18.998", "হ্যালোজেন", CatHalogen, 2, 17, "[He] 2s² 2p⁵", listOf(2, 7), "গ্যাস", "টুথপেস্টে দাঁতের ক্ষয় রোধে, টেফলন (নন-স্টিক প্যান) এবং রেফ্রিজারেন্ট তৈরিতে।"),
        ChemicalElement(10, "Ne", "নিয়ন", "Neon", "20.180", "নিষ্ক্রিয় গ্যাস", CatNoble, 2, 18, "[He] 2s² 2p⁶", listOf(2, 8), "গ্যাস", "বিজ্ঞাপনের উজ্জ্বল নিয়ন সাইনবোর্ড, লেজার এবং হাই-ভোল্টেজ নির্দেশকে।"),
        ChemicalElement(11, "Na", "সোডিয়াম", "Sodium", "22.990", "ক্ষার ধাতু", CatAlkali, 3, 1, "[Ne] 3s¹", listOf(2, 8, 1), "কঠিন", "খাবার লবণ (NaCl), সাবান তৈরি, রাস্তার হলুদ বাতি এবং পারমাণবিক চুল্লির শীতলকারক।"),
        ChemicalElement(12, "Mg", "ম্যাগনেসিয়াম", "Magnesium", "24.305", "মৃৎক্ষার ধাতু", CatAlkaline, 3, 2, "[Ne] 3s²", listOf(2, 8, 2), "কঠিন", "হালকা বিমান ও গাড়ির যন্ত্রাংশ, আতশবাজি এবং অ্যান্টাসিড ওষুধে।"),
        ChemicalElement(13, "Al", "অ্যালুমিনিয়াম", "Aluminium", "26.982", "সক্রিয় ধাতু", CatPostTransition, 3, 13, "[Ne] 3s² 3p¹", listOf(2, 8, 3), "কঠিন", "বিমানের কাঠামো, রান্নার হাঁড়ি-পাতিল, বৈদ্যুতিক তার এবং ফয়েল পেপারে।"),
        ChemicalElement(14, "Si", "সিলিকন", "Silicon", "28.085", "উপধাতু", CatMetalloid, 3, 14, "[Ne] 3s² 3p²", listOf(2, 8, 4), "কঠিন", "কম্পিউটার চিপস, সোলার প্যানেল, ট্রানজিস্টর এবং কাঁচ ও সিমেন্ট শিল্পে।"),
        ChemicalElement(15, "P", "ফসফরাস", "Phosphorus", "30.974", "অধাতু", CatNonMetal, 3, 15, "[Ne] 3s² 3p³", listOf(2, 8, 5), "কঠিন", "দেশলাইয়ের কাঠি, ফসফেট সার এবং ডিটারজেন্ট উৎপাদনে।"),
        ChemicalElement(16, "S", "সালফার", "Sulfur", "32.06", "অধাতু", CatNonMetal, 3, 16, "[Ne] 3s² 3p⁴", listOf(2, 8, 6), "কঠিন", "সালফিউরিক অ্যাসিড উৎপাদন, রাবার ভলকানাইজেশন, বারুদ ও ছত্রাকনাশকে।"),
        ChemicalElement(17, "Cl", "ক্লোরিন", "Chlorine", "35.45", "হ্যালোজেন", CatHalogen, 3, 17, "[Ne] 3s² 3p⁵", listOf(2, 8, 7), "গ্যাস", "পানি বিশুদ্ধকরণ, ব্লিচিং পাউডার, পিভিসি (PVC) পাইপ এবং জীবাণুনাশক তৈরিতে।"),
        ChemicalElement(18, "Ar", "আর্গন", "Argon", "39.948", "নিষ্ক্রিয় গ্যাস", CatNoble, 3, 18, "[Ne] 3s² 3p⁶", listOf(2, 8, 8), "গ্যাস", "বৈদ্যুতিক বাল্বের ভেতরে এবং ঝালাই (Welding) কাজে নিষ্ক্রিয় পরিবেশ তৈরিতে।"),
        ChemicalElement(19, "K", "পটাশিয়াম", "Potassium", "39.098", "ক্ষার ধাতু", CatAlkali, 4, 1, "[Ar] 4s¹", listOf(2, 8, 8, 1), "কঠিন", "কৃষি সার (পটাশ), সাবান, গানপাউডার এবং মানবদেহের স্নায়ু সঞ্চালনে অপরিহার্য।"),
        ChemicalElement(20, "Ca", "ক্যালসিয়াম", "Calcium", "40.078", "মৃৎক্ষার ধাতু", CatAlkaline, 4, 2, "[Ar] 4s²", listOf(2, 8, 8, 2), "কঠিন", "হাড় ও দাঁতের গঠন, সিমেন্ট, চুন, প্লাস্টার অব প্যারিস এবং মার্বেল পাথরে।"),
        ChemicalElement(22, "Ti", "টাইটানিয়াম", "Titanium", "47.867", "অবস্থান্তর ধাতু", CatTransition, 4, 4, "[Ar] 3d² 4s²", listOf(2, 8, 10, 2), "কঠিন", "কৃত্রিম হাড়ের জয়েন্ট, যুদ্ধবিমান, ঘড়ি এবং সাদা রঙের রঞ্জক (TiO₂) তৈরিতে।"),
        ChemicalElement(24, "Cr", "ক্রোমিয়াম", "Chromium", "51.996", "অবস্থান্তর ধাতু", CatTransition, 4, 6, "[Ar] 3d⁵ 4s¹", listOf(2, 8, 13, 1), "কঠিন", "স্টেইনলেস স্টিল তৈরি এবং ধাতুর ওপর চকচকে প্রলেপ (Electroplating) দিতে।"),
        ChemicalElement(25, "Mn", "ম্যাঙ্গানিজ", "Manganese", "54.938", "অবস্থান্তর ধাতু", CatTransition, 4, 7, "[Ar] 3d⁵ 4s²", listOf(2, 8, 13, 2), "কঠিন", "রেললাইনের শক্ত ইস্পাত, ড্রাই সেল ব্যাটারি এবং পটাশিয়াম পারম্যাঙ্গানেট তৈরিতে।"),
        ChemicalElement(26, "Fe", "লোহা (আয়রন)", "Iron", "55.845", "অবস্থান্তর ধাতু", CatTransition, 4, 8, "[Ar] 3d⁶ 4s²", listOf(2, 8, 14, 2), "কঠিন", "সেতু, ভবন, গাড়ি, চুম্বক নির্মাণ এবং রক্তের হিমোগ্লোবিনে অক্সিজেন পরিবহনে।"),
        ChemicalElement(27, "Co", "কোবাল্ট", "Cobalt", "58.933", "অবস্থান্তর ধাতু", CatTransition, 4, 9, "[Ar] 3d⁷ 4s²", listOf(2, 8, 15, 2), "কঠিন", "শক্তিশালী চুম্বক, নীল রঙের কাঁচ এবং ক্যান্সার চিকিৎসায় (Cobalt-60)।"),
        ChemicalElement(28, "Ni", "নিকেল", "Nickel", "58.693", "অবস্থান্তর ধাতু", CatTransition, 4, 10, "[Ar] 3d⁸ 4s²", listOf(2, 8, 16, 2), "কঠিন", "মুদ্রা (কয়েন), স্টেইনলেস স্টিল এবং বনস্পতি ঘি তৈরিতে প্রভাবক হিসেবে।"),
        ChemicalElement(29, "Cu", "তামা (কপার)", "Copper", "63.546", "অবস্থান্তর ধাতু", CatTransition, 4, 11, "[Ar] 3d¹⁰ 4s¹", listOf(2, 8, 18, 1), "কঠিন", "বৈদ্যুতিক তার, মোটর, মুদ্রা এবং পিতল ও ব্রোঞ্জ সংকর ধাতু তৈরিতে।"),
        ChemicalElement(30, "Zn", "দস্তা (জিংক)", "Zinc", "65.38", "অবস্থান্তর ধাতু", CatTransition, 4, 12, "[Ar] 3d¹⁰ 4s²", listOf(2, 8, 18, 2), "কঠিন", "লোহায় মরিচা রোধে গ্যালভানাইজিং করতে, ব্যাটারি এবং সানস্ক্রিন লোশনে।"),
        ChemicalElement(35, "Br", "ব্রোমিন", "Bromine", "79.904", "হ্যালোজেন", CatHalogen, 4, 17, "[Ar] 3d¹⁰ 4s² 4p⁵", listOf(2, 8, 18, 7), "তরল", "কক্ষ তাপমাত্রায় একমাত্র তরল অধাতু; ফটোগ্রাফিক ফিল্ম ও অগ্নিরোধক পদার্থে।"),
        ChemicalElement(36, "Kr", "ক্রিপ্টন", "Krypton", "83.798", "নিষ্ক্রিয় গ্যাস", CatNoble, 4, 18, "[Ar] 3d¹⁰ 4s² 4p⁶", listOf(2, 8, 18, 8), "গ্যাস", "বিমানবন্দরের রানওয়ের উজ্জ্বল ফ্ল্যাশ লাইট এবং হাই-স্পিড ফটোগ্রাফিতে।"),
        ChemicalElement(38, "Sr", "স্ট্রনশিয়াম", "Strontium", "87.62", "মৃৎক্ষার ধাতু", CatAlkaline, 5, 2, "[Kr] 5s²", listOf(2, 8, 18, 8, 2), "কঠিন", "আতশবাজি ও সংকেত শিখায় উজ্জ্বল লাল রং তৈরি করতে ব্যবহৃত হয়।"),
        ChemicalElement(47, "Ag", "রূপা (সিলভার)", "Silver", "107.87", "অবস্থান্তর ধাতু", CatTransition, 5, 11, "[Kr] 4d¹⁰ 5s¹", listOf(2, 8, 18, 18, 1), "কঠিন", "সর্বোচ্চ বিদ্যুৎ ও তাপ পরিবাহী; অলংকার, আয়না এবং সৌর কোষে ব্যবহৃত।"),
        ChemicalElement(50, "Sn", "টিন", "Tin", "118.71", "সক্রিয় ধাতু", CatPostTransition, 5, 14, "[Kr] 4d¹⁰ 5s² 5p²", listOf(2, 8, 18, 18, 4), "কঠিন", "খাবারের ক্যান, সোল্ডারিং (রাং) এবং ব্রোঞ্জ তৈরিতে।"),
        ChemicalElement(53, "I", "আয়োডিন", "Iodine", "126.90", "হ্যালোজেন", CatHalogen, 5, 17, "[Kr] 4d¹⁰ 5s² 5p⁵", listOf(2, 8, 18, 18, 7), "কঠিন", "গলগণ্ড রোগ প্রতিরোধে আয়োডিনযুক্ত লবণে এবং ক্ষতস্থানের জীবাণুনাশক টিংচারে।"),
        ChemicalElement(54, "Xe", "জেনন", "Xenon", "131.29", "নিষ্ক্রিয় গ্যাস", CatNoble, 5, 18, "[Kr] 4d¹⁰ 5s² 5p⁶", listOf(2, 8, 18, 18, 8), "গ্যাস", "গাড়ির হেডলাইট, মহাকাশযানের আয়ন থ্রাস্টার এবং চেতনানাশক গ্যাসে।"),
        ChemicalElement(55, "Cs", "সিজিয়াম", "Cesium", "132.91", "ক্ষার ধাতু", CatAlkali, 6, 1, "[Xe] 6s¹", listOf(2, 8, 18, 18, 8, 1), "কঠিন", "সবচেয়ে নিখুঁত পারমাণবিক ঘড়ি (Atomic Clock) এবং ফটোইলেকট্রিক সেলে।"),
        ChemicalElement(56, "Ba", "বেরিয়াম", "Barium", "137.33", "মৃৎক্ষার ধাতু", CatAlkaline, 6, 2, "[Xe] 6s²", listOf(2, 8, 18, 18, 8, 2), "কঠিন", "পাকস্থলীর এক্স-রে পরীক্ষায় (Barium Meal) এবং সবুজ আতশবাজিতে।"),
        ChemicalElement(78, "Pt", "প্লাটিনাম", "Platinum", "195.08", "অবস্থান্তর ধাতু", CatTransition, 6, 10, "[Xe] 4f¹⁴ 5d⁹ 6s¹", listOf(2, 8, 18, 32, 17, 1), "কঠিন", "মূল্যবান অলংকার, গাড়ির ক্যাটালাইটিক কনভার্টার এবং গবেষণাগারের তারে।"),
        ChemicalElement(79, "Au", "সোনা (গোল্ড)", "Gold", "196.97", "অবস্থান্তর ধাতু", CatTransition, 6, 11, "[Xe] 4f¹⁴ 5d¹⁰ 6s¹", listOf(2, 8, 18, 32, 18, 1), "কঠিন", "অলংকার, বৈদ্যুতিক কানেক্টর, মহাকাশচারীর হেলমেটের আবরণ ও মুদ্রায়।"),
        ChemicalElement(80, "Hg", "পারদ (মার্কারি)", "Mercury", "200.59", "অবস্থান্তর ধাতু", CatTransition, 6, 12, "[Xe] 4f¹⁴ 5d¹⁰ 6s²", listOf(2, 8, 18, 32, 18, 2), "তরল", "কক্ষ তাপমাত্রায় একমাত্র তরল ধাতু; থার্মোমিটার, ব্যারোমিটার ও ফ্লুরোসেন্ট বাতির বাষ্পে।"),
        ChemicalElement(82, "Pb", "সীসা (লেড)", "Lead", "207.2", "সক্রিয় ধাতু", CatPostTransition, 6, 14, "[Xe] 4f¹⁴ 5d¹⁰ 6s² 6p²", listOf(2, 8, 18, 32, 18, 4), "কঠিন", "গাড়ির ব্যাটারি, এক্স-রে ও তেজস্ক্রিয়তা রোধক ঢাল তৈরিতে।"),
        ChemicalElement(92, "U", "ইউরেনিয়াম", "Uranium", "238.03", "অ্যাক্টিনাইড", CatLanthanide, 7, 6, "[Rn] 5f³ 6d¹ 7s²", listOf(2, 8, 18, 32, 21, 9, 2), "কঠিন", "পারমাণবিক বিদ্যুৎ কেন্দ্রে জ্বালানি হিসেবে বিপুল শক্তি উৎপাদনে ব্যবহৃত হয়।")
    )
    
    @Composable
    fun PeriodicTableScreen() {
        var selectedElement by remember { mutableStateOf<ChemicalElement?>(periodicElements.first()) }
        var searchQuery by remember { mutableStateOf("") }
        val hScroll = rememberScrollState()
        val vScroll = rememberScrollState()
    
        val elementGrid = remember {
            periodicElements.associateBy { it.row to it.col }
        }
    
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("মৌল খুঁজুন (যেমন: অক্সিজেন, Au, 79, গ্যাস)...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AccentCyan) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
    
            Spacer(Modifier.height(8.dp))
    
            // Category Legend
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val categories = listOf(
                    "ক্ষার ধাতু" to CatAlkali,
                    "মৃৎক্ষার ধাতু" to CatAlkaline,
                    "অবস্থান্তর ধাতু" to CatTransition,
                    "উপধাতু" to CatMetalloid,
                    "অধাতু" to CatNonMetal,
                    "হ্যালোজেন" to CatHalogen,
                    "নিষ্ক্রিয় গ্যাস" to CatNoble
                )
                items(categories) { (name, color) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(color.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .border(1.dp, color, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(Modifier.size(8.dp).background(color, CircleShape))
                        Spacer(Modifier.width(4.dp))
                        Text(name, fontSize = 11.sp, color = Color.White)
                    }
                }
            }
    
            Spacer(Modifier.height(10.dp))
    
            if (searchQuery.isNotBlank()) {
                val filtered = periodicElements.filter {
                    it.nameBn.contains(searchQuery, true) ||
                            it.nameEn.contains(searchQuery, true) ||
                            it.symbol.contains(searchQuery, true) ||
                            it.number.toString() == searchQuery.trim() ||
                            it.category.contains(searchQuery, true) ||
                            it.stateBn.contains(searchQuery, true)
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered) { el ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedElement = el }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(el.categoryColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                        .border(2.dp, el.categoryColor, RoundedCornerShape(8.dp))
                                ) {
                                    Text(el.symbol, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = el.categoryColor)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("${el.number}. ${el.nameBn} (${el.nameEn})", fontWeight = FontWeight.Bold)
                                    Text("পারমাণবিক ভর: ${el.mass} | ইলেকট্রন বিন্যাস: ${el.electronConfig}", fontSize = 12.sp, color = Color.LightGray)
                                }
                            }
                        }
                    }
                }
            } else {
                // Interactive 2D Periodic Table Grid
                Text(
                    "যেকোনো মৌলে ট্যাপ করে বিস্তারিত ও বোর পরমাণু মডেল দেখুন (ডানে-বামে স্ক্রল করুন):",
                    fontSize = 12.sp,
                    color = Color.LightGray
                )
                Spacer(Modifier.height(6.dp))
    
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF0E1525), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF26324B), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                        .horizontalScroll(hScroll)
                        .verticalScroll(vScroll)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Group Header Row (1..18)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                                Text("গ্রুপ", fontSize = 8.sp, color = Color.Gray)
                            }
                            for (col in 1..18) {
                                Box(Modifier.width(52.dp).height(22.dp), contentAlignment = Alignment.Center) {
                                    Text("$col", fontSize = 11.sp, color = AccentCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
    
                        // 7 Periods
                        for (row in 1..7) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.width(26.dp).height(56.dp), contentAlignment = Alignment.Center) {
                                    Text("$row", fontSize = 12.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                                }
                                for (col in 1..18) {
                                    val el = elementGrid[row to col]
                                    if (el != null) {
                                        val isSelected = selectedElement?.number == el.number
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .width(52.dp)
                                                .height(56.dp)
                                                .background(
                                                    el.categoryColor.copy(alpha = if (isSelected) 0.45f else 0.2f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) Color.White else el.categoryColor,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable { selectedElement = el }
                                                .padding(2.dp)
                                        ) {
                                            Text(
                                                "${el.number}",
                                                fontSize = 9.sp,
                                                color = Color.LightGray,
                                                lineHeight = 9.sp
                                            )
                                            Text(
                                                el.symbol,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                lineHeight = 16.sp
                                            )
                                            Text(
                                                el.nameBn,
                                                fontSize = 8.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.width(52.dp).height(56.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
    
            Spacer(Modifier.height(10.dp))
    
            // Selected Element Details + Animated Bohr Model Card
            selectedElement?.let { el ->
                ElementDetailCard(element = el)
            }
        }
    }
    
    @Composable
    fun ElementDetailCard(element: ChemicalElement) {
        val infiniteTransition = rememberInfiniteTransition(label = "bohr")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
            label = "electronAngle"
        )
    
        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, element.categoryColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Animated Bohr Atom Model
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(125.dp)
                        .background(Color(0xFF0B0F19), CircleShape)
                        .border(1.dp, element.categoryColor.copy(alpha = 0.4f), CircleShape)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val center = Offset(size.width / 2, size.height / 2)
                        val maxRadius = size.minDimension / 2
                        val shellCount = element.shells.size
    
                        // Nucleus
                        drawCircle(
                            color = element.categoryColor,
                            radius = 12.dp.toPx(),
                            center = center
                        )
    
                        // Shells & Orbiting Electrons
                        element.shells.forEachIndexed { idx, electronCount ->
                            val radius = 16.dp.toPx() + ((maxRadius - 16.dp.toPx()) * (idx + 1) / shellCount.coerceAtLeast(1))
                            drawCircle(
                                color = Color.White.copy(alpha = 0.25f),
                                radius = radius,
                                center = center,
                                style = Stroke(width = 1.dp.toPx())
                            )
    
                            val speedMultiplier = if (idx % 2 == 0) 1f else -0.7f
                            for (e in 0 until electronCount) {
                                val theta = Math.toRadians(((angle * speedMultiplier) + (e * 360f / electronCount)).toDouble())
                                val ex = center.x + radius * cos(theta).toFloat()
                                val ey = center.y + radius * sin(theta).toFloat()
                                drawCircle(
                                    color = AccentCyan,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(ex, ey)
                                )
                            }
                        }
                    }
                    Text(
                        element.symbol,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color.Black
                    )
                }
    
                Spacer(Modifier.width(12.dp))
    
                // Properties & Uses in Bangla
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${element.nameBn} (${element.nameEn})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = element.categoryColor
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = element.categoryColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                element.category,
                                fontSize = 10.sp,
                                color = element.categoryColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "পারমাণবিক সংখ্যা: ${element.number} | ভর: ${element.mass} amu | অবস্থা: ${element.stateBn}",
                        fontSize = 12.sp,
                        color = Color.White
                    )
                    Text(
                        "ইলেকট্রন বিন্যাস: ${element.electronConfig} (শক্তিস্তর: ${element.shells.joinToString(",")})",
                        fontSize = 12.sp,
                        color = AccentCyan,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "ব্যবহার: ${element.usesBn}",
                        fontSize = 12.sp,
                        color = Color(0xFFD1D5DB),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
    
    // ============================================================================
    // 2. VIRTUAL TITRATION LAB (টাইট্রেশন ল্যাব: NaOH + HCl + Phenolphthalein)
    // ============================================================================
    @Composable
    fun TitrationLabScreen() {
        val acidVolumeMl = 25.0f // 25 mL HCl in flask
        var acidMolarity by remember { mutableFloatStateOf(0.10f) } // 0.1 M HCl
        var baseMolarity by remember { mutableFloatStateOf(0.10f) } // 0.1 M NaOH
        var baseAddedMl by remember { mutableFloatStateOf(0.0f) }
        var autoDrip by remember { mutableStateOf(false) }
        var dropProgress by remember { mutableFloatStateOf(0f) }
    
        // Function to calculate exact pH at any volume of NaOH added
        fun calculatePh(vb: Float): Float {
            val molesAcid = acidMolarity * (acidVolumeMl / 1000.0)
            val molesBase = baseMolarity * (vb / 1000.0)
            val totalVolumeL = (acidVolumeMl + vb) / 1000.0
            val diff = molesAcid - molesBase
    
            return when {
                abs(diff) < 1e-7 -> 7.0f
                diff > 0 -> {
                    val hConc = diff / totalVolumeL
                    (-log10(hConc)).toFloat().coerceIn(0f, 14f)
                }
                else -> {
                    val ohConc = (-diff) / totalVolumeL
                    val pOH = (-log10(ohConc)).toFloat()
                    (14.0f - pOH).coerceIn(0f, 14f)
                }
            }
        }
    
        val currentPh = calculatePh(baseAddedMl)
        val equivalenceVolume = (acidMolarity * acidVolumeMl) / baseMolarity
    
        // History points for live pH curve
        val curvePoints = remember(acidMolarity, baseMolarity, baseAddedMl) {
            val list = mutableListOf<Pair<Float, Float>>()
            var v = 0f
            while (v <= baseAddedMl) {
                list.add(v to calculatePh(v))
                v += 0.25f
            }
            if (list.lastOrNull()?.first != baseAddedMl) {
                list.add(baseAddedMl to currentPh)
            }
            list
        }
    
        // Auto-drip loop
        LaunchedEffect(autoDrip) {
            while (autoDrip && baseAddedMl < 50f) {
                dropProgress = 0.2f
                delay(60)
                dropProgress = 0.6f
                delay(60)
                dropProgress = 0.95f
                delay(60)
                baseAddedMl = ((baseAddedMl + 0.1f) * 10f).roundToInt() / 10f
                dropProgress = 0f
                delay(100)
            }
            if (baseAddedMl >= 50f) autoDrip = false
        }
    
        // Phenolphthalein indicator color based on pH (Colorless < 8.2, Pale Pink 8.2..9.0, Deep Magenta > 9.5)
        val targetLiquidColor = when {
            currentPh < 8.15f -> Color(0x33E0F7FA) // Transparent / clear water-like
            currentPh < 8.8f -> Color(0x99F8BBD0)  // Pale endpoint pink!
            currentPh < 9.8f -> Color(0xCCF48FB1)  // Medium pink
            else -> Color(0xDDFF1770)              // Deep magenta (over-titrated)
        }
        val animatedLiquidColor by animateColorAsState(
            targetValue = targetLiquidColor,
            animationSpec = tween(400),
            label = "phenolphthalein"
        )
    
        val statusTextBn = when {
            abs(baseAddedMl - equivalenceVolume) <= 0.15f -> "সমাপ্তি বিন্দু (Endpoint) অর্জিত! হালকা গোলাপি বর্ণ ধারণ করেছে।"
            currentPh < 7.0f -> "দ্রবণটি অম্লীয় (Acidic) — ফেনলফথ্যালিন বর্ণহীন।"
            currentPh < 8.15f -> "প্রশমন বিন্দুর কাছাকাছি — আরও ১-২ ফোঁটা যোগ করুন।"
            else -> "দ্রবণটি ক্ষারীয় (Basic) — ফেনলফথ্যালিন গাঢ় গোলাপি/ম্যাজেন্টা।"
        }
    
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Status Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "HCl(aq) + NaOH(aq) → NaCl(aq) + H₂O(l)",
                            fontWeight = FontWeight.Bold,
                            color = AccentCyan,
                            fontSize = 14.sp
                        )
                        Surface(
                            color = if (currentPh >= 8.15f) AccentPink.copy(alpha = 0.25f) else AccentGreen.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "pH = ${"%.2f".format(currentPh)}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = if (currentPh >= 8.15f) AccentPink else AccentGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(statusTextBn, fontSize = 12.sp, color = AccentAmber)
                    Text(
                        "যোগকৃত NaOH: ${"%.2f".format(baseAddedMl)} mL | সমাপ্তি বিন্দু (তাত্ত্বিক): ${"%.2f".format(equivalenceVolume)} mL",
                        fontSize = 12.sp,
                        color = Color.LightGray
                    )
                }
            }
    
            // Visual Apparatus + Live pH Curve Side-by-Side
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left: Burette + Conical Flask Animation
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1525)),
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .border(1.dp, Color(0xFF26324B), RoundedCornerShape(12.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val cx = size.width / 2
    
                        // 1. Burette Tube (Top)
                        val buretteTop = 10.dp.toPx()
                        val buretteBottom = size.height * 0.44f
                        val buretteWidth = 18.dp.toPx()
    
                        // NaOH liquid left in burette
                        val fillRatio = ((50f - baseAddedMl) / 50f).coerceIn(0f, 1f)
                        val liquidTop = buretteBottom - (buretteBottom - buretteTop) * fillRatio
                        drawRect(
                            color = Color(0x5500E5FF),
                            topLeft = Offset(cx - buretteWidth / 2, liquidTop),
                            size = Size(buretteWidth, buretteBottom - liquidTop)
                        )
    
                        // Burette outline & graduation marks
                        drawRect(
                            color = Color.LightGray,
                            topLeft = Offset(cx - buretteWidth / 2, buretteTop),
                            size = Size(buretteWidth, buretteBottom - buretteTop),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        for (i in 1..9) {
                            val y = buretteTop + (buretteBottom - buretteTop) * (i / 10f)
                            drawLine(
                                color = Color.Gray,
                                start = Offset(cx - buretteWidth / 2, y),
                                end = Offset(cx - buretteWidth / 6, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
    
                        // Stopcock valve
                        val tipBottom = buretteBottom + 14.dp.toPx()
                        drawLine(
                            color = Color.LightGray,
                            start = Offset(cx, buretteBottom),
                            end = Offset(cx, tipBottom),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = AccentPink,
                            start = Offset(cx - 10.dp.toPx(), buretteBottom + 6.dp.toPx()),
                            end = Offset(cx + 10.dp.toPx(), buretteBottom + 6.dp.toPx()),
                            strokeWidth = 4.dp.toPx()
                        )
    
                        // 2. Conical Flask (Erlenmeyer) at Bottom
                        val flaskTop = size.height * 0.56f
                        val flaskNeckBottom = size.height * 0.66f
                        val flaskBottom = size.height - 12.dp.toPx()
                        val neckHalf = 14.dp.toPx()
                        val baseHalf = size.width * 0.36f
    
                        // Falling drop animation
                        if (dropProgress > 0f) {
                            val dropY = tipBottom + (flaskBottom - 20.dp.toPx() - tipBottom) * dropProgress
                            drawCircle(
                                color = Color(0xFF00E5FF),
                                radius = 4.dp.toPx(),
                                center = Offset(cx, dropY)
                            )
                        }
    
                        // Flask Liquid Path
                        val liquidHeightRatio = (0.35f + (baseAddedMl / 120f)).coerceAtMost(0.85f)
                        val liquidY = flaskBottom - (flaskBottom - flaskNeckBottom) * liquidHeightRatio
                        val currentHalfWidth = neckHalf + (baseHalf - neckHalf) * ((liquidY - flaskNeckBottom) / (flaskBottom - flaskNeckBottom))
    
                        val liquidPath = Path().apply {
                            moveTo(cx - currentHalfWidth, liquidY)
                            lineTo(cx + currentHalfWidth, liquidY)
                            lineTo(cx + baseHalf, flaskBottom)
                            lineTo(cx - baseHalf, flaskBottom)
                            close()
                        }
                        drawPath(liquidPath, color = animatedLiquidColor)
    
                        // Flask Glass Outline
                        val flaskPath = Path().apply {
                            moveTo(cx - neckHalf, flaskTop)
                            lineTo(cx - neckHalf, flaskNeckBottom)
                            lineTo(cx - baseHalf, flaskBottom)
                            lineTo(cx + baseHalf, flaskBottom)
                            lineTo(cx + neckHalf, flaskNeckBottom)
                            lineTo(cx + neckHalf, flaskTop)
                        }
                        drawPath(
                            flaskPath,
                            color = Color.White,
                            style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round)
                        )
                    }
                }
    
                // Right: Live pH Titration Curve Graph
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1525)),
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .border(1.dp, Color(0xFF26324B), RoundedCornerShape(12.dp))
                ) {
                    Column(Modifier.fillMaxSize().padding(10.dp)) {
                        Text(
                            "লাইভ pH বক্ররেখা (pH vs NaOH mL)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentCyan
                        )
                        Spacer(Modifier.height(6.dp))
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val padLeft = 24.dp.toPx()
                            val padBottom = 20.dp.toPx()
                            val w = size.width - padLeft - 8.dp.toPx()
                            val h = size.height - padBottom - 8.dp.toPx()
    
                            // Axes
                            drawLine(Color.Gray, Offset(padLeft, 0f), Offset(padLeft, h), 1.5.dp.toPx())
                            drawLine(Color.Gray, Offset(padLeft, h), Offset(padLeft + w, h), 1.5.dp.toPx())
    
                            // pH 7 neutral dashed line
                            val yPh7 = h - (7f / 14f) * h
                            drawLine(
                                color = AccentGreen.copy(alpha = 0.4f),
                                start = Offset(padLeft, yPh7),
                                end = Offset(padLeft + w, yPh7),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                            )
    
                            // Theoretical Equivalence vertical line
                            val eqX = padLeft + (equivalenceVolume / 50f).coerceIn(0f, 1f) * w
                            drawLine(
                                color = AccentPink.copy(alpha = 0.35f),
                                start = Offset(eqX, 0f),
                                end = Offset(eqX, h),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            )
    
                            // Plot live curve
                            if (curvePoints.size > 1) {
                                val path = Path()
                                curvePoints.forEachIndexed { idx, (vol, ph) ->
                                    val px = padLeft + (vol / 50f).coerceIn(0f, 1f) * w
                                    val py = h - (ph / 14f).coerceIn(0f, 1f) * h
                                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                drawPath(
                                    path = path,
                                    color = AccentCyan,
                                    style = Stroke(width = 2.5.dp.toPx())
                                )
                            }
    
                            // Current point dot
                            val curX = padLeft + (baseAddedMl / 50f).coerceIn(0f, 1f) * w
                            val curY = h - (currentPh / 14f).coerceIn(0f, 1f) * h
                            drawCircle(
                                color = if (currentPh >= 8.15f) AccentPink else AccentAmber,
                                radius = 5.dp.toPx(),
                                center = Offset(curX, curY)
                            )
                        }
                    }
                }
            }
    
            // Drop Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val scope = rememberCoroutineScope()
                Button(
                    onClick = {
                        if (baseAddedMl < 50f) {
                            scope.launch {
                                dropProgress = 0.35f
                                delay(70)
                                dropProgress = 0.85f
                                delay(70)
                                baseAddedMl = ((baseAddedMl + 0.05f) * 100f).roundToInt() / 100f
                                dropProgress = 0f
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                ) {
                    Text("+১ ফোঁটা (0.05mL)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
    
                Button(
                    onClick = {
                        if (baseAddedMl <= 49f) {
                            baseAddedMl = ((baseAddedMl + 1.0f) * 100f).roundToInt() / 100f
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                ) {
                    Text("+১ মিলি (1.0mL)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
    
                Button(
                    onClick = { autoDrip = !autoDrip },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (autoDrip) AccentPink else AccentAmber
                    )
                ) {
                    Text(
                        if (autoDrip) "থামান (Stop)" else "অটো ফোঁটা",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
    
                IconButton(
                    onClick = {
                        autoDrip = false
                        baseAddedMl = 0f
                    },
                    modifier = Modifier
                        .background(CardBg, RoundedCornerShape(10.dp))
                        .border(1.dp, Color.Gray, RoundedCornerShape(10.dp))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = Color.White)
                }
            }
    
            // Concentration Sliders
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "ঘনমাত্রা পরিবর্তন করুন (Molarity Adjustment):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("HCl এর ঘনমাত্রা (ফ্লাস্কে ২৫ মিলি): ${"%.2f".format(acidMolarity)} M", fontSize = 12.sp)
                    Slider(
                        value = acidMolarity,
                        onValueChange = {
                            acidMolarity = (it * 20f).roundToInt() / 20f
                            baseAddedMl = 0f
                        },
                        valueRange = 0.05f..0.20f
                    )
                    Text("NaOH এর ঘনমাত্রা (ব্যুরেটে): ${"%.2f".format(baseMolarity)} M", fontSize = 12.sp)
                    Slider(
                        value = baseMolarity,
                        onValueChange = {
                            baseMolarity = (it * 20f).roundToInt() / 20f
                            baseAddedMl = 0f
                        },
                        valueRange = 0.05f..0.20f
                    )
                }
            }
        }
    }
    
    // ============================================================================
    // 3. REACTION MIXER (বিক্রিয়া মিশ্রণকারী — All Reaction Types Covered)
    // ============================================================================
    enum class VisualEffectType {
        PRECIPITATE, GAS_BUBBLES, EXOTHERMIC_SPARKS, COLOR_CHANGE, FLAME_COMBUSTION
    }
    
    data class ChemicalReagent(
        val id: String,
        val formula: String,
        val nameBn: String,
        val color: Color
    )
    
    data class ChemicalReactionData(
        val reactant1Id: String,
        val reactant2Id: String,
        val typeBn: String,
        val balancedEquation: String,
        val productNameBn: String,
        val observationBn: String,
        val effectType: VisualEffectType,
        val resultLiquidColor: Color,
        val particleColor: Color
    )
    
    val labReagents = listOf(
        ChemicalReagent("HCl", "HCl", "হাইড্রোক্লোরিক অ্যাসিড", Color(0x44E0F7FA)),
        ChemicalReagent("NaOH", "NaOH", "সোডিয়াম হাইড্রোক্সাইড", Color(0x44E8F5E9)),
        ChemicalReagent("AgNO3", "AgNO₃", "সিলভার নাইট্রেট", Color(0x44F3E5F5)),
        ChemicalReagent("NaCl", "NaCl", "সোডিয়াম ক্লোরাইড", Color(0x44E1F5FE)),
        ChemicalReagent("CuSO4", "CuSO₄", "কপার সালফেট", Color(0xCC0288D1)),
        ChemicalReagent("Zn", "Zn", "জিংক ধাতু (দস্তা)", Color(0xFF90A4AE)),
        ChemicalReagent("PbNO3", "Pb(NO₃)₂", "লেড নাইট্রেট", Color(0x44FFFDE7)),
        ChemicalReagent("KI", "KI", "পটাশিয়াম আয়োডাইড", Color(0x44FFF8E1)),
        ChemicalReagent("Na2CO3", "Na₂CO₃", "সোডিয়াম কার্বনেট", Color(0x44E0F2F1)),
        ChemicalReagent("Mg", "Mg", "ম্যাগনেসিয়াম ফিতা", Color(0xFFB0BEC5)),
        ChemicalReagent("O2", "O₂", "অক্সিজেন গ্যাস", Color(0x3380D8FF)),
        ChemicalReagent("CH4", "CH₄", "মিথেন গ্যাস", Color(0x33B9F6CA)),
        ChemicalReagent("H2O2", "H₂O₂", "হাইড্রোজেন পারঅক্সাইড", Color(0x44E0F7FA)),
        ChemicalReagent("MnO2", "MnO₂", "ম্যাঙ্গানিজ ডাইঅক্সাইড (প্রভাবক)", Color(0xFF424242)),
        ChemicalReagent("NH3", "NH₃", "অ্যামোনিয়া", Color(0x44F1F8E9)),
        ChemicalReagent("FeCl3", "FeCl₃", "ফেরিক ক্লোরাইড", Color(0xCCFFA000))
    )
    
    val allReactionsDatabase = listOf(
        // 1. Neutralization (প্রশমন বিক্রিয়া)
        ChemicalReactionData(
            "HCl", "NaOH",
            "প্রশমন বিক্রিয়া (Neutralization)",
            "HCl(aq) + NaOH(aq) → NaCl(aq) + H₂O(l) + তাপ (ΔH = -57.3 kJ)",
            "সোডিয়াম ক্লোরাইড (লবণ) ও পানি",
            "অ্যাসিড ও ক্ষার পরস্পরকে প্রশমিত করে লবণ ও পানি উৎপন্ন করে এবং বিকারটি গরম হয়ে ওঠে।",
            VisualEffectType.EXOTHERMIC_SPARKS,
            Color(0x5580DEEA),
            Color(0xFFFFD740)
        ),
        // 2. Precipitation / Double Displacement (দ্বি-বিয়োজন ও অধঃক্ষেপণ)
        ChemicalReactionData(
            "AgNO3", "NaCl",
            "দ্বি-বিয়োজন / অধঃক্ষেপণ বিক্রিয়া (Precipitation)",
            "AgNO₃(aq) + NaCl(aq) → AgCl↓(s) + NaNO₃(aq)",
            "সিলভার ক্লোরাইডের সাদা অধঃক্ষেপ",
            "দ্রবণে সাথে সাথে দইয়ের মতো সাদা সিলভার ক্লোরাইডের (AgCl) অদ্রবণীয় অধঃক্ষেপ তলায় জমা হয়।",
            VisualEffectType.PRECIPITATE,
            Color(0x44CFD8DC),
            Color.White
        ),
        ChemicalReactionData(
            "AgNO3", "HCl",
            "দ্বি-বিয়োজন / অধঃক্ষেপণ বিক্রিয়া (Precipitation)",
            "AgNO₃(aq) + HCl(aq) → AgCl↓(s) + HNO₃(aq)",
            "সিলভার ক্লোরাইডের সাদা অধঃক্ষেপ",
            "হাইড্রোক্লোরিক অ্যাসিড সিলভার নাইট্রেটের সাথে বিক্রিয়া করে সাদা AgCl এর অধঃক্ষেপ ফেলে।",
            VisualEffectType.PRECIPITATE,
            Color(0x44CFD8DC),
            Color.White
        ),
        // 3. Golden Rain Precipitation (দ্বি-বিয়োজন)
        ChemicalReactionData(
            "PbNO3", "KI",
            "দ্বি-বিয়োজন বিক্রিয়া (Double Displacement)",
            "Pb(NO₃)₂(aq) + 2KI(aq) → PbI₂↓(s) + 2KNO₃(aq)",
            "লেড আয়োডাইডের উজ্জ্বল হলুদ অধঃক্ষেপ",
            "লেড নাইট্রেট ও পটাশিয়াম আয়োডাইড মিশ্রিত করলে সোনালী-হলুদ রঙের লেড আয়োডাইড (PbI₂) তলায় জমা হয়।",
            VisualEffectType.PRECIPITATE,
            Color(0x66FFF59D),
            Color(0xFFFFEA00)
        ),
        // 4. Single Displacement & Redox (প্রতিস্থাপন ও জারণ-বিজারণ)
        ChemicalReactionData(
            "CuSO4", "Zn",
            "একক প্রতিস্থাপন ও জারণ-বিজারণ (Single Displacement / Redox)",
            "Zn(s) + CuSO₄(aq) → ZnSO₄(aq) + Cu↓(s)",
            "বর্ণহীন জিংক সালফেট ও লালচে তামা (Cu)",
            "জিংক কপারকে প্রতিস্থাপন করায় নীল বর্ণের CuSO₄ দ্রবণ ধীরে ধীরে বর্ণহীন হয়ে যায় এবং নিচে লালচে তামা জমা হয়।",
            VisualEffectType.PRECIPITATE,
            Color(0x44E0F7FA),
            Color(0xFFD84315)
        ),
        // 5. Cu(OH)2 Blue Precipitate
        ChemicalReactionData(
            "CuSO4", "NaOH",
            "অধঃক্ষেপণ বিক্রিয়া (Precipitation)",
            "CuSO₄(aq) + 2NaOH(aq) → Cu(OH)₂↓(s) + Na₂SO₄(aq)",
            "কপার হাইড্রোক্সাইডের নীল অধঃক্ষেপ",
            "গাঢ় নীল জেলির মতো কপার (II) হাইড্রোক্সাইডের অধঃক্ষেপ উৎপন্ন হয়।",
            VisualEffectType.PRECIPITATE,
            Color(0x8829B6F6),
            Color(0xFF00B0FF)
        ),
        // 6. Gas Evolution (গ্যাস উৎপন্নকারী বিক্রিয়া)
        ChemicalReactionData(
            "Na2CO3", "HCl",
            "গ্যাস উৎপাদনকারী বিক্রিয়া (Gas Evolution)",
            "Na₂CO₃(aq) + 2HCl(aq) → 2NaCl(aq) + H₂O(l) + CO₂↑(g)",
            "কার্বন ডাইঅক্সাইড গ্যাস (CO₂) ও লবণ",
            "তীব্র বুদবুদ আকারে বর্ণহীন কার্বন ডাইঅক্সাইড (CO₂) গ্যাস নির্গত হয় যা চুনের পানিকে ঘোলা করে।",
            VisualEffectType.GAS_BUBBLES,
            Color(0x55B2EBF2),
            Color.White
        ),
        // 7. Hydrogen Gas Evolution (ধাতু + অ্যাসিড প্রতিস্থাপন)
        ChemicalReactionData(
            "Zn", "HCl",
            "প্রতিস্থাপন বিক্রিয়া (Single Displacement)",
            "Zn(s) + 2HCl(aq) → ZnCl₂(aq) + H₂↑(g)",
            "হাইড্রোজেন গ্যাস (H₂) ও জিংক ক্লোরাইড",
            "জিংক ধাতু অ্যাসিডের হাইড্রোজেনকে প্রতিস্থাপন করে এবং প্রচুর হাইড্রোজেন গ্যাসের বুদবুদ ওঠে।",
            VisualEffectType.GAS_BUBBLES,
            Color(0x55CFD8DC),
            Color(0xFF80D8FF)
        ),
        // 8. Combination / Synthesis (সংযোজন ও দহন বিক্রিয়া)
        ChemicalReactionData(
            "Mg", "O2",
            "সংযোজন ও দহন বিক্রিয়া (Combination / Synthesis)",
            "2Mg(s) + O₂(g) → 2MgO(s) + উজ্জ্বল সাদা আলো",
            "ম্যাগনেসিয়াম অক্সাইড (সাদা চূর্ণ)",
            "ম্যাগনেসিয়াম ফিতা অক্সিজেনে চোখ ধাঁধানো উজ্জ্বল সাদা আলোসহ পুড়ে সাদা ম্যাগনেসিয়াম অক্সাইড তৈরি করে।",
            VisualEffectType.FLAME_COMBUSTION,
            Color(0x66ECEFF1),
            Color.White
        ),
        // 9. Combination (সংযোজন: NH3 + HCl)
        ChemicalReactionData(
            "NH3", "HCl",
            "সংযোজন বিক্রিয়া (Combination Reaction)",
            "NH₃(g) + HCl(g) → NH₄Cl(s) (সাদা ধোঁয়া)",
            "অ্যামোনিয়াম ক্লোরাইড (NH₄Cl)",
            "দুটি বর্ণহীন গ্যাস পরস্পর যুক্ত হয়ে ঘন সাদা অ্যামোনিয়াম ক্লোরাইডের ধোঁয়া ও সূক্ষ্ম কণা সৃষ্টি করে।",
            VisualEffectType.GAS_BUBBLES,
            Color(0x88ECEFF1),
            Color.White
        ),
        // 10. Combustion (দহন বিক্রিয়া)
        ChemicalReactionData(
            "CH4", "O2",
            "দহন বিক্রিয়া (Combustion Reaction)",
            "CH₄(g) + 2O₂(g) → CO₂(g) + 2H₂O(g) + তাপ ও আলো",
            "কার্বন ডাইঅক্সাইড, জলীয় বাষ্প ও তাপশক্তি",
            "মিথেন গ্যাস অক্সিজেনের উপস্থিতিতে নীলচে-হলুদ শিখায় পূর্ণ দহন ঘটে প্রচুর তাপ উৎপন্ন করে।",
            VisualEffectType.FLAME_COMBUSTION,
            Color(0x55FFAB40),
            Color(0xFFFF6D00)
        ),
        // 11. Catalytic Decomposition (বিয়োজন বিক্রিয়া)
        ChemicalReactionData(
            "H2O2", "MnO2",
            "বিয়োজন বিক্রিয়া (Catalytic Decomposition)",
            "2H₂O₂(aq) --(MnO₂)--> 2H₂O(l) + O₂↑(g)",
            "অক্সিজেন গ্যাস ও পানি",
            "ম্যাঙ্গানিজ ডাইঅক্সাইড প্রভাবকের উপস্থিতিতে হাইড্রোজেন পারঅক্সাইড দ্রুত বিয়োজিত হয়ে অক্সিজেন গ্যাসের বুদবুদ তোলে।",
            VisualEffectType.GAS_BUBBLES,
            Color(0x6690A4AE),
            Color(0xFF40C4FF)
        ),
        // 12. Complex Ion / Color Change (বর্ণ পরিবর্তন ও জটিল যৌগ)
        ChemicalReactionData(
            "CuSO4", "NH3",
            "জটিল আয়ন গঠন বিক্রিয়া (Complexation)",
            "CuSO₄(aq) + 4NH₃(aq) → [Cu(NH₃)₄]SO₄(aq)",
            "টেট্রাঅ্যামিন কপার(II) সালফেট (গাঢ় নীল)",
            "হালকা নীল কপার সালফেট দ্রবণে অ্যামোনিয়া যোগ করলে তা চমৎকার গাঢ় রাজকীয় নীল বর্ণে পরিবর্তিত হয়।",
            VisualEffectType.COLOR_CHANGE,
            Color(0xEE1A237E),
            Color(0xFF536DFE)
        ),
        // 13. Reddish-brown Precipitate (FeCl3 + NaOH)
        ChemicalReactionData(
            "FeCl3", "NaOH",
            "দ্বি-বিয়োজন / অধঃক্ষেপণ (Precipitation)",
            "FeCl₃(aq) + 3NaOH(aq) → Fe(OH)₃↓(s) + 3NaCl(aq)",
            "ফেরিক হাইড্রোক্সাইডের লালচে-বাদামী অধঃক্ষেপ",
            "হলুদ ফেরিক ক্লোরাইড দ্রবণে ক্ষার যোগ করলে সাথে সাথে লালচে-বাদামী Fe(OH)₃ এর অধঃক্ষেপ পড়ে।",
            VisualEffectType.PRECIPITATE,
            Color(0x888D6E63),
            Color(0xFFBF360C)
        )
    )
    
    @Composable
    fun ReactionMixerScreen() {
        var selectedReagent1 by remember { mutableStateOf(labReagents[0]) } // HCl
        var selectedReagent2 by remember { mutableStateOf(labReagents[1]) } // NaOH
    
        // Find matching reaction (order-independent)
        val matchedReaction = remember(selectedReagent1, selectedReagent2) {
            allReactionsDatabase.find {
                (it.reactant1Id == selectedReagent1.id && it.reactant2Id == selectedReagent2.id) ||
                        (it.reactant1Id == selectedReagent2.id && it.reactant2Id == selectedReagent1.id)
            }
        }
    
        // Compatible partners for selectedReagent1 so user knows which combinations react
        val compatiblePartnerIds = remember(selectedReagent1) {
            allReactionsDatabase.mapNotNull {
                when (selectedReagent1.id) {
                    it.reactant1Id -> it.reactant2Id
                    it.reactant2Id -> it.reactant1Id
                    else -> null
                }
            }.toSet()
        }
    
        val infiniteTransition = rememberInfiniteTransition(label = "reactionAnim")
        val animProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
            label = "particles"
        )
    
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quick Preset Selector for All Reaction Types
            Text(
                "সকল প্রকার বিক্রিয়ার তালিকা (ট্যাপ করে সরাসরি দেখুন):",
                fontSize = 12.sp,
                color = AccentCyan,
                fontWeight = FontWeight.Bold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allReactionsDatabase) { rxn ->
                    val isCurrent = matchedReaction == rxn
                    Surface(
                        color = if (isCurrent) AccentCyan.copy(alpha = 0.25f) else CardBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (isCurrent) AccentCyan else Color(0xFF2D3748),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedReagent1 = labReagents.first { it.id == rxn.reactant1Id }
                                selectedReagent2 = labReagents.first { it.id == rxn.reactant2Id }
                            }
                    ) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(rxn.typeBn, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentAmber)
                            Text("${rxn.reactant1Id} + ${rxn.reactant2Id}", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            }
    
            // Animated Reaction Beaker Canvas
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1525)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .border(1.dp, Color(0xFF26324B), RoundedCornerShape(16.dp))
            ) {
                Box(Modifier.fillMaxSize()) {
                    val beakerLiquidColor by animateColorAsState(
                        targetValue = matchedReaction?.resultLiquidColor ?: Color(0x4490A4AE),
                        animationSpec = tween(700),
                        label = "beakerLiquid"
                    )
    
                    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        val cx = size.width / 2
                        val beakerW = 130.dp.toPx()
                        val beakerH = 145.dp.toPx()
                        val left = cx - beakerW / 2
                        val right = cx + beakerW / 2
                        val bottom = size.height - 14.dp.toPx()
                        val top = bottom - beakerH
                        val liquidTop = top + beakerH * 0.32f
    
                        // Beaker Liquid
                        drawRoundRect(
                            color = beakerLiquidColor,
                            topLeft = Offset(left + 3.dp.toPx(), liquidTop),
                            size = Size(beakerW - 6.dp.toPx(), bottom - liquidTop),
                            cornerRadius = CornerRadius(8.dp.toPx())
                        )
    
                        // Animated Reaction Particles inside Beaker
                        matchedReaction?.let { rxn ->
                            when (rxn.effectType) {
                                VisualEffectType.GAS_BUBBLES -> {
                                    for (i in 0 until 18) {
                                        val seed = (i * 37) % 100 / 100f
                                        val cycle = (animProgress + seed) % 1f
                                        val bx = left + 16.dp.toPx() + ((i * 23) % 85) / 85f * (beakerW - 32.dp.toPx())
                                        val by = bottom - 10.dp.toPx() - cycle * (bottom - liquidTop + 15.dp.toPx())
                                        drawCircle(
                                            color = rxn.particleColor.copy(alpha = 1f - cycle * 0.6f),
                                            radius = (3 + (i % 4)).dp.toPx(),
                                            center = Offset(bx, by),
                                            style = Stroke(width = 1.5.dp.toPx())
                                        )
                                    }
                                }
                                VisualEffectType.PRECIPITATE -> {
                                    // Falling & settled precipitate layer
                                    drawRoundRect(
                                        color = rxn.particleColor.copy(alpha = 0.85f),
                                        topLeft = Offset(left + 6.dp.toPx(), bottom - 18.dp.toPx()),
                                        size = Size(beakerW - 12.dp.toPx(), 16.dp.toPx()),
                                        cornerRadius = CornerRadius(6.dp.toPx())
                                    )
                                    for (i in 0 until 20) {
                                        val seed = (i * 19) % 100 / 100f
                                        val cycle = (animProgress + seed) % 1f
                                        val px = left + 14.dp.toPx() + ((i * 31) % 90) / 90f * (beakerW - 28.dp.toPx())
                                        val py = liquidTop + 10.dp.toPx() + cycle * (bottom - liquidTop - 22.dp.toPx())
                                        drawCircle(
                                            color = rxn.particleColor,
                                            radius = 3.5.dp.toPx(),
                                            center = Offset(px, py)
                                        )
                                    }
                                }
                                VisualEffectType.EXOTHERMIC_SPARKS, VisualEffectType.COLOR_CHANGE -> {
                                    for (i in 0 until 14) {
                                        val angle = (i * 25.7f + animProgress * 360f) * (PI / 180f)
                                        val r = (15 + (i % 4) * 10).dp.toPx() * sin(animProgress * PI).toFloat()
                                        val sx = cx + r * cos(angle).toFloat()
                                        val sy = (liquidTop + bottom) / 2 + r * sin(angle).toFloat()
                                        drawCircle(
                                            color = rxn.particleColor,
                                            radius = 4.dp.toPx(),
                                            center = Offset(sx, sy)
                                        )
                                    }
                                }
                                VisualEffectType.FLAME_COMBUSTION -> {
                                    for (i in 0 until 16) {
                                        val cycle = (animProgress + i * 0.07f) % 1f
                                        val fx = cx + sin((cycle * 6 + i).toDouble()).toFloat() * 24.dp.toPx()
                                        val fy = bottom - 20.dp.toPx() - cycle * 95.dp.toPx()
                                        drawCircle(
                                            color = if (i % 2 == 0) rxn.particleColor else Color.White,
                                            radius = ((1f - cycle) * 14).dp.toPx().coerceAtLeast(2f),
                                            center = Offset(fx, fy)
                                        )
                                    }
                                }
                            }
                        }
    
                        // Beaker Glass Outline & Graduation ticks
                        val glassPath = Path().apply {
                            moveTo(left - 6.dp.toPx(), top)
                            lineTo(left, top + 8.dp.toPx())
                            lineTo(left, bottom)
                            lineTo(right, bottom)
                            lineTo(right, top + 8.dp.toPx())
                            lineTo(right + 6.dp.toPx(), top)
                        }
                        drawPath(
                            glassPath,
                            color = Color.White,
                            style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round)
                        )
                    }
    
                    // Overlay Reactant Badges
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BadgeBox(selectedReagent1.formula, selectedReagent1.nameBn, AccentCyan)
                        Text("  +  ", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                        BadgeBox(selectedReagent2.formula, selectedReagent2.nameBn, AccentGreen)
                    }
                }
            }
    
            // Reaction Equation & Explanation Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    if (matchedReaction != null) {
                        Text(
                            "বিক্রিয়ার ধরন: ${matchedReaction.typeBn}",
                            color = AccentAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = Color(0xFF0B0F19),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                matchedReaction.balancedEquation,
                                color = AccentCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "উৎপন্ন পদার্থ: ${matchedReaction.productNameBn}",
                            color = AccentGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "পর্যবেক্ষণ: ${matchedReaction.observationBn}",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    } else {
                        Text(
                            "কোনো দৃশ্যমান বিক্রিয়া ঘটেনি (No Visible Reaction)",
                            color = AccentPink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            "২য় বিকারক হিসেবে সবুজ বর্ডারযুক্ত রাসায়নিক পদার্থগুলোর যেকোনো একটি নির্বাচন করুন।",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
    
            // Chemical Selector 1 & 2
            Text("১ম বিকারক নির্বাচন করুন:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(labReagents) { r ->
                    val isSelected = selectedReagent1.id == r.id
                    ReagentChip(
                        reagent = r,
                        isSelected = isSelected,
                        isCompatible = false,
                        onClick = {
                            selectedReagent1 = r
                            // Auto-select a compatible second reagent if available
                            val firstPartner = allReactionsDatabase.firstNotNullOfOrNull {
                                when (r.id) {
                                    it.reactant1Id -> it.reactant2Id
                                    it.reactant2Id -> it.reactant1Id
                                    else -> null
                                }
                            }
                            if (firstPartner != null) {
                                selectedReagent2 = labReagents.first { it.id == firstPartner }
                            }
                        }
                    )
                }
            }
    
            Text(
                "২য় বিকারক নির্বাচন করুন (সবুজ চিহ্নিতগুলো সক্রিয় বিক্রিয়া করবে):",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(labReagents) { r ->
                    val isSelected = selectedReagent2.id == r.id
                    val isCompatible = compatiblePartnerIds.contains(r.id)
                    ReagentChip(
                        reagent = r,
                        isSelected = isSelected,
                        isCompatible = isCompatible,
                        onClick = { selectedReagent2 = r }
                    )
                }
            }
        }
    }
    
    @Composable
    fun BadgeBox(formula: String, nameBn: String, color: Color) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(color.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .border(1.dp, color, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(formula, fontWeight = FontWeight.Bold, color = color, fontSize = 13.sp)
            Text(nameBn, color = Color.White, fontSize = 10.sp)
        }
    }
    
    @Composable
    fun ReagentChip(
        reagent: ChemicalReagent,
        isSelected: Boolean,
        isCompatible: Boolean,
        onClick: () -> Unit
    ) {
        val borderColor = when {
            isSelected -> AccentCyan
            isCompatible -> AccentGreen
            else -> Color(0xFF2D3748)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(105.dp)
                .background(
                    if (isSelected) AccentCyan.copy(alpha = 0.2f) else CardBg,
                    RoundedCornerShape(10.dp)
                )
                .border(if (isSelected || isCompatible) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(8.dp)
        ) {
            Text(reagent.formula, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
            Text(
                reagent.nameBn,
                fontSize = 10.sp,
                color = Color.LightGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    
    // ============================================================================
    // 4. FLAME TEST LAB (শিখা পরীক্ষা)
    // ============================================================================
    data class MetalSaltFlame(
        val formula: String,
        val metalIon: String,
        val saltNameBn: String,
        val flameColorNameBn: String,
        val outerColor: Color,
        val innerColor: Color,
        val wavelengthNm: Int,
        val descriptionBn: String
    )
    
    val flameTestSalts = listOf(
        MetalSaltFlame("NaCl", "Na⁺", "সোডিয়াম ক্লোরাইড", "সোনালী হলুদ (Golden Yellow)", Color(0xFFFFB300), Color(0xFFFFF176), 589, "সোডিয়াম আয়ন বুনসেন বার্নারের শিখায় ৫৮৯ nm তরঙ্গদৈর্ঘ্যে তীব্র সোনালী হলুদ বর্ণ প্রদর্শন করে।"),
        MetalSaltFlame("KCl", "K⁺", "পটাশিয়াম ক্লোরাইড", "হালকা বেগুনি / লাইলাক (Lilac)", Color(0xFFAB47BC), Color(0xFFE1BEE7), 404, "পটাশিয়াম লবণ শিখা পরীক্ষায় কোমল বেগুনি (Lilac) বর্ণ দেয়। নীল কোবাল্ট কাঁচ দিয়ে দেখলে এটি আরও স্পষ্ট হয়।"),
        MetalSaltFlame("LiCl", "Li⁺", "লিথিয়াম ক্লোরাইড", "গাঢ় লাল / কারমাইন (Crimson Red)", Color(0xFFD50000), Color(0xFFFF8A80), 670, "লিথিয়াম আয়নের ইলেকট্রন উচ্চ শক্তিস্তর থেকে ফিরে আসার সময় ৬৭০ nm তরঙ্গদৈর্ঘ্যে উজ্জ্বল কারমাইন লাল আলো বিকিরণ করে।"),
        MetalSaltFlame("CaCl₂", "Ca²⁺", "ক্যালসিয়াম ক্লোরাইড", "ইটের মতো লাল (Brick Red)", Color(0xFFFF3D00), Color(0xFFFFAB91), 622, "ক্যালসিয়াম লবণ শিখায় ইটের মতো কমলা-লাল (Brick Red) বর্ণ সৃষ্টি করে।"),
        MetalSaltFlame("SrCl₂", "Sr²⁺", "স্ট্রনশিয়াম ক্লোরাইড", "উজ্জ্বল লাল (Scarlet Red)", Color(0xFFFF1744), Color(0xFFFF80AB), 650, "স্ট্রনশিয়াম লবণ আতশবাজিতে এবং সংকেত আলোতে উজ্জ্বল রক্তলাল শিখা তৈরিতে ব্যবহৃত হয়।"),
        MetalSaltFlame("BaCl₂", "Ba²⁺", "বেরিয়াম ক্লোরাইড", "আপেল সবুজ (Apple Green)", Color(0xFF76FF03), Color(0xFFCCFF90), 524, "বেরিয়াম আয়ন শিখা পরীক্ষায় চমৎকার হালকা আপেল সবুজ (Apple Green) বর্ণ প্রদর্শন করে।"),
        MetalSaltFlame("CuCl₂", "Cu²⁺", "কপার (II) ক্লোরাইড", "নীলাভ সবুজ (Blue-Green)", Color(0xFF00E5FF), Color(0xFF69F0AE), 515, "কপার লবণ শিখায় ধরলে উজ্জ্বল নীলাভ-সবুজ (Emerald Blue-Green) শিখা দেখা যায়।"),
        MetalSaltFlame("H₃BO₃", "B³⁺", "বোরিক অ্যাসিড (বোরন)", "উজ্জ্বল সবুজ (Bright Green)", Color(0xFF00E676), Color(0xFFB9F6CA), 535, "বোরন যৌগ শিখায় উজ্জ্বল সবুজ বর্ণ দেয়।"),
        MetalSaltFlame("CsCl", "Cs⁺", "সিজিয়াম ক্লোরাইড", "নীলচে বেগুনি (Blue-Violet)", Color(0xFF536DFE), Color(0xFFB388FF), 455, "সিজিয়াম শিখায় আকাশী নীল বা নীলচে-বেগুনি বর্ণ তৈরি করে (ল্যাটিন Caesius অর্থ আকাশী নীল)।"),
        MetalSaltFlame("Pb(NO₃)₂", "Pb²⁺", "লেড নাইট্রেট", "নীলাভ সাদা (Bluish-White)", Color(0xFF90CAF9), Color(0xFFFFFFFF), 415, "সীসা (Lead) লবণ শিখা পরীক্ষায় ফ্যাকাসে নীলাভ-সাদা শিখা প্রদর্শন করে।")
    )
    
    @Composable
    fun FlameTestScreen() {
        var selectedSalt by remember { mutableStateOf(flameTestSalts[0]) }
        var wireInserted by remember { mutableStateOf(true) }
    
        val infiniteTransition = rememberInfiniteTransition(label = "flame")
        val flicker by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
            label = "flicker"
        )
    
        val animatedOuter by animateColorAsState(
            targetValue = if (wireInserted) selectedSalt.outerColor else Color(0xFF1976D2),
            animationSpec = tween(500),
            label = "outerFlame"
        )
        val animatedInner by animateColorAsState(
            targetValue = if (wireInserted) selectedSalt.innerColor else Color(0xFF80D8FF),
            animationSpec = tween(500),
            label = "innerFlame"
        )
    
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Animated Bunsen Burner Canvas
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .border(1.dp, Color(0xFF26324B), RoundedCornerShape(16.dp))
            ) {
                Box(Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2
                        val burnerTop = size.height * 0.72f
                        val burnerBottom = size.height
    
                        // Ambient Glow behind flame
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(animatedOuter.copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(cx, burnerTop - 75.dp.toPx()),
                                radius = 120.dp.toPx()
                            ),
                            center = Offset(cx, burnerTop - 75.dp.toPx()),
                            radius = 120.dp.toPx()
                        )
    
                        // Multi-layered procedural flickering flame
                        for (layer in 3 downTo 0) {
                            val scale = 0.45f + layer * 0.22f
                            val flameH = (135.dp.toPx() * scale) + sin(flicker + layer) * 8.dp.toPx()
                            val flameW = (46.dp.toPx() * scale) + cos(flicker * 1.5f + layer) * 4.dp.toPx()
                            val tipOffsetX = sin(flicker * 2f + layer) * 10.dp.toPx()
    
                            val flamePath = Path().apply {
                                moveTo(cx - flameW * 0.45f, burnerTop)
                                cubicTo(
                                    cx - flameW * 1.2f, burnerTop - flameH * 0.35f,
                                    cx - flameW * 0.5f + tipOffsetX, burnerTop - flameH * 0.75f,
                                    cx + tipOffsetX, burnerTop - flameH
                                )
                                cubicTo(
                                    cx + flameW * 0.5f + tipOffsetX, burnerTop - flameH * 0.75f,
                                    cx + flameW * 1.2f, burnerTop - flameH * 0.35f,
                                    cx + flameW * 0.45f, burnerTop
                                )
                                close()
                            }
    
                            val layerColor = when (layer) {
                                3 -> animatedOuter.copy(alpha = 0.4f)
                                2 -> animatedOuter.copy(alpha = 0.75f)
                                1 -> animatedInner.copy(alpha = 0.9f)
                                else -> Color.White.copy(alpha = 0.9f)
                            }
                            drawPath(flamePath, color = layerColor)
                        }
    
                        // Platinum Wire Loop holding the salt sample
                        if (wireInserted) {
                            val loopX = cx + 4.dp.toPx()
                            val loopY = burnerTop - 52.dp.toPx()
                            drawLine(
                                color = Color.LightGray,
                                start = Offset(size.width * 0.85f, burnerTop - 20.dp.toPx()),
                                end = Offset(loopX, loopY),
                                strokeWidth = 3.dp.toPx()
                            )
                            drawCircle(
                                color = selectedSalt.outerColor,
                                radius = 6.dp.toPx(),
                                center = Offset(loopX, loopY)
                            )
                        }
    
                        // Bunsen Burner Barrel & Base
                        drawRect(
                            color = Color(0xFF546E7A),
                            topLeft = Offset(cx - 12.dp.toPx(), burnerTop),
                            size = Size(24.dp.toPx(), burnerBottom - burnerTop - 14.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF37474F),
                            topLeft = Offset(cx - 42.dp.toPx(), burnerBottom - 16.dp.toPx()),
                            size = Size(84.dp.toPx(), 16.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx())
                        )
                    }
    
                    // Toggle Platinum Wire Button
                    Button(
                        onClick = { wireInserted = !wireInserted },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (wireInserted) AccentPink else AccentCyan
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            if (wireInserted) "প্লাটিনাম তার সরান" else "শিখায় লবণ ধরুন",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
    
            // Selected Salt Details & Emission Wavelength Spectrum Bar
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${selectedSalt.saltNameBn} (${selectedSalt.formula})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = selectedSalt.outerColor
                        )
                        Text(
                            "আয়ন: ${selectedSalt.metalIon}",
                            fontWeight = FontWeight.Bold,
                            color = AccentCyan,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "শিখার বর্ণ: ${selectedSalt.flameColorNameBn} | প্রধান তরঙ্গদৈর্ঘ্য: ~${selectedSalt.wavelengthNm} nm",
                        fontSize = 13.sp,
                        color = AccentAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(selectedSalt.descriptionBn, fontSize = 12.sp, color = Color.LightGray)
    
                    Spacer(Modifier.height(8.dp))
                    Text("দৃশ্যমান বর্ণালী (Visible Emission Spectrum 400nm - 700nm):", fontSize = 11.sp, color = Color.Gray)
                    Spacer(Modifier.height(4.dp))
    
                    // Spectrum Bar with Wavelength Marker
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF7B1FA2), // 400nm Violet
                                    Color(0xFF1976D2), // 450nm Blue
                                    Color(0xFF00E5FF), // 490nm Cyan
                                    Color(0xFF00E676), // 530nm Green
                                    Color(0xFFFFEE58), // 580nm Yellow
                                    Color(0xFFFF6D00), // 620nm Orange
                                    Color(0xFFD50000)  // 700nm Red
                                )
                            )
                        )
                        val markerPos = ((selectedSalt.wavelengthNm - 400f) / 300f).coerceIn(0.02f, 0.98f) * size.width
                        drawLine(
                            color = Color.White,
                            start = Offset(markerPos, 0f),
                            end = Offset(markerPos, size.height),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                }
            }
    
            // Salt Selector Grid
            Text("ধাতব লবণ নির্বাচন করুন:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(flameTestSalts) { salt ->
                    val isSelected = selectedSalt.formula == salt.formula
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) salt.outerColor.copy(alpha = 0.25f) else CardBg
                        ),
                        modifier = Modifier
                            .width(120.dp)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) salt.outerColor else Color(0xFF2D3748),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedSalt = salt
                                wireInserted = true
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(salt.outerColor, CircleShape)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(salt.formula, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                            Text(
                                salt.saltNameBn,
                                fontSize = 10.sp,
                                color = Color.LightGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
    
    // ============================================================================
    // 5. 3D MOLECULE VIEWER + LIVE INTERNET FETCH (PubChem & Wikipedia Free APIs)
    // ============================================================================
    data class Atom3D(
        val id: Int,
        val element: String,
        val x: Float,
        val y: Float,
        val z: Float,
        val color: Color,
        val radiusDp: Float
    )
    
    data class Bond3D(
        val atomIndex1: Int,
        val atomIndex2: Int,
        val order: Int = 1
    )
    
    data class MoleculeModel(
        val nameBn: String,
        val queryNameEn: String,
        val formula: String,
        val geometryBn: String,
        val bondAngle: String,
        val molarMass: String,
        val descriptionBn: String,
        val atoms: List<Atom3D>,
        val bonds: List<Bond3D>,
        val iupacName: String = ""
    )
    
    fun atomElementInfo(atomicNumberOrSymbol: String): Triple<String, Color, Float> {
        return when (atomicNumberOrSymbol.uppercase()) {
            "1", "H" -> Triple("H", Color(0xFFFFFFFF), 12f)
            "6", "C" -> Triple("C", Color(0xFF546E7A), 18f)
            "7", "N" -> Triple("N", Color(0xFF2979FF), 17f)
            "8", "O" -> Triple("O", Color(0xFFFF1744), 17f)
            "9", "F" -> Triple("F", Color(0xFF00E676), 15f)
            "15", "P" -> Triple("P", Color(0xFFFF9100), 19f)
            "16", "S" -> Triple("S", Color(0xFFFFEA00), 19f)
            "17", "CL" -> Triple("Cl", Color(0xFF00E676), 19f)
            "35", "BR" -> Triple("Br", Color(0xFFD84315), 20f)
            else -> Triple(atomicNumberOrSymbol, Color(0xFFAB47BC), 17f)
        }
    }
    
    val builtInMolecules = listOf(
        MoleculeModel(
            nameBn = "পানি (Water)",
            queryNameEn = "water",
            formula = "H₂O",
            geometryBn = "কৌণিক বা V-আকৃতি (Bent)",
            bondAngle = "104.5°",
            molarMass = "18.015 g/mol",
            descriptionBn = "পানির অণুতে একটি অক্সিজেন পরমাণু দুটি হাইড্রোজেন পরমাণুর সাথে সমযোজী বন্ধনে যুক্ত থাকে। মুক্তজোড় ইলেকট্রনের কারণে এর বন্ধন কোণ ১০৪.৫°।",
            atoms = listOf(
                Atom3D(0, "O", 0f, 0f, 0f, Color(0xFFFF1744), 22f),
                Atom3D(1, "H", -0.95f, -0.6f, 0f, Color.White, 14f),
                Atom3D(2, "H", 0.95f, -0.6f, 0f, Color.White, 14f)
            ),
            bonds = listOf(Bond3D(0, 1, 1), Bond3D(0, 2, 1))
        ),
        MoleculeModel(
            nameBn = "মিথেন (Methane)",
            queryNameEn = "methane",
            formula = "CH₄",
            geometryBn = "চতুস্তলকীয় (Tetrahedral)",
            bondAngle = "109.5°",
            molarMass = "16.04 g/mol",
            descriptionBn = "প্রাকৃতিক গ্যাসের প্রধান উপাদান মিথেন। কেন্দ্রে একটি কার্বন পরমাণু চারটি হাইড্রোজেনের সাথে চতুস্তলকীয়ভাবে যুক্ত।",
            atoms = listOf(
                Atom3D(0, "C", 0f, 0f, 0f, Color(0xFF78909C), 21f),
                Atom3D(1, "H", 0f, -1.1f, 0f, Color.White, 14f),
                Atom3D(2, "H", 1.0f, 0.38f, 0f, Color.White, 14f),
                Atom3D(3, "H", -0.5f, 0.38f, 0.88f, Color.White, 14f),
                Atom3D(4, "H", -0.5f, 0.38f, -0.88f, Color.White, 14f)
            ),
            bonds = listOf(Bond3D(0, 1, 1), Bond3D(0, 2, 1), Bond3D(0, 3, 1), Bond3D(0, 4, 1))
        ),
        MoleculeModel(
            nameBn = "কার্বন ডাইঅক্সাইড (Carbon Dioxide)",
            queryNameEn = "carbon dioxide",
            formula = "CO₂",
            geometryBn = "সরলরৈখিক (Linear)",
            bondAngle = "180°",
            molarMass = "44.01 g/mol",
            descriptionBn = "কার্বন ডাইঅক্সাইডে কার্বন পরমাণুটি দুটি অক্সিজেন পরমাণুর সাথে দ্বিবন্ধন (O=C=O) দ্বারা ১৮০° কোণে সরলরেখায় যুক্ত থাকে।",
            atoms = listOf(
                Atom3D(0, "C", 0f, 0f, 0f, Color(0xFF78909C), 20f),
                Atom3D(1, "O", -1.25f, 0f, 0f, Color(0xFFFF1744), 19f),
                Atom3D(2, "O", 1.25f, 0f, 0f, Color(0xFFFF1744), 19f)
            ),
            bonds = listOf(Bond3D(0, 1, 2), Bond3D(0, 2, 2))
        ),
        MoleculeModel(
            nameBn = "অ্যামোনিয়া (Ammonia)",
            queryNameEn = "ammonia",
            queryNameEn.let { "NH₃" },
            geometryBn = "ত্রিকোণাকার পিরামিডীয় (Trigonal Pyramidal)",
            bondAngle = "107°",
            molarMass = "17.031 g/mol",
            descriptionBn = "নাইট্রোজেন পরমাণুতে একজোড়া মুক্ত ইলেকট্রন থাকায় এর আকৃতি পিরামিডের মতো এবং বন্ধন কোণ ১০৭°।",
            atoms = listOf(
                Atom3D(0, "N", 0f, -0.25f, 0f, Color(0xFF2979FF), 21f),
                Atom3D(1, "H", 0.94f, 0.35f, 0f, Color.White, 14f),
                Atom3D(2, "H", -0.47f, 0.35f, 0.81f, Color.White, 14f),
                Atom3D(3, "H", -0.47f, 0.35f, -0.81f, Color.White, 14f)
            ),
            bonds = listOf(Bond3D(0, 1, 1), Bond3D(0, 2, 1), Bond3D(0, 3, 1))
        ),
        MoleculeModel(
            nameBn = "বেনজিন (Benzene)",
            queryNameEn = "benzene",
            formula = "C₆H₆",
            geometryBn = "সমতলীয় ষড়ভুজাকার (Planar Hexagonal)",
            bondAngle = "120°",
            molarMass = "78.11 g/mol",
            descriptionBn = "বেনজিন একটি অ্যারোমেটিক হাইড্রোকার্বন যাতে ৬টি কার্বন পরমাণু একান্তর দ্বিবন্ধনসহ ষড়ভুজাকারে বলয় গঠন করে।",
            atoms = buildList {
                for (i in 0 until 6) {
                    val a = i * PI / 3
                    add(Atom3D(i, "C", (1.1f * cos(a)).toFloat(), (1.1f * sin(a)).toFloat(), 0f, Color(0xFF78909C), 17f))
                }
                for (i in 0 until 6) {
                    val a = i * PI / 3
                    add(Atom3D(i + 6, "H", (1.9f * cos(a)).toFloat(), (1.9f * sin(a)).toFloat(), 0f, Color.White, 12f))
                }
            },
            bonds = buildList {
                for (i in 0 until 6) {
                    add(Bond3D(i, (i + 1) % 6, if (i % 2 == 0) 2 else 1))
                    add(Bond3D(i, i + 6, 1))
                }
            }
        ),
        MoleculeModel(
            nameBn = "ইথানল (Ethanol)",
            queryNameEn = "ethanol",
            formula = "C₂H₅OH",
            geometryBn = "চতুস্তলকীয় কার্বন শিকল",
            bondAngle = "109.5°",
            molarMass = "46.07 g/mol",
            descriptionBn = "ইথানল একটি জৈব অ্যালকোহল যা জীবাণুনাশক, দ্রাবক এবং জৈব জ্বালানি হিসেবে ব্যাপকভাবে ব্যবহৃত হয়।",
            atoms = listOf(
                Atom3D(0, "C", -0.8f, 0f, 0f, Color(0xFF78909C), 19f),
                Atom3D(1, "C", 0.5f, 0.3f, 0f, Color(0xFF78909C), 19f),
                Atom3D(2, "O", 1.4f, -0.6f, 0f, Color(0xFFFF1744), 18f),
                Atom3D(3, "H", 2.1f, -0.2f, 0f, Color.White, 13f),
                Atom3D(4, "H", -1.4f, 0.8f, 0f, Color.White, 13f),
                Atom3D(5, "H", -1.1f, -0.6f, 0.8f, Color.White, 13f),
                Atom3D(6, "H", -1.1f, -0.6f, -0.8f, Color.White, 13f),
                Atom3D(7, "H", 0.7f, 0.9f, 0.8f, Color.White, 13f),
                Atom3D(8, "H", 0.7f, 0.9f, -0.8f, Color.White, 13f)
            ),
            bonds = listOf(
                Bond3D(0, 1, 1), Bond3D(1, 2, 1), Bond3D(2, 3, 1),
                Bond3D(0, 4, 1), Bond3D(0, 5, 1), Bond3D(0, 6, 1),
                Bond3D(1, 7, 1), Bond3D(1, 8, 1)
            )
        )
    )
    
    // Live Internet Fetcher from PubChem REST API + Wikipedia REST API
    suspend fun fetchMoleculeFromInternet(query: String): Result<MoleculeModel> = withContext(Dispatchers.IO) {
        try {
            val cleanQuery = URLEncoder.encode(query.trim(), "UTF-8")
    
            // 1. Fetch Properties (Formula, MolecularWeight, IUPACName) from PubChem
            val propUrl = "https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/$cleanQuery/property/MolecularFormula,MolecularWeight,IUPACName/JSON"
            val propJsonStr = httpGet(propUrl)
            val propObj = JSONObject(propJsonStr)
                .getJSONObject("PropertyTable")
                .getJSONArray("Properties")
                .getJSONObject(0)
    
            val formula = propObj.optString("MolecularFormula", query)
            val weight = propObj.optString("MolecularWeight", "N/A") + " g/mol"
            val iupac = propObj.optString("IUPACName", query)
    
            // 2. Fetch 3D (or fallback 2D) Atomic Coordinates & Bonds from PubChem
            val recordJsonStr = try {
                httpGet("https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/$cleanQuery/JSON?record_type=3d")
            } catch (_: Exception) {
                httpGet("https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/$cleanQuery/JSON")
            }
    
            val compound = JSONObject(recordJsonStr)
                .getJSONArray("PC_Compounds")
                .getJSONObject(0)
    
            val atomsObj = compound.getJSONObject("atoms")
            val aidArray = atomsObj.getJSONArray("aid")
            val elemArray = atomsObj.getJSONArray("element")
    
            val conformer = compound.getJSONArray("coords")
                .getJSONObject(0)
                .getJSONArray("conformers")
                .getJSONObject(0)
    
            val xArr = conformer.getJSONArray("x")
            val yArr = conformer.getJSONArray("y")
            val zArr = conformer.optJSONArray("z")
    
            val aidToIndex = mutableMapOf<Int, Int>()
            val parsedAtoms = mutableListOf<Atom3D>()
    
            // Calculate center and scale so any molecule fits nicely in our 3D viewer
            var maxCoord = 0.01f
            val count = aidArray.length().coerceAtMost(45) // keep smooth rendering for large molecules
            for (i in 0 until count) {
                val x = xArr.getDouble(i).toFloat()
                val y = yArr.getDouble(i).toFloat()
                val z = zArr?.optDouble(i, 0.0)?.toFloat() ?: 0f
                maxCoord = maxOf(maxCoord, abs(x), abs(y), abs(z))
            }
            val normScale = 1.6f / maxCoord
    
            for (i in 0 until count) {
                val aid = aidArray.getInt(i)
                val atomicNum = elemArray.getInt(i).toString()
                val (sym, col, rad) = atomElementInfo(atomicNum)
                val x = xArr.getDouble(i).toFloat() * normScale
                val y = yArr.getDouble(i).toFloat() * normScale
                val z = (zArr?.optDouble(i, 0.0)?.toFloat() ?: 0f) * normScale
                aidToIndex[aid] = i
                parsedAtoms.add(Atom3D(i, sym, x, y, z, col, rad * 0.85f))
            }
    
            val parsedBonds = mutableListOf<Bond3D>()
            compound.optJSONObject("bonds")?.let { bondsObj ->
                val aid1Arr = bondsObj.getJSONArray("aid1")
                val aid2Arr = bondsObj.getJSONArray("aid2")
                val orderArr = bondsObj.optJSONArray("order")
                for (b in 0 until aid1Arr.length()) {
                    val idx1 = aidToIndex[aid1Arr.getInt(b)]
                    val idx2 = aidToIndex[aid2Arr.getInt(b)]
                    val order = orderArr?.optInt(b, 1) ?: 1
                    if (idx1 != null && idx2 != null) {
                        parsedBonds.add(Bond3D(idx1, idx2, order))
                    }
                }
            }
    
            // 3. Try fetching a short summary from Wikipedia REST API
            val wikiDesc = try {
                val wikiUrl = "https://en.wikipedia.org/api/rest_v1/page/summary/$cleanQuery"
                val wikiObj = JSONObject(httpGet(wikiUrl))
                wikiObj.optString("extract", "PubChem ডাটাবেস থেকে সংগৃহীত আণবিক গঠন।")
            } catch (_: Exception) {
                "PubChem ফ্রি ডাটাবেস থেকে সরাসরি সংগৃহীত 3D আণবিক মডেল।"
            }
    
            Result.success(
                MoleculeModel(
                    nameBn = query.replaceFirstChar { it.uppercase() },
                    queryNameEn = query,
                    formula = formula,
                    geometryBn = "PubChem 3D Conformer (${parsedAtoms.size} টি পরমাণু)",
                    bondAngle = "ত্রিমাত্রিক",
                    molarMass = weight,
                    descriptionBn = "IUPAC নাম: $iupac\n$wikiDesc",
                    atoms = parsedAtoms,
                    bonds = parsedBonds,
                    iupacName = iupac
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ChemistryLabAndroidApp/1.0")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
    
    @Composable
    fun MoleculeViewerScreen() {
        var currentMolecule by remember { mutableStateOf(builtInMolecules[0]) }
        var rotX by remember { mutableFloatStateOf(0.35f) }
        var rotY by remember { mutableFloatStateOf(0.55f) }
        var searchInput by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()
    
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Internet Search Bar (PubChem + Wikipedia)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    placeholder = { Text("ইন্টারনেটে যেকোনো যৌগ খুঁজুন (যেমন: Aspirin, Caffeine, Glucose, Urea)...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = {
                        if (searchInput.isNotBlank() && !isLoading) {
                            isLoading = true
                            errorMsg = null
                            scope.launch {
                                val res = fetchMoleculeFromInternet(searchInput)
                                isLoading = false
                                res.onSuccess {
                                    currentMolecule = it
                                    rotX = 0.3f
                                    rotY = 0.4f
                                }.onFailure {
                                    errorMsg = "যৌগটি পাওয়া যায়নি বা ইন্টারনেট সংযোগ নেই। ইংরেজি নাম দিয়ে চেষ্টা করুন (যেমন: acetone, aspirin)।"
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(4.dp))
                        Text("খুঁজুন", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }
            }
    
            errorMsg?.let {
                Text(it, color = AccentPink, fontSize = 12.sp)
            }
    
            // Preset Molecules Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(builtInMolecules) { mol ->
                    val isSelected = currentMolecule.formula == mol.formula && currentMolecule.nameBn == mol.nameBn
                    Surface(
                        color = if (isSelected) AccentCyan.copy(alpha = 0.25f) else CardBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (isSelected) AccentCyan else Color(0xFF2D3748),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                currentMolecule = mol
                                errorMsg = null
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(mol.formula, fontWeight = FontWeight.Bold, color = AccentCyan, fontSize = 14.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(mol.nameBn, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
    
            // Interactive 3D Ball-and-Stick Canvas (Touch Drag to Rotate in 3D)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .border(1.dp, Color(0xFF26324B), RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            rotY += dragAmount.x * 0.01f
                            rotX -= dragAmount.y * 0.01f
                        }
                    }
            ) {
                Box(Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2
                        val cy = size.height / 2
                        val scale = size.minDimension * 0.26f
    
                        // Rotate 3D coordinates
                        data class ProjectedAtom(
                            val atom: Atom3D,
                            val screenX: Float,
                            val screenY: Float,
                            val depthZ: Float
                        )
    
                        val projected = currentMolecule.atoms.map { a ->
                            // Rotate around Y axis
                            val x1 = a.x * cos(rotY) + a.z * sin(rotY)
                            val z1 = -a.x * sin(rotY) + a.z * cos(rotY)
                            // Rotate around X axis
                            val y2 = a.y * cos(rotX) - z1 * sin(rotX)
                            val z2 = a.y * sin(rotX) + z1 * cos(rotX)
    
                            val perspective = 4.2f / (4.2f - z2 * 0.4f)
                            ProjectedAtom(
                                atom = a,
                                screenX = cx + x1 * scale * perspective,
                                screenY = cy + y2 * scale * perspective,
                                depthZ = z2
                            )
                        }
    
                        // Draw Bonds first
                        currentMolecule.bonds.forEach { bond ->
                            val p1 = projected.getOrNull(bond.atomIndex1)
                            val p2 = projected.getOrNull(bond.atomIndex2)
                            if (p1 != null && p2 != null) {
                                if (bond.order == 2) {
                                    val dx = p2.screenY - p1.screenY
                                    val dy = -(p2.screenX - p1.screenX)
                                    val len = hypot(dx, dy).coerceAtLeast(1f)
                                    val ox = (dx / len) * 4.dp.toPx()
                                    val oy = (dy / len) * 4.dp.toPx()
                                    drawLine(
                                        color = Color(0xFFB0BEC5),
                                        start = Offset(p1.screenX + ox, p1.screenY + oy),
                                        end = Offset(p2.screenX + ox, p2.screenY + oy),
                                        strokeWidth = 3.5.dp.toPx()
                                    )
                                    drawLine(
                                        color = Color(0xFFB0BEC5),
                                        start = Offset(p1.screenX - ox, p1.screenY - oy),
                                        end = Offset(p2.screenX - ox, p2.screenY - oy),
                                        strokeWidth = 3.5.dp.toPx()
                                    )
                                } else {
                                    drawLine(
                                        color = Color(0xFFB0BEC5),
                                        start = Offset(p1.screenX, p1.screenY),
                                        end = Offset(p2.screenX, p2.screenY),
                                        strokeWidth = 6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
    
                        // Sort atoms by Z-depth (Painter's algorithm) and draw 3D shaded spheres
                        projected.sortedBy { it.depthZ }.forEach { p ->
                            val r = p.atom.radiusDp.dp.toPx()
                            val center = Offset(p.screenX, p.screenY)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White,
                                        p.atom.color,
                                        p.atom.color.copy(alpha = 0.6f)
                                    ),
                                    center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                                    radius = r * 1.3f
                                ),
                                radius = r,
                                center = center
                            )
                        }
                    }
    
                    Text(
                        "আঙুল দিয়ে ঘুরিয়ে 3D মডেল দেখুন (Drag to Rotate 3D)",
                        fontSize = 11.sp,
                        color = AccentCyan,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                    )
                }
            }
    
            // Molecule Information Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${currentMolecule.nameBn} (${currentMolecule.formula})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = AccentCyan
                        )
                        Text(
                            "আণবিক ভর: ${currentMolecule.molarMass}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGreen
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "আকৃতি: ${currentMolecule.geometryBn} | বন্ধন কোণ: ${currentMolecule.bondAngle}",
                        fontSize = 12.sp,
                        color = AccentAmber
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        currentMolecule.descriptionBn,
                        fontSize = 12.sp,
                        color = Color.LightGray,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
    