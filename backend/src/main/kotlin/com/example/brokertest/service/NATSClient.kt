package com.example.brokertest.service

import com.example.brokertest.model.BrokerType
import com.example.brokertest.model.ConnectionStatus
import io.nats.client.Connection
import io.nats.client.ConnectionListener
import io.nats.client.Nats
import io.nats.client.Options
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import javax.annotation.PostConstruct

@Service
class NATSClient(
    private val monitorService: BrokerMonitorService,
    @Value("\${nats.broker.url:nats://localhost:4222}") private val brokerUrl: String
) : MessageBrokerClient {

    private var connection: Connection? = null

    @PostConstruct
    override fun connect() {
        try {
            val options = Options.Builder()
                .server(brokerUrl)
                .connectionListener { conn, type ->
                    when (type) {
                        ConnectionListener.Events.CONNECTED -> monitorService.updateStatus(getType(), ConnectionStatus.CONNECTED)
                        ConnectionListener.Events.DISCONNECTED -> monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
                        ConnectionListener.Events.RECONNECTED -> monitorService.updateStatus(getType(), ConnectionStatus.CONNECTED)
                        else -> {}
                    }
                }
                .maxReconnects(-1) // Infinite reconnect
                .build()

            connection = Nats.connect(options)
        } catch (e: Exception) {
            monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
            e.printStackTrace()
        }
    }

    override fun getType(): BrokerType = BrokerType.NATS

    override fun disconnect() {
        connection?.close()
    }

    override fun sendMessage(payload: String, qos: Int) {
        // NATS simple publish doesn't have QoS in the same way as MQTT, 
        // but JetStream has publish confirmations.
        // For simplicity in this test, we use plain publish.
        connection?.publish("test.topic", payload.toByteArray())
    }
}
