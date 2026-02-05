package com.example.brokertest.service

import com.example.brokertest.model.BrokerType
import com.example.brokertest.model.ConnectionStatus
import org.springframework.amqp.rabbit.connection.Connection
import org.springframework.amqp.rabbit.connection.ConnectionListener
import org.springframework.amqp.rabbit.connection.ConnectionFactory
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Service
import javax.annotation.PostConstruct

@Service
class RabbitMQClient(
    private val monitorService: BrokerMonitorService,
    private val connectionFactory: ConnectionFactory,
    private val rabbitTemplate: RabbitTemplate
) : MessageBrokerClient {

    @PostConstruct
    override fun connect() {
        connectionFactory.addConnectionListener(object : ConnectionListener {
            override fun onCreate(connection: Connection) {
                monitorService.updateStatus(getType(), ConnectionStatus.CONNECTED)
            }

            override fun onClose(connection: Connection) {
                monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
            }
        })
        
        // Trigger initial connection check
        try {
            connectionFactory.createConnection()
        } catch (e: Exception) {
            monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
        }
    }

    override fun getType(): BrokerType = BrokerType.RABBITMQ

    override fun disconnect() {
        // Spring handles connection pool
    }

    override fun sendMessage(payload: String, qos: Int) {
        // RabbitMQ QoS is usually about prefetch or publisher confirms.
        // We'll treat qos > 0 as needing mandatory/confirm.
        rabbitTemplate.convertAndSend("test-exchange", "test-routing-key", payload)
    }
}
