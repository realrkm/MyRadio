package com.myradio.app.data.local

import android.content.Context
import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

object StarterCatalogSeeder {

    val starterStations: List<RadioStation> = listOf(
        // ==================== KENYA (FM & ONLINE) ====================
        RadioStation(
            id = "starter-fm-984",
            name = "Capital FM 98.4",
            streamUrl = "https://atunwadigital.streamguys1.com/capitalfm",
            band = RadioBand.FM,
            frequency = 98.4,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,hits,news,business,music",
            codec = "AAC",
            bitrateKbps = 128,
            isFavorite = true,
            presetSlot = 1
        ),
        RadioStation(
            id = "starter-ke-classic105",
            name = "Classic 105 FM",
            streamUrl = "https://classic105-atunwadigital.streamguys1.com/classic105",
            band = RadioBand.FM,
            frequency = 105.2,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,talk,humor,comedy,classic hits",
            codec = "MP3",
            bitrateKbps = 192,
            isFavorite = true,
            presetSlot = 2
        ),
        RadioStation(
            id = "starter-ke-kiss100",
            name = "Kiss 100 FM Kenya",
            streamUrl = "https://atunwadigital.streamguys1.com/kiss100fm",
            band = RadioBand.FM,
            frequency = 100.3,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,urban,hits,talk,humor",
            codec = "AAC",
            bitrateKbps = 64,
            isFavorite = true,
            presetSlot = 3
        ),
        RadioStation(
            id = "starter-ke-citizen",
            name = "Radio Citizen 106.7 FM",
            streamUrl = "https://radiocitizen-atunwadigital.streamguys1.com/radiocitizen/playlist.m3u8",
            band = RadioBand.FM,
            frequency = 106.7,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,swahili,news,talk",
            codec = "AAC",
            bitrateKbps = 130,
            isFavorite = true,
            presetSlot = 4
        ),
        RadioStation(
            id = "starter-ke-jambo",
            name = "Radio Jambo 97.5 FM",
            streamUrl = "https://radiojambo-atunwadigital.streamguys1.com/radiojambo",
            band = RadioBand.FM,
            frequency = 97.5,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,swahili,sports,talk,comedy",
            codec = "AAC",
            bitrateKbps = 64
        ),
        RadioStation(
            id = "starter-ke-maisha",
            name = "Radio Maisha 102.7 FM",
            streamUrl = "https://radiomaisha-atunwadigital.streamguys1.com/radiomaisha",
            band = RadioBand.FM,
            frequency = 102.7,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,swahili,news,music,talk",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-ke-hot96",
            name = "Hot 96 FM Kenya",
            streamUrl = "https://hot96-atunwadigital.streamguys1.com/hot96/playlist.m3u8",
            band = RadioBand.FM,
            frequency = 96.0,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,hits,music,talk",
            codec = "AAC",
            bitrateKbps = 64
        ),
        RadioStation(
            id = "starter-ke-kameme",
            name = "Kameme FM 101.1",
            streamUrl = "https://kamemefm-atunwadigital.streamguys1.com/kamemefm",
            band = RadioBand.FM,
            frequency = 101.1,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,kikuyu,news,talk",
            codec = "AAC",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-ke-inooro",
            name = "Inooro FM 98.9",
            streamUrl = "https://inoorofm-atunwadigital.streamguys1.com/inoorofm/playlist.m3u8",
            band = RadioBand.FM,
            frequency = 98.9,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,kikuyu,news,music,talk",
            codec = "AAC",
            bitrateKbps = 66
        ),
        RadioStation(
            id = "starter-ke-ramogi",
            name = "Ramogi FM 107.1",
            streamUrl = "https://ramogifm-atunwadigital.streamguys1.com/ramogifm/playlist.m3u8",
            band = RadioBand.FM,
            frequency = 107.1,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,luo,news,music,talk",
            codec = "AAC",
            bitrateKbps = 130
        ),
        RadioStation(
            id = "starter-ke-radio47",
            name = "Radio 47 (103.0 FM)",
            streamUrl = "https://streaming.shoutcast.com/radio-47",
            band = RadioBand.FM,
            frequency = 103.0,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,swahili,news,talk,humor",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-ke-nationfm",
            name = "Nation FM 96.3 Kenya",
            streamUrl = "http://stream.radiojar.com/3by7s8eg65quv",
            band = RadioBand.FM,
            frequency = 96.3,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,news,business,music",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-ke-kbc",
            name = "KBC English Service 95.6 FM",
            streamUrl = "http://stream.zeno.fm/ud2u96xst5quv",
            band = RadioBand.FM,
            frequency = 95.6,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,public radio,news,education",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-ke-kaya",
            name = "Radio Kaya 93.1 FM",
            streamUrl = "http://usa9-vn.mixstream.net:8084/;",
            band = RadioBand.FM,
            frequency = 93.1,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,coast,news,talk,tarab",
            codec = "MP3",
            bitrateKbps = 112
        ),
        RadioStation(
            id = "starter-ke-eastfm",
            name = "East FM 106.3 Nairobi",
            streamUrl = "https://eastfm-atunwadigital.streamguys1.com/eastfm",
            band = RadioBand.FM,
            frequency = 106.3,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,bollywood,asian,music",
            codec = "AAC",
            bitrateKbps = 64
        ),
        RadioStation(
            id = "starter-ke-ghetto",
            name = "Ghetto Radio 89.5 FM",
            streamUrl = "https://stream.zeno.fm/t2wky7h647zuv",
            band = RadioBand.FM,
            frequency = 89.5,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,fm,sheng,reggae,urban,humor",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-ke-kenya1",
            name = "Kenya1 FM (Comedy & Talk)",
            streamUrl = "https://stream.zeno.fm/cmgkmed5u18uv",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Kenya",
            countryCode = "KE",
            tags = "kenya,comedy,humor,talkshow,news",
            codec = "MP3",
            bitrateKbps = 128
        ),

        // ==================== AI, CODING & TECHNOLOGY ====================
        RadioStation(
            id = "starter-tech-jupiter",
            name = "Jupiter Broadcasting Live",
            streamUrl = "http://n09.radiojar.com/0uk94cu0xrquv",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "technology,coding,software development,linux,podcast,talk",
            codec = "MP3",
            bitrateKbps = 128,
            isFavorite = true,
            presetSlot = 5
        ),
        RadioStation(
            id = "starter-tech-93learn",
            name = "93 Radio — Learn: Tech & Coding",
            streamUrl = "https://93problems.com/api/radio/learn-tech/stream.aac",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Canada",
            countryCode = "CA",
            tags = "technology,programming,coding,software development,education,study",
            codec = "AAC",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-tech-emergent-lofi",
            name = "Emergent.FM — AI News & Coding Lo-Fi",
            streamUrl = "https://stream.emergent.fm/stream",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "ai,artificial intelligence,coding,programming,software development,focus,lofi",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-tech-emergent-chill",
            name = "Emergent.FM — AI & Chillhop Coding",
            streamUrl = "https://stream.emergent.fm/chillhop",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "ai,coding,programming,software development,chillhop,focus",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-tech-hackerx",
            name = "Hacker-X College — AI & Python Radio",
            streamUrl = "https://signalcity.tv/edu.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "ai,coding,python,software development,technology,education",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-tech-radiogaga",
            name = "radioGAGA — 100% AI Radio",
            streamUrl = "https://www.radiogaga.ai/stream",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Germany",
            countryCode = "DE",
            tags = "ai,artificial intelligence,technology,news,talk",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-tech-defendai",
            name = "Defend Intelligence — AI & Science",
            streamUrl = "https://anisayari.com/api/public/defend/audio/radio/live.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "France",
            countryCode = "FR",
            tags = "ai,artificial intelligence,science,technology,news",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-tech-live",
            name = "TechLiveRadio",
            streamUrl = "https://stream.laut.fm/techliveradio",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Germany",
            countryCode = "DE",
            tags = "technology,tech,technews,news",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-tech-defcon",
            name = "SomaFM DEF CON Hacker Radio",
            streamUrl = "https://ice5.somafm.com/defcon-128-aac",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "hacker,coding,software development,cybersecurity,technology,ambient",
            codec = "AAC",
            bitrateKbps = 128
        ),

        // ==================== BUSINESS, STARTUPS & INVESTMENTS ====================
        RadioStation(
            id = "starter-biz-bloomberg",
            name = "Bloomberg Radio London",
            streamUrl = "https://bloomberg-live-prod-us-east-1.s3.amazonaws.com/rad/Channel-RAD-AWS-virginia-1/Source-RadUK-96-1_live.m3u8",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United Kingdom",
            countryCode = "GB",
            tags = "business,finance,investments,markets,economy,news",
            codec = "AAC",
            bitrateKbps = 96,
            isFavorite = true,
            presetSlot = 6
        ),
        RadioStation(
            id = "starter-biz-groundwork",
            name = "Groundwork Startups & VC Radio",
            streamUrl = "https://zingu.ai/groundwork-stream",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Germany",
            countryCode = "DE",
            tags = "business,startups,entrepreneurship,investments,venture capital,technology",
            codec = "MP3",
            bitrateKbps = 96
        ),
        RadioStation(
            id = "starter-biz-93money",
            name = "93 Radio — Learn: Business & Money",
            streamUrl = "https://93problems.com/api/radio/learn-business/stream.aac",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Canada",
            countryCode = "CA",
            tags = "business,finance,investments,money,personal growth,education",
            codec = "AAC",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-biz-orrin",
            name = "Orrin Market — AI & Finance Radio",
            streamUrl = "https://signalcity.tv/market.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "business,finance,investments,markets,crypto,ai,talk",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-biz-bnr",
            name = "BNR Nieuwsradio Business",
            streamUrl = "https://stream.bnr.nl/bnr_mp3_128_20",
            band = RadioBand.FM,
            frequency = 100.1,
            country = "Netherlands",
            countryCode = "NL",
            tags = "business,economy,finance,news,talk",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-biz-pasfm",
            name = "PAS FM Jakarta Business",
            streamUrl = "https://i.klikhost.com/8266/stream",
            band = RadioBand.FM,
            frequency = 92.4,
            country = "Indonesia",
            countryCode = "ID",
            tags = "business,finance,investments,news",
            codec = "AAC",
            bitrateKbps = 64
        ),
        RadioStation(
            id = "starter-biz-bitcoin",
            name = "Radio Bitcoin & Finance",
            streamUrl = "https://stream.radiobitcoin.org/radio",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Brazil",
            countryCode = "BR",
            tags = "finance,investments,crypto,bitcoin,business",
            codec = "MP3",
            bitrateKbps = 128
        ),

        // ==================== PERSONAL GROWTH, MOTIVATION & EDUCATION ====================
        RadioStation(
            id = "starter-growth-oracle",
            name = "Oracle Radio — Personal Development",
            streamUrl = "https://ques-mac-mini.tailde69ac.ts.net/stream.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "personal development,personal growth,self-improvement,psychology,philosophy,talk",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-growth-sawt",
            name = "Radio Sawt Alamal — Motivation",
            streamUrl = "https://stream.zeno.fm/qgw73bqh5qruv",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Morocco",
            countryCode = "MA",
            tags = "motivation,personal growth,inspirational,development",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-growth-fmvfit",
            name = "FMV FIT High Energy Motivation",
            streamUrl = "https://radio.webicdp.com/listen/fmvfitradiohighenergy/radio.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Romania",
            countryCode = "RO",
            tags = "motivation,personal growth,fitness,energy",
            codec = "MP3",
            bitrateKbps = 192
        ),
        RadioStation(
            id = "starter-growth-franceculture",
            name = "France Culture — Science & Ideas",
            streamUrl = "https://stream.radiofrance.fr/franceculture/franceculture.m3u8?id=radiofranceBose",
            band = RadioBand.FM,
            frequency = 93.5,
            country = "France",
            countryCode = "FR",
            tags = "science,education,personal growth,culture,talk",
            codec = "AAC",
            bitrateKbps = 107
        ),
        RadioStation(
            id = "starter-growth-rthk5",
            name = "RTHK Radio 5 — 783 AM Education",
            streamUrl = "https://rthkradio5-live.akamaized.net/hls/live/2040081/radio5/master.m3u8",
            band = RadioBand.AM,
            frequency = 783.0,
            country = "Hong Kong",
            countryCode = "HK",
            tags = "am,education,personal growth,public radio,news",
            codec = "AAC",
            bitrateKbps = 70
        ),

        // ==================== HUMOR & COMEDY ====================
        RadioStation(
            id = "starter-humor-977",
            name = ".977 Stand-Up Comedy Radio",
            streamUrl = "http://17573.live.streamtheworld.com/977_COMEDY_SC",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "comedy,humor,stand-up,entertainment",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-humor-walm",
            name = "WALM Classic Comedy & Drama",
            streamUrl = "https://icecast.walmradio.com:8443/otr_opus",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United States",
            countryCode = "US",
            tags = "comedy,humor,classic,drama,talk",
            codec = "OGG",
            bitrateKbps = 64
        ),
        RadioStation(
            id = "starter-humor-cz",
            name = "Radio Humor",
            streamUrl = "http://mp3stream4.abradio.cz:8000/humor128.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Czechia",
            countryCode = "CZ",
            tags = "humor,comedy,entertainment",
            codec = "MP3",
            bitrateKbps = 128
        ),

        // ==================== REST OF AFRICA & THE WORLD (FM / AM / ONLINE) ====================
        RadioStation(
            id = "starter-ug-beat",
            name = "Beat FM 96.3 Kampala",
            streamUrl = "http://5230.cloudrad.io:8354/",
            band = RadioBand.FM,
            frequency = 96.3,
            country = "Uganda",
            countryCode = "UG",
            tags = "africa,uganda,fm,news,music",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-gh-citi",
            name = "Citi 97.3 FM Accra",
            streamUrl = "https://citi973fm.radioca.st/index.html:80/;stream.mp3",
            band = RadioBand.FM,
            frequency = 97.3,
            country = "Ghana",
            countryCode = "GH",
            tags = "africa,ghana,fm,business,news,talk",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-et-addis",
            name = "FM Addis 97.1",
            streamUrl = "http://stream.zeno.fm/7tzrhrap7yzuv",
            band = RadioBand.FM,
            frequency = 97.1,
            country = "Ethiopia",
            countryCode = "ET",
            tags = "africa,ethiopia,fm,news,music",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-za-bosveld",
            name = "Bosveld Stereo 107.5 FM",
            streamUrl = "http://capeant.antfarm.co.za:8000/Bosveld",
            band = RadioBand.FM,
            frequency = 107.5,
            country = "South Africa",
            countryCode = "ZA",
            tags = "africa,south africa,fm,pop,rock",
            codec = "AAC",
            bitrateKbps = 96
        ),
        RadioStation(
            id = "starter-fr-rfiafrique",
            name = "RFI Afrique",
            streamUrl = "http://live02.rfi.fr/rfiafrique-64.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "France",
            countryCode = "FR",
            tags = "africa,world,news,talk",
            codec = "MP3",
            bitrateKbps = 64
        ),
        RadioStation(
            id = "starter-fm-1043",
            name = "BBC World Service FM",
            streamUrl = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service",
            band = RadioBand.FM,
            frequency = 104.3,
            country = "United Kingdom",
            countryCode = "GB",
            tags = "world,fm,news,business,science,talk",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-am-909",
            name = "TalkSport 1089 AM",
            streamUrl = "https://radio.talksport.com/stream",
            band = RadioBand.AM,
            frequency = 1089.0,
            country = "United Kingdom",
            countryCode = "GB",
            tags = "world,am,sports,talk",
            codec = "MP3",
            bitrateKbps = 96
        ),
        RadioStation(
            id = "starter-gb-lbc",
            name = "LBC 97.3 FM London",
            streamUrl = "http://media-sov.musicradio.com/LBC973MP3Low",
            band = RadioBand.FM,
            frequency = 97.3,
            country = "United Kingdom",
            countryCode = "GB",
            tags = "world,fm,news,talk,business",
            codec = "MP3",
            bitrateKbps = 48
        ),
        RadioStation(
            id = "starter-am-820",
            name = "WNYC 820 AM",
            streamUrl = "https://am820.wnyc.org/wnycam",
            band = RadioBand.AM,
            frequency = 820.0,
            country = "United States",
            countryCode = "US",
            tags = "world,am,news,talk,public radio",
            codec = "MP3",
            bitrateKbps = 64
        ),
        RadioStation(
            id = "starter-jp-sakura",
            name = "Jazz Sakura Tokyo",
            streamUrl = "http://kathy.torontocast.com:3330/stream/1/?esPlayer&cb=82181.mp3",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "Japan",
            countryCode = "JP",
            tags = "world,japan,jazz,focus",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-br-antena1",
            name = "Antena 1 Sao Paulo 94.7 FM",
            streamUrl = "http://antena1.newradio.it/stream?ext=.mp3",
            band = RadioBand.FM,
            frequency = 94.7,
            country = "Brazil",
            countryCode = "BR",
            tags = "world,brazil,fm,jazz,pop",
            codec = "AAC",
            bitrateKbps = 96
        ),
        RadioStation(
            id = "starter-au-kiss",
            name = "Kiss FM 87.6 Melbourne",
            streamUrl = "http://cc.net2streams.com:8565/kissfm.mp3",
            band = RadioBand.FM,
            frequency = 87.6,
            country = "Australia",
            countryCode = "AU",
            tags = "world,australia,fm,electronic,dance",
            codec = "MP3",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-ae-sky",
            name = "Sky News Arabia",
            streamUrl = "http://stream.skynewsarabia.com/hls/sna_720.m3u8",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "United Arab Emirates",
            countryCode = "AE",
            tags = "world,middle east,news,business",
            codec = "AAC",
            bitrateKbps = 128
        ),
        RadioStation(
            id = "starter-it-rai1",
            name = "Rai Radio 1 Italy",
            streamUrl = "http://icestreaming.rai.it/1.mp3",
            band = RadioBand.FM,
            frequency = 89.7,
            country = "Italy",
            countryCode = "IT",
            tags = "world,italy,fm,news,public radio",
            codec = "MP3",
            bitrateKbps = 256
        ),
        RadioStation(
            id = "starter-in-bollywood",
            name = "Bollywood Classics India",
            streamUrl = "https://stream.zeno.fm/6n6ewddtad0uv",
            band = RadioBand.ONLINE,
            frequency = null,
            country = "India",
            countryCode = "IN",
            tags = "world,india,bollywood,music",
            codec = "MP3",
            bitrateKbps = 128
        )
    )

