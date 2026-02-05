package com.example.brokertest.controller

import com.example.brokertest.model.BrokerStatus
import com.example.brokertest.model.BrokerType
import com.example.brokertest.service.BrokerMonitorService
import com.example.brokertest.service.MessageBrokerClient
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/brokers")
@CrossOrigin("*")
class BrokerController(
    private val monitorService: BrokerMonitorService,
    private val brokerClients: List<MessageBrokerClient>
) {

    @GetMapping("/status")
    fun getStatuses(): List<BrokerStatus> = monitorService.getStatuses()

    @PostMapping("/{type}/send")
    fun sendMessage(
        @PathVariable type: BrokerType,
        @RequestParam payload: String,
        @RequestParam(defaultValue = "0") qos: Int
    ): String {
        val client = brokerClients.find { it.getType() == type }
            ?: return "Broker not found"
        
        client.sendMessage(payload, qos)
        return "Message sent to $type with QoS $qos"
    }
}
