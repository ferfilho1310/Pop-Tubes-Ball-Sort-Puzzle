package com.games.poppuzzle.cloud

import android.app.Activity
import android.app.Application
import com.games.poppuzzle.achievements.Achievement
import com.games.poppuzzle.observability.Diagnostics
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Estado do Play Games para a tela inicial. */
enum class CloudState { Disabled, SignedOut, Syncing, Synced, Error }

/** Salvamento do progresso na nuvem. Interface para previews e testes. */
interface CloudSave {
    val state: StateFlow<CloudState>
    /** Login silencioso (automático no Play Games v2) e leitura do salvamento. */
    fun sync(activity: Activity, current: () -> SaveData, apply: (SaveData?) -> SaveData)
    /** Login pelo botão (quando o jogador recusou ou não tinha conta do Play Games). */
    fun signIn(activity: Activity, current: () -> SaveData, apply: (SaveData?) -> SaveData)
    fun save(activity: Activity, data: SaveData)

    /** Há conquistas configuradas (IDs em res/values/games_achievements.xml)? */
    val hasAchievements: Boolean get() = false
    /** Desbloqueia as conquistas alcançadas (as já desbloqueadas são ignoradas pelo Play Games). */
    fun unlock(activity: Activity, achievements: Set<Achievement>) = Unit
    /** Abre a tela de conquistas do Play Games. */
    fun showAchievements(activity: Activity) = Unit
}

class NoCloudSave(initial: CloudState = CloudState.Disabled) : CloudSave {
    override val state: StateFlow<CloudState> = MutableStateFlow(initial)
    override fun sync(activity: Activity, current: () -> SaveData, apply: (SaveData?) -> SaveData) = Unit
    override fun signIn(activity: Activity, current: () -> SaveData, apply: (SaveData?) -> SaveData) = Unit
    override fun save(activity: Activity, data: SaveData) = Unit
}

/**
 * Play Games Services v2: login automático e "Jogos salvos" (Snapshots).
 * Precisa do ID do projeto do Play Games (app/build.gradle.kts → playGamesProjectId) e de "Jogos salvos"
 * ativado na configuração do Play Games na Play Console.
 * Conflitos entre aparelhos: RESOLUTION_POLICY_HIGHEST_PROGRESS (vence o maior progressValue = fase).
 */
class PlayGamesCloud(private val app: Application) : CloudSave {

    private val _state = MutableStateFlow(CloudState.SignedOut)
    override val state: StateFlow<CloudState> = _state.asStateFlow()
    private var lastSaved: SaveData? = null

    init {
        PlayGamesSdk.initialize(app)
    }

    override fun sync(activity: Activity, current: () -> SaveData, apply: (SaveData?) -> SaveData) {
        PlayGames.getGamesSignInClient(activity).isAuthenticated.addOnCompleteListener { task ->
            val ok = task.isSuccessful && task.result.isAuthenticated
            if (ok) load(activity, current, apply) else _state.value = CloudState.SignedOut
        }
    }

    override fun signIn(activity: Activity, current: () -> SaveData, apply: (SaveData?) -> SaveData) {
        PlayGames.getGamesSignInClient(activity).signIn().addOnCompleteListener { task ->
            val ok = task.isSuccessful && task.result.isAuthenticated
            if (ok) load(activity, current, apply) else _state.value = CloudState.SignedOut
        }
    }

    private fun load(activity: Activity, current: () -> SaveData, apply: (SaveData?) -> SaveData) {
        _state.value = CloudState.Syncing
        val snapshots = PlayGames.getSnapshotsClient(activity)
        snapshots.open(SNAPSHOT, true, SnapshotsClient.RESOLUTION_POLICY_HIGHEST_PROGRESS)
            .addOnSuccessListener { result ->
                val snapshot = result.data
                if (snapshot == null) {
                    // Conflito que a política não resolveu: fica com o aparelho e regrava.
                    Diagnostics.log("cloud: conflito não resolvido")
                    save(activity, apply(null))
                    return@addOnSuccessListener
                }
                val cloud = runCatching { SaveData.decode(String(snapshot.snapshotContents.readFully())) }.getOrNull()
                snapshots.discardAndClose(snapshot)
                val merged = apply(cloud)
                if (merged != cloud) save(activity, merged) else {
                    lastSaved = merged
                    _state.value = CloudState.Synced
                }
            }
            .addOnFailureListener { error ->
                Diagnostics.log("cloud: abrir falhou ${error.message}")
                _state.value = CloudState.Error
            }
    }

    override fun save(activity: Activity, data: SaveData) {
        if (_state.value == CloudState.SignedOut || data == lastSaved) return
        val snapshots = PlayGames.getSnapshotsClient(activity)
        snapshots.open(SNAPSHOT, true, SnapshotsClient.RESOLUTION_POLICY_HIGHEST_PROGRESS)
            .addOnSuccessListener { result ->
                val snapshot = result.data ?: return@addOnSuccessListener
                snapshot.snapshotContents.writeBytes(data.encode().toByteArray())
                val meta = SnapshotMetadataChange.Builder()
                    .setDescription("Level ${data.level}")
                    .setProgressValue(data.level.toLong())
                    .build()
                snapshots.commitAndClose(snapshot, meta)
                    .addOnSuccessListener {
                        lastSaved = data
                        _state.value = CloudState.Synced
                    }
                    .addOnFailureListener { error -> Diagnostics.log("cloud: gravar falhou ${error.message}") }
            }
            .addOnFailureListener { error -> Diagnostics.log("cloud: abrir p/ gravar falhou ${error.message}") }
    }

    // ---- Conquistas --------------------------------------------------------------------

    private val achievementIds: Map<Achievement, String> = Achievement.entries.mapNotNull { a ->
        val res = app.resources.getIdentifier(a.resName, "string", app.packageName)
        val id = if (res == 0) "" else app.getString(res)
        if (id.isBlank()) null else a to id
    }.toMap()
    private val unlockedThisSession = mutableSetOf<Achievement>()

    override val hasAchievements: Boolean get() = achievementIds.isNotEmpty()

    override fun unlock(activity: Activity, achievements: Set<Achievement>) {
        if (_state.value != CloudState.Synced && _state.value != CloudState.Syncing) return
        val client = PlayGames.getAchievementsClient(activity)
        for (a in achievements) {
            val id = achievementIds[a] ?: continue
            if (unlockedThisSession.add(a)) client.unlock(id)
        }
    }

    override fun showAchievements(activity: Activity) {
        PlayGames.getAchievementsClient(activity).achievementsIntent
            .addOnSuccessListener { intent -> activity.startActivityForResult(intent, RC_ACHIEVEMENTS) }
            .addOnFailureListener { error -> Diagnostics.log("cloud: conquistas ${error.message}") }
    }

    private companion object {
        const val SNAPSHOT = "progress"
        const val RC_ACHIEVEMENTS = 9003
    }
}
