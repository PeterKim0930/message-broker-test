package com.example.brokertest.service

import com.example.brokertest.model.BrokerType
import com.example.brokertest.model.ConnectionStatus
import org.eclipse.paho.mqttv5.client.*
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence
import org.eclipse.paho.mqttv5.common.MqttMessage
import org.eclipse.paho.mqttv5.common.packet.MqttProperties
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import javax.annotation.PostConstruct

@Service
class MosquittoClient(
    private val monitorService: BrokerMonitorService,
    @Value("\${mqtt.broker.url:tcp://localhost:1883}") private val brokerUrl: String
) : MessageBrokerClient {

    private var client: MqttAsyncClient? = null

    @PostConstruct
    override fun connect() {
        try {
            client = MqttAsyncClient(brokerUrl, "broker-test-backend", MemoryPersistence())
            val options = MqttConnectionOptions().apply {
                isAutomaticReconnect = true
                isCleanStart = true
            }

            client?.setCallback(object : MqttCallback {
                override fun disconnected(disconnectResponse: MqttDisconnectResponse?) {
                    monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
                }

                override fun mqttErrorOccurred(exception: MqttException?) {
                    monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    println("MQTT Message arrived on $topic: ${message?.payload?.decodeToString()}")
                }

                override fun deliveryComplete(token: IMqttToken?) {}

                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    monitorService.updateStatus(getType(), ConnectionStatus.CONNECTED)
                }

                override fun authPacketArrived(reasonCode: Int, properties: MqttProperties?) {}
            })

            client?.connect(options)
            monitorService.updateStatus(getType(), ConnectionStatus.RECONNECTING)
        } catch (e: Exception) {
            monitorService.updateStatus(getType(), ConnectionStatus.DISCONNECTED)
            e.printStackTrace()
        }
    }

    override fun getType(): BrokerType = BrokerType.MOSQUITTO

    override fun disconnect() {
        client?.disconnect()
    }

    override fun sendMessage(payload: String, qos: Int) {
        val message = MqttMessage(payload.toByteArray()).apply {
            this.qos = qos
        }
        client?.publish("test/topic", message)
    }
}
