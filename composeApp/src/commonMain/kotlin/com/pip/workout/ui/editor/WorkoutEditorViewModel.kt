package com.pip.workout.ui.editor

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.pip.workout.data.repository.WorkoutRepository
import com.pip.workout.domain.model.Exercise
import com.pip.workout.domain.model.Segment
import com.pip.workout.domain.model.SegmentKind
import com.pip.workout.domain.model.SegmentMode

/** Editable in-memory segment row; [localId] keys drag-and-drop animations. */
data class DraftSegment(
    val localId: Long,
    val kind: SegmentKind,
    val exercise: Exercise?,
    val mode: SegmentMode,
    val durationSeconds: Int?,
    val targetReps: Int?,
)

/**
 * Editor state holder (T026): loads a workout's segments, applies add /
 * duplicate / remove / reorder / edit, and persists via a single transactional
 * position rewrite (SC-004: saved sequence must match arranged sequence
 * exactly across process death).
 */
class WorkoutEditorViewModel(
    private val workoutId: Long,
    private val repository: WorkoutRepository,
) {
    private var nextLocalId = 1L

    val segments = mutableStateListOf<DraftSegment>()
    val workoutName = mutableStateOf("")
    val loaded = mutableStateOf(false)
    val dirty = mutableStateOf(false)

    suspend fun load() {
        if (loaded.value) return
        workoutName.value = repository.getById(workoutId)?.name.orEmpty()
        segments.clear()
        repository.getSegmentsWithExercises(workoutId).forEach { sw ->
            segments += DraftSegment(
                localId = nextLocalId++,
                kind = sw.segment.kind,
                exercise = sw.exercise,
                mode = sw.segment.mode,
                durationSeconds = sw.segment.durationSeconds,
                targetReps = sw.segment.targetReps,
            )
        }
        loaded.value = true
    }

    fun move(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in segments.indices || toIndex !in segments.indices) return
        segments.add(toIndex, segments.removeAt(fromIndex))
        dirty.value = true
    }

    fun upsert(draft: DraftSegment) {
        val index = segments.indexOfFirst { it.localId == draft.localId }
        if (index >= 0) segments[index] = draft else segments += draft
        dirty.value = true
    }

    fun newDraft(kind: SegmentKind): DraftSegment = DraftSegment(
        localId = nextLocalId++,
        kind = kind,
        exercise = null,
        mode = SegmentMode.TIMED,
        durationSeconds = if (kind == SegmentKind.BREAK) 60 else 45,
        targetReps = null,
    )

    fun duplicate(draft: DraftSegment) {
        val index = segments.indexOfFirst { it.localId == draft.localId }
        if (index >= 0) {
            segments.add(index + 1, draft.copy(localId = nextLocalId++))
            dirty.value = true
        }
    }

    fun remove(localId: Long) {
        segments.removeAll { it.localId == localId }
        dirty.value = true
    }

    suspend fun rename(name: String) {
        workoutName.value = name
        repository.rename(workoutId, name)
    }

    suspend fun save() {
        repository.saveSegments(
            workoutId = workoutId,
            segments = segments.mapIndexed { index, d ->
                Segment(
                    workoutId = workoutId,
                    position = index,
                    kind = d.kind,
                    exerciseId = d.exercise?.id,
                    mode = if (d.kind == SegmentKind.EXERCISE) d.mode else SegmentMode.TIMED,
                    durationSeconds = if (d.mode == SegmentMode.TAP_TO_ADVANCE && d.kind == SegmentKind.EXERCISE) {
                        null
                    } else {
                        d.durationSeconds
                    },
                    targetReps = d.targetReps,
                )
            },
        )
        dirty.value = false
    }
}
