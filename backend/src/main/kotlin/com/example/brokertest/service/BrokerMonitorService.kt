package com.example.brokertest.service

import com.example.brokertest.model.BrokerStatus
import com.example.brokertest.model.BrokerType
import com.example.brokertest.model.ConnectionStatus
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap

@Service
class BrokerMonitorService(
    private val messagingTemplate: org.springframework.messaging.simp.SimpMessagingTemplate
) {
    private val statuses = ConcurrentHashMap<BrokerType, BrokerStatus>()

    init {
        BrokerType.values().forEach {
            statuses[it] = BrokerStatus(it, ConnectionStatus.DISCONNECTED)
        }
    }

    fun updateStatus(type: BrokerType, newStatus: ConnectionStatus) {
        val current = statuses[type] ?: return
        if (current.status == newStatus) return

        val now = LocalDateTime.now()
        var lastConnected = current.lastConnected
        var lastDisconnected = current.lastDisconnected
        var recoveryTimeMs = current.recoveryTimeMs

        if (newStatus == ConnectionStatus.CONNECTED) {
            lastConnected = now
            if (current.status == ConnectionStatus.DISCONNECTED || current.status == ConnectionStatus.RECONNECTING) {
                if (lastDisconnected != null) {
                    recoveryTimeMs = java.time.Duration.between(lastDisconnected, now).toMillis()
                }
            }
        } else if (newStatus == ConnectionStatus.DISCONNECTED) {
            lastDisconnected = now
        }

        val updated = BrokerStatus(type, newStatus, lastConnected, lastDisconnected, recoveryTimeMs)
        statuses[type] = updated
        println("Status updated for $type: $newStatus (Recovery: ${recoveryTimeMs}ms)")
        
        // Push status update via WebSocket
        messagingTemplate.convertAndSend("/topic/status", updated)
    }

    fun getStatuses(): List<BrokerStatus> = statuses.values.toList()
    
    fun getStatus(type: BrokerType): BrokerStatus? = statuses[type]
}
