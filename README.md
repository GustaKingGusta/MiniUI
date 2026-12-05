<div align="center">

<img src="docs/banner.svg" alt="MiniUI" width="100%">

**Um launcher Android minimalista, rápido, 100% offline e cheio de personalidade.**

![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-33-3DDC84?logo=android&logoColor=white)
![100% offline](https://img.shields.io/badge/100%25-offline-6EE7B7)
![Versão](https://img.shields.io/badge/vers%C3%A3o-2.0-6EE7B7)

</div>

---

## Sobre

**MiniUI** é um launcher pessoal para Android feito em Kotlin com Jetpack Compose. Ele não tem permissão de internet: nada sai do aparelho, não há anúncios, telemetria ou contas.

O projeto é mantido por **GustaKingGusta** e nasceu como uma alternativa enxuta aos launchers cheios de recursos que ninguém usa.

## Funcionalidades

### Dois estilos de launcher
- **Vertical** — foco e fluidez: relógio hero, player contextual, favoritos, widgets empilhados e barra alfabética em onda.
- **Supernova** — grade paginada completa estilo Nova: páginas com transições (deslize, profundidade, cartão, cubo), grade configurável (4-7 colunas × 4-8 linhas), dock com páginas e estilos, pastas, arrastar-e-soltar, gaveta com abas de categorias e visão geral por pinça.

### MiniUI Arcade / Gamedeck
- Hub gamer completo: biblioteca de jogos, detecção de emuladores e ROMs via SAF.
- Layout console (horizontal) ou handheld (vertical), HUD de hardware (bateria, temperatura, RAM, status térmico).
- Suporte a gamepad (D-pad, analógicos, botões) com testador interativo.

### Som e movimento
- **Motor de áudio procedural**: sons gerados em RAM (sem arquivos de áudio), com perfis Nítido, Pop suave, Arcade 8-bit e Silencioso, volume ajustável.
- **Motion Engine 120Hz**: alongamento elástico ao toque, varredura cromática de borda e onda de choque ao trocar de estilo.

### Widgets nativos do Android
- Suporte real via `AppWidgetHost`, incluindo fixar widgets de outros apps (WidgetVerse, KWGT, relógios, clima).
- Seletor nativo agrupado por aplicativo, com prévia.
- Redimensionar, reordenar e remover com barra flutuante.

### Tela inicial
- **Relógio personalizável** com quatro estilos, tamanho, cores, fontes e alinhamento.
- **Favoritos** em lista vertical, grade compacta ou pílulas translúcidas.
- **Player de mídia** com capa, progresso e gestos.
- **Modo Auto DPI** que calibra tamanhos e espaçamentos para o aparelho (celular compacto, equilibrado, tela grande ou tablet), reativável a qualquer momento.

### Alfabeto e gestos
- Scrubber A-Z com efeito de onda, posição (direita/esquerda/oculta), fonte, peso, tamanho da bolha e formato.
- Gestos configuráveis: gaveta, widgets, notificações, bloquear tela e trocar de launcher.
- Exclusão de gesto do sistema para o arraste não virar "voltar".

### Trocar de launcher
- Voltar ao launcher original (One UI Home, Pixel Launcher, HyperOS, Moto…) em um toque, direto pela tela de configurações.

### Personalização
- Temas claro/escuro/automático com Material You dinâmico ou paletas próprias.
- Icon packs + ícones temáticos Material You.
- Fontes customizadas, haptics, modo consciente, apps ocultos e renomeados.
- Backup e restauração das configurações em JSON.

### Desempenho e compatibilidade
- Cache de ícones adaptativo ao RAM do aparelho.
- Boost de taxa de atualização sem trocar a resolução da tela (60 Hz a 165 Hz).
- Insets seguros para notch, punch-hole e barras de gestos.
- Release com **R8 + shrink de recursos**.

## Privacidade

O MiniUI é **100% offline**: o manifesto remove explicitamente as permissões de internet e de estado de rede, não existem chamadas de rede, WebViews ou URLs externas no código.

## Arquitetura

```
app/src/main/kotlin/dev/cloudly/launcher/
├── MainActivity.kt            # Activity única, edge-to-edge, blur, pin de widgets
├── ui/
│   ├── HomeScreen.kt          # Modo Vertical + gaveta A-Z + roteamento
│   ├── SupernovaHomeScreen.kt # Modo Supernova: páginas, grade, dock, gaveta, pastas
│   ├── ClockText.kt           # Relógio, data e bateria
│   ├── AlphabetWaveScrubber.kt# Scrubber alfabético com onda
│   ├── WidgetHostContainer.kt # Renderização/edição de widgets (em widgets/)
│   ├── MediaPill.kt           # Player de mídia flutuante
│   ├── SettingsScreen.kt      # Configurações completas + Auto DPI
│   ├── AppPopupCard.kt        # Popup contextual glassmorphism
│   ├── LauncherSwitcherDialog.kt
│   └── theme/                 # Tema Material 3
├── settings/                  # LauncherSettings, DataStore, backup JSON, AutoDpi
├── widgets/                   # AppWidgetHost, seletor, container
├── arcade/                    # MiniUI Arcade: jogos, ROMs, HUD, gamepad
├── audio/                     # Motor de som procedural (PCM em RAM)
├── data/                      # AppRepository, IconCache, IconPackManager
├── media/                     # Integração com MediaSession
├── notifications/             # Listener de notificações
├── s23/                       # Display/gestos (genérico para qualquer fabricante)
├── launcher/                  # Seleção de launcher padrão
└── accessibility/             # Serviço de acessibilidade (lock screen)
```

As configurações são persistidas em **DataStore** (`SettingsRepository`) e espelhadas em **JSON** para backup (`SettingsBackup`), com retrocompatibilidade entre versões.

## Como compilar

Requisitos: **JDK 17** e **Android SDK 36** (o Gradle vem pelo wrapper).

```bash
# debug
./gradlew :app:assembleDebug

# release otimizado (R8 + shrink)
./gradlew :app:assembleRelease
```

O APK sai em `app/build/outputs/apk/`. A versão pronta também fica na aba **Releases**.

## Compatibilidade

- Android 8.0+ (`minSdk 26`), compilado para Android 16 (`compileSdk 36`).
- Pensado para qualquer fabricante: Samsung, Xiaomi, Motorola, Pixel, Oppo/Realme, Asus, etc.

## Créditos

Criado e mantido por **GustaKingGusta**.

## Contribuições

O código é público para leitura e estudo, mas **não aceito alterações**: apenas o autor tem permissão de escrita no repositório. Sinta-se livre para aprender com ele, abrir issues para relatar problemas ou sugerir ideias.
