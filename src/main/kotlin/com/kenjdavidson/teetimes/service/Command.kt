package com.kenjdavidson.teetimes.service

interface Command

fun interface CommandHandler<C : Command, R> {
    fun handle(command: C): R
}
