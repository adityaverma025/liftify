package com.adityaverma.liftify.workout.domain.model

data class Exercise(
    val id: String,
    val name: String,
    val primaryMuscle: String,
    val equipment: String,
    val instructions: String = ""
)
