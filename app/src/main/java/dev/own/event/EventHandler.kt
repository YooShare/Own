package dev.own.event

fun interface EventHandler<E> {
    fun handleEvent(event: E)
}
