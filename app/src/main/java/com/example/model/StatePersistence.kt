package com.example.model

import android.content.Context
import com.example.engine.uid
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random

private val jsonFormatter = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

private val compactJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun makeWeapon(archId: String): WeaponInstance {
    val arch = WEAPON_ARCHETYPES.first { it.id == archId }
    return WeaponInstance(
        uid = uid(),
        arch = archId,
        name = arch.name,
        level = 1,
        mods = mutableListOf(),
        elem = arch.elem,
        unlocked = true
    )
}

fun makeInitialState(variant: String = "normal"): GameState {
    val weapons = mutableListOf(
        makeWeapon("rifle"),
        makeWeapon("shotgun"),
        makeWeapon("beam"),
        makeWeapon("arc"),
        makeWeapon("plasma")
    )
    val sockets = MutableList(25) { i -> SocketCell(i = i) }
    return GameState(
        version = SAVE_VERSION,
        meta = MetaState(
            godmode = false,
            variant = variant,
            seed = Random.nextInt(1, 1_000_000_000)
        ),
        hero = HeroState(
            weapons = weapons,
            sockets = sockets
        ),
        world = WorldState(
            seed = Random.nextInt(1, 1_000_000_000)
        )
    )
}

object StatePersistence {
    private const val PREFS_NAME = "adgame_storage"

    fun saveState(context: Context, state: GameState) {
        try {
            val key = "$STORAGE_PREFIX.${state.meta.variant}"
            val raw = compactJson.encodeToString(state)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(key, raw)
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun loadState(context: Context, variant: String = "normal"): GameState? {
        return try {
            val key = "$STORAGE_PREFIX.$variant"
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(key, null) ?: return null
            val s = compactJson.decodeFromString<GameState>(raw)
            if (s.version != SAVE_VERSION) null else s
        } catch (_: Throwable) {
            null
        }
    }

    fun deleteSave(context: Context, variant: String = "normal") {
        try {
            val key = "$STORAGE_PREFIX.$variant"
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(key)
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun exportState(state: GameState): String = jsonFormatter.encodeToString(state)

    fun importState(raw: String): GameState? {
        return try {
            val s = compactJson.decodeFromString<GameState>(raw)
            if (s.version != SAVE_VERSION) null else s
        } catch (_: Throwable) {
            null
        }
    }
}
