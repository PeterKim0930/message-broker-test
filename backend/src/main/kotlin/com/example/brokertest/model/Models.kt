package com.example.brokertest.model

import java.time.LocalDateTime

enum class BrokerType {
    KAFKA, RABBITMQ, NATS, MOSQUITTO
}

enum class ConnectionStatus {
    CONNECTED, DISCONNECTED, RECONNECTING
}

data class BrokerStatus(
    val type: BrokerType,
    val status: ConnectionStatus,
    val lastConnected: LocalDateTime? = null,
    val lastDisconnected: LocalDateTime? = null,
    val recoveryTimeMs: Long? = null
)

data class TestMessage(
    val broker: BrokerType,
    val payload: String,
    val qos: Int = 0,
    val timestamp: LocalDateTime = LocalDateTime.now()
)
