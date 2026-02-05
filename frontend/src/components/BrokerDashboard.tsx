import React, { useEffect, useState, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const BROKER_TYPES = ['KAFKA', 'RABBITMQ', 'NATS', 'MOSQUITTO'];

interface BrokerStatus {
  type: string;
  status: string;
  lastConnected: string | null;
  lastDisconnected: string | null;
  recoveryTimeMs: number | null;
}

const BrokerDashboard = () => {
  const [statuses, setStatuses] = useState<Record<string, BrokerStatus>>({});
  const [logs, setLogs] = useState<string[]>([]);
  const stompClient = useRef<Client | null>(null);

  useEffect(() => {
    // Initial status fetch
    fetch('http://localhost:8080/api/brokers/status')
      .then(res => res.json())
      .then(data => {
        const statusMap: Record<string, BrokerStatus> = {};
        data.forEach((s: BrokerStatus) => {
          statusMap[s.type] = s;
        });
        setStatuses(statusMap);
      });

    // WebSocket setup
    const socket = new SockJS('http://localhost:8080/ws-broker');
    const client = new Client({
      webSocketFactory: () => socket,
      onConnect: () => {
        console.log('Connected to WS');
        client.subscribe('/topic/status', (message) => {
          const updatedStatus: BrokerStatus = JSON.parse(message.body);
          setStatuses(prev => ({
            ...prev,
            [updatedStatus.type]: updatedStatus
          }));
          addLog(`${updatedStatus.type} status changed to ${updatedStatus.status} ${updatedStatus.recoveryTimeMs ? `(Recovered in ${updatedStatus.recoveryTimeMs}ms)` : ''}`);
        });
      },
    });

    client.activate();
    stompClient.current = client;

    return () => {
      client.deactivate();
    };
  }, []);

  const addLog = (msg: string) => {
    setLogs(prev => [msg, ...prev].slice(0, 50));
  };

  const handleSendMessage = (type: string, qos: number) => {
    fetch(`http://localhost:8080/api/brokers/${type}/send?payload=Test Message at ${new Date().toISOString()}&qos=${qos}`, {
      method: 'POST'
    }).then(() => {
      addLog(`Sent test message to ${type} (QoS ${qos})`);
    });
  };

  return (
    <div className="p-8 max-w-6xl mx-auto">
      <h1 className="text-4xl font-bold mb-8 text-transparent bg-clip-text bg-gradient-to-r from-blue-400 to-emerald-400">
        Message Broker Connectivity Explorer
      </h1>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-12">
        {BROKER_TYPES.map(type => {
          const s = statuses[type];
          const isConnected = s?.status === 'CONNECTED';
          return (
            <div key={type} className="bg-slate-800 border-2 border-slate-700 rounded-2xl p-6 shadow-xl transition-all hover:scale-105">
              <div className="flex justify-between items-center mb-4">
                <h2 className="text-xl font-bold">{type}</h2>
                <div className={`w-3 h-3 rounded-full ${isConnected ? 'bg-emerald-500 shadow-[0_0_10px_#10b981]' : 'bg-rose-500 shadow-[0_0_10px_#f43f5e]'}`} />
              </div>
              
              <div className="space-y-2 text-sm text-slate-400 mb-6">
                <p>Status: <span className={isConnected ? 'text-emerald-400' : 'text-rose-400'}>{s?.status || 'UNKNOWN'}</span></p>
                <p>Recovery: <span className="text-blue-400">{s?.recoveryTimeMs ? `${s.recoveryTimeMs}ms` : 'N/A'}</span></p>
              </div>

              <div className="grid grid-cols-3 gap-2">
                {[0, 1, 2].map(qos => (
                  <button
                    key={qos}
                    onClick={() => handleSendMessage(type, qos)}
                    className="px-2 py-1 text-xs bg-slate-700 hover:bg-blue-600 rounded transition-colors"
                  >
                    QoS {qos}
                  </button>
                ))}
              </div>
            </div>
          );
        })}
      </div>

      <div className="bg-slate-900 rounded-2xl p-6 border-2 border-slate-800">
        <h3 className="text-xl font-bold mb-4 flex items-center">
          <span className="mr-2">📝</span> Activity Log
        </h3>
        <div className="h-64 overflow-y-auto font-mono text-sm space-y-1">
          {logs.map((log, i) => (
            <div key={i} className="text-slate-400 border-l-2 border-slate-700 pl-3 py-1">
              <span className="text-slate-600">[{new Date().toLocaleTimeString()}]</span> {log}
            </div>
          ))}
          {logs.length === 0 && <p className="text-slate-600 italic">No activity yet...</p>}
        </div>
      </div>
    </div>
  );
};

export default BrokerDashboard;
