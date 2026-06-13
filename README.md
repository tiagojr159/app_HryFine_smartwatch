# OpenWatch Connect

Aplicativo Android moderno em Kotlin, Jetpack Compose e MVVM para conexão e análise BLE de smartwatches genéricos, como S11, D20 e similares.

## Recursos

- Escaneamento Bluetooth Low Energy com nome, MAC e RSSI.
- Conexão BLE, descoberta de services e characteristics.
- Árvore completa de UUIDs para análise do protocolo.
- Sniffer BLE com leitura, escrita, notificações, indicações, timestamp, HEX e ASCII.
- Console para ler, escrever HEX e habilitar notifications/indications.
- Dashboard abstrato para passos, batimentos, sono, bateria, distância e calorias.
- Tela "Módulos HryFine/S11" com Saúde, Atividade Física, Comunicação, Bluetooth,
  Personalização, Utilidades, Configurações Avançadas, Cloud, OTA e Modo Desenvolvedor.
- Comandos para frequência cardíaca manual/automática, SpO2, pressão estimada,
  relatórios de sono, metas, modos esportivos, notificações por app, contatos,
  chamadas, anti-perda, encontrar relógio/celular, watchfaces, papel de parede,
  brilho, idioma, formato 12h/24h, despertador, água, sedentarismo, câmera,
  música, clima, calendário, vibração, OTA e nuvem.
- Estrutura de sincronização de hora, data e configurações.
- Módulo preparado para encaminhar notificações Android para o relógio.
- Persistência dos logs em Room.
- Exportação JSON e CSV.

## Módulos internos

1. BLE Manager
2. Device Scanner
3. Health Manager
4. Notification Manager
5. Watchface Manager
6. OTA Update Manager
7. Fitness Manager
8. Cloud Sync Manager
9. Device Logs
10. Protocol Analyzer

## Observação

O projeto não contém código proprietário nem engenharia reversa ilegal. As camadas `GenericSmartwatchProtocolInterpreter` e `FeatureCommandBuilder` são propositalmente genéricas para que o protocolo de cada relógio seja documentado a partir dos logs coletados pelo próprio usuário.
