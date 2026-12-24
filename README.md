<div align="center">

# Gree AC Remote — YAN1F1 Edition

**Controle remoto nativo por Infravermelho (IR Blaster) com Ciclo Inteligente Noturno Anti-Pico e interface Windows 11 Fluent Design**

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Win11_Fluent-60CDFF?style=for-the-badge&logo=jetpackcompose&logoColor=000000)
![Android](https://img.shields.io/badge/Android-8.0_a_15_%2F_HyperOS-3DDC84?style=for-the-badge&logo=android&logoColor=000000)
![IR 38 kHz](https://img.shields.io/badge/IR_Blaster-38_kHz_64--bit-0078D4?style=for-the-badge)
![Gree YAN1F1](https://img.shields.io/badge/Modelo-Gree_YAN1F1-202020?style=for-the-badge)
![Offline](https://img.shields.io/badge/100%25_Offline-Zero_Ads-6CCB5F?style=for-the-badge&logoColor=000000)
![Versão](https://img.shields.io/badge/Release-v1.3.0-60CDFF?style=for-the-badge&logoColor=000000)

</div>

---

## Visão Geral

O **Gree AC Remote (YAN1F1 Edition)** é um aplicativo Android nativo desenvolvido em **Kotlin + Jetpack Compose** para controlar aparelhos de ar-condicionado **Gree YAN1F1 (convencionais / não-inverter)** utilizando exclusivamente o **emissor Infravermelho (`ConsumerIrManager`)** integrado em smartphones como o **Redmi Note 13 Pro**.

Diferente de aplicativos de controle remoto sobrecarregados com anúncios, assinaturas e telemetria, este projeto é **100% offline** (sequer solicita permissão `INTERNET`), gera dinamicamente os frames de **64 bits do protocolo Gree em 38 kHz** e traz um motor de automação noturna projetado especificamente para **qualidade do sono, conforto térmico para quem sente frio (`>= 22°C`) e economia de energia sem castigar o compressor**.

---

## Destaques e Funcionalidades

### 1. Controle IR Nativo 38 kHz (`Gree YAN1F1`)
- **Codificador Dinâmico Gree 64-bit (`GreeProtocolEncoder`):** monta os 8 bytes LSB-first com portadora `38 kHz`, cabeçalho AGC `9000/4500 µs`, footer `010`, inter-block gap `19980 µs` e checksum nibble 4-bit validado por testes unitários.
- **Controle Completo:** Power, Temperatura (`16°C–30°C`), Modos (`Auto`, `Frio`, `Secar`, `Vent.`, `Quente`), Ventilação (`Auto`, `Baixa`, `Média`, `Alta`, `Turbo`) e funções avançadas (`Swing`, `Sleep`, `LED`, `X-Fan`, `Econo`).
- **Diagnóstico Pronto Hex (`ProntoHexParser`):** painel expansível para decodificar e disparar códigos Pronto Hex raw (`0000 ...`) diretamente pelo IR Blaster.

### 2. Ciclo Inteligente Noturno — Modo Automático Anti-Pico vs Manual
Em aparelhos não-inverter, ligar e desligar o compressor com frequência excessiva gera **picos de corrente de partida** (*inrush current*), desgaste mecânico e ruído. O modo **Automático (`AUTO_ECO_SLEEP`)** utiliza **Inércia Térmica Longa** em 4 estágios progressivos (~5 a 6 partidas em uma noite de 8h — redução de >60% nos picos de partida comparado a ciclos curtos):

| Estágio | Janela | Fase Frio / Ventilação | Temperatura na Cama (Perfil Friento 24°C) | Objetivo |
| :--- | :--- | :--- | :---: | :--- |
| **1. Carga Térmica** | `0h → 1h15` | `30 min` Frio / `45 min` Vento | `24°C` | Remove o calor inicial do quarto e do colchão em uma única partida |
| **2. Manutenção Longa** | `1h15 → 4h15` | `20 min` Frio / `50 min` Vento | `25°C` | Sustenta o sono profundo aproveitando a inércia térmica das paredes |
| **3. Madrugada Ultra-Longa** | `4h15+` | `15 min` Frio / `55 min` Vento | `26°C` | Evita sensação de frio na madrugada com compressor em repouso prolongado |
| **4. Pré-Despertar** | `Últimos 45 min` | `0 min` Frio / `45 min` Vento | Somente Ventilação | Acordar confortável sem choque térmico → desliga com **X-Fan** |

- **Perfis Térmicos para Frientos (`>= 22°C`):** `Conforto 23°C` (`~72% eco`), `Friento 24°C` (`~76% eco`, padrão) e `Ultra Eco 25°C` (`~80% eco`).
- **Proteção de Compressor (RNF01):** trava rigorosa de **mínimo 5 minutos por fase** em ambos os modos (Automático e Manual) + guarda anti-pico de fim de noite que impede partidas curtas imediatamente antes do Pré-Despertar.
- **Conforto Noturno:** ventilação silenciosa (`LOW`) no modo automático e opção **"Apagar LED do ar-condicionado à noite"** (`light = false`).
- **Modo Manual Completo:** permite personalizar tempos de Frio/Ventilação (`5..120 min`), temperatura (`16..30°C`), velocidades, presets rápidos e desligamento automático (`Contínuo`, `2h`–`10h`).

### 3. Diagnóstico de Sensor & Compensação Teto → Cama (`0°C` a `+3°C`)
O sensor interno do split fica próximo ao **teto**, onde o ar quente se acumula (tipicamente `1°C` a `3°C` mais quente que no nível da cama).
- **Transparência de Hardware (`AndroidAmbientTemperatureProvider`):** verifica se o aparelho possui `Sensor.TYPE_AMBIENT_TEMPERATURE`. No **Redmi Note 13 Pro** (que não possui termômetro de ar ambiente), exibe a temperatura da bateria apenas como diagnóstico honesto — **sem jamais usar a bateria quente como termostato falso**.
- **Compensação de Altura:** permite somar `+0°C` a `+3°C` (padrão `+2°C`) ao setpoint enviado ao ar-condicionado (ex.: *Cama ~24°C → AC no teto ajustado para 26°C*).

### 4. Meus Presets Personalizados
- Salve qualquer combinação atual (Modo Automático ou Manual, tempos, temperatura, compensação teto→cama, duração total e LED noturno) com um nome personalizado.
- Persistência local em JSON via `SharedPreferences`, aplicação em 1 toque e exclusão rápida.

### 5. Execução Confiável em Segundo Plano (Tela Bloqueada)
- **`SmartCycleForegroundService`** (`foregroundServiceType="specialUse"`) com `PARTIAL_WAKE_LOCK` liberado deterministicamente ao parar/encerrar.
- **Disparo IR Duplo (`300 ms`):** cada troca de fase transmite o frame `YAN1F1` 2x sob `Mutex` para alta confiabilidade de recepção.
- **Notificação Persistente Silenciosa (`IMPORTANCE_LOW`):** exibe estágio, temperatura AC/Cama, tempo restante e botões diretos **"Pausar/Retomar"** e **"Parar Ciclo"**.

### 6. Design System — Windows 11 Fluent (WinUI 3)
- **Mica Base (`#202020`)** com ambient blobs sutis (`#60CDFF` e `#3B5998` a 4%), superfícies **Acrylic** em diálogos e cabeçalho.
- **Geometria estrita:** `8dp` para cards/diálogos e `4dp` para botões, inputs e badges `<kbd>`.
- **Controles autênticos Win11:** borda inferior iluminada (*key-light*), pílula vertical esquerda (`3dp`, `#60CDFF`) em abas ativas, compressão tátil `scale(0.97f)` (`167ms`), números tabulares (`tnum`) em relógios/temperaturas e **zero emojis** (ícones vetoriais `ImageVector` puros).

---

## Arquitetura do Projeto

```mermaid
flowchart TD
    UI["Compose UI (Win11 Fluent / Mica & Acrylic)"] --> VM["AcRemoteViewModel (StateFlow + Mutex)"]
    VM --> REPO["AcStateRepository & CycleConfigRepository (SharedPreferences)"]
    VM --> SENSOR["AmbientTemperatureProvider (TYPE_AMBIENT_TEMPERATURE / Battery Diag)"]
    VM --> FGS["SmartCycleForegroundService (specialUse + PARTIAL_WAKE_LOCK)"]
    FGS --> ENGINE["SmartCycleEngine (FSM: Auto Anti-Pico 4 Estágios / Manual)"]
    ENGINE --> SENDER["GreeCycleCommandSenderImpl (Mutex + 2x IR / 300ms)"]
    VM --> ENC["GreeProtocolEncoder (64-bit YAN1F1 / 38 kHz)"]
    VM --> PRONTO["ProntoHexParser (0000 Raw Hex)"]
    SENDER --> ENC
    ENC --> HW["AndroidIrTransmitter (ConsumerIrManager)"]
    PRONTO --> HW
    HW --> BLASTER["Redmi Note 13 Pro IR Blaster (38 kHz)"]
```

---

## Estrutura de Diretórios

```text
.
├── GreeACRemote-YAN1F1-Release.apk          # APK Release v1.3.0 assinado (~1,04 MB, pronto para instalar)
└── gree-ac-remote-app/                      # Projeto Android Studio (Gradle 8.10.2 / Kotlin 2.0.21)
    ├── build.gradle.kts
    ├── settings.gradle.kts
    ├── keystore.properties.example          # Modelo seguro para configurar sua própria keystore Release
    └── app/
        ├── build.gradle.kts                 # compileSdk 35, minSdk 26, R8 minify + shrinkResources
        ├── proguard-rules.pro
        └── src/
            ├── main/
            │   ├── AndroidManifest.xml      # Zero permissão INTERNET
            │   └── java/com/greeac/remote/
            │       ├── MainActivity.kt
            │       ├── domain/model/        # AcState, GreeProfile (YAN1F1), IrSignal
            │       ├── ir/                  # GreeProtocolEncoder, ProntoHexParser, IrTransmitter
            │       ├── cycle/               # CycleModels, SmartCycleEngine, SmartCycleStateHolder, SmartCycleForegroundService
            │       ├── sensor/              # AmbientTemperatureProvider
            │       ├── data/                # AcStateRepository
            │       └── ui/                  # FluentTokens, FluentTheme, FluentAcIcons, FluentComponents, LcdTelemetryCard, SmartCycleTab, AimAndNoIrDialogs, AcRemoteViewModel, AcRemoteScreen
            └── test/java/com/greeac/remote/
                ├── ir/                      # GreeProtocolEncoderTest, ProntoHexParserTest
                └── cycle/                   # SmartCycleEngineTest (22 testes unitários no total)
```

---

## Como Instalar no Redmi Note 13 Pro

1. Baixe o arquivo **[GreeACRemote-YAN1F1-Release.apk](GreeACRemote-YAN1F1-Release.apk)** (`v1.3.0`, ~1,04 MB, minificado com R8 e assinado em v2) diretamente para o celular.
2. Toque no APK e autorize a instalação de fontes desconhecidas (caso solicitado pelo HyperOS/MIUI).
3. *(Recomendado para o Ciclo Noturno)* Acesse **Configurações → Apps → Gree AC Remote → Economia de bateria** e marque **"Sem restrições"** para garantir operação contínua durante toda a madrugada.
4. Ao iniciar o Ciclo Inteligente, posicione a borda superior do Redmi Note 13 Pro (onde fica o diodo IR) apontada para o receptor do ar-condicionado Gree.

---

## Como Compilar Localmente

### Pré-requisitos
- **JDK 17 ou 21** (ex.: JBR incluso no Android Studio)
- **Android SDK 35** (`platforms;android-35` e `build-tools;35.0.0`)

### Executar Testes Unitários (22 testes JUnit)
```powershell
cd gree-ac-remote-app
./gradlew testDebugUnitTest
```

### Gerar Build Release Assinado
1. Copie `gree-ac-remote-app/keystore.properties.example` para `gree-ac-remote-app/keystore.properties` (arquivo ignorado pelo Git).
2. Aponte `storeFile`, `storePassword`, `keyAlias` e `keyPassword` para sua keystore `.jks`.
3. Execute:
```powershell
./gradlew testDebugUnitTest assembleRelease
```
O APK otimizado será gerado em `gree-ac-remote-app/app/build/outputs/apk/release/app-release.apk`.

---

## Privacidade e Permissões

Este aplicativo é **100% offline**, não exibe anúncios, não coleta telemetria e **não declara permissão `android.permission.INTERNET`**.

| Permissão | Finalidade Exclusiva |
| :--- | :--- |
| `TRANSMIT_IR` | Emitir os pulsos infravermelhos em 38 kHz pelo IR Blaster do smartphone |
| `VIBRATE` | Feedback tátil sutil opcional ao tocar nos controles |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Manter o motor do Ciclo Inteligente Noturno ativo com a tela bloqueada |
| `WAKE_LOCK` | Evitar que o Android Doze Mode suspenda os disparos IR durante a madrugada |
| `POST_NOTIFICATIONS` | Exibir a notificação silenciosa de progresso e controles rápidos no Android 13+ |
