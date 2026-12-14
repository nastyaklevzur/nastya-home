package ru.nastya.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.graphics.Color
import android.graphics.Typeface
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val onClick: (AppShortcut) -> Unit,
    private val layoutRes: Int = R.layout.item_app_large,
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private val items = ArrayList<AppShortcut>()

    fun submit(list: List<AppShortcut>) {
        if (list.map { it.id } == items.map { it.id }) return
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(layoutRes, parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val icon: ImageView = view.findViewById(R.id.icon)
        private val label: TextView = view.findViewById(R.id.label)

        init {
            view.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.025f else 1f
                v.animate().scaleX(scale).scaleY(scale)
                    .setDuration(160).setInterpolator(DecelerateInterpolator()).start()
                v.elevation = (if (hasFocus) 10f else 2f) * v.resources.displayMetrics.density
                v.outlineAmbientShadowColor = Color.rgb(246, 165, 80)
                v.outlineSpotShadowColor = Color.rgb(246, 165, 80)
            }
            view.setOnClickListener { items.getOrNull(bindingAdapterPosition)?.let(onClick) }
        }

        fun bind(s: AppShortcut) {
            label.text = s.label
            val brand = when (s.id) {
                Launcher.RUTUBE -> R.drawable.brand_rutube
                Launcher.KINOPOISK -> R.drawable.brand_kinopoisk
                Launcher.SMARTTUBE -> R.drawable.brand_youtube
                Launcher.LAMPA -> R.drawable.brand_lampa
                AppCatalog.LAMPA_UC -> R.drawable.brand_lampa_uc
                "ru.vk.store.tv" -> R.drawable.brand_rustore
                Launcher.TV_SETTINGS -> R.drawable.brand_settings
                Launcher.VLC -> R.drawable.brand_vlc
                else -> null
            }
            if (brand != null) icon.setImageResource(brand) else icon.setImageDrawable(s.icon)
            label.typeface = if (s.id == Launcher.RUTUBE || s.id == Launcher.SMARTTUBE)
                Typeface.create("sans-serif-medium", Typeface.NORMAL) else label.resources.getFont(R.font.prata)
            val subtitle = itemView.findViewById<TextView>(R.id.appSubtitle)
            subtitle.text = if (s.id == Launcher.SMARTTUBE) "SmartTube" else ""
            subtitle.visibility = if (s.id == Launcher.SMARTTUBE) View.VISIBLE else View.GONE
            itemView.contentDescription = if (s.id == Launcher.SMARTTUBE) "YouTube · SmartTube" else s.label
            icon.imageTintList = null
        }
    }
}
