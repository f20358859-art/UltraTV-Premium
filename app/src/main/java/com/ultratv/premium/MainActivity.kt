
package com.ultratv.premium

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private val backgroundColor = Color.rgb(14, 14, 16)
    private val panel = Color.rgb(28, 28, 32)
    private val red = Color.rgb(229, 9, 20)
    private val white = Color.WHITE
    private val muted = Color.rgb(174, 174, 182)

    private var channels: List<TvChannel> = emptyList()
    private var currentPage = ChannelCategories.HOME
    private var content: LinearLayout? = null

    private val playlistPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) importPlaylistFile(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        channels = PlaylistStore.loadChannels(this)

        if (PlaylistStore.loadPlaylists(this).any { it.enabled }) {
            PlaylistRefreshWorker.schedule(this)
        }

        render()
    }

    override fun onResume() {
        super.onResume()
        channels = PlaylistStore.loadChannels(this)
        if (content != null) render()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.parseColor("#111111"))
            
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(12))
        }

        val brand = TextView(this).apply {
            text = "ULTRATV PREMIUM"
            textSize = 25f
            setTextColor(red)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        val tagline = TextView(this).apply {
            text = "IL TUO INTRATTENIMENTO, IN UN'UNICA APP"
            textSize = 10f
            setTextColor(muted)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
            setPadding(0, dp(5), 0, dp(8))
        }

        header.addView(brand)
        header.addView(tagline)
        root.addView(header)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(dp(16), 0, dp(16), dp(12))
        }

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(16))
        }

        content = body
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(bottomNavigation())
        setContentView(root)

        when (currentPage) {
            ChannelCategories.HOME -> renderHome()
            "Cerca" -> showSearchDialog()
            "Impostazioni" -> renderSettings()
            "Risultati" -> renderSearchResults("", channels)
            else -> renderCategory(currentPage)
        }
    }

    private fun renderHome() {
        val body = content ?: return

        body.addView(sectionTitle("Bentornato"))
        body.addView(text("Guarda i tuoi contenuti da un unico posto.", 14f, muted))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(panel, 18)
        }

        hero.addView(text("LA TUA TV, COME PIACE A TE", 12f, red, true))

        hero.addView(text(
            if (channels.isEmpty()) "Aggiungi una playlist per iniziare."
            else "${channels.size} contenuti disponibili.",
            19f, white, true
        ).apply {
            setPadding(0, dp(9), 0, dp(13))
        })

        hero.addView(actionButton("AGGIUNGI UNA PLAYLIST", true) {
            showPlaylistDialog()
        })

        hero.addView(text(
            "Importa un file M3U/M3U8 oppure aggiungi un indirizzo HTTPS autorizzato.",
            12f, muted
        ).apply {
            setPadding(0, dp(12), 0, 0)
        })

        body.addView(hero, marginParams(bottom = 20))

        body.addView(sectionTitle("Esplora"))

        ChannelCategories.all.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            pair.forEach { category ->
                row.addView(
                    categoryTile(category),
                    LinearLayout.LayoutParams(0, dp(92), 1f).apply {
                        if (category == pair.first()) marginEnd = dp(8)
                        else marginStart = dp(8)
                        bottomMargin = dp(10)
                    }
                )
            }

            if (pair.size == 1) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(92), 1f))
            }

            body.addView(row)
        }

        if (channels.isNotEmpty()) {
            body.addView(sectionTitle("Ultimi contenuti"))
            channels.take(5).forEach {
                body.addView(channelRow(it), marginParams(bottom = 8))
            }
        }
    }

    private fun renderCategory(category: String) {
        val body = content ?: return
        body.addView(sectionTitle(category))

        val selected = when (category) {
            ChannelCategories.FAVORITES -> channels.filter { it.isFavorite }
            else -> channels.filter { ChannelCategories.of(it) == category }
        }

        body.addView(text("${selected.size} elementi", 12f, muted))

        if (selected.isEmpty()) {
            body.addView(text(
                "Nessun contenuto disponibile. Aggiungi una playlist autorizzata.",
                14f, muted
            ).apply {
                setPadding(0, dp(20), 0, dp(20))
            })

            body.addView(actionButton("AGGIUNGI PLAYLIST", true) {
                showPlaylistDialog()
            })
        } else {
            selected.forEach {
                body.addView(channelRow(it), marginParams(bottom = 8))
            }
        }
    }

    private fun renderSettings() {
        val body = content ?: return

        body.addView(sectionTitle("Impostazioni"))
        body.addView(sectionTitle("Le mie playlist"))

        val playlists = PlaylistStore.loadPlaylists(this)

        body.addView(text(
            "${playlists.size} playlist salvate sul dispositivo",
            13f, muted
        ).apply {
            setPadding(0, 0, 0, dp(12))
        })

        if (playlists.isEmpty()) {
            body.addView(text("Non hai ancora aggiunto playlist.", 14f, muted))
        }

        playlists.forEach { playlist ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(14))
                background = rounded(panel, 14)
            }

            item.addView(text(playlist.name, 16f, white, true))

            item.addView(text(
                playlist.url,
                11f, muted
            ).apply {
                setPadding(0, dp(7), 0, dp(10))
            })

            item.addView(text(
                if (playlist.enabled) "Attiva" else "Disattivata",
                12f, if (playlist.enabled) Color.GREEN else muted
            ))

            item.addView(actionButton("RIMUOVI QUESTA PLAYLIST", false) {
                confirmRemovePlaylist(playlist.id, playlist.name)
            })

            body.addView(item, marginParams(bottom = 10))
        }

        body.addView(actionButton("AGGIUNGI UNA PLAYLIST", true) {
            showPlaylistDialog()
        })

        body.addView(actionButton("IMPORTA FILE M3U / M3U8", false) {
            pickPlaylistFile()
        })

        body.addView(actionButton("AGGIORNA TUTTE LE PLAYLIST", false) {
            refreshPlaylist()
        })

        body.addView(sectionTitle("Aggiornamento automatico"))
        body.addView(text(
            "Le playlist attive vengono aggiornate periodicamente ogni 24 ore. Android può posticipare l'operazione per risparmiare batteria.",
            13f, muted
        ))

        body.addView(sectionTitle("Note"))
        body.addView(text(
            "Importa soltanto playlist e flussi che sei autorizzato a utilizzare. Sono accettati indirizzi HTTPS.",
            13f, muted
        ))
    }

    private fun categoryTile(category: String): TextView {
        val symbols = mapOf(
            ChannelCategories.LIVE to "▶",
            ChannelCategories.MOVIES to "▣",
            ChannelCategories.SERIES to "▤",
            ChannelCategories.SPORTS to "⚽",
            ChannelCategories.KIDS to "★",
            ChannelCategories.DOCS to "◎",
            ChannelCategories.FAVORITES to "♥"
        )

        return TextView(this).apply {
            text = "${symbols[category] ?: "•"}\n$category"
            textSize = 15f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(panel, 14)
            isClickable = true
            isFocusable = true

            setOnClickListener {
                currentPage = category
                render()
            }
        }
    }

    private fun channelRow(channel: TvChannel): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(10), dp(12))
            background = rounded(panel, 14)
        }

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        details.addView(text(channel.name, 15f, white, true))

        details.addView(text(
            channel.group.ifBlank { ChannelCategories.of(channel) },
            11f, muted
        ).apply {
            setPadding(0, dp(4), 0, 0)
        })

        row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))

        val favorite = TextView(this).apply {
            text = if (channel.isFavorite) "♥" else "♡"
            textSize = 24f
            setTextColor(if (channel.isFavorite) red else muted)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(4), dp(10), dp(4))

            setOnClickListener {
                channels = channels.map {
                    if (it.url == channel.url) {
                        it.copy(isFavorite = !it.isFavorite)
                    } else it
                }

                PlaylistStore.saveChannels(this@MainActivity, channels)
                render()
            }
        }

        row.addView(favorite)

        row.setOnClickListener {
            if (channel.url.startsWith("https://", true)) {
                startActivity(Intent(this, PlayerActivity::class.java).apply {
                    putExtra(PlayerActivity.EXTRA_NAME, channel.name)
                    putExtra(PlayerActivity.EXTRA_URL, channel.url)
                })
            } else {
                toast("Questo flusso non usa HTTPS e non può essere aperto.")
            }
        }

        return row
    }

    private fun bottomNavigation(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.rgb(20, 20, 22))
        }

        listOf("Home", "TV", "Cerca", "Impostazioni").forEach { item ->
            val label = when (item) {
                "TV" -> "TV"
                "Cerca" -> "⌕\nCerca"
                "Impostazioni" -> "⚙\nImpost."
                else -> "⌂\nHome"
            }

            val view = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 11f

                setTextColor(
                    if ((item == "TV" && currentPage == ChannelCategories.LIVE) ||
                        item == currentPage) red else muted
                )

                setPadding(dp(4), dp(5), dp(4), dp(5))

                setOnClickListener {
                    currentPage = when (item) {
                        "TV" -> ChannelCategories.LIVE
                        else -> item
                    }

                    if (currentPage == "Cerca") showSearchDialog()
                    else render()
                }
            }

            bar.addView(view, LinearLayout.LayoutParams(0, -2, 1f))
        }

        return bar
    }

    private fun showPlaylistDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }

        val nameInput = EditText(this).apply {
            hint = "Nome playlist"
            setSingleLine(true)
        }

        val urlInput = EditText(this).apply {
            hint = "https://esempio.it/playlist.m3u"
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
        }

        form.addView(nameInput)
        form.addView(urlInput)

        AlertDialog.Builder(this)
            .setTitle("Aggiungi playlist")
            .setMessage("Inserisci il nome e l'indirizzo HTTPS della playlist.")
            .setView(form)
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Salva") { _, _ ->
                val name = nameInput.text.toString().trim()
                val url = urlInput.text.toString().trim()

                if (!url.startsWith("https://", true)) {
                    toast("Inserisci un indirizzo HTTPS valido.")
                    return@setPositiveButton
                }

                val added = PlaylistStore.addPlaylist(
                    this,
                    name,
                    url
                )

                if (!added) {
                    toast("Playlist già presente oppure indirizzo non valido.")
                    return@setPositiveButton
                }

                PlaylistRefreshWorker.schedule(this)
                render()
                refreshPlaylist()
            }
            .show()
    }

    private fun pickPlaylistFile() {
        playlistPicker.launch(
            arrayOf(
                "application/x-mpegURL",
                "audio/x-mpegurl",
                "text/plain",
                "*/*"
            )
        )
    }

    private fun importPlaylistFile(uri: Uri) {
        lifecycleScope.launch {
            try {
                val fileText = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: error("Impossibile leggere il file selezionato.")
                }

                val parsed = M3uParser.parse(fileText)

                if (parsed.isEmpty()) {
                    toast("Il file non contiene voci M3U riconoscibili.")
                } else {
                    PlaylistRefreshWorker.cancel(this@MainActivity)
                    PlaylistStore.clearPlaylistUrl(this@MainActivity)

                    channels = PlaylistStore.preserveFavorites(
                        this@MainActivity,
                        parsed
                    )

                    PlaylistStore.saveChannels(
                        this@MainActivity,
                        channels
                    )

                    render()
                    toast("Importati ${channels.size} elementi.")
                }
            } catch (e: Exception) {
                toast(e.message ?: "Errore durante l'importazione.")
            }
        }
    }

    private fun refreshPlaylist() {
        val playlists = PlaylistStore.loadPlaylists(this)
            .filter { it.enabled }

        if (playlists.isEmpty()) {
            toast("Non ci sono playlist attive da aggiornare.")
            return
        }

        toast("Aggiornamento di tutte le playlist in corso…")

        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val collected = mutableListOf<TvChannel>()
                    var failed = 0

                    playlists.forEach { playlist ->
                        try {
                            collected.addAll(
                                PlaylistRepository.fetch(playlist.url)
                            )
                        } catch (_: Exception) {
                            failed++
                        }
                    }

                    Pair(collected.distinctBy { it.url }, failed)
                }

                val updated = result.first
                val failed = result.second

                if (updated.isEmpty()) {
                    error("Nessuna playlist è stata scaricata correttamente.")
                }

                channels = PlaylistStore.preserveFavorites(
                    this@MainActivity,
                    updated
                )

                PlaylistStore.saveChannels(
                    this@MainActivity,
                    channels
                )

                render()

                toast(
                    "Aggiornamento completato: ${channels.size} canali. " +
                        "Playlist non riuscite: $failed."
                )
            } catch (e: Exception) {
                toast(e.message ?: "Errore durante l'aggiornamento.")
            }
        }
    }

    private fun confirmRemovePlaylist(id: String, name: String) {
        AlertDialog.Builder(this)
            .setTitle("Rimuovere playlist?")
            .setMessage("Vuoi rimuovere \"$name\" dal dispositivo?")
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Rimuovi") { _, _ ->
                PlaylistStore.removePlaylist(this, id)

                val remaining = PlaylistStore.loadPlaylists(this)

                if (remaining.none { it.enabled }) {
                    PlaylistRefreshWorker.cancel(this)
                } else {
                    PlaylistRefreshWorker.schedule(this)
                }

                render()
                toast("Playlist rimossa.")
            }
            .show()
    }

    private fun showSearchDialog() {
        val input = EditText(this).apply {
            hint = "Cerca canali e contenuti"
            inputType = InputType.TYPE_CLASS_TEXT
        }

        AlertDialog.Builder(this)
            .setTitle("Cerca")
            .setView(input)
            .setNegativeButton("Chiudi", null)
            .setPositiveButton("Cerca") { _, _ ->
                val query = input.text.toString().trim()

                if (query.isNotBlank()) {
                    val results = channels.filter {
                        it.name.contains(query, true) ||
                            it.group.contains(query, true)
                    }

                    renderSearchResults(query, results)
                }
            }
            .show()
    }

    private fun renderSearchResults(
        query: String,
        results: List<TvChannel>
    ) {
        currentPage = "Risultati"
        val body = content ?: return
        body.removeAllViews()

        body.addView(sectionTitle("Risultati per “$query”"))
        body.addView(text("${results.size} elementi trovati", 12f, muted))

        if (results.isEmpty()) {
            body.addView(text("Nessun risultato.", 14f, muted))
        }

        results.forEach {
            body.addView(channelRow(it), marginParams(bottom = 8))
        }
    }

    private fun sectionTitle(value: String): TextView =
        text(value, 20f, white, true).apply {
            setPadding(0, dp(6), 0, dp(10))
        }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun actionButton(
        label: String,
        primary: Boolean,
        action: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        textSize = 12f
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(white)
        setPadding(dp(14), dp(13), dp(14), dp(13))
        background = rounded(
            if (primary) red else Color.rgb(50, 50, 55),
            12
        )
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun marginParams(bottom: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun toast(value: String) {
        Toast.makeText(this, value, Toast.LENGTH_LONG).show()
    }
}
