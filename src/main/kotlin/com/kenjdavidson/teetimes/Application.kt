package com.kenjdavidson.teetimes

import io.micronaut.runtime.Micronaut.run

object Application

fun main(args: Array<String>) {
    run(Application::class.java, *args)
}
