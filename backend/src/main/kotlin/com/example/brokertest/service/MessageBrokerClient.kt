package com.example.brokertest.service

import com.example.brokertest.model.BrokerType

interface MessageBrokerClient {
    fun getType(): BrokerType
    fun connect()
    fun disconnect()
    fun sendMessage(payload: String, qos: Int)
}
