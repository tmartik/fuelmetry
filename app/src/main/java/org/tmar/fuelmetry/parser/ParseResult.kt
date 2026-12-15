package org.tmar.fuelmetry.parser

data class ParseResult(
    val imageType: String,
    val data: String?,
    val model: String,
    val version: String
)