    suspend fun seedIfNeeded(context: Context, database: MyRadioDatabase) = withContext(Dispatchers.IO) {
        val stationDao = database.stationDao()
        val existingFavs = stationDao.getFavoritesOnce().associateBy { it.id }

        // Always ensure all curated starter stations exist without overwriting user favorites/presets
        val toUpsert = starterStations.map { station ->
            val prev = existingFavs[station.id]
            StationEntity.fromDomain(
                if (prev != null) station.copy(
                    isFavorite = prev.isFavorite,
                    presetSlot = prev.presetSlot,
                    lastPlayedAt = prev.lastPlayedAt
                ) else station
            )
        }
        stationDao.upsertAll(toUpsert)

        val offlineDao = database.offlineAudioDao()
        if (offlineDao.getAnyLatest() == null) {
            val cacheDir = File(context.filesDir, "offline_cache").apply { mkdirs() }
            val demoFile = File(cacheDir, "starter_offline_broadcast.wav")
            if (!demoFile.exists()) {
                writeWarmBroadcastTestWav(demoFile, durationSeconds = 12)
            }
            offlineDao.insert(
                OfflineAudioEntity(
                    stationId = "starter-fm-984",
                    stationName = "MyRadio Offline Test Broadcast (98.4 FM)",
                    band = RadioBand.FM.name,
                    filePath = demoFile.absolutePath,
                    sizeBytes = demoFile.length(),
                    durationSec = 12L,
                    createdAt = System.currentTimeMillis(),
                    isPermanentRecording = false
                )
            )
        }
    }

