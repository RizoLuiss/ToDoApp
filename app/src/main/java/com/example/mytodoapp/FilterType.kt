package com.example.mytodoapp

sealed class FilterType
object AllFilter : FilterType()
object PendingFilter : FilterType()
object CompletedFilter : FilterType()