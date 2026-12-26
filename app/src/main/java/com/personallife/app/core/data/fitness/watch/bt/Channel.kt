package com.personallife.app.core.data.fitness.watch.bt

enum class Channel {
    Unknown,
    Version,
    ProtobufCommand,
    Activity,
    Data,
    Authentication,
}

fun interface ChannelHandler {
    fun handle(payload: ByteArray)
}