    private fun writeWarmBroadcastTestWav(outputFile: File, durationSeconds: Int) {
        val sampleRate = 22050
        val numSamples = sampleRate * durationSeconds
        val pcmDataSize = numSamples * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + pcmDataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmDataSize)
        }

        val notes = doubleArrayOf(261.63, 329.63, 392.00, 523.25)
        FileOutputStream(outputFile).use { fos ->
            fos.write(header.array())
            val buf = ByteBuffer.allocate(4096).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val phraseIndex = ((t / 1.5).toInt()) % notes.size
                val noteFreq = notes[phraseIndex]
                val localT = t % 1.5
                val envelope = when {
                    localT < 0.08 -> localT / 0.08
                    localT > 1.2 -> ((1.5 - localT) / 0.3).coerceAtLeast(0.0)
                    else -> 1.0
                }
                val fundamental = sin(2.0 * PI * noteFreq * t)
                val harmonic = 0.25 * sin(2.0 * PI * (noteFreq * 2.0) * t)
                val pad = 0.2 * sin(2.0 * PI * 130.81 * t)
                val sample = ((fundamental + harmonic + pad) * 0.28 * envelope * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()

                buf.putShort(sample)
                if (!buf.hasRemaining()) {
                    fos.write(buf.array())
                    buf.clear()
                }
            }
            if (buf.position() > 0) {
                fos.write(buf.array(), 0, buf.position())
            }
        }
    }
}
