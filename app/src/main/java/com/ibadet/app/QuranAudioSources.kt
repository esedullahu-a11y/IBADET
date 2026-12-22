package com.ibadet.app

internal const val DEFAULT_QURAN_AUDIO_FOLDER = "Alafasy_128kbps"

internal data class QuranReciterOption(val name: String, val folder: String)

internal val quranReciters = listOf(
    QuranReciterOption("Mishary Rashid Alafasy", "Alafasy_128kbps"),
    QuranReciterOption("Abdurrahmaan As-Sudais", "Abdurrahmaan_As-Sudais_192kbps"),
    QuranReciterOption("Ahmed ibn Ali al-Ajamy", "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net"),
    QuranReciterOption("Mahmoud Khalil Al-Husary", "Husary_128kbps"),
    QuranReciterOption("Muhammad Siddiq Al-Minshawi", "Minshawy_Murattal_128kbps"),
    QuranReciterOption("Maher Al-Muaiqly", "MaherAlMuaiqly128kbps"),
    QuranReciterOption("Abdul Basit Abdul Samad (Mücevvid)", "Abdul_Basit_Mujawwad_128kbps"),
    QuranReciterOption("Abdullaah 3awwaad Al-Juhaynee", "Abdullaah_3awwaad_Al-Juhaynee_128kbps"),
    QuranReciterOption("Abdullah Basfar", "Abdullah_Basfar_192kbps"),
    QuranReciterOption("Abu Bakr Ash-Shaatree", "Abu_Bakr_Ash-Shaatree_128kbps"),
    QuranReciterOption("Fares Abbad", "Fares_Abbad_64kbps"),
    QuranReciterOption("Saad Al-Ghamdi", "Ghamadi_40kbps"),
    QuranReciterOption("Hani Rifai", "Hani_Rifai_192kbps"),
    QuranReciterOption("Ali Hudhaify", "Hudhaify_128kbps"),
    QuranReciterOption("Mahmoud Khalil Al-Husary (Muallim)", "Husary_Muallim_128kbps"),
    QuranReciterOption("Khalefa Al-Tunaiji", "khalefa_al_tunaiji_64kbps"),
    QuranReciterOption("Khalid Abdullah al-Qahtanee", "Khaalid_Abdullaah_al-Qahtaanee_192kbps"),
    QuranReciterOption("Mahmoud Ali Al-Banna", "mahmoud_ali_al_banna_32kbps"),
    QuranReciterOption("Mohammad al Tablaway", "Mohammad_al_Tablaway_128kbps"),
    QuranReciterOption("Muhammad AbdulKareem", "Muhammad_AbdulKareem_128kbps"),
    QuranReciterOption("Ibrahim Akhdar", "Ibrahim_Akhdar_32kbps"),
    QuranReciterOption("Muhammad Ayyoub", "Muhammad_Ayyoub_128kbps"),
    QuranReciterOption("Muhammad Jibreel", "Muhammad_Jibreel_128kbps"),
    // EveryAyah publishes only 2,016 of this source's 6,236 verse files.
    // Missing verses automatically use the Alafasy fallback in QuranReaderScreen.
    QuranReciterOption("Mustafa Ismail (kısmi kayıt)", "Mustafa_Ismail_48kbps"),
    QuranReciterOption("Saood bin Ibraaheem Ash-Shuraym", "Saood_ash-Shuraym_128kbps"),
    QuranReciterOption("Yasser Ad-Dussary", "Yasser_Ad-Dussary_128kbps"),
    QuranReciterOption("Nasser Alqatami", "Nasser_Alqatami_128kbps"),
    QuranReciterOption("Salah Al-Budair", "Salah_Al_Budair_128kbps"),
    QuranReciterOption("Abdullah Matroud", "Abdullah_Matroud_128kbps"),
    QuranReciterOption("Ahmed Neana", "Ahmed_Neana_128kbps")
)

internal fun quranVerseAudioUrl(folder: String, sura: Int, ayah: Int): String {
    require(folder.isNotBlank() && '/' !in folder)
    require(sura in 1..114 && ayah in 1..286)
    return "https://everyayah.com/data/" + folder + "/" +
        sura.toString().padStart(3, '0') + ayah.toString().padStart(3, '0') + ".mp3"
}

internal fun quranAudioFallbackFolder(sourceFolder: String, allowFallback: Boolean): String? =
    if (allowFallback && sourceFolder != DEFAULT_QURAN_AUDIO_FOLDER) {
        DEFAULT_QURAN_AUDIO_FOLDER
    } else {
        null
    }
