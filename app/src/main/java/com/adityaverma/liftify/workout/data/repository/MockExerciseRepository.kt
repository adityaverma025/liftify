package com.adityaverma.liftify.workout.data.repository

import android.content.Context
import android.util.Log
import com.adityaverma.liftify.workout.domain.model.Exercise
import com.adityaverma.liftify.workout.domain.repository.ExerciseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.Locale

class MockExerciseRepository(private val context: Context) : ExerciseRepository {
    private val TAG = "MockExerciseRepository"
    
    @Volatile
    private var cachedExercises: List<Exercise>? = null

    private suspend fun getOrLoadExercises(): List<Exercise> {
        return cachedExercises ?: withContext(Dispatchers.IO) {
            val loaded = loadExercisesFromCsv()
            cachedExercises = loaded
            Log.d(TAG, "MockExerciseRepository initialized with ${loaded.size} exercises")
            loaded
        }
    }

    override fun getExercises(): Flow<List<Exercise>> = flow {
        emit(getOrLoadExercises())
    }.flowOn(Dispatchers.IO)

    override suspend fun getExerciseById(id: String): Exercise? {
        val exercises = getOrLoadExercises()
        // First try finding by the unique ID
        val exercise = exercises.find { it.id == id }
        if (exercise != null) return exercise
        
        // Fallback: try finding by name (to handle old IDs from previous implementations)
        return exercises.find { 
            it.name.lowercase(Locale.ROOT).replace("[^a-z0-9]".toRegex(), "_") == id 
        }
    }

    override fun searchExercises(query: String): Flow<List<Exercise>> = flow {
        val exercises = getOrLoadExercises()
        val sanitizedQuery = query.trim().lowercase(Locale.ROOT)
        if (sanitizedQuery.isBlank()) {
            emit(exercises)
            return@flow
        }
        
        val searchTokens = sanitizedQuery.split("\\s+".toRegex()).filter { it.isNotBlank() }
        
        val results = exercises.asSequence()
            .map { exercise ->
                val score = calculateRelevanceScore(exercise, sanitizedQuery, searchTokens)
                exercise to score
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Exercise, Int>> { it.second }.thenBy { it.first.name })
            .map { it.first }
            .toList()
            
        emit(results)
    }.flowOn(Dispatchers.Default)

    override fun getUniqueMuscles(): Flow<List<String>> = flow {
        val exercises = getOrLoadExercises()
        emit(exercises.map { it.primaryMuscle }.distinct().sorted())
    }.flowOn(Dispatchers.Default)

    override fun getUniqueEquipment(): Flow<List<String>> = flow {
        val exercises = getOrLoadExercises()
        emit(exercises.map { it.equipment }.distinct().sorted())
    }.flowOn(Dispatchers.Default)

    private fun calculateRelevanceScore(exercise: Exercise, query: String, tokens: List<String>): Int {
        val name = exercise.name.lowercase(Locale.ROOT)
        var score = 0

        // 1. Exact name match (highest priority)
        if (name == query) {
            score += 2000
        }
        
        // 2. Name starts with the full query
        if (name.startsWith(query)) {
            score += 1000
        }
        
        // 3. Name contains the full query as a substring
        if (name.contains(query)) {
            score += 500
        }

        // 4. Individual token matching
        var tokenMatchCount = 0
        for (token in tokens) {
            if (name.contains(token)) {
                tokenMatchCount++
                // Bonus if the token matches a word start in the name
                if (name.startsWith(token) || name.contains(" $token")) {
                    score += 100
                }
            }
        }
        score += tokenMatchCount * 50

        return score
    }

    private fun loadExercisesFromCsv(): List<Exercise> {
        val list = mutableListOf<Exercise>()
        try {
            context.assets.open("exercises.csv").use { inputStream ->
                val reader = inputStream.bufferedReader()
                
                // Read header
                var headerLine = reader.readLine() ?: return emptyList()
                if (headerLine.startsWith("\uFEFF")) {
                    headerLine = headerLine.substring(1)
                }

                // Identify columns by looking for keywords in the authoritative dataset
                val headerTokens = parseCsvLine(headerLine, ",").map { it.trim().lowercase(Locale.ROOT).replace("\"", "") }
                
                val nameIdx = headerTokens.indexOfFirst { it == "exercise name" }
                val muscleIdx = headerTokens.indexOfFirst { it == "muscle" }
                val equipIdx = headerTokens.indexOfFirst { it == "equipment" }
                val instructIdx = headerTokens.indexOfFirst { it == "instructions" }

                // Fallback to defaults if column detection fails
                val finalNameIdx = if (nameIdx != -1) nameIdx else 0
                val finalMuscleIdx = if (muscleIdx != -1) muscleIdx else 1
                val finalEquipIdx = if (equipIdx != -1) equipIdx else 2
                val finalInstructIdx = if (instructIdx != -1) instructIdx else 3

                reader.forEachLine { line ->
                    if (line.isBlank()) return@forEachLine
                    
                    val values = parseCsvLine(line, ",")
                    if (values.size > finalNameIdx) {
                        val name = values[finalNameIdx].trim().replace("\"", "")
                        if (name.isEmpty()) return@forEachLine
                        
                        val muscle = if (values.size > finalMuscleIdx) values[finalMuscleIdx].trim().replace("\"", "") else "Other"
                        val equipment = if (values.size > finalEquipIdx) values[finalEquipIdx].trim().replace("\"", "") else "Other"
                        val instructions = if (values.size > finalInstructIdx) values[finalInstructIdx].trim().replace("\"", "") else ""

                        // UNIQUE ID: Combine name, muscle, and equipment to avoid scroll crashes from duplicate names
                        val rawId = "${name}_${muscle}_${equipment}"
                        val id = rawId.lowercase(Locale.ROOT).replace("[^a-z0-9]".toRegex(), "_")

                        list.add(
                            Exercise(
                                id = id,
                                name = name,
                                primaryMuscle = muscle.ifEmpty { "Other" },
                                equipment = equipment.ifEmpty { "Other" },
                                instructions = instructions
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading exercises", e)
        }
        return list.sortedBy { it.name }
    }

    private fun parseCsvLine(line: String, delimiter: String): List<String> {
        val result = mutableListOf<String>()
        var inQuotes = false
        var i = 0
        val current = StringBuilder()
        val delimChar = delimiter[0]
        
        while (i < line.length) {
            val char = line[i]
            if (char == '\"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '\"') {
                    current.append('\"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (char == delimChar && !inQuotes) {
                result.add(current.toString())
                current.setLength(0)
            } else {
                current.append(char)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
