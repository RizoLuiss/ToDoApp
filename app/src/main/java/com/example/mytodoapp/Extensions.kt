package com.example.mytodoapp

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

fun <T, R : Comparable<R>> Flow<List<T>>.sortedBy(selector: (T) -> R?): Flow<List<T>> {
    return this.map { list -> list.sortedBy(selector) }
}

fun <T, R : Comparable<R>> Flow<List<T>>.sortedByDescending(selector: (T) -> R?): Flow<List<T>> {
    return this.map { list -> list.sortedByDescending(selector) }
}