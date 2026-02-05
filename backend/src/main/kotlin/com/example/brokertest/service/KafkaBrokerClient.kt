package com.example.brokertest.service

import com.example.brokertest.model.BrokerType
import com.example.brokertest.model.ConnectionStatus
import org.apache.kafka.clients.admin.AdminClient
import org.apache.kafka.clients.admin.AdminClientConfig
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service
import java.util.*
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.annotation.PostConstruct

@Service
class KafkaBrokerClient(
    private val monitorService: BrokerMonitorService,
    private val kafkaTemplate: KafkaTemplate<String, String>,
    @org.springframework.beans.factory.annotation.Value("\${spring.kafka.bootstrap-servers:localhost:9092}") private val bootstrapServers: String
) : MessageBrokerClient {

    private var adminClient: AdminClient? = null
    private val scheduler = Executors.newSingleThreadScheduledExecutor()

    @PostConstruct
    override fun connect() {
        val props = Properties()
        props[AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG] = bootstrapServers
        adminClient = AdminClient.create(props)

        // Start a health check poller for Kafka
        scheduler.scheduleAtFixedRate({
            checkStatus()
        }, 0, 5, TimeUnit.SECONDS)
    }

    private fun checkStatus() {
        try {
            adminClient?.describeCluster()?.nodes()?.get(2, TimeUnit.SECONDS)
            monitorService.updateStatus(getType(), ConnectionStatus.CONNECTED)
        } catch (e: Exception) {
            monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
        }
    }

    override fun getType(): BrokerType = BrokerType.KAFKA

    override fun disconnect() {
        adminClient?.close()
        scheduler.shutdown()
    }

    override fun sendMessage(payload: String, qos: Int) {
        // Kafka doesn't have QoS 0,1,2 in MQTT sense, but has Acks.
        // We can't change Acks per message easily on the same producer without complex setup.
        // For this test, we'll just send.
        kafkaTemplate.send("test-topic", payload)
    }
}
